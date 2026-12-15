package com.aulafelis.app.ui.notificaciones

import androidx.compose.runtime.Stable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aulafelis.app.core.logging.Log
import com.aulafelis.app.core.session.Sesion
import com.aulafelis.app.data.network.api.NotificacionesAdminApi
import com.aulafelis.app.data.network.dto.notificaciones.ActualizarNotificacionRequest
import com.aulafelis.app.data.network.dto.notificaciones.CrearNotificacionRequest
import com.aulafelis.app.data.network.dto.notificaciones.NotificacionListaDto
import com.aulafelis.app.data.network.dto.notificaciones.NotificacionesEstadisticasDto
import com.aulafelis.app.data.network.extensions.errorMessage
import com.aulafelis.app.domain.model.Rol
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import com.aulafelis.app.core.util.DateFormatters

@Stable
data class NotificacionesAdminUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val todos: List<NotificacionListaDto> = emptyList(),
    val estadisticas: NotificacionesEstadisticasDto? = null,
    val anioSeleccionado: Int = DateFormatters.hoyLocal().year,
    val dialogAbierto: Boolean = false,
    val editandoNotificacion: NotificacionListaDto? = null,
    val guardando: Boolean = false,
    val errorGuardado: String? = null,
    val operandoId: Int? = null,
    val mensajeExito: String? = null
)

@OptIn(FlowPreview::class)
class NotificacionesAdminViewModel(
    private val api: NotificacionesAdminApi,
    private val sesion: Sesion
) : ViewModel() {

    private val _uiState = MutableStateFlow(NotificacionesAdminUiState(isLoading = true))
    val uiState: StateFlow<NotificacionesAdminUiState> = _uiState.asStateFlow()

    val puedeEditar: Boolean get() = sesion.getRol() in Rol.ADMINISTRATIVOS

    val busqueda = MutableStateFlow("")
    val tipoFiltro = MutableStateFlow<String?>(null)
    val prioridadFiltro = MutableStateFlow<String?>(null)
    val estadoFiltro = MutableStateFlow<Boolean?>(null)

    val listaFiltrada: StateFlow<List<NotificacionListaDto>> = combine(
        uiState.map { it.todos },
        busqueda.debounce(300),
        tipoFiltro,
        prioridadFiltro,
        estadoFiltro
    ) { todos, busq, tipo, prioridad, estado ->
        todos.filter { n ->
            val matchBusq = busq.isBlank() ||
                n.titulo.contains(busq, ignoreCase = true) ||
                n.mensaje.contains(busq, ignoreCase = true)
            val matchTipo = tipo == null || n.tipo == tipo
            val matchPrioridad = prioridad == null || n.prioridad == prioridad
            val matchEstado = estado == null || n.estado == estado
            matchBusq && matchTipo && matchPrioridad && matchEstado
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    init { cargar() }

    fun cargar() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val anio = _uiState.value.anioSeleccionado

                val statsResp = try { api.getEstadisticas(anio) } catch (e: Exception) {
                    Log.w("NotifAdminVM", "Error cargando estadísticas", e); null
                }
                val stats = if (statsResp?.isSuccessful == true) statsResp.body()?.data else null

                val resp = api.listar(anio = anio)
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        todos = resp.body()?.data ?: emptyList(),
                        estadisticas = stats
                    )
                } else {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = resp.errorMessage()
                    )
                }
            } catch (e: Exception) {
                Log.w("NotifAdminVM", "Error cargando notificaciones", e)
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message ?: "Error de conexión"
                )
            }
        }
    }

    fun cambiarAnio(anio: Int) {
        _uiState.value = _uiState.value.copy(anioSeleccionado = anio)
        cargar()
    }

    fun abrirDialogCrear() {
        _uiState.value = _uiState.value.copy(dialogAbierto = true, editandoNotificacion = null, errorGuardado = null)
    }

    fun abrirDialogEditar(notificacion: NotificacionListaDto) {
        _uiState.value = _uiState.value.copy(dialogAbierto = true, editandoNotificacion = notificacion, errorGuardado = null)
    }

    fun cerrarDialog() {
        _uiState.value = _uiState.value.copy(dialogAbierto = false, editandoNotificacion = null, errorGuardado = null)
    }

    fun guardar(
        titulo: String,
        mensaje: String,
        tipo: String,
        prioridad: String,
        icono: String,
        fechaInicio: String,
        fechaFin: String,
        actionUrl: String?,
        actionText: String?,
        dismissible: Boolean,
        destinatarioRol: String?,
        destinatarioGrado: String?,
        destinatarioSeccion: String?
    ) {
        if (titulo.isBlank()) {
            _uiState.value = _uiState.value.copy(errorGuardado = "El título es obligatorio")
            return
        }
        if (mensaje.isBlank()) {
            _uiState.value = _uiState.value.copy(errorGuardado = "El mensaje es obligatorio")
            return
        }
        if (tipo.isBlank()) {
            _uiState.value = _uiState.value.copy(errorGuardado = "El tipo es obligatorio")
            return
        }
        if (fechaInicio.isBlank() || fechaFin.isBlank()) {
            _uiState.value = _uiState.value.copy(errorGuardado = "Las fechas son obligatorias")
            return
        }

        val editando = _uiState.value.editandoNotificacion
        _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null)

        viewModelScope.launch {
            try {
                val resp = if (editando == null) {
                    api.crear(
                        CrearNotificacionRequest(
                            titulo = titulo.trim(),
                            mensaje = mensaje.trim(),
                            tipo = tipo,
                            prioridad = prioridad.ifBlank { "Media" },
                            icono = icono.ifBlank { "Info" },
                            fechaInicio = fechaInicio,
                            fechaFin = fechaFin,
                            actionUrl = actionUrl?.takeIf { it.isNotBlank() },
                            actionText = actionText?.takeIf { it.isNotBlank() },
                            dismissible = dismissible,
                            anio = _uiState.value.anioSeleccionado,
                            destinatarioRol = destinatarioRol?.takeIf { it.isNotBlank() },
                            destinatarioGrado = destinatarioGrado?.takeIf { it.isNotBlank() },
                            destinatarioSeccion = destinatarioSeccion?.takeIf { it.isNotBlank() }
                        )
                    )
                } else {
                    api.actualizar(
                        editando.id,
                        ActualizarNotificacionRequest(
                            titulo = titulo.trim(),
                            mensaje = mensaje.trim(),
                            tipo = tipo,
                            prioridad = prioridad.ifBlank { "Media" },
                            icono = icono.ifBlank { "Info" },
                            fechaInicio = fechaInicio,
                            fechaFin = fechaFin,
                            actionUrl = actionUrl?.takeIf { it.isNotBlank() },
                            actionText = actionText?.takeIf { it.isNotBlank() },
                            dismissible = dismissible,
                            estado = editando.estado,
                            anio = _uiState.value.anioSeleccionado,
                            destinatarioRol = destinatarioRol?.takeIf { it.isNotBlank() },
                            destinatarioGrado = destinatarioGrado?.takeIf { it.isNotBlank() },
                            destinatarioSeccion = destinatarioSeccion?.takeIf { it.isNotBlank() },
                            rowVersion = editando.rowVersion ?: ""
                        )
                    )
                }
                if (resp.isSuccessful) {
                    val msg = if (editando == null) "Notificación creada" else "Notificación actualizada"
                    _uiState.value = _uiState.value.copy(guardando = false, dialogAbierto = false, editandoNotificacion = null, mensajeExito = msg)
                    cargar()
                } else {
                    _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("NotifAdminVM", "Error guardando notificación", e)
                _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = e.message ?: "Error")
            }
        }
    }

    fun toggleEstado(notificacion: NotificacionListaDto) {
        if (_uiState.value.operandoId == notificacion.id) return
        _uiState.value = _uiState.value.copy(operandoId = notificacion.id)
        viewModelScope.launch {
            try {
                val resp = api.toggleEstado(notificacion.id)
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(
                        todos = _uiState.value.todos.map { n ->
                            if (n.id == notificacion.id) n.copy(estado = !notificacion.estado) else n
                        },
                        operandoId = null,
                        mensajeExito = "Estado actualizado"
                    )
                } else {
                    _uiState.value = _uiState.value.copy(operandoId = null, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("NotifAdminVM", "Error toggle estado", e)
                _uiState.value = _uiState.value.copy(operandoId = null, errorGuardado = e.message ?: "Error")
            }
        }
    }

    fun eliminar(id: Int) {
        if (_uiState.value.operandoId == id) return
        _uiState.value = _uiState.value.copy(operandoId = id)
        viewModelScope.launch {
            try {
                val resp = api.eliminar(id)
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(
                        todos = _uiState.value.todos.filter { it.id != id },
                        operandoId = null,
                        mensajeExito = "Notificación eliminada"
                    )
                } else {
                    _uiState.value = _uiState.value.copy(operandoId = null, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("NotifAdminVM", "Error eliminando notificación", e)
                _uiState.value = _uiState.value.copy(operandoId = null, errorGuardado = e.message ?: "Error")
            }
        }
    }

    fun limpiarErrorGuardado() {
        _uiState.value = _uiState.value.copy(errorGuardado = null)
    }

    fun limpiarMensajeExito() {
        _uiState.value = _uiState.value.copy(mensajeExito = null)
    }
}
