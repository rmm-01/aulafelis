package com.aulafelis.app.ui.notificaciones

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aulafelis.app.data.network.dto.notificaciones.NotificacionActivaDto
import com.aulafelis.app.data.repository.NotificacionOfflineRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import androidx.compose.runtime.Stable

@Stable
data class NotificacionesUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val notificaciones: List<NotificacionActivaDto> = emptyList(),
    val descartadas: Set<Int> = emptySet()
) {
    val visibles: List<NotificacionActivaDto>
        get() = notificaciones.filter { it.id !in descartadas }
}

class NotificacionesViewModel(
    private val repo: NotificacionOfflineRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(NotificacionesUiState(isLoading = true))
    val uiState: StateFlow<NotificacionesUiState> = _uiState.asStateFlow()

    init { cargar() }

    fun cargar() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            repo.getNotificaciones()
                .onSuccess { lista ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        notificaciones = lista
                    )
                }
                .onFailure { e ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = e.message ?: "Error de conexión"
                    )
                }
        }
    }

    fun descartar(id: Int) {
        _uiState.value = _uiState.value.copy(
            descartadas = _uiState.value.descartadas + id
        )
    }
}
