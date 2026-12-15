package com.aulafelis.app.ui.rendimiento

import androidx.compose.runtime.Stable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aulafelis.app.core.logging.Log
import com.aulafelis.app.data.network.api.ReportesRendimientoApi
import com.aulafelis.app.data.network.dto.rendimiento.ReporteRendimientoDto
import com.aulafelis.app.data.network.dto.rendimiento.ReporteRendimientoEstudiantesDto
import com.aulafelis.app.data.network.dto.rendimiento.RendimientoEstudianteDto
import com.aulafelis.app.data.network.extensions.errorMessage
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@Stable
data class RendimientoCursoUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val curso: ReporteRendimientoDto? = null,
    val estudiantes: ReporteRendimientoEstudiantesDto? = null
)

/**
 * Detalle de rendimiento de un curso-contenido: el agregado por periodo (F1) y el desglose por
 * estudiante (F3), paridad con `salon-rendimiento-tab` de aulafelis-web (brief 494). Entra tanto
 * desde el drill-down de [RendimientoAdminViewModel] como desde el botón "Ver rendimiento" que
 * el profesor tiene en `ContenidoCursoScreen` — mismo `cursoContenidoId` en ambos casos.
 */
class RendimientoCursoViewModel(
    private val api: ReportesRendimientoApi
) : ViewModel() {

    private val _uiState = MutableStateFlow(RendimientoCursoUiState(isLoading = true))
    val uiState: StateFlow<RendimientoCursoUiState> = _uiState.asStateFlow()

    private var cursoContenidoIdCargado: Int? = null

    fun cargar(cursoContenidoId: Int) {
        if (cursoContenidoIdCargado == cursoContenidoId && !_uiState.value.isLoading && _uiState.value.error == null) return
        cursoContenidoIdCargado = cursoContenidoId
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val cursoDeferred = async { api.getPorCurso(cursoContenidoId) }
                val estudiantesDeferred = async { api.getPorCursoEstudiantes(cursoContenidoId) }

                val cursoResp = cursoDeferred.await()
                val estudiantesResp = estudiantesDeferred.await()

                if (cursoResp.isSuccessful && estudiantesResp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        curso = cursoResp.body()?.data,
                        estudiantes = estudiantesResp.body()?.data
                    )
                } else {
                    val error = if (!cursoResp.isSuccessful) cursoResp.errorMessage() else estudiantesResp.errorMessage()
                    _uiState.value = _uiState.value.copy(isLoading = false, error = error)
                }
            } catch (e: Exception) {
                Log.w("RendimientoCursoVM", "Error cargando rendimiento del curso", e)
                _uiState.value = _uiState.value.copy(isLoading = false, error = e.message ?: "Error de conexión")
            }
        }
    }

    companion object {
        /**
         * Un estudiante está "en riesgo" si en su período más reciente cayó respecto a su propia
         * línea base (período anterior o mismo período del año anterior) — mismo criterio que
         * `esEnRiesgo` en `salon-rendimiento-tab.component.ts`.
         */
        fun esEnRiesgo(estudiante: RendimientoEstudianteDto): Boolean {
            val ultimo = estudiante.periodos.maxByOrNull { it.periodoOrden } ?: return false
            val vsPeriodoAnterior = ultimo.outlierVsPeriodoAnterior
            val vsAnioAnterior = ultimo.outlierVsAnioAnterior
            return (vsPeriodoAnterior != null && vsPeriodoAnterior < 0.0) ||
                (vsAnioAnterior != null && vsAnioAnterior < 0.0)
        }
    }
}
