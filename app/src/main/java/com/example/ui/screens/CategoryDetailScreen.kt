package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.quotes.QuoteCatalog
import com.example.model.QuoteCategory
import com.example.model.QuotePersona
import com.example.model.ShadowQuote
import com.example.ui.components.QuoteCard
import com.example.ui.components.copyQuoteToClipboard
import com.example.ui.components.icon
import com.example.ui.components.shareQuote

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryDetailScreen(
    category: QuoteCategory,
    favoriteIds: Set<String>,
    onBack: () -> Unit,
    onOpenStage: (ShadowQuote) -> Unit,
    onToggleFavorite: (ShadowQuote) -> Unit,
    onCopiedFeedback: () -> Unit
) {
    val context = LocalContext.current
    val categoryQuotes = remember(category) { QuoteCatalog.getByCategory(category) }
    val availablePersonas = remember(categoryQuotes) {
        categoryQuotes.map { it.persona }.distinct()
    }
    var selectedPersona by remember(category) { mutableStateOf<QuotePersona?>(null) }

    val displayedQuotes = remember(categoryQuotes, selectedPersona) {
        if (selectedPersona == null) categoryQuotes
        else categoryQuotes.filter { it.persona == selectedPersona }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = category.title,
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "${displayedQuotes.size} von ${categoryQuotes.size} Sprüchen",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("category_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Zurück"
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            if (displayedQuotes.isNotEmpty()) {
                                onOpenStage(displayedQuotes.random())
                            }
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("category_random_stage_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Casino,
                            contentDescription = "Zufälligen Spruch öffnen"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Column(
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = category.icon(),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp)
                            )
                            Text(
                                text = category.subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (availablePersonas.size > 1) {
                        Spacer(modifier = Modifier.height(10.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChip(
                                    selected = selectedPersona == null,
                                    onClick = { selectedPersona = null },
                                    label = { Text("Alle (${categoryQuotes.size})") }
                                )
                            }
                            items(availablePersonas) { persona ->
                                val count = categoryQuotes.count { it.persona == persona }
                                FilterChip(
                                    selected = selectedPersona == persona,
                                    onClick = {
                                        selectedPersona = if (selectedPersona == persona) null else persona
                                    },
                                    label = { Text("${persona.displayName} ($count)") }
                                )
                            }
                        }
                    }
                }
            }

            itemsIndexed(
                items = displayedQuotes,
                key = { _, item -> item.id }
            ) { index, quote ->
                Box(
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    QuoteCard(
                        quote = quote,
                        isFavorited = quote.id in favoriteIds,
                        indexLabel = "#${(index + 1).toString().padStart(2, '0')}",
                        onCardClick = { onOpenStage(quote) },
                        onCopyClick = {
                            copyQuoteToClipboard(context, quote)
                            onCopiedFeedback()
                        },
                        onShareClick = { shareQuote(context, quote) },
                        onFavoriteClick = { onToggleFavorite(quote) }
                    )
                }
            }
        }
    }
}
