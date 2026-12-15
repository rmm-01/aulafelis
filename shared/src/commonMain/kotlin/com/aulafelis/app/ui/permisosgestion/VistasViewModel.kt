package com.aulafelis.app.ui.permisosgestion

import androidx.compose.runtime.Stable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aulafelis.app.core.logging.Log
import com.aulafelis.app.data.network.api.CapabilitiesCatalogApi
import com.aulafelis.app.data.network.dto.permisos.CapabilityCatalogDto
import com.aulafelis.app.data.network.dto.permisos.CreateCapabilityRequest
import com.aulafelis.app.data.network.dto.permisos.UpdateCapabilityRequest
import com.aulafelis.app.data.network.extensions.errorMessage
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

@Stable
data class VistasUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val capabilities: List<CapabilityCatalogDto> = emptyList(),
    val filtradas: List<CapabilityCatalogDto> = emptyList(),
    val modulos: List<String> = emptyList(),
    val dialogAbierto: Boolean = false,
    val editando: CapabilityCatalogDto? = null,
    val guardando: Boolean = false,
    val errorGuardado: String? = null,
    val operandoId: Int? = null,
    val mensajeExito: String? = null
)

@OptIn(FlowPreview::class)
class VistasViewModel(
    private val api: CapabilitiesCatalogApi
) : ViewModel() {

    private val _uiState = MutableStateFlow(VistasUiState(isLoading = true))
    val uiState: StateFlow<VistasUiState> = _uiState.asStateFlow()

    private val _busqueda = MutableStateFlow("")
    val busqueda: StateFlow<String> = _busqueda.asStateFlow()

    init {
        cargar()
        viewModelScope.launch {
            combine(_busqueda.debounce(300), _uiState.map { it.capabilities }.distinctUntilChanged()) { query, lista ->
                if (query.isBlank()) lista
                else lista.filter {
                    it.codigo.contains(query, ignoreCase = true) ||
                    it.nombre.contains(query, ignoreCase = true) ||
                    it.modulo.contains(query, ignoreCase = true)
                }
            }.collect { filtradas ->
                _uiState.value = _uiState.value.copy(filtradas = filtradas)
            }
        }
    }

    fun buscar(query: String) { _busqueda.value = query }

    fun cargar() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val resp = api.listar()
                if (resp.isSuccessful) {
                    val lista = resp.body()?.data ?: emptyList()
                    val modulos = lista.map { it.modulo }.distinct().sorted()
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        capabilities = lista,
                        filtradas = lista,
                        modulos = modulos
                    )
                } else {
                    _uiState.value = _uiState.value.copy(isLoading = false, error = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("CapabilitiesVM", "Error cargando capabilities", e)
                _uiState.value = _uiState.value.copy(isLoading = false, error = e.message ?: "Error de conexión")
            }
        }
    }

    fun abrirDialogCrear() {
        _uiState.value = _uiState.value.copy(dialogAbierto = true, editando = null, errorGuardado = null)
    }

    fun abrirDialogEditar(cap: CapabilityCatalogDto) {
        _uiState.value = _uiState.value.copy(dialogAbierto = true, editando = cap, errorGuardado = null)
    }

    fun cerrarDialog() {
        _uiState.value = _uiState.value.copy(dialogAbierto = false, editando = null, errorGuardado = null)
    }

    fun guardar(codigo: String, nombre: String, modulo: String, descripcion: String?) {
        if (codigo.isBlank()) {
            _uiState.value = _uiState.value.copy(errorGuardado = "El código es obligatorio")
            return
        }
        if (nombre.isBlank()) {
            _uiState.value = _uiState.value.copy(errorGuardado = "El nombre es obligatorio")
            return
        }
        if (modulo.isBlank()) {
            _uiState.value = _uiState.value.copy(errorGuardado = "El módulo es obligatorio")
            return
        }
        _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null)
        viewModelScope.launch {
            try {
                val editando = _uiState.value.editando
                val resp = if (editando != null) {
                    api.actualizar(editando.id, UpdateCapabilityRequest(
                        nombre = nombre, modulo = modulo,
                        descripcion = descripcion?.ifBlank { null }
                    ))
                } else {
                    api.crear(CreateCapabilityRequest(
                        codigo = codigo, nombre = nombre, modulo = modulo,
                        descripcion = descripcion?.ifBlank { null }
                    ))
                }
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(
                        guardando = false, dialogAbierto = false, editando = null,
                        mensajeExito = if (editando != null) "Capability actualizada" else "Capability creada"
                    )
                    cargar()
                } else {
                    _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("CapabilitiesVM", "Error guardando capability", e)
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
                        operandoId = null,
                        capabilities = _uiState.value.capabilities.filter { it.id != id },
                        filtradas = _uiState.value.filtradas.filter { it.id != id },
                        mensajeExito = "Capability eliminada"
                    )
                } else {
                    _uiState.value = _uiState.value.copy(operandoId = null, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("CapabilitiesVM", "Error eliminando capability", e)
                _uiState.value = _uiState.value.copy(operandoId = null, errorGuardado = e.message ?: "Error")
            }
        }
    }

    fun limpiarMensajeExito() {
        _uiState.value = _uiState.value.copy(mensajeExito = null)
    }

    fun limpiarErrorGuardado() {
        _uiState.value = _uiState.value.copy(errorGuardado = null)
    }
}
