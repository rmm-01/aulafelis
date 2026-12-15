package com.aulafelis.app.ui.administracion

import androidx.compose.runtime.Stable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aulafelis.app.core.logging.Log
import com.aulafelis.app.data.network.api.AyudaAdminApi
import com.aulafelis.app.data.network.dto.ayuda.*
import com.aulafelis.app.data.network.extensions.errorMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

@Stable
data class AyudaAdminUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val faqs: List<FaqAdminDto> = emptyList(),
    val tickets: List<TicketAdminDto> = emptyList(),
    val tipos: List<TicketTipoAdminDto> = emptyList(),
    val filtroEstadoTicket: String? = null,
    val dialogFaqAbierto: Boolean = false,
    val faqEditando: FaqAdminDto? = null,
    val dialogTipoAbierto: Boolean = false,
    val tipoEditando: TicketTipoAdminDto? = null,
    val guardando: Boolean = false,
    val errorGuardado: String? = null,
    val operandoId: Int? = null,
    val mensajeExito: String? = null
)

class AyudaAdminViewModel(
    private val api: AyudaAdminApi
) : ViewModel() {

    private val _uiState = MutableStateFlow(AyudaAdminUiState())
    val uiState: StateFlow<AyudaAdminUiState> = _uiState

    init {
        cargar()
    }

    fun cargar() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val faqsResp = api.getFaqsAdmin()
                val ticketsResp = api.getTicketsAdmin(_uiState.value.filtroEstadoTicket)
                val tiposResp = api.getTicketTiposAdmin()

                if (faqsResp.isSuccessful && ticketsResp.isSuccessful && tiposResp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        faqs = faqsResp.body()?.data ?: emptyList(),
                        tickets = ticketsResp.body()?.data ?: emptyList(),
                        tipos = tiposResp.body()?.data ?: emptyList()
                    )
                } else {
                    val error = listOf(faqsResp, ticketsResp, tiposResp).firstOrNull { !it.isSuccessful }?.errorMessage()
                    _uiState.value = _uiState.value.copy(isLoading = false, error = error)
                }
            } catch (e: Exception) {
                Log.w("AyudaAdminVM", "Error cargando panel de ayuda admin", e)
                _uiState.value = _uiState.value.copy(isLoading = false, error = e.message ?: "Error de conexión")
            }
        }
    }

    fun filtrarTicketsPorEstado(estado: String?) {
        _uiState.value = _uiState.value.copy(filtroEstadoTicket = estado)
        viewModelScope.launch {
            try {
                val resp = api.getTicketsAdmin(estado)
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(tickets = resp.body()?.data ?: emptyList())
                } else {
                    _uiState.value = _uiState.value.copy(errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("AyudaAdminVM", "Error filtrando tickets", e)
                _uiState.value = _uiState.value.copy(errorGuardado = e.message ?: "Error de conexión")
            }
        }
    }

    // ── FAQ ──

    fun abrirDialogCrearFaq() {
        _uiState.value = _uiState.value.copy(dialogFaqAbierto = true, faqEditando = null, errorGuardado = null)
    }

    fun abrirDialogEditarFaq(faq: FaqAdminDto) {
        _uiState.value = _uiState.value.copy(dialogFaqAbierto = true, faqEditando = faq, errorGuardado = null)
    }

    fun cerrarDialogFaq() {
        _uiState.value = _uiState.value.copy(dialogFaqAbierto = false, faqEditando = null, errorGuardado = null)
    }

    fun crearFaq(dto: CrearFaqDto) {
        _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null)
        viewModelScope.launch {
            try {
                val resp = api.crearFaq(dto)
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(guardando = false, dialogFaqAbierto = false, mensajeExito = "FAQ creada")
                    cargar()
                } else {
                    _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("AyudaAdminVM", "Error creando FAQ", e)
                _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = e.message ?: "Error")
            }
        }
    }

    fun actualizarFaq(id: Int, dto: ActualizarFaqDto) {
        _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null)
        viewModelScope.launch {
            try {
                val resp = api.actualizarFaq(id, dto)
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(guardando = false, dialogFaqAbierto = false, faqEditando = null, mensajeExito = "FAQ actualizada")
                    cargar()
                } else {
                    _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("AyudaAdminVM", "Error actualizando FAQ", e)
                _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = e.message ?: "Error")
            }
        }
    }

    fun eliminarFaq(id: Int) {
        if (_uiState.value.operandoId == id) return
        _uiState.value = _uiState.value.copy(operandoId = id)
        viewModelScope.launch {
            try {
                val resp = api.eliminarFaq(id)
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(operandoId = null, mensajeExito = "FAQ eliminada")
                    cargar()
                } else {
                    _uiState.value = _uiState.value.copy(operandoId = null, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("AyudaAdminVM", "Error eliminando FAQ", e)
                _uiState.value = _uiState.value.copy(operandoId = null, errorGuardado = e.message ?: "Error")
            }
        }
    }

    // ── Tickets ──

    fun actualizarEstadoTicket(id: Int, nuevoEstado: String, rowVersion: String) {
        if (_uiState.value.operandoId == id) return
        _uiState.value = _uiState.value.copy(operandoId = id)
        viewModelScope.launch {
            try {
                val resp = api.actualizarEstadoTicket(id, ActualizarEstadoTicketDto(nuevoEstado, rowVersion))
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(operandoId = null, mensajeExito = "Estado actualizado")
                    filtrarTicketsPorEstado(_uiState.value.filtroEstadoTicket)
                } else {
                    _uiState.value = _uiState.value.copy(operandoId = null, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("AyudaAdminVM", "Error actualizando estado de ticket", e)
                _uiState.value = _uiState.value.copy(operandoId = null, errorGuardado = e.message ?: "Error")
            }
        }
    }

    // ── Tipos de ticket ──

    fun abrirDialogCrearTipo() {
        _uiState.value = _uiState.value.copy(dialogTipoAbierto = true, tipoEditando = null, errorGuardado = null)
    }

    fun abrirDialogEditarTipo(tipo: TicketTipoAdminDto) {
        _uiState.value = _uiState.value.copy(dialogTipoAbierto = true, tipoEditando = tipo, errorGuardado = null)
    }

    fun cerrarDialogTipo() {
        _uiState.value = _uiState.value.copy(dialogTipoAbierto = false, tipoEditando = null, errorGuardado = null)
    }

    fun crearTipo(nombre: String) {
        _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null)
        viewModelScope.launch {
            try {
                val resp = api.crearTicketTipo(CrearTicketTipoDto(nombre))
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(guardando = false, dialogTipoAbierto = false, mensajeExito = "Tipo creado")
                    cargar()
                } else {
                    _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("AyudaAdminVM", "Error creando tipo de ticket", e)
                _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = e.message ?: "Error")
            }
        }
    }

    fun actualizarTipo(id: Int, nombre: String, rowVersion: String) {
        _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null)
        viewModelScope.launch {
            try {
                val resp = api.actualizarTicketTipo(id, ActualizarTicketTipoDto(nombre, rowVersion))
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(guardando = false, dialogTipoAbierto = false, tipoEditando = null, mensajeExito = "Tipo actualizado")
                    cargar()
                } else {
                    _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("AyudaAdminVM", "Error actualizando tipo de ticket", e)
                _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = e.message ?: "Error")
            }
        }
    }

    fun toggleEstadoTipo(tipo: TicketTipoAdminDto) {
        if (_uiState.value.operandoId == tipo.id) return
        _uiState.value = _uiState.value.copy(operandoId = tipo.id)
        viewModelScope.launch {
            try {
                val resp = api.cambiarEstadoTicketTipo(tipo.id, CambiarEstadoTicketTipoDto(!tipo.estado, tipo.rowVersion))
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(operandoId = null, mensajeExito = if (!tipo.estado) "Tipo activado" else "Tipo desactivado")
                    cargar()
                } else {
                    _uiState.value = _uiState.value.copy(operandoId = null, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("AyudaAdminVM", "Error cambiando estado de tipo", e)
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
