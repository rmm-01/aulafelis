package com.aulafelis.app.ui.settings

import kotlinx.io.IOException
import androidx.compose.runtime.Stable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aulafelis.app.core.logging.Log
import com.aulafelis.app.data.network.api.AuthApi
import com.aulafelis.app.data.network.api.PasswordRecoveryApi
import com.aulafelis.app.data.network.dto.auth.StoredSessionDto
import com.aulafelis.app.data.network.extensions.errorMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@Stable
data class SesionesUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val sesiones: List<StoredSessionDto> = emptyList(),
    val eliminando: Boolean = false,
    val errorEliminando: String? = null,
    val mensajeExito: String? = null,
    // Backup codes
    val tieneBackupCodes: Boolean? = null,
    val backupCodes: List<String>? = null,
    val generandoCodes: Boolean = false,
    val errorCodes: String? = null
)

class SesionesViewModel(
    private val authApi: AuthApi,
    private val passwordRecoveryApi: PasswordRecoveryApi
) : ViewModel() {

    private val _uiState = MutableStateFlow(SesionesUiState())
    val uiState: StateFlow<SesionesUiState> = _uiState.asStateFlow()

    init {
        cargarSesiones()
        verificarBackupCodes()
    }

    fun cargarSesiones() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val resp = authApi.getSessions()
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        sesiones = resp.body()?.data ?: emptyList()
                    )
                } else {
                    _uiState.value = _uiState.value.copy(isLoading = false, error = resp.errorMessage())
                }
            } catch (e: IOException) {
                _uiState.value = _uiState.value.copy(isLoading = false, error = "Error de conexión")
            } catch (e: Exception) {
                Log.w("SesionesVM", "Error cargando sesiones", e)
                _uiState.value = _uiState.value.copy(isLoading = false, error = e.message)
            }
        }
    }

    fun eliminarSesion(sessionId: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(eliminando = true, errorEliminando = null, mensajeExito = null)
            try {
                val resp = authApi.deleteSession(sessionId)
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(
                        eliminando = false,
                        mensajeExito = "Sesión eliminada",
                        sesiones = _uiState.value.sesiones.filter { it.sessionId != sessionId }
                    )
                } else {
                    _uiState.value = _uiState.value.copy(eliminando = false, errorEliminando = resp.errorMessage())
                }
            } catch (e: IOException) {
                _uiState.value = _uiState.value.copy(eliminando = false, errorEliminando = "Error de conexión")
            } catch (e: Exception) {
                Log.w("SesionesVM", "Error eliminando sesión", e)
                _uiState.value = _uiState.value.copy(eliminando = false, errorEliminando = e.message)
            }
        }
    }

    private fun verificarBackupCodes() {
        viewModelScope.launch {
            try {
                val resp = passwordRecoveryApi.tieneBackupCodes()
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(
                        tieneBackupCodes = resp.body()?.data ?: false
                    )
                }
            } catch (e: Exception) {
                Log.w("SesionesVM", "Error verificando backup codes", e)
            }
        }
    }

    fun generarBackupCodes() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(generandoCodes = true, errorCodes = null, backupCodes = null)
            try {
                val resp = passwordRecoveryApi.generarBackupCodes()
                if (resp.isSuccessful) {
                    val body = resp.body()
                    _uiState.value = _uiState.value.copy(
                        generandoCodes = false,
                        backupCodes = body?.data?.codes ?: emptyList(),
                        tieneBackupCodes = true
                    )
                } else {
                    _uiState.value = _uiState.value.copy(generandoCodes = false, errorCodes = "Error generando códigos")
                }
            } catch (e: IOException) {
                _uiState.value = _uiState.value.copy(generandoCodes = false, errorCodes = "Error de conexión")
            } catch (e: Exception) {
                Log.w("SesionesVM", "Error generando backup codes", e)
                _uiState.value = _uiState.value.copy(generandoCodes = false, errorCodes = e.message)
            }
        }
    }

    fun limpiarMensajes() {
        _uiState.value = _uiState.value.copy(mensajeExito = null, errorEliminando = null, errorCodes = null)
    }

    fun ocultarBackupCodes() {
        _uiState.value = _uiState.value.copy(backupCodes = null)
    }
}
