package com.aulafelis.app.data.repository

import com.aulafelis.app.core.logging.Log
import com.aulafelis.app.data.local.dao.RespuestaCacheDao
import com.aulafelis.app.data.local.entity.RespuestaCacheEntity
import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.extensions.errorMessage
import com.aulafelis.app.data.network.serialization.AulaFelisJson
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.KSerializer
import kotlin.time.Clock

/**
 * Resultado de una lectura con respaldo local.
 *
 * @param guardadoEnMs no nulo cuando [datos] vienen del teléfono y no del backend: la UI lo usa para
 *   avisar "sin conexión · datos de hace X".
 */
data class ConRespaldo<T>(
    val datos: T?,
    val guardadoEnMs: Long? = null,
    val error: String? = null
)

/**
 * Lecturas que siguen funcionando sin internet: si el backend responde, se guarda la respuesta; si
 * no se lo puede alcanzar, se devuelve la última guardada.
 *
 * Solo se recurre a lo guardado ante fallos de **conexión** (excepción) o del servidor (5xx). Un 4xx
 * es una respuesta válida —sin permiso, no existe— y mostrar datos viejos la contradiría.
 */
class CacheRespuestas(
    private val dao: RespuestaCacheDao,
    private val ahoraMs: () -> Long = { Clock.System.now().toEpochMilliseconds() }
) {
    suspend fun <T> leer(
        clave: String,
        serializer: KSerializer<T>,
        llamada: suspend () -> RespuestaApi<ApiResponse<T>>
    ): ConRespaldo<T> {
        val resp = try {
            llamada()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("CacheRespuestas", "Sin respuesta para $clave, se usa lo guardado", e)
            return guardado(clave, serializer) ?: ConRespaldo(null, error = e.message ?: "Sin conexión")
        }
        if (resp.isSuccessful) {
            val datos = resp.body()?.data
            if (datos != null) {
                runCatching { dao.guardar(RespuestaCacheEntity(clave, AulaFelisJson.encodeToString(serializer, datos), ahoraMs())) }
                    .onFailure { Log.w("CacheRespuestas", "No se pudo guardar $clave", it) }
            }
            return ConRespaldo(datos)
        }
        if (resp.code() >= 500) guardado(clave, serializer)?.let { return it }
        return ConRespaldo(null, error = resp.errorMessage())
    }

    private suspend fun <T> guardado(clave: String, serializer: KSerializer<T>): ConRespaldo<T>? {
        val fila = dao.get(clave) ?: return null
        // Un DTO que cambió de forma desde que se guardó se descarta: mejor el error que datos a medias.
        val datos = runCatching { AulaFelisJson.decodeFromString(serializer, fila.json) }.getOrNull() ?: return null
        return ConRespaldo(datos, guardadoEnMs = fila.guardadoEnMs)
    }
}

/** Prefijo de clave por identidad: [rol] y [entityId] de la sesión efectiva (respeta "Ver como"). */
fun claveCache(rol: String?, entityId: Int, recurso: String) = "${rol.orEmpty()}:$entityId:$recurso"
