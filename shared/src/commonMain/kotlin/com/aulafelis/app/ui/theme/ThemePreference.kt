package com.aulafelis.app.ui.theme

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Recibe el [DataStore] ya construido en vez de un `Context`: el delegado
 * `Context.preferencesDataStore` es lo único de DataStore atado a Android. Quien lo crea es el
 * grafo de DI de cada plataforma, que es también quien sabe dónde va el archivo.
 */
class ThemePreference(
    private val dataStore: DataStore<Preferences>
) {
    private val key = booleanPreferencesKey("dark_mode")

    val isDarkMode: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[key] ?: true
    }

    suspend fun setDarkMode(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[key] = enabled }
    }

    private val keyDinamico = booleanPreferencesKey("color_dinamico")

    /** Apagado por defecto: la app conserva los colores de AulaFelis salvo que el usuario elija lo contrario. */
    val colorDinamico: Flow<Boolean> = dataStore.data.map { prefs -> prefs[keyDinamico] ?: false }

    suspend fun setColorDinamico(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[keyDinamico] = enabled }
    }
}
