package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "omniai_preferences")

data class OmniPreferences(
    val forceOfflineMode: Boolean = false,
    val webSearchEnabled: Boolean = true,
    val preferredSearchEngine: String = "ALL",
    val preferredModelTier: String = "GEMINI_4_HYDROGEN"
)

class PreferencesManager(private val context: Context) {
    private object Keys {
        val FORCE_OFFLINE = booleanPreferencesKey("force_offline")
        val WEB_SEARCH_ENABLED = booleanPreferencesKey("web_search_enabled")
        val SEARCH_ENGINE = stringPreferencesKey("search_engine")
        val MODEL_TIER = stringPreferencesKey("model_tier")
    }

    val preferencesFlow: Flow<OmniPreferences> = context.dataStore.data.map { prefs ->
        OmniPreferences(
            forceOfflineMode = prefs[Keys.FORCE_OFFLINE] ?: false,
            webSearchEnabled = prefs[Keys.WEB_SEARCH_ENABLED] ?: true,
            preferredSearchEngine = prefs[Keys.SEARCH_ENGINE] ?: "ALL",
            preferredModelTier = prefs[Keys.MODEL_TIER] ?: "GEMINI_4_HYDROGEN"
        )
    }

    suspend fun setForceOffline(enabled: Boolean) {
        context.dataStore.edit { it[Keys.FORCE_OFFLINE] = enabled }
    }

    suspend fun setWebSearchEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.WEB_SEARCH_ENABLED] = enabled }
    }

    suspend fun setSearchEngine(engine: String) {
        context.dataStore.edit { it[Keys.SEARCH_ENGINE] = engine }
    }

    suspend fun setModelTier(tier: String) {
        context.dataStore.edit { it[Keys.MODEL_TIER] = tier }
    }
}
