package com.aulafelis.app.ui.permisosgestion

import androidx.compose.runtime.Stable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aulafelis.app.core.logging.Log
import com.aulafelis.app.data.network.api.PermisosGestionApi
import com.aulafelis.app.data.network.dto.permisos.*
import com.aulafelis.app.data.network.extensions.errorMessage
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

@Stable
data class PermisosGestionUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val tabIndex: Int = 0,
    // Catalog
    val catalog: List<CapabilityCatalogDto> = emptyList(),
    // Roles tab
    val matrix: List<RolCapabilityMatrixRowDto> = emptyList(),
    val filtradosRol: List<RolCapabilityMatrixRowDto> = emptyList(),
    // Usuarios tab
    val usuarioOverview: UsuarioCapabilityOverviewDto? = null,
    // Dialog state
    val dialogAbierto: Boolean = false,
    val editandoRolId: Int? = null,
    val editandoUsuarioEntityId: Int? = null,
    val editandoUsuarioRolId: Int? = null,
    val guardando: Boolean = false,
    val errorGuardado: String? = null,
    // Buscar usuario
    val busquedaUsuarios: List<UsuarioBusquedaDto> = emptyList(),
    val buscandoUsuarios: Boolean = false,
    val mensajeExito: String? = null
)

@OptIn(FlowPreview::class)
class PermisosGestionViewModel(
    private val api: PermisosGestionApi
) : ViewModel() {

    private val _uiState = MutableStateFlow(PermisosGestionUiState(isLoading = true))
    val uiState: StateFlow<PermisosGestionUiState> = _uiState.asStateFlow()

    private val _busqueda = MutableStateFlow("")
    val busqueda: StateFlow<String> = _busqueda.asStateFlow()

    init {
        cargar()
        viewModelScope.launch {
            combine(
                _busqueda.debounce(300),
                _uiState.map { it.matrix }.distinctUntilChanged()
            ) { query, matrix ->
                if (query.isBlank()) matrix
                else matrix.filter { it.rolNombre.contains(query, ignoreCase = true) }
            }.collect { filtrados ->
                _uiState.value = _uiState.value.copy(filtradosRol = filtrados)
            }
        }
    }

    fun buscar(query: String) { _busqueda.value = query }
    fun cambiarTab(index: Int) { _uiState.value = _uiState.value.copy(tabIndex = index) }

    fun cargar() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val catalogResp = api.getCatalog()
                val matrixResp = api.getRolMatrix()
                if (catalogResp.isSuccessful && matrixResp.isSuccessful) {
                    val catalog = catalogResp.body()?.data ?: emptyList()
                    val matrix = matrixResp.body()?.data ?: emptyList()
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        catalog = catalog,
                        matrix = matrix,
                        filtradosRol = matrix
                    )
                } else {
                    val msg = if (!catalogResp.isSuccessful) catalogResp.errorMessage() else matrixResp.errorMessage()
                    _uiState.value = _uiState.value.copy(isLoading = false, error = msg)
                }
            } catch (e: Exception) {
                Log.w("PermisosGestionVM", "Error cargando capabilities", e)
                _uiState.value = _uiState.value.copy(isLoading = false, error = e.message ?: "Error de conexión")
            }
        }
    }

    // --- Roles ---

    fun abrirDialogEditarRol(rolId: Int) {
        _uiState.value = _uiState.value.copy(
            dialogAbierto = true, editandoRolId = rolId,
            editandoUsuarioEntityId = null, editandoUsuarioRolId = null, errorGuardado = null
        )
    }

    fun cerrarDialog() {
        _uiState.value = _uiState.value.copy(
            dialogAbierto = false, editandoRolId = null,
            editandoUsuarioEntityId = null, editandoUsuarioRolId = null,
            errorGuardado = null, busquedaUsuarios = emptyList(), usuarioOverview = null
        )
    }

    fun guardarCapabilitiesRol(rolId: Int, capabilityIds: List<Int>) {
        _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null)
        viewModelScope.launch {
            try {
                val resp = api.setRolCapabilities(rolId, SetRolCapabilitiesRequest(capabilityIds))
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(
                        guardando = false, dialogAbierto = false, editandoRolId = null,
                        mensajeExito = "Capabilities del rol actualizadas"
                    )
                    cargar()
                } else {
                    _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("PermisosGestionVM", "Error guardando capabilities rol", e)
                _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = e.message ?: "Error")
            }
        }
    }

    // --- Usuarios ---

    fun cargarUsuarioOverview(entityId: Int, rolId: Int) {
        _uiState.value = _uiState.value.copy(
            dialogAbierto = true, editandoUsuarioEntityId = entityId, editandoUsuarioRolId = rolId,
            editandoRolId = null, errorGuardado = null, usuarioOverview = null
        )
        viewModelScope.launch {
            try {
                val resp = api.getUsuarioOverview(entityId, rolId)
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(usuarioOverview = resp.body()?.data)
                } else {
                    _uiState.value = _uiState.value.copy(errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("PermisosGestionVM", "Error cargando overview usuario", e)
                _uiState.value = _uiState.value.copy(errorGuardado = e.message ?: "Error")
            }
        }
    }

    fun guardarOverridesUsuario(entityId: Int, rolId: Int, grants: List<Int>, denies: List<Int>) {
        _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null)
        viewModelScope.launch {
            try {
                val resp = api.setUsuarioOverrides(entityId, rolId, SetUsuarioCapabilitiesRequest(grants, denies))
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(
                        guardando = false, dialogAbierto = false,
                        editandoUsuarioEntityId = null, editandoUsuarioRolId = null,
                        usuarioOverview = null,
                        mensajeExito = "Overrides del usuario actualizados"
                    )
                    cargar()
                } else {
                    _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("PermisosGestionVM", "Error guardando overrides usuario", e)
                _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = e.message ?: "Error")
            }
        }
    }

    fun buscarUsuarios(termino: String, rol: String?) {
        if (termino.length < 2) return
        _uiState.value = _uiState.value.copy(buscandoUsuarios = true)
        viewModelScope.launch {
            try {
                val resp = api.buscarUsuarios(termino, rol)
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(
                        buscandoUsuarios = false,
                        busquedaUsuarios = resp.body()?.usuarios ?: emptyList()
                    )
                } else {
                    _uiState.value = _uiState.value.copy(buscandoUsuarios = false)
                }
            } catch (e: Exception) {
                Log.w("PermisosGestionVM", "Error buscando usuarios", e)
                _uiState.value = _uiState.value.copy(buscandoUsuarios = false)
            }
        }
    }

    fun limpiarMensajeExito() { _uiState.value = _uiState.value.copy(mensajeExito = null) }
}
