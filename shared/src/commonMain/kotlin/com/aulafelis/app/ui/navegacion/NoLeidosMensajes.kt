package com.aulafelis.app.ui.navegacion

import com.aulafelis.app.core.logging.Log
import com.aulafelis.app.data.network.api.MensajeriaApi
import com.aulafelis.app.data.network.dto.mensajeria.ConversacionListDto
import com.aulafelis.app.ui.foro.FORO_PREFIX
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.time.Clock

/**
 * Mensajes sin leer para la insignia de la pestaña Mensajes. Los hilos del foro van por la misma
 * API pero tienen su propio contador en Más, así que aquí no cuentan.
 *
 * No hay un evento "mensaje nuevo" fuera de la pantalla de Mensajería, así que se consulta al
 * navegar, con un mínimo de [INTERVALO_MS] entre consultas para no llamar al backend en cada pantalla.
 * Al salir de Mensajería se fuerza la consulta, que es cuando el número cambia de verdad (se leyó algo).
 */
class NoLeidosMensajes(
    private val mensajeriaApi: MensajeriaApi,
    private val ahoraMs: () -> Long = { Clock.System.now().toEpochMilliseconds() }
) {
    private val _total = MutableStateFlow(0)
    val total: StateFlow<Int> = _total.asStateFlow()
    private var ultimaConsultaMs: Long? = null

    suspend fun refrescar(forzar: Boolean = false) {
        val ahora = ahoraMs()
        val ultima = ultimaConsultaMs
        if (!forzar && ultima != null && ahora - ultima < INTERVALO_MS) return
        ultimaConsultaMs = ahora
        try {
            val resp = mensajeriaApi.listarConversaciones(horarioId = null)
            if (resp.isSuccessful) _total.value = contarNoLeidos(resp.body()?.data.orEmpty())
        } catch (e: Exception) {
            Log.w("NoLeidosMensajes", "No se pudo consultar los no leídos", e)
        }
    }

    /** Al cerrar sesión: el siguiente usuario no puede heredar el número ni esperar el intervalo. */
    fun limpiar() {
        _total.value = 0
        ultimaConsultaMs = null
    }

    companion object {
        const val INTERVALO_MS = 60_000L
    }
}

fun contarNoLeidos(conversaciones: List<ConversacionListDto>): Int =
    conversaciones.filterNot { it.asunto.startsWith(FORO_PREFIX) }.sumOf { it.mensajesNoLeidos }
