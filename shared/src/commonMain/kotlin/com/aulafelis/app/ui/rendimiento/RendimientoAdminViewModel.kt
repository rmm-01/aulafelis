package com.aulafelis.app.ui.rendimiento

import androidx.compose.runtime.Stable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aulafelis.app.core.logging.Log
import com.aulafelis.app.data.network.api.ReportesRendimientoApi
import com.aulafelis.app.data.network.dto.rendimiento.ReporteRendimientoDto
import com.aulafelis.app.data.network.extensions.errorMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.math.abs

@Stable
data class RendimientoAdminKpis(
    val totalCursos: Int,
    val cursosConOutlier: Int,
    val promedioInstitucional: Double?
)

@Stable
data class RendimientoAdminUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val cursos: List<ReporteRendimientoDto> = emptyList()
) {
    val cursosOrdenados: List<ReporteRendimientoDto>
        get() = RendimientoAdminViewModel.ordenarPorOutlier(cursos)

    val kpis: RendimientoAdminKpis
        get() = RendimientoAdminViewModel.calcularKpis(cursos)
}

/**
 * Rendimiento institucional (Director/Admin) — paridad con `admin-rendimiento` de aulafelis-web
 * (brief 492). El backend ya agrega en vivo por curso-contenido y periodo; acá solo se ordena
 * por desvío y se calculan los mismos 3 KPIs que el panel web.
 */
class RendimientoAdminViewModel(
    private val api: ReportesRendimientoApi
) : ViewModel() {

    private val _uiState = MutableStateFlow(RendimientoAdminUiState(isLoading = true))
    val uiState: StateFlow<RendimientoAdminUiState> = _uiState.asStateFlow()

    init { cargar() }

    fun cargar() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val resp = api.getInstitucional()
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        cursos = resp.body()?.data ?: emptyList()
                    )
                } else {
                    _uiState.value = _uiState.value.copy(isLoading = false, error = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("RendimientoAdminVM", "Error cargando rendimiento institucional", e)
                _uiState.value = _uiState.value.copy(isLoading = false, error = e.message ?: "Error de conexión")
            }
        }
    }

    companion object {
        /**
         * "Score" de desvío de un curso: la mayor magnitud absoluta entre todos los
         * outliers no nulos de sus períodos. El signo no importa para priorizar —
         * solo cuánto se desvió — mismo criterio que `outlierScore` en aulafelis-web.
         */
        fun outlierScore(curso: ReporteRendimientoDto): Double {
            var max = 0.0
            curso.periodos.forEach { periodo ->
                periodo.outlierVsPeriodoAnterior?.let { max = maxOf(max, abs(it)) }
                periodo.outlierVsAnioAnterior?.let { max = maxOf(max, abs(it)) }
            }
            return max
        }

        fun tieneOutlier(curso: ReporteRendimientoDto): Boolean = outlierScore(curso) > 0.0

        /** El curso que más se alejó de su línea base va primero. */
        fun ordenarPorOutlier(cursos: List<ReporteRendimientoDto>): List<ReporteRendimientoDto> =
            cursos.sortedByDescending { outlierScore(it) }

        fun calcularKpis(cursos: List<ReporteRendimientoDto>): RendimientoAdminKpis {
            val cursosConOutlier = cursos.count { tieneOutlier(it) }
            val promedios = cursos.mapNotNull { curso ->
                curso.periodos.maxByOrNull { it.periodoOrden }?.promedioCurso
            }
            val promedioInstitucional = if (promedios.isEmpty()) null else promedios.average()
            return RendimientoAdminKpis(cursos.size, cursosConOutlier, promedioInstitucional)
        }
    }
}
