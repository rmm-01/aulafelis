package com.aulafelis.app.ui.eventos

import androidx.compose.runtime.Stable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aulafelis.app.core.logging.Log
import com.aulafelis.app.core.session.Sesion
import com.aulafelis.app.data.network.api.EventosCalendarioApi
import com.aulafelis.app.data.network.dto.sistema.ActualizarEventoRequest
import com.aulafelis.app.data.network.dto.sistema.CrearEventoRequest
import com.aulafelis.app.data.network.dto.sistema.EventoCalendarioListaDto
import com.aulafelis.app.data.network.dto.sistema.EventosEstadisticasDto
import com.aulafelis.app.data.network.extensions.errorMessage
import com.aulafelis.app.domain.model.Rol
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import com.aulafelis.app.core.util.DateFormatters

@Stable
data class EventosCalendarioUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val todos: List<EventoCalendarioListaDto> = emptyList(),
    val estadisticas: EventosEstadisticasDto? = null,
    val anioSeleccionado: Int = DateFormatters.hoyLocal().year,
    val dialogAbierto: Boolean = false,
    val editandoEvento: EventoCalendarioListaDto? = null,
    val guardando: Boolean = false,
    val errorGuardado: String? = null,
    val operandoId: Int? = null,
    val mensajeExito: String? = null
)

@OptIn(FlowPreview::class)
class EventosCalendarioViewModel(
    private val api: EventosCalendarioApi,
    private val sesion: Sesion
) : ViewModel() {

    private val _uiState = MutableStateFlow(EventosCalendarioUiState(isLoading = true))
    val uiState: StateFlow<EventosCalendarioUiState> = _uiState.asStateFlow()

    val puedeEditar: Boolean get() = sesion.getRol() in Rol.ADMINISTRATIVOS

    val busqueda = MutableStateFlow("")
    val tipoFiltro = MutableStateFlow<String?>(null)
    val estadoFiltro = MutableStateFlow<Boolean?>(null)

    val listaFiltrada: StateFlow<List<EventoCalendarioListaDto>> = combine(
        uiState.map { it.todos },
        busqueda.debounce(300),
        tipoFiltro,
        estadoFiltro
    ) { todos, busq, tipo, estado ->
        todos.filter { e ->
            val matchBusq = busq.isBlank() ||
                e.titulo.contains(busq, ignoreCase = true) ||
                e.descripcion.contains(busq, ignoreCase = true)
            val matchTipo = tipo == null || e.tipo == tipo
            val matchEstado = estado == null || e.estado == estado
            matchBusq && matchTipo && matchEstado
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    init { cargar() }

    fun cargar() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val anio = _uiState.value.anioSeleccionado

                val statsResp = try { api.getEstadisticas(anio) } catch (e: Exception) {
                    Log.w("EventosVM", "Error cargando estadísticas", e); null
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
                Log.w("EventosVM", "Error cargando eventos", e)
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
        _uiState.value = _uiState.value.copy(dialogAbierto = true, editandoEvento = null, errorGuardado = null)
    }

    fun abrirDialogEditar(evento: EventoCalendarioListaDto) {
        _uiState.value = _uiState.value.copy(dialogAbierto = true, editandoEvento = evento, errorGuardado = null)
    }

    fun cerrarDialog() {
        _uiState.value = _uiState.value.copy(dialogAbierto = false, editandoEvento = null, errorGuardado = null)
    }

    fun guardar(
        titulo: String,
        descripcion: String,
        tipo: String,
        icono: String,
        fechaInicio: String,
        fechaFin: String?,
        hora: String?,
        ubicacion: String?
    ) {
        if (titulo.isBlank()) {
            _uiState.value = _uiState.value.copy(errorGuardado = "El título es obligatorio")
            return
        }
        if (descripcion.isBlank()) {
            _uiState.value = _uiState.value.copy(errorGuardado = "La descripción es obligatoria")
            return
        }
        if (tipo.isBlank()) {
            _uiState.value = _uiState.value.copy(errorGuardado = "El tipo es obligatorio")
            return
        }
        if (fechaInicio.isBlank()) {
            _uiState.value = _uiState.value.copy(errorGuardado = "La fecha de inicio es obligatoria")
            return
        }

        val editando = _uiState.value.editandoEvento
        _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null)

        viewModelScope.launch {
            try {
                val resp = if (editando == null) {
                    api.crear(
                        CrearEventoRequest(
                            titulo = titulo.trim(),
                            descripcion = descripcion.trim(),
                            tipo = tipo,
                            icono = icono.ifBlank { "Event" },
                            fechaInicio = fechaInicio,
                            fechaFin = fechaFin?.takeIf { it.isNotBlank() },
                            hora = hora?.takeIf { it.isNotBlank() },
                            ubicacion = ubicacion?.takeIf { it.isNotBlank() },
                            anio = _uiState.value.anioSeleccionado
                        )
                    )
                } else {
                    api.actualizar(
                        editando.id,
                        ActualizarEventoRequest(
                            titulo = titulo.trim(),
                            descripcion = descripcion.trim(),
                            tipo = tipo,
                            icono = icono.ifBlank { "Event" },
                            fechaInicio = fechaInicio,
                            fechaFin = fechaFin?.takeIf { it.isNotBlank() },
                            hora = hora?.takeIf { it.isNotBlank() },
                            ubicacion = ubicacion?.takeIf { it.isNotBlank() },
                            estado = editando.estado,
                            anio = _uiState.value.anioSeleccionado,
                            rowVersion = editando.rowVersion ?: ""
                        )
                    )
                }
                if (resp.isSuccessful) {
                    val msg = if (editando == null) "Evento creado" else "Evento actualizado"
                    _uiState.value = _uiState.value.copy(guardando = false, dialogAbierto = false, editandoEvento = null, mensajeExito = msg)
                    cargar()
                } else {
                    _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("EventosVM", "Error guardando evento", e)
                _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = e.message ?: "Error")
            }
        }
    }

    fun toggleEstado(evento: EventoCalendarioListaDto) {
        if (_uiState.value.operandoId == evento.id) return
        _uiState.value = _uiState.value.copy(operandoId = evento.id)
        viewModelScope.launch {
            try {
                val resp = api.toggleEstado(evento.id)
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(
                        todos = _uiState.value.todos.map { e ->
                            if (e.id == evento.id) e.copy(estado = !evento.estado) else e
                        },
                        operandoId = null,
                        mensajeExito = "Estado actualizado"
                    )
                } else {
                    _uiState.value = _uiState.value.copy(operandoId = null, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("EventosVM", "Error toggle estado", e)
                _uiState.value = _uiState.value.copy(operandoId = null, errorGuardado = e.message ?: "Error")
            }
        }
    }

    fun limpiarMensajeExito() {
        _uiState.value = _uiState.value.copy(mensajeExito = null)
    }

    fun limpiarErrorGuardado() {
        _uiState.value = _uiState.value.copy(errorGuardado = null)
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
                        mensajeExito = "Evento eliminado"
                    )
                } else {
                    _uiState.value = _uiState.value.copy(operandoId = null, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("EventosVM", "Error eliminando evento", e)
                _uiState.value = _uiState.value.copy(operandoId = null, errorGuardado = e.message ?: "Error")
            }
        }
    }
}
