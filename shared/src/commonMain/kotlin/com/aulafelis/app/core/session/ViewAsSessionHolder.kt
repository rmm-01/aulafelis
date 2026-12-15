package com.aulafelis.app.core.session

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import com.aulafelis.app.domain.model.ViewAsIdentity

/**
 * Identidad de "ver como" activa, en memoria + persistida en DataStore (no es dato sensible
 * tipo token, así que no requiere EncryptedSharedPreferences). [activaSync] permite lectura
 * síncrona desde `defaultRequest` del cliente Ktor, igual que `TokenStorage.getTokenSync`.
 */
class ViewAsSessionHolder(
    private val dataStore: DataStore<Preferences>
) {
    private val keyEntityId = intPreferencesKey("view_as_entity_id")
    private val keyRol = stringPreferencesKey("view_as_rol")
    private val keyNombre = stringPreferencesKey("view_as_nombre")

    private val _activa = MutableStateFlow<ViewAsIdentity?>(null)
    val activa: StateFlow<ViewAsIdentity?> = _activa.asStateFlow()

    fun activaSync(): ViewAsIdentity? = _activa.value

    suspend fun iniciar(identity: ViewAsIdentity) {
        _activa.value = identity
        dataStore.edit { prefs ->
            prefs[keyEntityId] = identity.entityId
            prefs[keyRol] = identity.rol
            prefs[keyNombre] = identity.nombreCompleto
        }
    }

    suspend fun salir() {
        _activa.value = null
        dataStore.edit { it.clear() }
    }

    /** Restaura la identidad impersonada tras un proceso frío. Llamar en `MainActivity.onCreate()`. */
    suspend fun restaurar() {
        val prefs = dataStore.data.first()
        val entityId = prefs[keyEntityId]
        val rol = prefs[keyRol]
        val nombre = prefs[keyNombre]
        _activa.value = if (entityId != null && rol != null && nombre != null) {
            ViewAsIdentity(entityId, rol, nombre)
        } else null
    }
}
