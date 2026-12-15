package com.aulafelis.app.ui.asistencia

import kotlinx.datetime.number
import androidx.compose.runtime.Stable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aulafelis.app.core.logging.Log
import com.aulafelis.app.data.network.api.AsistenciaApi
import com.aulafelis.app.data.network.dto.asistencia.AsistenciaDetalleDto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import com.aulafelis.app.core.util.DateFormatters

@Stable
data class MiAsistenciaProfesorUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val nombreCompleto: String = "",
    val asistencias: List<AsistenciaDetalleDto> = emptyList(),
    val mesSeleccionado: Int = DateFormatters.hoyLocal().month.number,
    val anioSeleccionado: Int = DateFormatters.hoyLocal().year
)

class MiAsistenciaProfesorViewModel(
    private val asistenciaApi: AsistenciaApi
) : ViewModel() {

    private val _uiState = MutableStateFlow(MiAsistenciaProfesorUiState())
    val uiState: StateFlow<MiAsistenciaProfesorUiState> = _uiState.asStateFlow()

    init { cargar() }

    fun cargar() {
        val state = _uiState.value
        _uiState.value = state.copy(isLoading = true, error = null)
        viewModelScope.launch {
            try {
                val resp = asistenciaApi.getMiAsistenciaProfesorMes(
                    mes = state.mesSeleccionado,
                    anio = state.anioSeleccionado
                )
                if (resp.isSuccessful) {
                    val data = resp.body()?.data
                    _uiState.value = state.copy(
                        isLoading = false,
                        nombreCompleto = data?.nombreCompleto ?: "",
                        asistencias = data?.asistencias ?: emptyList()
                    )
                } else {
                    _uiState.value = state.copy(isLoading = false, error = "Error al cargar asistencia")
                }
            } catch (e: Exception) {
                Log.w("MiAsistProfesorVM", "Error cargando mi asistencia", e)
                _uiState.value = state.copy(isLoading = false, error = e.message ?: "Error de conexión")
            }
        }
    }

    fun cambiarMes(mes: Int) {
        _uiState.value = _uiState.value.copy(mesSeleccionado = mes)
        cargar()
    }

    fun cambiarAnio(anio: Int) {
        _uiState.value = _uiState.value.copy(anioSeleccionado = anio)
        cargar()
    }
}
