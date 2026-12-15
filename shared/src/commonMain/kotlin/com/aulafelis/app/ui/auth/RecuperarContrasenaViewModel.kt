package com.aulafelis.app.ui.auth

import com.aulafelis.app.data.network.extensions.errorMessage
import com.aulafelis.app.domain.model.PoliticaContrasena
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aulafelis.app.core.logging.Log
import com.aulafelis.app.data.network.api.PasswordRecoveryApi
import com.aulafelis.app.data.network.dto.auth.ResetearContrasenaRequest
import com.aulafelis.app.data.network.dto.auth.SolicitarOtpRequest
import com.aulafelis.app.data.network.dto.auth.VerificarOtpRequest
import com.aulafelis.app.data.network.dto.auth.VerificarOtpResponse
import com.aulafelis.app.data.network.dto.auth.UsarBackupCodeRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import androidx.compose.runtime.Stable

enum class RecuperarPaso { SOLICITAR_OTP, VERIFICAR_OTP, NUEVA_CONTRASENA, COMPLETADO }

@Stable
data class RecuperarUiState(
    val paso: RecuperarPaso = RecuperarPaso.SOLICITAR_OTP,
    val isLoading: Boolean = false,
    val error: String? = null,
    val emailEnmascarado: String? = null,
    val mensajeExito: String? = null
)

class RecuperarContrasenaViewModel(
    private val api: PasswordRecoveryApi
) : ViewModel() {

    private val _uiState = MutableStateFlow(RecuperarUiState())
    val uiState: StateFlow<RecuperarUiState> = _uiState.asStateFlow()

    private var dni: String = ""
    private var rol: String = ""
    private var resetToken: String = ""

    fun solicitarOtp(dni: String, rol: String) {
        if (dni.length != 8) {
            _uiState.value = _uiState.value.copy(error = "El DNI debe tener 8 dígitos")
            return
        }
        this.dni = dni
        this.rol = rol
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val response = api.solicitarOtp(SolicitarOtpRequest(dni, rol))
                if (response.isSuccessful) {
                    val body = response.body()
                    _uiState.value = RecuperarUiState(
                        paso = RecuperarPaso.VERIFICAR_OTP,
                        emailEnmascarado = body?.data?.emailEnmascarado
                    )
                } else {
                    val mensaje = response.errorMessage("Error al solicitar código")
                    _uiState.value = _uiState.value.copy(isLoading = false, error = mensaje)
                }
            } catch (e: Exception) {
                Log.w("RecuperarContrasenaVM", "Error solicitando OTP", e)
                _uiState.value = _uiState.value.copy(isLoading = false, error = "Error de conexión")
            }
        }
    }

    fun verificarOtp(otp: String) {
        if (otp.length != 6) {
            _uiState.value = _uiState.value.copy(error = "El código debe tener 6 dígitos")
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val response = api.verificarOtp(VerificarOtpRequest(dni, rol, otp))
                if (response.isSuccessful) {
                    aceptarResetToken(response.body()?.data, "Error al verificar código")
                } else {
                    val mensaje = response.errorMessage("Código incorrecto")
                    _uiState.value = _uiState.value.copy(isLoading = false, error = mensaje)
                }
            } catch (e: Exception) {
                Log.w("RecuperarContrasenaVM", "Error verificando OTP", e)
                _uiState.value = _uiState.value.copy(isLoading = false, error = "Error de conexión")
            }
        }
    }

    fun resetearContrasena(nueva: String, confirmar: String) {
        PoliticaContrasena.validar(nueva)?.let {
            _uiState.value = _uiState.value.copy(error = it)
            return
        }
        if (nueva != confirmar) {
            _uiState.value = _uiState.value.copy(error = "Las contraseñas no coinciden")
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val response = api.resetearContrasena(ResetearContrasenaRequest(resetToken, nueva))
                if (response.isSuccessful) {
                    _uiState.value = RecuperarUiState(
                        paso = RecuperarPaso.COMPLETADO,
                        mensajeExito = response.body()?.data?.mensaje?.ifBlank { null } ?: "Contraseña actualizada exitosamente"
                    )
                } else {
                    val mensaje = response.errorMessage("Error al cambiar contraseña")
                    _uiState.value = _uiState.value.copy(isLoading = false, error = mensaje)
                }
            } catch (e: Exception) {
                Log.w("RecuperarContrasenaVM", "Error reseteando contraseña", e)
                _uiState.value = _uiState.value.copy(isLoading = false, error = "Error de conexión")
            }
        }
    }

    /**
     * Alternativa al OTP cuando no hay acceso al correo: el backend canjea un código de respaldo
     * (generado en Sesiones) por el mismo resetToken que da `verificar-otp`.
     */
    fun usarCodigoRespaldo(dni: String, rol: String, codigo: String) {
        val limpio = codigo.trim()
        if (dni.length != 8) {
            _uiState.value = _uiState.value.copy(error = "El DNI debe tener 8 dígitos")
            return
        }
        if (limpio.isEmpty() || limpio.length > MAX_CODIGO_RESPALDO) {
            _uiState.value = _uiState.value.copy(error = "Código de respaldo inválido")
            return
        }
        this.dni = dni
        this.rol = rol
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val response = api.usarBackupCode(UsarBackupCodeRequest(dni, rol, limpio))
                if (response.isSuccessful) {
                    aceptarResetToken(response.body()?.data, "Código de respaldo inválido")
                } else {
                    _uiState.value = _uiState.value.copy(isLoading = false, error = response.errorMessage("Código de respaldo inválido"))
                }
            } catch (e: Exception) {
                Log.w("RecuperarContrasenaVM", "Error usando código de respaldo", e)
                _uiState.value = _uiState.value.copy(isLoading = false, error = "Error de conexión")
            }
        }
    }

    /** `verificar-otp` y `backup-code` responden 200 con `success = false` cuando el código no sirve. */
    private fun aceptarResetToken(data: VerificarOtpResponse?, siFalla: String) {
        val token = data?.resetToken
        if (data?.success == true && token != null) {
            resetToken = token
            _uiState.value = RecuperarUiState(paso = RecuperarPaso.NUEVA_CONTRASENA)
        } else {
            _uiState.value = _uiState.value.copy(isLoading = false, error = data?.mensaje?.ifBlank { null } ?: siFalla)
        }
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }

}

/** `UsarBackupCodeDto.Code` es `[StringLength(10)]` en el backend. */
const val MAX_CODIGO_RESPALDO = 10
