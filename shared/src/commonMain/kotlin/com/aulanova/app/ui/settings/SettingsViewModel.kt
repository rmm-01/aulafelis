package com.aulanova.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aulanova.app.core.InfoApp
import com.aulanova.app.core.session.Sesion
import com.aulanova.app.core.session.ViewAsSessionHolder
import com.aulanova.app.domain.repository.AuthRepository
import com.aulanova.app.domain.repository.PermisosRepository
import com.aulanova.app.domain.repository.RolRepository
import com.aulanova.app.ui.theme.ThemePreference
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUserInfo(
    val nombreCompleto: String,
    val rol: String,
    val dni: String,
    val versionApp: String
)

class SettingsViewModel(
    private val authRepository: AuthRepository,
    private val permisosRepository: PermisosRepository,
    private val rolRepository: RolRepository,
    private val sesion: Sesion,
    private val themePreference: ThemePreference,
    private val viewAsSessionHolder: ViewAsSessionHolder,
    private val infoApp: InfoApp
) : ViewModel() {

    val isDarkMode: StateFlow<Boolean> = themePreference.isDarkMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    private val _userInfo = MutableStateFlow(
        SettingsUserInfo(
            nombreCompleto = sesion.getNombre() ?: "",
            rol = sesion.getRol() ?: "",
            dni = sesion.getDni() ?: "",
            versionApp = infoApp.version
        )
    )
    val userInfo: StateFlow<SettingsUserInfo> = _userInfo.asStateFlow()

    val colorDinamico: StateFlow<Boolean> = themePreference.colorDinamico
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val colorDinamicoDisponible: Boolean = infoApp.colorDinamicoDisponible

    fun toggleColorDinamico() {
        viewModelScope.launch { themePreference.setColorDinamico(!colorDinamico.value) }
    }

    fun toggleDarkMode() {
        viewModelScope.launch {
            themePreference.setDarkMode(!isDarkMode.value)
        }
    }

    fun logout(onDone: () -> Unit) {
        viewModelScope.launch {
            permisosRepository.limpiar()
            rolRepository.limpiar()
            viewAsSessionHolder.salir()
            authRepository.logout()
            onDone()
        }
    }
}
