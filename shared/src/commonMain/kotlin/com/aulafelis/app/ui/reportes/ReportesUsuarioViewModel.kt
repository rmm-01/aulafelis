package com.aulafelis.app.ui.reportes

import androidx.compose.runtime.Stable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aulafelis.app.core.logging.Log
import com.aulafelis.app.data.network.api.ReportesUsuarioApi
import com.aulafelis.app.data.network.dto.sistema.CrearReporteUsuarioRequest
import com.aulafelis.app.data.network.extensions.errorMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@Stable
data class ReportesUiState(
    val enviando: Boolean = false,
    val errorEnvio: String? = null,
    val enviado: Boolean = false
)

class ReportesUsuarioViewModel(
    private val api: ReportesUsuarioApi
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReportesUiState())
    val uiState: StateFlow<ReportesUiState> = _uiState.asStateFlow()

    fun enviarReporte(tipo: String, descripcion: String, propuesta: String?) {
        if (descripcion.length < 20) {
            _uiState.value = _uiState.value.copy(errorEnvio = "La descripción debe tener al menos 20 caracteres")
            return
        }
        _uiState.value = _uiState.value.copy(enviando = true, errorEnvio = null)
        viewModelScope.launch {
            try {
                val resp = api.crearReporte(
                    CrearReporteUsuarioRequest(
                        tipo = tipo,
                        descripcion = descripcion,
                        propuesta = propuesta?.takeIf { it.isNotBlank() }
                    )
                )
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(enviando = false, enviado = true)
                } else {
                    _uiState.value = _uiState.value.copy(enviando = false, errorEnvio = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("ReportesVM", "Error enviando reporte", e)
                _uiState.value = _uiState.value.copy(enviando = false, errorEnvio = e.message ?: "Error de conexión")
            }
        }
    }

    fun resetear() {
        _uiState.value = ReportesUiState()
    }

    fun limpiarError() {
        _uiState.value = _uiState.value.copy(errorEnvio = null)
    }
}
