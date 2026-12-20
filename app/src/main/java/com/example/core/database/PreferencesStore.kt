package com.example.core.database

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.veloraDataStore by preferencesDataStore(name = "velora_prefs")

class PreferencesStore(private val context: Context) {
    private object Keys {
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val SOUND_EFFECTS = booleanPreferencesKey("sound_effects")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
    }

    val darkTheme: Flow<Boolean> = context.veloraDataStore.data.map { prefs ->
        prefs[Keys.DARK_THEME] ?: true
    }

    val soundEffects: Flow<Boolean> = context.veloraDataStore.data.map { prefs ->
        prefs[Keys.SOUND_EFFECTS] ?: true
    }

    val notificationsEnabled: Flow<Boolean> = context.veloraDataStore.data.map { prefs ->
        prefs[Keys.NOTIFICATIONS_ENABLED] ?: true
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.veloraDataStore.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun setSoundEffects(enabled: Boolean) {
        context.veloraDataStore.edit { it[Keys.SOUND_EFFECTS] = enabled }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.veloraDataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }
}
