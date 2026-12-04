package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.archiveDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "schattenkodex_offline_archive"
)

class LocalArchiveRepository(
    context: Context,
    username: String
) {
    private val dataStore = context.applicationContext.archiveDataStore
    private val userScope = ShadowGateCrypto.normalizeUserKey(username)

    private object Keys {
        val DARK_THEME = booleanPreferencesKey("dark_theme")
    }

    private val favoritesKey = stringSetPreferencesKey("u_${userScope}_favorite_ids")
    private val aliasKey = stringPreferencesKey("u_${userScope}_shadow_alias")
    private val notePrefix = "u_${userScope}_note_"

    val favoriteIdsFlow: Flow<Set<String>> = dataStore.data.map { prefs ->
        prefs[favoritesKey].orEmpty()
    }

    val favoriteNotesFlow: Flow<Map<String, String>> = dataStore.data.map { prefs ->
        buildMap {
            prefs.asMap().forEach { (key, value) ->
                if (key.name.startsWith(notePrefix) && value is String && value.isNotBlank()) {
                    put(key.name.removePrefix(notePrefix), value)
                }
            }
        }
    }

    val shadowAliasFlow: Flow<String> = dataStore.data.map { prefs ->
        prefs[aliasKey]?.takeIf { it.isNotBlank() } ?: username
    }

    val darkThemeFlow: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[Keys.DARK_THEME] ?: true
    }

    suspend fun setFavorite(quoteId: String, shouldFavorite: Boolean) {
        dataStore.edit { prefs ->
            val current = prefs[favoritesKey].orEmpty().toMutableSet()
            if (shouldFavorite) {
                current.add(quoteId)
            } else {
                current.remove(quoteId)
            }
            prefs[favoritesKey] = current
        }
    }

    suspend fun updateFavoriteNote(quoteId: String, note: String) {
        val clean = note.trim().take(240)
        val noteKey = stringPreferencesKey("$notePrefix$quoteId")
        dataStore.edit { prefs ->
            if (clean.isEmpty()) {
                prefs.remove(noteKey)
            } else {
                prefs[noteKey] = clean
            }
        }
    }

    suspend fun updateShadowAlias(alias: String) {
        val clean = alias.trim().take(40)
        if (clean.isEmpty()) return
        dataStore.edit { prefs ->
            prefs[aliasKey] = clean
        }
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.DARK_THEME] = enabled
        }
    }
}
