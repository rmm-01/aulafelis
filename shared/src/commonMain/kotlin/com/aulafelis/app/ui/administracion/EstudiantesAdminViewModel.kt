package com.aulafelis.app.ui.administracion

import androidx.compose.runtime.Stable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aulafelis.app.core.logging.Log
import com.aulafelis.app.core.session.Sesion
import com.aulafelis.app.data.network.api.AdministracionApi
import com.aulafelis.app.data.network.dto.administracion.ActualizarEstudianteRequest
import com.aulafelis.app.data.network.dto.administracion.CrearEstudianteRequest
import com.aulafelis.app.data.network.dto.administracion.EstudianteListaDto
import com.aulafelis.app.data.network.dto.administracion.SedeSimpleDto
import com.aulafelis.app.data.network.dto.usuarios.CambiarEstadoRequest
import com.aulafelis.app.data.network.extensions.DuplicateNameMatchDto
import com.aulafelis.app.data.network.extensions.errorDetails
import com.aulafelis.app.data.network.extensions.errorMessage
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

@Stable
data class EstudiantesAdminUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val estudiantes: List<EstudianteListaDto> = emptyList(),
    val filtrados: List<EstudianteListaDto> = emptyList(),
    val dialogAbierto: Boolean = false,
    val editando: EstudianteListaDto? = null,
    val guardando: Boolean = false,
    val errorGuardado: String? = null,
    val operandoId: Int? = null,
    val mensajeExito: String? = null,
    val duplicadoDetectado: DuplicateNameMatchDto? = null,
    val sedes: List<SedeSimpleDto> = emptyList()
)

@OptIn(FlowPreview::class)
class EstudiantesAdminViewModel(
    private val api: AdministracionApi,
    sesion: Sesion
) : ViewModel() {

    val sedeId: Int = sesion.getSedeId().let { if (it == -1) 1 else it }

    private val _uiState = MutableStateFlow(EstudiantesAdminUiState(isLoading = true))
    val uiState: StateFlow<EstudiantesAdminUiState> = _uiState.asStateFlow()

    private val _busqueda = MutableStateFlow("")
    val busqueda: StateFlow<String> = _busqueda.asStateFlow()

    private var pendienteCrear: CrearEstudianteRequest? = null
    private var pendienteActualizarId: Int? = null
    private var pendienteActualizar: ActualizarEstudianteRequest? = null

    init {
        cargar()
        cargarSedes()
        viewModelScope.launch {
            combine(_busqueda.debounce(300), _uiState.map { it.estudiantes }.distinctUntilChanged()) { query, lista ->
                if (query.isBlank()) lista
                else lista.filter {
                    it.nombreCompleto.contains(query, ignoreCase = true) ||
                    it.dni.contains(query)
                }
            }.collect { filtrados ->
                _uiState.value = _uiState.value.copy(filtrados = filtrados)
            }
        }
    }

    fun buscar(query: String) { _busqueda.value = query }

    fun cargar() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val resp = api.listarEstudiantes()
                if (resp.isSuccessful) {
                    val lista = resp.body()?.data ?: emptyList()
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        estudiantes = lista,
                        filtrados = lista
                    )
                } else {
                    _uiState.value = _uiState.value.copy(isLoading = false, error = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("EstudiantesAdminVM", "Error cargando estudiantes", e)
                _uiState.value = _uiState.value.copy(isLoading = false, error = e.message ?: "Error de conexión")
            }
        }
    }

    fun abrirDialogCrear() {
        _uiState.value = _uiState.value.copy(dialogAbierto = true, editando = null, errorGuardado = null)
    }

    fun abrirDialogEditar(estudiante: EstudianteListaDto) {
        _uiState.value = _uiState.value.copy(dialogAbierto = true, editando = estudiante, errorGuardado = null)
    }

    fun cerrarDialog() {
        _uiState.value = _uiState.value.copy(dialogAbierto = false, editando = null, errorGuardado = null)
    }

    fun crear(request: CrearEstudianteRequest) {
        _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null, duplicadoDetectado = null)
        viewModelScope.launch {
            try {
                val resp = api.crearEstudiante(request)
                if (resp.isSuccessful) {
                    pendienteCrear = null
                    _uiState.value = _uiState.value.copy(guardando = false, dialogAbierto = false, mensajeExito = "Estudiante creado")
                    cargar()
                } else {
                    val details = resp.errorDetails()
                    if (details.code == "DUPLICATE_NAME_MATCH") {
                        pendienteCrear = request
                        pendienteActualizar = null
                        _uiState.value = _uiState.value.copy(guardando = false, duplicadoDetectado = details.duplicateMatch)
                    } else {
                        _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = details.message)
                    }
                }
            } catch (e: Exception) {
                Log.w("EstudiantesAdminVM", "Error creando estudiante", e)
                _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = e.message ?: "Error")
            }
        }
    }

    fun actualizar(id: Int, request: ActualizarEstudianteRequest) {
        _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null, duplicadoDetectado = null)
        viewModelScope.launch {
            try {
                val resp = api.actualizarEstudiante(id, request)
                if (resp.isSuccessful) {
                    pendienteActualizar = null
                    pendienteActualizarId = null
                    _uiState.value = _uiState.value.copy(guardando = false, dialogAbierto = false, editando = null, mensajeExito = "Estudiante actualizado")
                    cargar()
                } else {
                    val details = resp.errorDetails()
                    if (details.code == "DUPLICATE_NAME_MATCH") {
                        pendienteActualizar = request
                        pendienteActualizarId = id
                        pendienteCrear = null
                        _uiState.value = _uiState.value.copy(guardando = false, duplicadoDetectado = details.duplicateMatch)
                    } else {
                        _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = details.message)
                    }
                }
            } catch (e: Exception) {
                Log.w("EstudiantesAdminVM", "Error actualizando estudiante", e)
                _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = e.message ?: "Error")
            }
        }
    }

    fun confirmarDuplicadoYGuardar() {
        pendienteCrear?.let { crear(it.copy(confirmarDuplicado = true)) }
        val actualizarId = pendienteActualizarId
        val actualizarReq = pendienteActualizar
        if (actualizarId != null && actualizarReq != null) {
            actualizar(actualizarId, actualizarReq.copy(confirmarDuplicado = true))
        }
    }

    fun cancelarDuplicado() {
        pendienteCrear = null
        pendienteActualizar = null
        pendienteActualizarId = null
        _uiState.value = _uiState.value.copy(duplicadoDetectado = null)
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
                val resp = api.eliminarEstudiante(id)
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(operandoId = null, mensajeExito = "Estudiante eliminado")
                    cargar()
                } else {
                    _uiState.value = _uiState.value.copy(operandoId = null, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("EstudiantesAdminVM", "Error eliminando estudiante", e)
                _uiState.value = _uiState.value.copy(operandoId = null, errorGuardado = e.message ?: "Error")
            }
        }
    }

    fun toggleEstado(estudiante: EstudianteListaDto) {
        if (_uiState.value.operandoId == estudiante.id) return
        _uiState.value = _uiState.value.copy(operandoId = estudiante.id)
        viewModelScope.launch {
            try {
                val resp = api.toggleEstado("Estudiante", estudiante.id, CambiarEstadoRequest(!estudiante.estado))
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(operandoId = null, mensajeExito = if (!estudiante.estado) "Estudiante activado" else "Estudiante desactivado")
                    cargar()
                } else {
                    _uiState.value = _uiState.value.copy(operandoId = null, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("EstudiantesAdminVM", "Error toggle estado", e)
                _uiState.value = _uiState.value.copy(operandoId = null, errorGuardado = e.message ?: "Error")
            }
        }
    }

    private fun cargarSedes() {
        viewModelScope.launch {
            try {
                val resp = api.listarSedes()
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(sedes = resp.body()?.data ?: emptyList())
                }
            } catch (e: Exception) {
                Log.w("EstudiantesAdminVM", "Error cargando sedes", e)
            }
        }
    }
}
