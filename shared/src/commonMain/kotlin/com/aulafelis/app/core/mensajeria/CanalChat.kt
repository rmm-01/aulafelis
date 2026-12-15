package com.aulafelis.app.core.mensajeria

import com.aulafelis.app.data.network.dto.mensajeria.MensajeDto
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

/** Alguien está escribiendo en [conversacionId]. */
data class TypingEvent(val conversacionId: Int, val nombre: String)

/**
 * El canal de tiempo real de mensajería, visto desde quien lo consume.
 *
 * Nació para desacoplar `ForoViewModel`, `MensajeriaViewModel` y `AuthRepositoryImpl` de
 * `com.microsoft.signalr` —Java puro, sin equivalente en Kotlin/Native—, con el mismo patrón que
 * `Sesion`, `LectorArchivos` e `AlmacenClaveValor`: separar por **forma** y no por tipo. Lo que
 * esas tres clases necesitan no es SignalR sino "flujos de mensajes y de typing, y órdenes de
 * entrar y salir de una conversación", y eso es expresable sin nombrar la tecnología.
 *
 * Hoy la implementación de las dos plataformas es la misma: [ClienteSignalR], en `commonMain`, que
 * habla el protocolo del hub sobre el WebSocket de Ktor. Así que **esta interfaz ya no separa
 * nada** — se conserva porque sigue siendo la costura por donde se cambiaría de implementación y
 * porque es lo que los tests mockean. `ChatHubManager`, la implementación Android con la librería
 * Java de Microsoft, se retiró tras validar [ClienteSignalR] en dispositivo contra Azure.
 *
 * Nótese que ningún método suspende ni devuelve resultado: son órdenes best-effort. Si el hub
 * no está conectado, se descartan en silencio — la pantalla no depende de ellas para funcionar,
 * solo pierde el refresco en vivo y sigue leyendo por HTTP.
 */
interface CanalChat {

    /** Mensajes que empuja el servidor, ya deserializados. */
    val mensajes: SharedFlow<MensajeDto>

    val typing: SharedFlow<TypingEvent>

    val conectado: StateFlow<Boolean>

    /** `true` mientras se reintenta tras una caída; sirve para el aviso en pantalla. */
    val reconectando: StateFlow<Boolean>

    /**
     * Emite tras recuperar la conexión. Quien lo escucha recarga por HTTP, porque los mensajes
     * que llegaron mientras estaba caído no se reemiten.
     */
    val recienReconectado: SharedFlow<Unit>

    fun conectar()

    fun desconectar()

    fun joinConversacion(id: Int)

    fun leaveConversacion(id: Int)

    fun sendTyping(id: Int)
}
