package com.aulafelis.app.ui.foro

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aulafelis.app.core.logging.Log
import com.aulafelis.app.core.mensajeria.CanalChat
import com.aulafelis.app.core.session.Sesion
import com.aulafelis.app.data.network.api.HorarioApi
import com.aulafelis.app.data.network.api.MensajeriaApi
import com.aulafelis.app.data.network.dto.mensajeria.ConversacionDetalleDto
import com.aulafelis.app.data.network.dto.mensajeria.ConversacionListDto
import com.aulafelis.app.data.network.dto.mensajeria.CrearConversacionDto
import com.aulafelis.app.data.network.dto.mensajeria.EnviarMensajeDto
import com.aulafelis.app.domain.model.Rol
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import com.aulafelis.app.data.network.extensions.errorMessage
import androidx.compose.runtime.Stable

/** Paridad con web (foro-unread.service.ts): distingue conversaciones de Foro de Mensajería 1-a-1. */
const val FORO_PREFIX = "Foro:"

data class HorarioForoItem(
    val id: Int,
    val cursoNombre: String,
    val grado: String,
    val seccion: String,
    val salonId: Int?
)

@Stable
data class ForoUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val horarios: List<HorarioForoItem> = emptyList(),
    val horarioSeleccionado: HorarioForoItem? = null,
    val conversaciones: List<ConversacionListDto> = emptyList(),
    val conversacionActual: ConversacionDetalleDto? = null,
    val cargandoDetalle: Boolean = false,
    val enviando: Boolean = false,
    val errorEnvio: String? = null,
    val hubConectado: Boolean = false,
    val hubReconectando: Boolean = false,
    val hubRecienReconectado: Boolean = false,
    val alguienEscribiendo: Boolean = false,
    val nombreEscribiendo: String? = null
)

class ForoViewModel(
    private val horarioApi: HorarioApi,
    private val mensajeriaApi: MensajeriaApi,
    private val hubManager: CanalChat,
    private val sesion: Sesion
) : ViewModel() {

    private val _uiState = MutableStateFlow(ForoUiState(isLoading = true))
    val uiState: StateFlow<ForoUiState> = _uiState.asStateFlow()

    private var typingClearJob: Job? = null

    val rol: String get() = sesion.getRol() ?: ""

    init {
        cargarHorarios()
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
                kotlinx.coroutines.delay(3_000)
                _uiState.value = _uiState.value.copy(hubRecienReconectado = false)
            }
        }
    }

    private fun collectHubMensajes() {
        viewModelScope.launch {
            hubManager.mensajes.collect { dto ->
                val conv = _uiState.value.conversacionActual ?: return@collect
                if (conv.mensajes.any { it.id == dto.id }) return@collect
                val msgConEsMio = dto.copy(esMio = dto.remitenteDni == sesion.getDni())
                _uiState.value = _uiState.value.copy(
                    conversacionActual = conv.copy(mensajes = conv.mensajes + msgConEsMio),
                    alguienEscribiendo = false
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
                typingClearJob?.cancel()
                typingClearJob = viewModelScope.launch {
                    delay(3_000)
                    _uiState.value = _uiState.value.copy(alguienEscribiendo = false, nombreEscribiendo = null)
                }
            }
        }
    }

    fun recargar() { cargarHorarios() }

    // ─── Horarios ─────────────────────────────────────────────────────────────

    private fun cargarHorarios() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val resp = when (rol) {
                    Rol.ESTUDIANTE -> {
                        val r = horarioApi.getMisHorarios()
                        if (r.isSuccessful) {
                            val items = r.body()?.data ?: emptyList()
                            val horarios = items.distinctBy { it.cursoNombre }.map {
                                HorarioForoItem(it.id, it.cursoNombre, "", "", it.salonId)
                            }
                            _uiState.value = _uiState.value.copy(isLoading = false, horarios = horarios)
                        } else {
                            _uiState.value = _uiState.value.copy(isLoading = false, error = r.errorMessage())
                        }
                        return@launch
                    }
                    else -> horarioApi.getHorarios()
                }
                if (resp.isSuccessful) {
                    val items = resp.body()?.data ?: emptyList()
                    val horarios = items
                        .filter { it.salonId != null }
                        .distinctBy { it.id }
                        .map { HorarioForoItem(it.id, it.cursoNombre, it.grado ?: "", it.seccion ?: "", it.salonId) }
                    _uiState.value = _uiState.value.copy(isLoading = false, horarios = horarios)
                } else {
                    _uiState.value = _uiState.value.copy(isLoading = false, error = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("ForoVM", "Error cargando horarios", e)
                _uiState.value = _uiState.value.copy(isLoading = false, error = e.message)
            }
        }
    }

    fun seleccionarHorario(horario: HorarioForoItem) {
        _uiState.value = _uiState.value.copy(horarioSeleccionado = horario, conversaciones = emptyList(), conversacionActual = null)
        cargarConversaciones(horario.id)
    }

    private fun cargarConversaciones(horarioId: Int) {
        viewModelScope.launch {
            try {
                val resp = mensajeriaApi.listarConversaciones(horarioId = horarioId)
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(conversaciones = resp.body()?.data ?: emptyList())
                }
            } catch (e: Exception) { Log.w("ForoVM", "Error cargando conversaciones", e) }
        }
    }

    fun volverAHorarios() {
        _uiState.value = _uiState.value.copy(horarioSeleccionado = null, conversaciones = emptyList(), conversacionActual = null)
    }

    fun abrirConversacion(id: Int) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(cargandoDetalle = true, conversacionActual = null)
            try {
                val resp = mensajeriaApi.getConversacion(id)
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(cargandoDetalle = false, conversacionActual = resp.body()?.data)
                    mensajeriaApi.marcarLeido(id)
                    hubManager.joinConversacion(id)
                } else {
                    _uiState.value = _uiState.value.copy(cargandoDetalle = false)
                }
            } catch (e: Exception) {
                Log.w("ForoVM", "Error abriendo conversación", e)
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
                val resp = mensajeriaApi.enviarMensaje(EnviarMensajeDto(convId, contenido.trim()))
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(enviando = false)
                } else {
                    _uiState.value = _uiState.value.copy(enviando = false, errorEnvio = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("ForoVM", "Error enviando mensaje", e)
                _uiState.value = _uiState.value.copy(enviando = false, errorEnvio = e.message)
            }
        }
    }

    fun notificarEscribiendo() {
        val id = _uiState.value.conversacionActual?.id ?: return
        hubManager.sendTyping(id)
    }

    fun crearForoConversacion(asunto: String, mensajeInicial: String, horarioId: Int, onExito: () -> Unit) {
        if (asunto.isBlank()) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(enviando = true, errorEnvio = null)
            try {
                val resp = mensajeriaApi.crearConversacion(
                    CrearConversacionDto(
                        // Prefijo "Foro: " (paridad con web, foro-tab.component.ts): permite
                        // distinguir conversaciones de Foro de las de Mensajería 1-a-1 en el
                        // mismo endpoint /listar, sin campo "tipo" propio en el DTO.
                        asunto = "$FORO_PREFIX ${asunto.trim().take(50)}",
                        destinariosDni = emptyList(),
                        mensajeInicial = mensajeInicial.trim().ifBlank { null },
                        horarioId = horarioId
                    )
                )
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(enviando = false)
                    cargarConversaciones(horarioId)
                    onExito()
                } else {
                    _uiState.value = _uiState.value.copy(enviando = false, errorEnvio = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("ForoVM", "Error creando conversación", e)
                _uiState.value = _uiState.value.copy(enviando = false, errorEnvio = e.message)
            }
        }
    }

    fun limpiarErrorEnvio() {
        _uiState.value = _uiState.value.copy(errorEnvio = null)
    }
}
