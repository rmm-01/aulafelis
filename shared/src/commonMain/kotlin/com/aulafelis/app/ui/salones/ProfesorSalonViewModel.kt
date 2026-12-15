package com.aulafelis.app.ui.salones

import androidx.compose.runtime.Stable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aulafelis.app.core.logging.Log
import com.aulafelis.app.data.network.api.ProfesorSalonApi
import com.aulafelis.app.data.network.api.SalonesApi
import com.aulafelis.app.data.network.dto.salones.AsignarProfesorSalonRequest
import com.aulafelis.app.data.network.dto.salones.ProfesorSalonDetalleDto
import com.aulafelis.app.data.network.dto.salones.SalonListDto
import com.aulafelis.app.data.network.extensions.errorMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@Stable
data class ProfesorSalonUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val asignaciones: List<ProfesorSalonDetalleDto> = emptyList(),
    val salonesDisponibles: List<SalonListDto> = emptyList(),
    val dialogAbierto: Boolean = false,
    val guardando: Boolean = false,
    val errorGuardado: String? = null,
    val operandoId: Int? = null,
    val mensajeExito: String? = null
)

class ProfesorSalonViewModel(
    private val api: ProfesorSalonApi,
    private val salonesApi: SalonesApi,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    val profesorId: Int = savedStateHandle.get<Int>("profesorId") ?: 0

    private val _uiState = MutableStateFlow(ProfesorSalonUiState(isLoading = true))
    val uiState: StateFlow<ProfesorSalonUiState> = _uiState.asStateFlow()

    init { if (profesorId > 0) cargar() }

    fun cargar() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val resp = api.getAsignaciones(profesorId)
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        asignaciones = resp.body()?.data ?: emptyList()
                    )
                } else {
                    _uiState.value = _uiState.value.copy(isLoading = false, error = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("ProfSalonVM", "Error cargando asignaciones", e)
                _uiState.value = _uiState.value.copy(isLoading = false, error = e.message ?: "Error de conexión")
            }
        }
    }

    fun abrirDialogAsignar() {
        _uiState.value = _uiState.value.copy(dialogAbierto = true, errorGuardado = null)
        cargarSalonesDisponibles()
    }

    fun cerrarDialog() {
        _uiState.value = _uiState.value.copy(dialogAbierto = false, errorGuardado = null)
    }

    private fun cargarSalonesDisponibles() {
        viewModelScope.launch {
            try {
                val resp = salonesApi.listar()
                if (resp.isSuccessful) {
                    val todos = resp.body()?.data ?: emptyList()
                    val asignadosIds = _uiState.value.asignaciones.map { it.salonId }.toSet()
                    _uiState.value = _uiState.value.copy(
                        salonesDisponibles = todos.filter { it.salonId !in asignadosIds }
                    )
                }
            } catch (e: Exception) {
                Log.w("ProfSalonVM", "Error cargando salones", e)
            }
        }
    }

    fun asignar(salonId: Int, esTutor: Boolean) {
        _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null)
        viewModelScope.launch {
            try {
                val resp = api.asignar(AsignarProfesorSalonRequest(profesorId, salonId, esTutor))
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(guardando = false, dialogAbierto = false, mensajeExito = "Salón asignado correctamente")
                    cargar()
                } else {
                    _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("ProfSalonVM", "Error asignando salón", e)
                _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = e.message ?: "Error")
            }
        }
    }

    fun eliminar(profesorIdParam: Int) {
        if (_uiState.value.operandoId == profesorIdParam) return
        _uiState.value = _uiState.value.copy(operandoId = profesorIdParam)
        viewModelScope.launch {
            try {
                val resp = api.eliminar(profesorIdParam)
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(operandoId = null, mensajeExito = "Asignación eliminada")
                    cargar()
                } else {
                    _uiState.value = _uiState.value.copy(operandoId = null, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("ProfSalonVM", "Error eliminando asignación", e)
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
