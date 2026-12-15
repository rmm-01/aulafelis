package com.aulafelis.app.ui.asistencia

import kotlinx.datetime.number
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aulafelis.app.core.logging.Log
import com.aulafelis.app.core.session.Sesion
import com.aulafelis.app.data.network.dto.asistencia.AsistenciaDetalleDto
import com.aulafelis.app.data.network.dto.asistencia.ConteoEstadosDto
import com.aulafelis.app.data.network.dto.asistencia.HijoApoderadoDto
import com.aulafelis.app.data.repository.AsistenciaOfflineRepository
import com.aulafelis.app.domain.model.Rol
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import androidx.compose.runtime.Stable
import com.aulafelis.app.core.util.DateFormatters

@Stable
data class AsistenciaUiState(
    val isLoading: Boolean = false,
    val detalle: List<AsistenciaDetalleDto> = emptyList(),
    val conteo: ConteoEstadosDto = ConteoEstadosDto(),
    val totalDias: Int = 0,
    val graOrden: Int? = null,
    val hijos: List<HijoApoderadoDto> = emptyList(),
    val hijoSeleccionado: HijoApoderadoDto? = null,
    val mensajeRol: String? = null,
    val error: String? = null,
    val mes: Int = DateFormatters.hoyLocal().month.number,
    val anio: Int = DateFormatters.hoyLocal().year
)

class AsistenciaViewModel(
    private val repo: AsistenciaOfflineRepository,
    private val sesion: Sesion
) : ViewModel() {

    private val _uiState = MutableStateFlow(AsistenciaUiState(isLoading = true))
    val uiState: StateFlow<AsistenciaUiState> = _uiState.asStateFlow()

    init { cargar() }

    fun cargar() {
        val mes = _uiState.value.mes
        val anio = _uiState.value.anio
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                when (sesion.getRol()) {
                    Rol.ESTUDIANTE -> cargarEstudiante(mes, anio)
                    Rol.APODERADO  -> cargarApoderado()
                    Rol.PROFESOR   -> _uiState.value = AsistenciaUiState(
                        mensajeRol = "Selecciona un salón desde el módulo de Asistencia por Curso"
                    )
                    else -> _uiState.value = AsistenciaUiState(
                        mensajeRol = "Como ${sesion.getRol()}, usa el módulo de Reportes para ver asistencias."
                    )
                }
            } catch (e: Exception) {
                Log.w("AsistenciaVM", "Error cargando asistencia", e)
                _uiState.value = _uiState.value.copy(isLoading = false, error = e.message ?: "Error de conexión")
            }
        }
    }

    fun cambiarMes(mes: Int, anio: Int) {
        _uiState.value = _uiState.value.copy(mes = mes, anio = anio)
        cargar()
    }

    fun seleccionarHijo(hijo: HijoApoderadoDto) {
        _uiState.value = _uiState.value.copy(
            hijoSeleccionado = hijo,
            detalle = emptyList(),
            conteo = ConteoEstadosDto(),
            totalDias = 0,
            error = null
        )
        cargarAsistenciaHijo(hijo.estudianteId)
    }

    fun volverAHijos() {
        _uiState.value = _uiState.value.copy(
            hijoSeleccionado = null,
            detalle = emptyList(),
            conteo = ConteoEstadosDto(),
            totalDias = 0
        )
    }

    private fun cargarAsistenciaHijo(estudianteId: Int) {
        val mes = _uiState.value.mes
        val anio = _uiState.value.anio
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            repo.getAsistenciaHijo(estudianteId, mes, anio)
                .onSuccess { data ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        detalle = data.detalle,
                        conteo = data.conteoEstados.ingresos,
                        totalDias = data.totalDias,
                        graOrden = data.graOrden
                    )
                }
                .onFailure { e ->
                    _uiState.value = _uiState.value.copy(isLoading = false, error = e.message)
                }
        }
    }

    private suspend fun cargarEstudiante(mes: Int, anio: Int) {
        val entityId = sesion.getEntityId()
        repo.getMisAsistenciasEstudiante(entityId, mes, anio)
            .onSuccess { data ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    detalle = data.detalle,
                    conteo = data.conteoEstados.ingresos,
                    totalDias = data.totalDias,
                    graOrden = data.graOrden
                )
            }
            .onFailure { e ->
                _uiState.value = _uiState.value.copy(isLoading = false, error = e.message ?: "Error de conexión")
            }
    }

    private suspend fun cargarApoderado() {
        repo.getHijosApoderado()
            .onSuccess { hijos ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    hijos = hijos
                )
            }
            .onFailure { e ->
                _uiState.value = _uiState.value.copy(isLoading = false, error = e.message ?: "Error de conexión")
            }
    }
}
