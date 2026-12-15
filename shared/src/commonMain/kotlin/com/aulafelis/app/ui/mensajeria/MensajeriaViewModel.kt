package com.aulafelis.app.ui.mensajeria

import kotlinx.serialization.builtins.ListSerializer
import com.aulafelis.app.data.repository.claveCache
import com.aulafelis.app.data.repository.CacheRespuestas
import io.ktor.http.decodeURLQueryComponent
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aulafelis.app.core.logging.Log
import com.aulafelis.app.core.mensajeria.CanalChat
import com.aulafelis.app.core.session.Sesion
import com.aulafelis.app.data.network.api.MensajeriaApi
import com.aulafelis.app.data.network.dto.mensajeria.ConversacionDetalleDto
import com.aulafelis.app.data.network.dto.mensajeria.ConversacionListDto
import com.aulafelis.app.data.network.dto.mensajeria.CrearConversacionDto
import com.aulafelis.app.data.network.dto.mensajeria.DestinatariosDisponiblesDto
import com.aulafelis.app.data.network.dto.mensajeria.EnviarMensajeDto
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import com.aulafelis.app.data.network.extensions.errorMessage
import androidx.compose.runtime.Stable

@Stable
data class MensajeriaUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val conversaciones: List<ConversacionListDto> = emptyList(),
    val conversacionActual: ConversacionDetalleDto? = null,
    val cargandoDetalle: Boolean = false,
    val destinatarios: DestinatariosDisponiblesDto? = null,
    val enviando: Boolean = false,
    val errorEnvio: String? = null,
    // SignalR
    val hubConectado: Boolean = false,
    val hubReconectando: Boolean = false,
    val hubRecienReconectado: Boolean = false,
    val alguienEscribiendo: Boolean = false,
    val nombreEscribiendo: String? = null,
    /** No nulo si lo que se ve es lo guardado en el teléfono porque no hubo conexión. */
    val guardadoEnMs: Long? = null
)

class MensajeriaViewModel(
    private val api: MensajeriaApi,
    private val hubManager: CanalChat,
    private val sesion: Sesion,
    savedStateHandle: SavedStateHandle,
    private val cache: CacheRespuestas
) : ViewModel() {

    private val _uiState = MutableStateFlow(MensajeriaUiState(isLoading = true))
    val uiState: StateFlow<MensajeriaUiState> = _uiState.asStateFlow()

    /** Preselección al entrar desde "Escribir a mi profesor" en Horario (paridad con web). */
    val profesorPreseleccionado: String? = savedStateHandle.get<String>("profesorNombre")
        // La pestaña inferior navega a `profesorNombre=` (vacío), no a null.
        ?.takeIf { it.isNotBlank() }
        // `plusIsSpace = true` no es un detalle: `NavRoutes.mensajeria()` codifica con
        // `java.net.URLEncoder`, que escribe los espacios como `+`. Sin el flag, "Juan Perez"
        // llegaria como "Juan+Perez".
        ?.decodeURLQueryComponent(plusIsSpace = true)

    private var typingClearJob: Job? = null

    init {
        cargarConversaciones()
        hubManager.conectar()
        collectHubEstado()
        collectHubMensajes()
        collectHubTyping()
    }

    // ─── Hub listeners ────────────────────────────────────────────────────────

    private fun collectHubEstado() {
        viewModelScope.launch {
            hubManager.conectado.collect { conectado ->
                _uiState.value = _uiState.value.copy(hubConectado = conectado)
            }
        }
        viewModelScope.launch {
            hubManager.reconectando.collect { reconectando ->
                _uiState.value = _uiState.value.copy(hubReconectando = reconectando)
            }
        }
        viewModelScope.launch {
            hubManager.recienReconectado.collect {
                _uiState.value = _uiState.value.copy(hubRecienReconectado = true)
                delay(3_000)
                _uiState.value = _uiState.value.copy(hubRecienReconectado = false)
            }
        }
    }

    private fun collectHubMensajes() {
        viewModelScope.launch {
            hubManager.mensajes.collect { dto ->
                val conv = _uiState.value.conversacionActual ?: return@collect
                // Dedup: own message already added optimistically after POST
                if (conv.mensajes.any { it.id == dto.id }) return@collect
                val msgConEsMio = dto.copy(esMio = dto.remitenteDni == sesion.getDni())
                _uiState.value = _uiState.value.copy(
                    conversacionActual = conv.copy(mensajes = conv.mensajes + msgConEsMio),
                    alguienEscribiendo = false
                )
                // Actualiza preview en la lista de conversaciones
                _uiState.value = _uiState.value.copy(
                    conversaciones = _uiState.value.conversaciones.map {
                        if (it.id == conv.id) it.copy(ultimoMensajePreview = dto.contenido.take(80))
                        else it
                    }
                )
            }
        }
    }

    private fun collectHubTyping() {
        viewModelScope.launch {
            hubManager.typing.collect { event ->
                val conv = _uiState.value.conversacionActual ?: return@collect
                if (event.conversacionId != conv.id) return@collect
                _uiState.value = _uiState.value.copy(
                    alguienEscribiendo = true,
                    nombreEscribiendo = event.nombre
                )
                // Auto-limpiar después de 3s si no llega otro evento
                typingClearJob?.cancel()
                typingClearJob = viewModelScope.launch {
                    delay(3_000)
                    _uiState.value = _uiState.value.copy(alguienEscribiendo = false, nombreEscribiendo = null)
                }
            }
        }
    }

    // ─── Conversaciones ───────────────────────────────────────────────────────

    private fun clave(recurso: String) = claveCache(sesion.getRol(), sesion.getEntityId(), "mensajeria/$recurso")

    fun cargarConversaciones() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val r = cache.leer(clave("conversaciones"), ListSerializer(ConversacionListDto.serializer())) {
                    api.listarConversaciones()
                }
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    conversaciones = r.datos ?: emptyList(),
                    error = r.error.takeIf { r.datos == null },
                    guardadoEnMs = r.guardadoEnMs
                )
            } catch (e: Exception) {
                Log.w("MensajeriaVM", "Error cargando conversaciones", e)
                _uiState.value = _uiState.value.copy(isLoading = false, error = e.message)
            }
        }
    }

    fun abrirConversacion(id: Int) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(cargandoDetalle = true, conversacionActual = null)
            try {
                val r = cache.leer(clave("conversacion/$id"), ConversacionDetalleDto.serializer()) { api.getConversacion(id) }
                if (r.datos != null) {
                    _uiState.value = _uiState.value.copy(
                        cargandoDetalle = false,
                        conversacionActual = r.datos,
                        guardadoEnMs = r.guardadoEnMs
                    )
                    // Lo guardado se puede leer, pero marcar leído y unirse al hub necesitan conexión
                    if (r.guardadoEnMs != null) return@launch
                    api.marcarLeido(id)
                    _uiState.value = _uiState.value.copy(
                        conversaciones = _uiState.value.conversaciones.map {
                            if (it.id == id) it.copy(mensajesNoLeidos = 0) else it
                        }
                    )
                    hubManager.joinConversacion(id)
                } else {
                    _uiState.value = _uiState.value.copy(cargandoDetalle = false)
                }
            } catch (e: Exception) {
                Log.w("MensajeriaVM", "Error abriendo conversación", e)
                _uiState.value = _uiState.value.copy(cargandoDetalle = false)
            }
        }
    }

    fun cerrarConversacion() {
        val id = _uiState.value.conversacionActual?.id
        if (id != null) hubManager.leaveConversacion(id)
        _uiState.value = _uiState.value.copy(
            conversacionActual = null,
            alguienEscribiendo = false,
            nombreEscribiendo = null
        )
    }

    fun enviarMensaje(contenido: String) {
        val convId = _uiState.value.conversacionActual?.id ?: return
        if (contenido.isBlank()) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(enviando = true, errorEnvio = null)
            try {
                val resp = api.enviarMensaje(EnviarMensajeDto(conversacionId = convId, contenido = contenido.trim()))
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(enviando = false)
                    // Mensaje llega vía SignalR — no se agrega optimistamente
                    // porque el backend retorna solo {MensajeId}, no el MensajeDto completo
                } else {
                    _uiState.value = _uiState.value.copy(enviando = false, errorEnvio = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("MensajeriaVM", "Error enviando mensaje", e)
                _uiState.value = _uiState.value.copy(enviando = false, errorEnvio = e.message)
            }
        }
    }

    fun notificarEscribiendo() {
        val id = _uiState.value.conversacionActual?.id ?: return
        hubManager.sendTyping(id)
    }

    fun cargarDestinatarios() {
        if (_uiState.value.destinatarios != null) return
        viewModelScope.launch {
            try {
                val resp = api.getDestinatarios()
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(destinatarios = resp.body()?.data)
                }
            } catch (e: Exception) { Log.w("MensajeriaVM", "Error cargando destinatarios", e) }
        }
    }

    fun crearConversacion(asunto: String, dniDestinatarios: List<String>, mensajeInicial: String) {
        if (asunto.isBlank() || dniDestinatarios.isEmpty() || mensajeInicial.isBlank()) return
        if (_uiState.value.enviando) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(enviando = true, errorEnvio = null)
            try {
                val resp = api.crearConversacion(
                    CrearConversacionDto(
                        asunto = asunto.trim(),
                        destinariosDni = dniDestinatarios,
                        mensajeInicial = mensajeInicial.trim()
                    )
                )
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(enviando = false)
                    cargarConversaciones()
                } else {
                    _uiState.value = _uiState.value.copy(enviando = false, errorEnvio = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("MensajeriaVM", "Error creando conversación", e)
                _uiState.value = _uiState.value.copy(enviando = false, errorEnvio = e.message)
            }
        }
    }
}
