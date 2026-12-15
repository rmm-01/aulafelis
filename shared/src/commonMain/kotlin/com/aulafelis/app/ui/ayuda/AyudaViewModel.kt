package com.aulafelis.app.ui.ayuda

import androidx.compose.runtime.Stable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aulafelis.app.core.logging.Log
import com.aulafelis.app.data.network.api.AyudaApi
import com.aulafelis.app.data.network.dto.ayuda.CrearReporteSaludDto
import com.aulafelis.app.data.network.dto.ayuda.CrearTicketDto
import com.aulafelis.app.data.network.dto.ayuda.EstadoSaludSedeDto
import com.aulafelis.app.data.network.dto.ayuda.FaqDto
import com.aulafelis.app.data.network.dto.ayuda.TicketDto
import com.aulafelis.app.data.network.dto.ayuda.TicketTipoDto
import com.aulafelis.app.data.network.extensions.errorMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

@Stable
data class AyudaUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val faqs: List<FaqDto> = emptyList(),
    val ticketTipos: List<TicketTipoDto> = emptyList(),
    val misTickets: List<TicketDto> = emptyList(),
    val estadoSaludSede: List<EstadoSaludSedeDto> = emptyList(),
    val enviandoTicket: Boolean = false,
    val errorEnvioTicket: String? = null,
    val enviandoReporte: Boolean = false,
    val errorEnvioReporte: String? = null,
    val mensajeExito: String? = null
)

class AyudaViewModel(
    private val api: AyudaApi
) : ViewModel() {

    private val _uiState = MutableStateFlow(AyudaUiState())
    val uiState: StateFlow<AyudaUiState> = _uiState

    init {
        cargar()
    }

    fun cargar() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val faqsResp = api.getFaqs()
                val tiposResp = api.getTicketTipos()
                val ticketsResp = api.getMisTickets()
                val estadoResp = api.getEstadoSaludSede()

                if (faqsResp.isSuccessful && tiposResp.isSuccessful && ticketsResp.isSuccessful && estadoResp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        faqs = faqsResp.body()?.data ?: emptyList(),
                        ticketTipos = tiposResp.body()?.data ?: emptyList(),
                        misTickets = ticketsResp.body()?.data ?: emptyList(),
                        estadoSaludSede = estadoResp.body()?.data ?: emptyList()
                    )
                } else {
                    val error = listOf(faqsResp, tiposResp, ticketsResp, estadoResp)
                        .firstOrNull { !it.isSuccessful }
                        ?.errorMessage()
                    _uiState.value = _uiState.value.copy(isLoading = false, error = error)
                }
            } catch (e: Exception) {
                Log.w("AyudaVM", "Error cargando ayuda", e)
                _uiState.value = _uiState.value.copy(isLoading = false, error = e.message ?: "Error de conexión")
            }
        }
    }

    fun crearTicket(tipoId: Int, descripcion: String, propuesta: String?) {
        if (descripcion.length !in 20..2000) {
            _uiState.value = _uiState.value.copy(errorEnvioTicket = "La descripción debe tener entre 20 y 2000 caracteres")
            return
        }
        _uiState.value = _uiState.value.copy(enviandoTicket = true, errorEnvioTicket = null)
        viewModelScope.launch {
            try {
                val resp = api.crearTicket(CrearTicketDto(tipoId, descripcion, propuesta?.takeIf { it.isNotBlank() }))
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(enviandoTicket = false, mensajeExito = "Ticket enviado")
                    cargarMisTickets()
                } else {
                    _uiState.value = _uiState.value.copy(enviandoTicket = false, errorEnvioTicket = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("AyudaVM", "Error creando ticket", e)
                _uiState.value = _uiState.value.copy(enviandoTicket = false, errorEnvioTicket = e.message ?: "Error de conexión")
            }
        }
    }

    fun crearReporteSalud(dimension: String, rating: String) {
        _uiState.value = _uiState.value.copy(enviandoReporte = true, errorEnvioReporte = null)
        viewModelScope.launch {
            try {
                val resp = api.crearReporteSalud(CrearReporteSaludDto(dimension, rating))
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(enviandoReporte = false, mensajeExito = "Reporte enviado")
                    cargarEstadoSaludSede()
                } else {
                    _uiState.value = _uiState.value.copy(enviandoReporte = false, errorEnvioReporte = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("AyudaVM", "Error creando reporte de salud", e)
                _uiState.value = _uiState.value.copy(enviandoReporte = false, errorEnvioReporte = e.message ?: "Error de conexión")
            }
        }
    }

    fun limpiarErrorEnvioTicket() {
        _uiState.value = _uiState.value.copy(errorEnvioTicket = null)
    }

    fun limpiarErrorEnvioReporte() {
        _uiState.value = _uiState.value.copy(errorEnvioReporte = null)
    }

    fun limpiarMensajeExito() {
        _uiState.value = _uiState.value.copy(mensajeExito = null)
    }

    private fun cargarMisTickets() {
        viewModelScope.launch {
            try {
                val resp = api.getMisTickets()
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(misTickets = resp.body()?.data ?: emptyList())
                }
            } catch (e: Exception) {
                Log.w("AyudaVM", "Error recargando tickets", e)
            }
        }
    }

    private fun cargarEstadoSaludSede() {
        viewModelScope.launch {
            try {
                val resp = api.getEstadoSaludSede()
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(estadoSaludSede = resp.body()?.data ?: emptyList())
                }
            } catch (e: Exception) {
                Log.w("AyudaVM", "Error recargando estado de salud de sede", e)
            }
        }
    }
}
