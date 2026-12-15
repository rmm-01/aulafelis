package com.aulafelis.app.ui.gap

import androidx.compose.runtime.Stable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aulafelis.app.core.logging.Log
import com.aulafelis.app.core.util.DateFormatters
import com.aulafelis.app.data.network.api.EmailOutboxApi
import com.aulafelis.app.data.network.dto.asistencia.AsistenciaSinCorreoDto
import com.aulafelis.app.data.network.dto.asistencia.EmailOutboxListaDto
import com.aulafelis.app.data.network.extensions.errorMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

@Stable
data class GapAsistenciaUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val gaps: List<AsistenciaSinCorreoDto> = emptyList(),
    val fecha: LocalDate = DateFormatters.hoyLocal(),
    // Detalle estudiante
    val estudianteSeleccionado: Int? = null,
    val nombreEstudiante: String = "",
    val cargandoDetalle: Boolean = false,
    val emailsEstudiante: List<EmailOutboxListaDto> = emptyList(),
    val errorDetalle: String? = null
)

class GapAsistenciaViewModel(
    private val api: EmailOutboxApi
) : ViewModel() {

    private val _uiState = MutableStateFlow(GapAsistenciaUiState(isLoading = true))
    val uiState: StateFlow<GapAsistenciaUiState> = _uiState.asStateFlow()

    private val fmt = DateFormatters.API_DATE

    init { cargarGaps() }

    fun cargarGaps() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val resp = api.getAsistenciasSinCorreo(fecha = _uiState.value.fecha.toString())
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        gaps = resp.body()?.data ?: emptyList()
                    )
                } else {
                    _uiState.value = _uiState.value.copy(isLoading = false, error = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("GapAsistenciaVM", "Error cargando gaps", e)
                _uiState.value = _uiState.value.copy(isLoading = false, error = "Error de conexión")
            }
        }
    }

    fun cambiarFecha(nueva: LocalDate) {
        _uiState.value = _uiState.value.copy(fecha = nueva)
        cargarGaps()
    }

    fun seleccionarEstudiante(estudianteId: Int, nombre: String) {
        _uiState.value = _uiState.value.copy(
            estudianteSeleccionado = estudianteId,
            nombreEstudiante = nombre,
            cargandoDetalle = true,
            emailsEstudiante = emptyList(),
            errorDetalle = null
        )
        viewModelScope.launch {
            try {
                val resp = api.getEmailOutboxLista(estudianteId = estudianteId, pageSize = 50)
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(
                        cargandoDetalle = false,
                        emailsEstudiante = resp.body()?.data ?: emptyList()
                    )
                } else {
                    _uiState.value = _uiState.value.copy(
                        cargandoDetalle = false,
                        errorDetalle = resp.errorMessage()
                    )
                }
            } catch (e: Exception) {
                Log.w("GapAsistenciaVM", "Error cargando detalle estudiante", e)
                _uiState.value = _uiState.value.copy(
                    cargandoDetalle = false,
                    errorDetalle = "Error de conexión"
                )
            }
        }
    }

    fun volverALista() {
        _uiState.value = _uiState.value.copy(
            estudianteSeleccionado = null,
            nombreEstudiante = "",
            emailsEstudiante = emptyList(),
            errorDetalle = null
        )
    }
}
