package com.aulafelis.app.ui.administracion

import androidx.compose.runtime.Stable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aulafelis.app.core.logging.Log
import com.aulafelis.app.core.session.Sesion
import com.aulafelis.app.data.network.api.AdministracionApi
import com.aulafelis.app.data.network.dto.administracion.ActualizarDirectorRequest
import com.aulafelis.app.data.network.dto.administracion.CrearDirectorRequest
import com.aulafelis.app.data.network.dto.administracion.DirectorListaDto
import com.aulafelis.app.data.network.dto.administracion.SedeSimpleDto
import com.aulafelis.app.data.network.dto.usuarios.CambiarEstadoRequest
import com.aulafelis.app.data.network.extensions.DuplicateNameMatchDto
import com.aulafelis.app.data.network.extensions.errorDetails
import com.aulafelis.app.data.network.extensions.errorMessage
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

@Stable
data class DirectoresAdminUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val directores: List<DirectorListaDto> = emptyList(),
    val filtrados: List<DirectorListaDto> = emptyList(),
    val dialogAbierto: Boolean = false,
    val editando: DirectorListaDto? = null,
    val guardando: Boolean = false,
    val errorGuardado: String? = null,
    val operandoId: Int? = null,
    val mensajeExito: String? = null,
    val duplicadoDetectado: DuplicateNameMatchDto? = null,
    val sedes: List<SedeSimpleDto> = emptyList()
)

@OptIn(FlowPreview::class)
class DirectoresAdminViewModel(
    private val api: AdministracionApi,
    sesion: Sesion
) : ViewModel() {

    val sedeId: Int = sesion.getSedeId().let { if (it == -1) 1 else it }

    private val _uiState = MutableStateFlow(DirectoresAdminUiState(isLoading = true))
    val uiState: StateFlow<DirectoresAdminUiState> = _uiState.asStateFlow()

    private val _busqueda = MutableStateFlow("")
    val busqueda: StateFlow<String> = _busqueda.asStateFlow()

    private var pendienteCrear: CrearDirectorRequest? = null
    private var pendienteActualizarId: Int? = null
    private var pendienteActualizar: ActualizarDirectorRequest? = null

    init {
        cargar()
        cargarSedes()
        viewModelScope.launch {
            combine(_busqueda.debounce(300), _uiState.map { it.directores }.distinctUntilChanged()) { query, lista ->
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
                val resp = api.listarDirectores()
                if (resp.isSuccessful) {
                    val lista = resp.body()?.data ?: emptyList()
                    _uiState.value = _uiState.value.copy(isLoading = false, directores = lista, filtrados = lista)
                } else {
                    _uiState.value = _uiState.value.copy(isLoading = false, error = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("DirectoresAdminVM", "Error cargando directores", e)
                _uiState.value = _uiState.value.copy(isLoading = false, error = e.message ?: "Error de conexión")
            }
        }
    }

    fun abrirDialogCrear() {
        _uiState.value = _uiState.value.copy(dialogAbierto = true, editando = null, errorGuardado = null)
    }

    fun abrirDialogEditar(director: DirectorListaDto) {
        _uiState.value = _uiState.value.copy(dialogAbierto = true, editando = director, errorGuardado = null)
    }

    fun cerrarDialog() {
        _uiState.value = _uiState.value.copy(dialogAbierto = false, editando = null, errorGuardado = null)
    }

    fun crear(request: CrearDirectorRequest) {
        _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null, duplicadoDetectado = null)
        viewModelScope.launch {
            try {
                val resp = api.crearDirector(request)
                if (resp.isSuccessful) {
                    pendienteCrear = null
                    _uiState.value = _uiState.value.copy(guardando = false, dialogAbierto = false, mensajeExito = "Director creado")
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
                Log.w("DirectoresAdminVM", "Error creando director", e)
                _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = e.message ?: "Error")
            }
        }
    }

    fun actualizar(id: Int, request: ActualizarDirectorRequest) {
        _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null, duplicadoDetectado = null)
        viewModelScope.launch {
            try {
                val resp = api.actualizarDirector(id, request)
                if (resp.isSuccessful) {
                    pendienteActualizar = null
                    pendienteActualizarId = null
                    _uiState.value = _uiState.value.copy(guardando = false, dialogAbierto = false, editando = null, mensajeExito = "Director actualizado")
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
                Log.w("DirectoresAdminVM", "Error actualizando director", e)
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
                val resp = api.eliminarDirector(id)
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(operandoId = null, mensajeExito = "Director eliminado")
                    cargar()
                } else {
                    _uiState.value = _uiState.value.copy(operandoId = null, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("DirectoresAdminVM", "Error eliminando director", e)
                _uiState.value = _uiState.value.copy(operandoId = null, errorGuardado = e.message ?: "Error")
            }
        }
    }

    fun toggleEstado(director: DirectorListaDto) {
        if (_uiState.value.operandoId == director.id) return
        _uiState.value = _uiState.value.copy(operandoId = director.id)
        viewModelScope.launch {
            try {
                val resp = api.toggleEstado("Director", director.id, CambiarEstadoRequest(!director.estado))
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(operandoId = null, mensajeExito = if (!director.estado) "Director activado" else "Director desactivado")
                    cargar()
                } else {
                    _uiState.value = _uiState.value.copy(operandoId = null, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("DirectoresAdminVM", "Error toggle estado", e)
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
                Log.w("DirectoresAdminVM", "Error cargando sedes", e)
            }
        }
    }
}
