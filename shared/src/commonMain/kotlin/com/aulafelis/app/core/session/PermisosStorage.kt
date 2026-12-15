package com.aulafelis.app.core.session

import com.aulafelis.app.core.logging.Log
import com.aulafelis.app.core.storage.AlmacenClaveValor
import com.aulafelis.app.data.network.serialization.AulaFelisJson
import kotlin.time.Clock
import kotlinx.serialization.encodeToString

class PermisosStorage(
    private val almacen: AlmacenClaveValor
) {

    fun saveCapabilities(capabilities: List<String>) {
        almacen.editar {
            putString(KEY_CAPABILITIES, AulaFelisJson.encodeToString(capabilities))
            putLong(KEY_TIMESTAMP, ahoraMs())
        }
    }

    /**
     * Si el JSON cacheado no se puede leer se borra la caché entera, en vez de devolver una lista
     * vacía sin más: con el timestamp intacto, [hayCache] diría `true` y Home mostraría un menú
     * vacío como si el rol no tuviera permisos, sin ofrecer **Reintentar**. Una caché ilegible es
     * ausencia de caché, no un rol sin capabilities.
     */
    fun getCapabilities(): List<String> {
        val json = almacen.leerString(KEY_CAPABILITIES) ?: return emptyList()
        return try {
            AulaFelisJson.decodeFromString<List<String>>(json)
        } catch (e: Exception) {
            Log.w("PermisosStorage", "Caché de capabilities ilegible, se descarta", e)
            clear()
            emptyList()
        }
    }

    fun clear() = almacen.limpiar()

    /**
     * True si hay una respuesta del backend cacheada, aunque su lista venga vacía.
     * Se apoya en el timestamp: solo `saveCapabilities` lo escribe.
     */
    fun hayCache(): Boolean = almacen.leerLong(KEY_TIMESTAMP, 0L) != 0L

    fun isExpired(): Boolean {
        val ts = almacen.leerLong(KEY_TIMESTAMP, 0L)
        if (ts == 0L) return true
        val elapsed = ahoraMs() - ts
        return elapsed > TTL_MS
    }

    private companion object {
        /** Reemplaza a `System.currentTimeMillis()`, que no existe en Kotlin/Native. */
        fun ahoraMs(): Long = Clock.System.now().toEpochMilliseconds()

        const val KEY_CAPABILITIES = "capabilities"
        const val KEY_TIMESTAMP = "capabilities_ts"
        const val TTL_MS = 3600_000L
    }
}
