package com.aulafelis.app.ui.asistencia

import androidx.compose.runtime.Stable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aulafelis.app.core.logging.Log
import com.aulafelis.app.data.network.api.JustificacionAsistenciaApi
import com.aulafelis.app.data.network.dto.asistencia.SolicitudJustificacionAsistenciaDto
import com.aulafelis.app.data.network.extensions.errorMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@Stable
data class JustificacionAsistenciaBandejaUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val solicitudes: List<SolicitudJustificacionAsistenciaDto> = emptyList(),
    val filtroEstado: String? = "PENDIENTE",
    val resolviendoId: Int? = null,
    val errorResolucion: String? = null,
    val mensajeExito: String? = null
)

class JustificacionAsistenciaBandejaViewModel(
    private val api: JustificacionAsistenciaApi
) : ViewModel() {

    private val _uiState = MutableStateFlow(JustificacionAsistenciaBandejaUiState(isLoading = true))
    val uiState: StateFlow<JustificacionAsistenciaBandejaUiState> = _uiState.asStateFlow()

    init { cargarBandeja() }

    fun cargarBandeja() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val resp = api.bandeja()
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(isLoading = false, solicitudes = resp.body()?.data ?: emptyList())
                } else {
                    _uiState.value = _uiState.value.copy(isLoading = false, error = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("JustifBandejaVM", "Error cargando bandeja", e)
                _uiState.value = _uiState.value.copy(isLoading = false, error = e.message)
            }
        }
    }

    fun cambiarFiltro(estado: String?) {
        _uiState.value = _uiState.value.copy(filtroEstado = estado)
    }

    fun aprobar(solicitud: SolicitudJustificacionAsistenciaDto) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(resolviendoId = solicitud.id, errorResolucion = null)
            try {
                val resp = api.aprobar(solicitud.id)
                if (resp.isSuccessful) {
                    val actualizada = resp.body()?.data
                    _uiState.value = _uiState.value.copy(
                        resolviendoId = null,
                        mensajeExito = "Solicitud de ${solicitud.estudianteNombre} aprobada",
                        solicitudes = _uiState.value.solicitudes.map { if (it.id == solicitud.id && actualizada != null) actualizada else it }
                    )
                } else if (resp.code() == 422) {
                    _uiState.value = _uiState.value.copy(resolviendoId = null, errorResolucion = "La solicitud ya fue resuelta por otro usuario. Se refrescó la bandeja.")
                    cargarBandeja()
                } else {
                    _uiState.value = _uiState.value.copy(resolviendoId = null, errorResolucion = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("JustifBandejaVM", "Error aprobando solicitud", e)
                _uiState.value = _uiState.value.copy(resolviendoId = null, errorResolucion = e.message)
            }
        }
    }

    fun rechazar(solicitud: SolicitudJustificacionAsistenciaDto, motivo: String, onExito: () -> Unit) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(resolviendoId = solicitud.id, errorResolucion = null)
            try {
                val resp = api.rechazar(solicitud.id, motivo)
                if (resp.isSuccessful) {
                    val actualizada = resp.body()?.data
                    _uiState.value = _uiState.value.copy(
                        resolviendoId = null,
                        mensajeExito = "Solicitud de ${solicitud.estudianteNombre} rechazada",
                        solicitudes = _uiState.value.solicitudes.map { if (it.id == solicitud.id && actualizada != null) actualizada else it }
                    )
                    onExito()
                } else if (resp.code() == 422) {
                    _uiState.value = _uiState.value.copy(resolviendoId = null, errorResolucion = "La solicitud ya fue resuelta por otro usuario. Se refrescó la bandeja.")
                    cargarBandeja()
                } else {
                    _uiState.value = _uiState.value.copy(resolviendoId = null, errorResolucion = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("JustifBandejaVM", "Error rechazando solicitud", e)
                _uiState.value = _uiState.value.copy(resolviendoId = null, errorResolucion = e.message)
            }
        }
    }

    fun limpiarMensajes() {
        _uiState.value = _uiState.value.copy(errorResolucion = null, mensajeExito = null)
    }
}
