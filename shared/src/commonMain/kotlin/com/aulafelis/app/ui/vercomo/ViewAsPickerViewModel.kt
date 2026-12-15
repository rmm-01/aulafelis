package com.aulafelis.app.ui.vercomo

import androidx.compose.runtime.Stable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aulafelis.app.core.logging.Log
import com.aulafelis.app.domain.model.ViewAsIdentity
import com.aulafelis.app.core.session.ViewAsSessionHolder
import com.aulafelis.app.data.network.api.UsuariosApi
import com.aulafelis.app.data.network.dto.usuarios.ViewAsSujetoDto
import com.aulafelis.app.data.network.extensions.errorMessage
import com.aulafelis.app.domain.model.Rol
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

@Stable
data class ViewAsPickerUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val rolSeleccionado: String = Rol.PROFESOR,
    val usuarios: List<ViewAsSujetoDto> = emptyList(),
    val iniciado: Boolean = false
)

/**
 * Elige a quién impersonar. Busca en `GET api/view-as/sujetos` (gateado por
 * USUARIOS_API_IMPERSONATE, la misma capability del ítem de menú) y no en `sistema/usuarios`, que
 * exige USUARIOS_API_MANAGE: con eso un rol que puede impersonar pero no gestionar usuarios veía
 * un 403 al abrir el selector. La búsqueda es del lado del servidor, con debounce.
 */
@OptIn(FlowPreview::class)
class ViewAsPickerViewModel(
    private val usuariosApi: UsuariosApi,
    private val viewAsSessionHolder: ViewAsSessionHolder
) : ViewModel() {

    private val _uiState = MutableStateFlow(ViewAsPickerUiState())
    val uiState: StateFlow<ViewAsPickerUiState> = _uiState.asStateFlow()

    val busqueda = MutableStateFlow("")

    init {
        viewModelScope.launch {
            busqueda.debounce(300).distinctUntilChanged().drop(1).collect { buscar() }
        }
        cambiarRol(Rol.PROFESOR)
    }

    fun cambiarRol(rol: String) {
        _uiState.value = _uiState.value.copy(rolSeleccionado = rol)
        buscar()
    }

    private fun buscar() {
        val rol = _uiState.value.rolSeleccionado
        val termino = busqueda.value.trim().takeIf { it.isNotEmpty() }
        _uiState.value = _uiState.value.copy(isLoading = true, error = null)
        viewModelScope.launch {
            try {
                val resp = usuariosApi.buscarSujetosViewAs(rol, termino)
                // Una respuesta vieja (rol cambiado mientras viajaba) no pisa la lista actual.
                if (_uiState.value.rolSeleccionado != rol) return@launch
                _uiState.value = if (resp.isSuccessful) {
                    _uiState.value.copy(isLoading = false, usuarios = resp.body()?.data?.usuarios.orEmpty())
                } else {
                    _uiState.value.copy(isLoading = false, error = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("ViewAsPickerVM", "Error buscando sujetos para ver como", e)
                _uiState.value = _uiState.value.copy(isLoading = false, error = e.message)
            }
        }
    }

    fun reintentar() = buscar()

    fun iniciarComo(sujeto: ViewAsSujetoDto) {
        viewModelScope.launch {
            viewAsSessionHolder.iniciar(ViewAsIdentity(sujeto.id.toInt(), sujeto.rol, sujeto.nombreCompleto))
            _uiState.value = _uiState.value.copy(iniciado = true)
        }
    }
}
