package com.aulafelis.app.ui.explicaciones

import androidx.compose.runtime.Stable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aulafelis.app.core.logging.Log
import com.aulafelis.app.data.network.api.CapabilitiesCatalogApi
import com.aulafelis.app.data.network.api.ExplicacionAdminApi
import com.aulafelis.app.data.network.api.RolesApi
import com.aulafelis.app.data.network.dto.explicaciones.ActualizarExplicacionRequest
import com.aulafelis.app.data.network.dto.explicaciones.CrearExplicacionRequest
import com.aulafelis.app.data.network.dto.explicaciones.ExplicacionAdminDto
import com.aulafelis.app.data.network.dto.permisos.CapabilityCatalogDto
import com.aulafelis.app.data.network.dto.roles.RolDto
import com.aulafelis.app.data.network.extensions.errorMessage
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

@Stable
data class ExplicacionesAdminUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val todas: List<ExplicacionAdminDto> = emptyList(),
    val roles: List<RolDto> = emptyList(),
    val capabilities: List<CapabilityCatalogDto> = emptyList(),
    val dialogAbierto: Boolean = false,
    val editando: ExplicacionAdminDto? = null,
    val guardando: Boolean = false,
    val errorGuardado: String? = null,
    val operandoId: Int? = null,
    val mensajeExito: String? = null
)

@OptIn(FlowPreview::class)
class ExplicacionesAdminViewModel(
    private val api: ExplicacionAdminApi,
    private val rolesApi: RolesApi,
    private val capabilitiesApi: CapabilitiesCatalogApi
) : ViewModel() {

    private val _uiState = MutableStateFlow(ExplicacionesAdminUiState(isLoading = true))
    val uiState: StateFlow<ExplicacionesAdminUiState> = _uiState.asStateFlow()

    val busqueda = MutableStateFlow("")

    val listaFiltrada: StateFlow<List<ExplicacionAdminDto>> = combine(
        uiState.map { it.todas },
        busqueda.debounce(300)
    ) { todas, busq ->
        todas.filter { e ->
            busq.isBlank() ||
                e.ancla.contains(busq, ignoreCase = true) ||
                e.texto.contains(busq, ignoreCase = true)
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    init { cargar() }

    fun cargar() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val rolesResp = try { rolesApi.getRoles() } catch (e: Exception) {
                    Log.w("ExplicacionesAdminVM", "Error cargando roles", e); null
                }
                val roles = if (rolesResp?.isSuccessful == true) rolesResp.body()?.data ?: emptyList() else emptyList()

                val capsResp = try { capabilitiesApi.listar() } catch (e: Exception) {
                    Log.w("ExplicacionesAdminVM", "Error cargando capabilities", e); null
                }
                val caps = if (capsResp?.isSuccessful == true) capsResp.body()?.data ?: emptyList() else emptyList()

                val resp = api.listar()
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        todas = resp.body()?.data ?: emptyList(),
                        roles = roles,
                        capabilities = caps
                    )
                } else {
                    _uiState.value = _uiState.value.copy(isLoading = false, error = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("ExplicacionesAdminVM", "Error cargando explicaciones", e)
                _uiState.value = _uiState.value.copy(isLoading = false, error = e.message ?: "Error de conexión")
            }
        }
    }

    fun abrirDialogCrear() {
        _uiState.value = _uiState.value.copy(dialogAbierto = true, editando = null, errorGuardado = null)
    }

    fun abrirDialogEditar(explicacion: ExplicacionAdminDto) {
        _uiState.value = _uiState.value.copy(dialogAbierto = true, editando = explicacion, errorGuardado = null)
    }

    fun cerrarDialog() {
        _uiState.value = _uiState.value.copy(dialogAbierto = false, editando = null, errorGuardado = null)
    }

    fun guardar(ancla: String, rolId: Int?, texto: String, capabilityId: Int?) {
        if (ancla.isBlank()) {
            _uiState.value = _uiState.value.copy(errorGuardado = "El ancla es obligatoria")
            return
        }
        if (texto.isBlank()) {
            _uiState.value = _uiState.value.copy(errorGuardado = "El texto es obligatorio")
            return
        }

        val editando = _uiState.value.editando
        _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null)

        viewModelScope.launch {
            try {
                val resp = if (editando == null) {
                    api.crear(CrearExplicacionRequest(ancla = ancla.trim(), rolId = rolId, texto = texto.trim(), capabilityId = capabilityId))
                } else {
                    api.actualizar(
                        editando.id,
                        ActualizarExplicacionRequest(
                            ancla = ancla.trim(),
                            rolId = rolId,
                            texto = texto.trim(),
                            capabilityId = capabilityId,
                            rowVersion = editando.rowVersion
                        )
                    )
                }
                if (resp.isSuccessful) {
                    val msg = if (editando == null) "Explicación creada" else "Explicación actualizada"
                    _uiState.value = _uiState.value.copy(guardando = false, dialogAbierto = false, editando = null, mensajeExito = msg)
                    cargar()
                } else {
                    _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("ExplicacionesAdminVM", "Error guardando explicación", e)
                _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = e.message ?: "Error")
            }
        }
    }

    fun eliminar(id: Int) {
        if (_uiState.value.operandoId == id) return
        _uiState.value = _uiState.value.copy(operandoId = id)
        viewModelScope.launch {
            try {
                val resp = api.eliminar(id)
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(
                        todas = _uiState.value.todas.filter { it.id != id },
                        operandoId = null,
                        mensajeExito = "Explicación eliminada"
                    )
                } else {
                    _uiState.value = _uiState.value.copy(operandoId = null, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("ExplicacionesAdminVM", "Error eliminando explicación", e)
                _uiState.value = _uiState.value.copy(operandoId = null, errorGuardado = e.message ?: "Error")
            }
        }
    }

    fun limpiarErrorGuardado() {
        _uiState.value = _uiState.value.copy(errorGuardado = null)
    }

    fun limpiarMensajeExito() {
        _uiState.value = _uiState.value.copy(mensajeExito = null)
    }
}
