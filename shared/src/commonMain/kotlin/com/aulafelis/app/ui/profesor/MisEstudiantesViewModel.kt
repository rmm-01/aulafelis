package com.aulafelis.app.ui.profesor

import androidx.compose.runtime.Stable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aulafelis.app.core.logging.Log
import com.aulafelis.app.data.network.api.ProfesorApi
import com.aulafelis.app.data.network.dto.profesor.ProfesorEstudianteDetalleDto
import com.aulafelis.app.data.network.dto.profesor.ProfesorSalonConEstudiantesDto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

@Stable
data class MisEstudiantesUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val salones: List<ProfesorSalonConEstudiantesDto> = emptyList(),
    val totalEstudiantes: Int = 0,
    val cargandoDetalle: Boolean = false,
    val estudianteDetalle: ProfesorEstudianteDetalleDto? = null,
    val errorDetalle: String? = null
)

class MisEstudiantesViewModel(
    private val profesorApi: ProfesorApi
) : ViewModel() {

    private val _uiState = MutableStateFlow(MisEstudiantesUiState())
    val uiState: StateFlow<MisEstudiantesUiState> = _uiState

    init {
        cargar()
    }

    private fun cargar() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val resp = profesorApi.getMisEstudiantes()
                if (resp.isSuccessful) {
                    val data = resp.body()?.data
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        salones = data?.salones ?: emptyList(),
                        totalEstudiantes = data?.totalEstudiantes ?: 0
                    )
                } else {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = "Error ${resp.code()}"
                    )
                }
            } catch (e: Exception) {
                Log.w("MisEstudiantesVM", "Error cargando estudiantes", e)
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message ?: "Error de conexión"
                )
            }
        }
    }

    fun verDetalle(estudianteId: Int) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(cargandoDetalle = true, errorDetalle = null)
            try {
                val resp = profesorApi.getEstudiante(estudianteId)
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(
                        cargandoDetalle = false,
                        estudianteDetalle = resp.body()?.data
                    )
                } else {
                    _uiState.value = _uiState.value.copy(
                        cargandoDetalle = false,
                        errorDetalle = "Error ${resp.code()}"
                    )
                }
            } catch (e: Exception) {
                Log.w("MisEstudiantesVM", "Error cargando detalle", e)
                _uiState.value = _uiState.value.copy(
                    cargandoDetalle = false,
                    errorDetalle = e.message ?: "Error de conexión"
                )
            }
        }
    }

    fun cerrarDetalle() {
        _uiState.value = _uiState.value.copy(estudianteDetalle = null, errorDetalle = null)
    }

    fun recargar() {
        cargar()
    }
}
