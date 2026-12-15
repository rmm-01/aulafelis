package com.aulafelis.app.core.session

import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.getAndUpdate

enum class MotivoCierreSesion(val mensaje: String) {
    EXPIRADA("Tu sesión expiró por seguridad. Inicia sesión nuevamente."),
    NO_AUTORIZADA("Tu sesión ya no es válida. Inicia sesión nuevamente."),
    CONTRASENA_CAMBIADA("Contraseña actualizada. Inicia sesión con la nueva contraseña.")
}

class SessionManager() {

    // replay = 1: si el 401 llega con la Activity recreándose (rotación, vuelta desde background)
    // el evento sigue disponible para el nuevo colector en vez de perderse.
    private val _sessionExpired = MutableSharedFlow<MotivoCierreSesion>(
        replay = 1,
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val sessionExpired = _sessionExpired.asSharedFlow()

    // Una ráfaga de requests simultáneas produce muchos 401; solo el primero cierra sesión.
    // `MutableStateFlow` y no `AtomicBoolean`/`AtomicReference`: `java.util.concurrent.atomic` no
    // existe en Kotlin/Native. Ofrece las mismas dos operaciones que aquí hacen falta —
    // `compareAndSet` y `getAndUpdate`— y son igual de atómicas.
    private val yaNotificado = MutableStateFlow(false)
    private val avisoPendiente = MutableStateFlow<String?>(null)

    fun onSessionExpired(motivo: MotivoCierreSesion = MotivoCierreSesion.EXPIRADA) {
        if (!yaNotificado.compareAndSet(expect = false, update = true)) return
        avisoPendiente.value = motivo.mensaje
        _sessionExpired.tryEmit(motivo)
    }

    /**
     * Para el arranque en frío con el token ya vencido: deja el aviso listo para el login
     * pero **no** emite el evento — la app ya va a arrancar en Login, y emitirlo provocaría
     * una navegación redundante sobre el destino inicial.
     */
    fun marcarSesionCaducadaAlIniciar(motivo: MotivoCierreSesion = MotivoCierreSesion.EXPIRADA) {
        yaNotificado.value = true
        avisoPendiente.value = motivo.mensaje
    }

    /** Llamar tras un login exitoso para rearmar la detección. */
    fun onSesionIniciada() {
        yaNotificado.value = false
        avisoPendiente.value = null
        _sessionExpired.resetReplayCache()
    }

    /** Devuelve (una sola vez) el mensaje a mostrar en el login. */
    fun consumirAviso(): String? = avisoPendiente.getAndUpdate { null }
}
