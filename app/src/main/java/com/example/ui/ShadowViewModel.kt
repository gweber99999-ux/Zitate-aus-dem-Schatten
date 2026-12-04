package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.ShadowAiRepository
import com.example.data.LocalArchiveRepository
import com.example.data.quotes.QuoteCatalog
import com.example.model.QuoteCategory
import com.example.model.QuoteIntensity
import com.example.model.QuotePersona
import com.example.model.ShadowQuote
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.concurrent.atomic.AtomicInteger

sealed interface AiOracleUiState {
    data object Idle : AiOracleUiState
    data object Loading : AiOracleUiState
    data class Streaming(val partialText: String) : AiOracleUiState
    data class Success(val quote: ShadowQuote) : AiOracleUiState
    data class Error(val message: String) : AiOracleUiState
}

class ShadowViewModel(
    private val repository: LocalArchiveRepository,
    initialAlias: String = "Schatten-Agent"
) : ViewModel() {

    private val aiRepository by lazy { ShadowAiRepository() }
    private val aiCounter = AtomicInteger(1)

    val allQuotes: List<ShadowQuote> = QuoteCatalog.allQuotes

    val dailyQuote: ShadowQuote = run {
        val cal = Calendar.getInstance()
        val daySeed = cal.get(Calendar.YEAR) * 400 + cal.get(Calendar.DAY_OF_YEAR)
        val index = (daySeed % allQuotes.size).coerceIn(0, allQuotes.lastIndex)
        allQuotes[index]
    }

    private val _oracleQuote = MutableStateFlow(allQuotes.random())
    val oracleQuote: StateFlow<ShadowQuote> = _oracleQuote.asStateFlow()

    private val _oracleCategory = MutableStateFlow<QuoteCategory?>(null)
    val oracleCategory: StateFlow<QuoteCategory?> = _oracleCategory.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategoryFilter = MutableStateFlow<QuoteCategory?>(null)
    val selectedCategoryFilter: StateFlow<QuoteCategory?> = _selectedCategoryFilter.asStateFlow()

    private val _selectedPersonaFilter = MutableStateFlow<QuotePersona?>(null)
    val selectedPersonaFilter: StateFlow<QuotePersona?> = _selectedPersonaFilter.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _aiOracleState = MutableStateFlow<AiOracleUiState>(AiOracleUiState.Idle)
    val aiOracleState: StateFlow<AiOracleUiState> = _aiOracleState.asStateFlow()

    private val _generatedAiQuotes = MutableStateFlow<List<ShadowQuote>>(emptyList())
    val generatedAiQuotes: StateFlow<List<ShadowQuote>> = _generatedAiQuotes.asStateFlow()

    val shadowAlias: StateFlow<String> = repository.shadowAliasFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = initialAlias
        )

    val darkThemeEnabled: StateFlow<Boolean> = repository.darkThemeFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = true
        )

    val favoriteIds: StateFlow<Set<String>> = repository.favoriteIdsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptySet()
        )

    val favoriteNotes: StateFlow<Map<String, String>> = repository.favoriteNotesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyMap()
        )

    val filteredQuotes: StateFlow<List<ShadowQuote>> =
        combine(
            _searchQuery,
            _selectedCategoryFilter,
            _selectedPersonaFilter
        ) { query, category, persona ->
            val trimmed = query.trim().lowercase()
            allQuotes.filter { quote ->
                val matchesCat = category == null || quote.category == category
                val matchesPersona = persona == null || quote.persona == persona
                val matchesQuery = trimmed.isEmpty() ||
                    quote.text.lowercase().contains(trimmed) ||
                    quote.occasionTip.lowercase().contains(trimmed) ||
                    quote.persona.displayName.lowercase().contains(trimmed) ||
                    quote.category.title.lowercase().contains(trimmed)
                matchesCat && matchesPersona && matchesQuery
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = allQuotes
        )

    fun selectOracleCategory(category: QuoteCategory?) {
        _oracleCategory.value = category
        rollOracleQuote(category)
    }

    fun rollOracleQuote(category: QuoteCategory? = _oracleCategory.value) {
        val pool = if (category == null) allQuotes else QuoteCatalog.getByCategory(category)
        if (pool.isEmpty()) return
        val currentId = _oracleQuote.value.id
        val next = if (pool.size > 1) {
            pool.filter { it.id != currentId }.random()
        } else {
            pool.first()
        }
        _oracleQuote.value = next
    }

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
    }

    fun onCategoryFilterSelected(category: QuoteCategory?) {
        _selectedCategoryFilter.value = category
    }

    fun onPersonaFilterSelected(persona: QuotePersona?) {
        _selectedPersonaFilter.value = persona
    }

    fun resetFilters() {
        _searchQuery.value = ""
        _selectedCategoryFilter.value = null
        _selectedPersonaFilter.value = null
    }

    fun toggleTheme() {
        val next = !darkThemeEnabled.value
        viewModelScope.launch {
            repository.setDarkTheme(next)
        }
    }

    fun toggleFavorite(quote: ShadowQuote) {
        val currentlyFav = quote.id in favoriteIds.value
        viewModelScope.launch {
            repository.setFavorite(quoteId = quote.id, shouldFavorite = !currentlyFav)
            _actionMessage.value = if (!currentlyFav) {
                "Im Schatten-Archiv gespeichert"
            } else {
                "Aus dem Schatten-Archiv entfernt"
            }
        }
    }

    fun updateShadowAlias(newAlias: String) {
        val clean = newAlias.trim()
        if (clean.isEmpty()) {
            _actionMessage.value = "Codename darf nicht leer sein"
            return
        }
        viewModelScope.launch {
            repository.updateShadowAlias(clean)
            _actionMessage.value = "Codename aktualisiert"
        }
    }

    fun updateFavoriteNote(quoteId: String, note: String) {
        viewModelScope.launch {
            repository.updateFavoriteNote(quoteId, note)
            _actionMessage.value = "Anlass-Notiz gespeichert"
        }
    }

    fun generateAiQuote(
        situation: String,
        persona: QuotePersona,
        intensity: QuoteIntensity
    ) {
        val cleanSituation = situation.trim()
        if (cleanSituation.isEmpty()) return

        viewModelScope.launch {
            _aiOracleState.value = AiOracleUiState.Loading
            try {
                var latestText = ""
                aiRepository.streamCustomQuote(
                    situation = cleanSituation,
                    persona = persona,
                    intensity = intensity
                ).collect { accumulated ->
                    latestText = accumulated.trim()
                    if (latestText.isNotEmpty()) {
                        _aiOracleState.value = AiOracleUiState.Streaming(latestText)
                    }
                }

                val cleaned = latestText.trim().trim('„', '“', '"')
                if (cleaned.isEmpty()) {
                    _aiOracleState.value = AiOracleUiState.Error(
                        "Das Modell hat keinen gültigen Spruch geliefert."
                    )
                    return@launch
                }

                val newQuote = ShadowQuote(
                    id = "ai_${System.currentTimeMillis()}_${aiCounter.getAndIncrement()}",
                    category = QuoteCategory.CHAT,
                    text = cleaned,
                    occasionTip = cleanSituation,
                    persona = persona,
                    intensity = intensity
                )
                _generatedAiQuotes.value = listOf(newQuote) + _generatedAiQuotes.value.take(19)
                _aiOracleState.value = AiOracleUiState.Success(newQuote)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Gemini quote generation timed out after fallback attempt", e)
                _aiOracleState.value = AiOracleUiState.Error(
                    "Zeitüberschreitung bei Gemini. Bitte prüfe deine Internetverbindung und versuche es erneut."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini quote generation failed", e)
                _aiOracleState.value = AiOracleUiState.Error(
                    e.localizedMessage ?: "Anfrage an Gemini fehlgeschlagen."
                )
            }
        }
    }

    fun getQuoteById(id: String): ShadowQuote? =
        QuoteCatalog.getById(id) ?: _generatedAiQuotes.value.firstOrNull { it.id == id }

    fun consumeActionMessage() {
        _actionMessage.value = null
    }

    private companion object {
        const val TAG = "ShadowViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
