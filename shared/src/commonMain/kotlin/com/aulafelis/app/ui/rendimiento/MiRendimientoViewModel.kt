package com.aulafelis.app.ui.rendimiento

import androidx.compose.runtime.Stable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aulafelis.app.core.logging.Log
import com.aulafelis.app.data.network.api.ReportesRendimientoApi
import com.aulafelis.app.data.network.dto.rendimiento.RendimientoPropioCursoDto
import com.aulafelis.app.data.network.extensions.errorMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

@Stable
data class MiRendimientoUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val cursos: List<RendimientoPropioCursoDto> = emptyList()
)

class MiRendimientoViewModel(
    private val reportesRendimientoApi: ReportesRendimientoApi
) : ViewModel() {

    private val _uiState = MutableStateFlow(MiRendimientoUiState())
    val uiState: StateFlow<MiRendimientoUiState> = _uiState

    init {
        cargar()
    }

    fun cargar() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val resp = reportesRendimientoApi.getMiRendimiento()
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        cursos = resp.body()?.data?.cursos ?: emptyList()
                    )
                } else {
                    _uiState.value = _uiState.value.copy(isLoading = false, error = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("MiRendimientoVM", "Error cargando rendimiento", e)
                _uiState.value = _uiState.value.copy(isLoading = false, error = e.message ?: "Error de conexión")
            }
        }
    }
}
