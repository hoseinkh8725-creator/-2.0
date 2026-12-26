package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.appPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "zaman_yar_prefs"
)

/**
 * Lightweight DataStore wrapper for client-only onboarding and UI flags.
 */
class AppPreferences(private val context: Context) {

    private object Keys {
        val ONBOARDING_SEEN = booleanPreferencesKey("onboarding_seen")
    }

    val onboardingSeen: Flow<Boolean> = context.appPreferencesDataStore.data.map { prefs ->
        prefs[Keys.ONBOARDING_SEEN] ?: false
    }

    suspend fun setOnboardingSeen(seen: Boolean) {
        context.appPreferencesDataStore.edit { prefs ->
            prefs[Keys.ONBOARDING_SEEN] = seen
        }
    }
}
