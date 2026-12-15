package com.aulafelis.app.core.session

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class OnboardingPreference(
    private val dataStore: DataStore<Preferences>
) {
    private val key = booleanPreferencesKey("onboarding_completado")

    val completado: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[key] ?: false
    }

    suspend fun marcarCompletado() {
        dataStore.edit { prefs -> prefs[key] = true }
    }
}
