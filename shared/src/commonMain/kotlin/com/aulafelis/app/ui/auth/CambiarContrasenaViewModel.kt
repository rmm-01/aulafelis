package com.aulafelis.app.ui.auth

import com.aulafelis.app.domain.model.PoliticaContrasena
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aulafelis.app.core.session.MotivoCierreSesion
import com.aulafelis.app.core.session.SessionManager
import com.aulafelis.app.domain.repository.AuthRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import androidx.compose.runtime.Stable

@Stable
data class CambiarContrasenaUiState(
    val guardando: Boolean = false,
    val error: String? = null,
    val exito: Boolean = false
)

class CambiarContrasenaViewModel(
    private val authRepository: AuthRepository,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(CambiarContrasenaUiState())
    val uiState: StateFlow<CambiarContrasenaUiState> = _uiState.asStateFlow()

    fun cambiarContrasena(contrasenaActual: String, nuevaContrasena: String, confirmar: String) {
        if (contrasenaActual.isBlank()) {
            _uiState.value = CambiarContrasenaUiState(error = "Ingresa tu contraseña actual")
            return
        }
        PoliticaContrasena.validar(nuevaContrasena)?.let {
            _uiState.value = CambiarContrasenaUiState(error = it)
            return
        }
        if (nuevaContrasena != confirmar) {
            _uiState.value = CambiarContrasenaUiState(error = "Las contraseñas no coinciden")
            return
        }
        _uiState.value = CambiarContrasenaUiState(guardando = true)
        viewModelScope.launch {
            val result = authRepository.cambiarContrasena(contrasenaActual, nuevaContrasena)
            result.fold(
                onSuccess = {
                    // El backend revoca todos los refresh tokens al cambiar contraseña
                    // (sesión actual incluida) y no reemite tokens para clientes Bearer.
                    // Forzamos logout en vez de esperar a que el próximo refresh falle
                    // silenciosamente; el delay deja ver la tarjeta de éxito (mismo
                    // tiempo que CambiarContrasenaScreen espera antes de onBack()).
                    _uiState.value = CambiarContrasenaUiState(exito = true)
                    delay(2_000)
                    sessionManager.onSessionExpired(MotivoCierreSesion.CONTRASENA_CAMBIADA)
                },
                onFailure = {
                    _uiState.value = CambiarContrasenaUiState(error = it.message)
                }
            )
        }
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }
}
