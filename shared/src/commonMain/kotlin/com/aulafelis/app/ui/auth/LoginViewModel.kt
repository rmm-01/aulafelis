package com.aulafelis.app.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aulafelis.app.core.logging.Log
import com.aulafelis.app.core.session.SessionManager
import com.aulafelis.app.domain.model.AuthResult
import com.aulafelis.app.domain.repository.AuthRepository
import com.aulafelis.app.domain.repository.PermisosRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import androidx.compose.runtime.Stable
import com.aulafelis.app.domain.model.Rol
import com.aulafelis.app.domain.repository.RolRepository

@Stable
data class LoginUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val isSuccess: Boolean = false,
    /** Motivo por el que la sesión anterior se cerró sola (expiración), si aplica. */
    val aviso: String? = null
)

val ROLES = Rol.TODOS

class LoginViewModel(
    private val authRepository: AuthRepository,
    private val permisosRepository: PermisosRepository,
    private val rolRepository: RolRepository,
    private val sessionManager: SessionManager
) : ViewModel() {

    // Se consume una sola vez: si el usuario rota la pantalla no vuelve a aparecer.
    private val _uiState = MutableStateFlow(LoginUiState(aviso = sessionManager.consumirAviso()))
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun login(dni: String, contrasena: String, rol: String) {
        if (dni.isBlank() || contrasena.isBlank()) {
            _uiState.value = _uiState.value.copy(error = "Completa todos los campos")
            return
        }
        viewModelScope.launch {
            _uiState.value = LoginUiState(isLoading = true)
            when (val result = authRepository.login(dni, contrasena, rol)) {
                is AuthResult.Success -> {
                    // Rearma la detección de expiración: sin esto el cierre de sesión
                    // solo se notificaría una vez por proceso.
                    sessionManager.onSesionIniciada()
                    try {
                        permisosRepository.cargarYCachear()
                    } catch (e: Exception) {
                        Log.w("LoginVM", "Permisos falló post-login, Home reintentará", e)
                    }
                    try {
                        rolRepository.cargarRoles()
                    } catch (e: Exception) {
                        Log.w("LoginVM", "Roles falló post-login, usando fallback", e)
                    }
                    _uiState.value = LoginUiState(isSuccess = true)
                }
                is AuthResult.Error -> {
                    _uiState.value = LoginUiState(error = result.mensaje)
                }
            }
        }
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }

    fun clearAviso() {
        _uiState.value = _uiState.value.copy(aviso = null)
    }
}
