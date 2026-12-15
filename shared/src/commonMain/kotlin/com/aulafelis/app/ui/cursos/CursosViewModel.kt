package com.aulafelis.app.ui.cursos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aulafelis.app.core.logging.Log
import com.aulafelis.app.core.session.Sesion
import com.aulafelis.app.data.network.api.CursosApi
import com.aulafelis.app.data.network.dto.cursos.ActualizarCursoRequest
import com.aulafelis.app.data.network.dto.cursos.CrearCursoRequest
import com.aulafelis.app.data.network.dto.cursos.CursoCompletitudDto
import com.aulafelis.app.data.network.dto.cursos.CursoListaDto
import com.aulafelis.app.data.network.dto.cursos.CursosEstadisticasDto
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import androidx.compose.runtime.Stable
import com.aulafelis.app.data.network.extensions.errorMessage
import com.aulafelis.app.domain.model.Rol

@Stable
data class CursosUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val todos: List<CursoListaDto> = emptyList(),
    val estadisticas: CursosEstadisticasDto? = null,
    val completitud: Map<Int, CursoCompletitudDto> = emptyMap(),
    val detalle: CursoListaDto? = null,
    val cargandoDetalle: Boolean = false,
    val operandoId: Int? = null,
    val dialogAbierto: Boolean = false,
    val editandoCurso: CursoListaDto? = null,
    val guardando: Boolean = false,
    val errorGuardado: String? = null,
    val mensajeExito: String? = null
) {
    val totalCursos get() = estadisticas?.totalCursos ?: todos.size
    val cursosActivos get() = estadisticas?.cursosActivos ?: todos.count { it.estado }
    val cursosInactivos get() = estadisticas?.cursosInactivos ?: todos.count { !it.estado }
}

enum class CompletitudFiltro { COMPLETO, INCOMPLETO, SIN_HORARIO, SIN_PROFESOR, CON_CONFLICTOS }

private fun coincideCompletitud(
    cursoId: Int,
    filtro: CompletitudFiltro?,
    completitud: Map<Int, CursoCompletitudDto>
): Boolean {
    if (filtro == null) return true
    val c = completitud[cursoId] ?: return false
    val completo = c.tieneHorario && c.tieneProfesorAsignado && c.cantidadConflictos == 0
    return when (filtro) {
        CompletitudFiltro.COMPLETO -> completo
        CompletitudFiltro.INCOMPLETO -> !completo
        CompletitudFiltro.SIN_HORARIO -> !c.tieneHorario
        CompletitudFiltro.SIN_PROFESOR -> c.tieneHorario && !c.tieneProfesorAsignado
        CompletitudFiltro.CON_CONFLICTOS -> c.cantidadConflictos > 0
    }
}

@OptIn(FlowPreview::class)
class CursosViewModel(
    private val api: CursosApi,
    private val sesion: Sesion
) : ViewModel() {

    private val _uiState = MutableStateFlow(CursosUiState(isLoading = true))
    val uiState: StateFlow<CursosUiState> = _uiState.asStateFlow()

    val puedeEditar: Boolean get() = sesion.getRol() in Rol.ADMINISTRATIVOS

    val busqueda = MutableStateFlow("")
    val estadoFiltro = MutableStateFlow<Boolean?>(null)
    val completitudFiltro = MutableStateFlow<CompletitudFiltro?>(null)

    val listaFiltrada: StateFlow<List<CursoListaDto>> = combine(
        uiState,
        busqueda.debounce(300),
        estadoFiltro,
        completitudFiltro
    ) { estado, busq, estadoF, completitudF ->
        estado.todos.filter { c ->
            val matchBusq = busq.isBlank() ||
                c.nombre.contains(busq, ignoreCase = true) ||
                c.id.toString() == busq.trim()
            val matchEstado = estadoF == null || c.estado == estadoF
            val matchCompletitud = coincideCompletitud(c.id, completitudF, estado.completitud)
            matchBusq && matchEstado && matchCompletitud
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    init { cargar() }

    fun cargar() {
        viewModelScope.launch {
            _uiState.value = CursosUiState(isLoading = true)
            try {
                val statsResp = try { api.getEstadisticas() } catch (e: Exception) { Log.w("CursosVM", "Error cargando estadísticas", e); null }
                val stats = if (statsResp?.isSuccessful == true) statsResp.body()?.data else null
                val compResp = try { api.getCompletitud() } catch (e: Exception) { Log.w("CursosVM", "Error cargando completitud", e); null }
                val compMap = if (compResp?.isSuccessful == true) compResp.body()?.data?.associateBy { it.cursoId } ?: emptyMap() else emptyMap()

                val resp = api.listar(pageSize = 500)
                if (resp.isSuccessful) {
                    _uiState.value = CursosUiState(
                        todos = resp.body()?.data ?: emptyList(),
                        estadisticas = stats,
                        completitud = compMap
                    )
                } else {
                    _uiState.value = CursosUiState(error = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("CursosVM", "Error cargando cursos", e)
                _uiState.value = CursosUiState(error = e.message ?: "Error de conexión")
            }
        }
    }

    fun cargarDetalle(id: Int) {
        _uiState.value = _uiState.value.copy(cargandoDetalle = true, detalle = null)
        viewModelScope.launch {
            try {
                val resp = api.getDetalle(id)
                _uiState.value = _uiState.value.copy(
                    cargandoDetalle = false,
                    detalle = if (resp.isSuccessful) resp.body()?.data else null
                )
            } catch (e: Exception) {
                Log.w("CursosVM", "Error cargando detalle", e)
                _uiState.value = _uiState.value.copy(cargandoDetalle = false)
            }
        }
    }

    fun cerrarDetalle() { _uiState.value = _uiState.value.copy(detalle = null) }

    fun abrirDialogCrear() {
        _uiState.value = _uiState.value.copy(dialogAbierto = true, editandoCurso = null, errorGuardado = null)
    }

    fun abrirDialogEditar(curso: CursoListaDto) {
        _uiState.value = _uiState.value.copy(dialogAbierto = true, editandoCurso = curso, errorGuardado = null)
    }

    fun cerrarDialog() {
        _uiState.value = _uiState.value.copy(dialogAbierto = false, editandoCurso = null, errorGuardado = null)
    }

    fun guardarCurso(nombre: String) {
        if (nombre.isBlank()) {
            _uiState.value = _uiState.value.copy(errorGuardado = "El nombre es obligatorio")
            return
        }
        val editando = _uiState.value.editandoCurso
        _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null)
        viewModelScope.launch {
            try {
                val resp = if (editando == null) {
                    api.crear(CrearCursoRequest(nombre = nombre.trim()))
                } else {
                    api.actualizar(
                        editando.id,
                        ActualizarCursoRequest(
                            nombre = nombre.trim(),
                            estado = editando.estado,
                            rowVersion = editando.rowVersion ?: ""
                        )
                    )
                }
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(guardando = false, dialogAbierto = false, editandoCurso = null)
                    cargar()
                } else {
                    _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("CursosVM", "Error guardando curso", e)
                _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = e.message ?: "Error")
            }
        }
    }

    fun toggleEstado(curso: CursoListaDto) {
        if (_uiState.value.operandoId == curso.id) return
        _uiState.value = _uiState.value.copy(operandoId = curso.id)
        viewModelScope.launch {
            try {
                val resp = api.toggleEstado(curso.id)
                if (resp.isSuccessful) {
                    val resultado = resp.body()?.data
                    _uiState.value = _uiState.value.copy(
                        todos = _uiState.value.todos.map { c ->
                            if (c.id == curso.id && resultado != null) {
                                c.copy(estado = resultado.estado, rowVersion = resultado.rowVersion)
                            } else c
                        },
                        operandoId = null,
                        mensajeExito = if (resultado?.estado == true) "Curso activado" else "Curso desactivado"
                    )
                } else {
                    _uiState.value = _uiState.value.copy(operandoId = null, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("CursosVM", "Error toggle estado", e)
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
                        mensajeExito = "Curso eliminado"
                    )
                } else {
                    _uiState.value = _uiState.value.copy(operandoId = null, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("CursosVM", "Error eliminando curso", e)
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
