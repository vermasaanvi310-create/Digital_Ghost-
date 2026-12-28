package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.privacyDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "digital_ghost_privacy"
)

class PrivacyPreferences(private val context: Context) {
    private val consentKey = booleanPreferencesKey("ai_analysis_consent")
    private val ephemeralKey = booleanPreferencesKey("ephemeral_only_mode")

    val aiConsentFlow: Flow<Boolean> = context.privacyDataStore.data.map { prefs ->
        prefs[consentKey] ?: false
    }

    val ephemeralModeFlow: Flow<Boolean> = context.privacyDataStore.data.map { prefs ->
        prefs[ephemeralKey] ?: true
    }

    suspend fun setAiConsent(granted: Boolean) {
        context.privacyDataStore.edit { prefs ->
            prefs[consentKey] = granted
        }
    }

    suspend fun setEphemeralMode(enabled: Boolean) {
        context.privacyDataStore.edit { prefs ->
            prefs[ephemeralKey] = enabled
        }
    }

    suspend fun resetAllPreferences() {
        context.privacyDataStore.edit { prefs ->
            prefs.clear()
        }
    }
}
