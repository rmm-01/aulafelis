package com.aulafelis.app.ui.cursos

import androidx.compose.runtime.Stable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aulafelis.app.core.logging.Log
import com.aulafelis.app.data.network.api.CursosApi
import com.aulafelis.app.data.network.api.ProfesorCursoApi
import com.aulafelis.app.data.network.dto.profesorcurso.AsignarProfesorCursoBatchRequest
import com.aulafelis.app.data.network.dto.profesorcurso.ProfesorCursoListaDto
import com.aulafelis.app.data.network.extensions.errorMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import com.aulafelis.app.core.util.DateFormatters

@Stable
data class ProfesorCursoUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val asignaciones: List<ProfesorCursoListaDto> = emptyList(),
    val cursosDisponibles: List<CursoDisponible> = emptyList(),
    val seleccionados: Set<Int> = emptySet(),
    val dialogAbierto: Boolean = false,
    val guardando: Boolean = false,
    val errorGuardado: String? = null,
    val operandoId: Int? = null,
    val mensajeExito: String? = null
)

data class CursoDisponible(
    val cursoId: Int,
    val nombre: String
)

class ProfesorCursoViewModel(
    private val api: ProfesorCursoApi,
    private val cursosApi: CursosApi,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    val profesorId: Int = savedStateHandle.get<Int>("profesorId") ?: 0
    private val anioActual: Int = DateFormatters.hoyLocal().year

    private val _uiState = MutableStateFlow(ProfesorCursoUiState(isLoading = true))
    val uiState: StateFlow<ProfesorCursoUiState> = _uiState.asStateFlow()

    init { if (profesorId > 0) cargar() }

    fun cargar() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val resp = api.getCursosPorProfesor(profesorId, anioActual)
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        asignaciones = resp.body()?.data ?: emptyList()
                    )
                } else {
                    _uiState.value = _uiState.value.copy(isLoading = false, error = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("ProfCursoVM", "Error cargando cursos del profesor", e)
                _uiState.value = _uiState.value.copy(isLoading = false, error = e.message ?: "Error de conexión")
            }
        }
    }

    fun abrirDialogAsignar() {
        _uiState.value = _uiState.value.copy(dialogAbierto = true, errorGuardado = null, seleccionados = emptySet())
        cargarCursosDisponibles()
    }

    fun cerrarDialog() {
        _uiState.value = _uiState.value.copy(dialogAbierto = false, errorGuardado = null, seleccionados = emptySet())
    }

    fun toggleCurso(cursoId: Int) {
        val current = _uiState.value.seleccionados
        _uiState.value = _uiState.value.copy(
            seleccionados = if (cursoId in current) current - cursoId else current + cursoId
        )
    }

    private fun cargarCursosDisponibles() {
        viewModelScope.launch {
            try {
                val resp = cursosApi.listar()
                if (resp.isSuccessful) {
                    val todos = resp.body()?.data ?: emptyList()
                    val asignadosIds = _uiState.value.asignaciones.map { it.cursoId }.toSet()
                    _uiState.value = _uiState.value.copy(
                        cursosDisponibles = todos
                            .filter { it.id !in asignadosIds }
                            .map { CursoDisponible(it.id, it.nombre) }
                    )
                }
            } catch (e: Exception) {
                Log.w("ProfCursoVM", "Error cargando cursos disponibles", e)
            }
        }
    }

    fun asignarSeleccionados() {
        val ids = _uiState.value.seleccionados.toList()
        if (ids.isEmpty()) return
        _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null)
        viewModelScope.launch {
            try {
                val resp = api.asignarBatch(AsignarProfesorCursoBatchRequest(profesorId, ids, anioActual))
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(guardando = false, dialogAbierto = false, seleccionados = emptySet(), mensajeExito = "Cursos asignados correctamente")
                    cargar()
                } else {
                    _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("ProfCursoVM", "Error asignando cursos", e)
                _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = e.message ?: "Error")
            }
        }
    }

    fun desasignar(id: Int) {
        if (_uiState.value.operandoId == id) return
        _uiState.value = _uiState.value.copy(operandoId = id)
        viewModelScope.launch {
            try {
                val resp = api.desasignar(id)
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(operandoId = null, mensajeExito = "Curso desasignado")
                    cargar()
                } else {
                    _uiState.value = _uiState.value.copy(operandoId = null, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("ProfCursoVM", "Error desasignando curso", e)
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
}
