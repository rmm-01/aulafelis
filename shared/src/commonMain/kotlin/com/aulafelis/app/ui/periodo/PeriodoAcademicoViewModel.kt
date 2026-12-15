package com.aulafelis.app.ui.periodo

import androidx.compose.runtime.Stable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aulafelis.app.core.logging.Log
import com.aulafelis.app.core.session.Sesion
import com.aulafelis.app.data.network.api.PeriodoAcademicoApi
import com.aulafelis.app.data.network.dto.configuracion.CerrarPeriodoResultDto
import com.aulafelis.app.data.network.dto.configuracion.CrearPeriodoRequest
import com.aulafelis.app.data.network.dto.configuracion.PeriodoAcademicoDto
import com.aulafelis.app.data.network.extensions.errorMessage
import com.aulafelis.app.domain.model.Rol
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import com.aulafelis.app.core.util.DateFormatters

@Stable
data class PeriodoAcademicoUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val periodos: List<PeriodoAcademicoDto> = emptyList(),
    val anioSeleccionado: Int = DateFormatters.hoyLocal().year,
    val dialogAbierto: Boolean = false,
    val guardando: Boolean = false,
    val errorGuardado: String? = null,
    val resultadoCierre: CerrarPeriodoResultDto? = null,
    val mensajeExito: String? = null
)

class PeriodoAcademicoViewModel(
    private val api: PeriodoAcademicoApi,
    private val sesion: Sesion
) : ViewModel() {

    private val _uiState = MutableStateFlow(PeriodoAcademicoUiState(isLoading = true))
    val uiState: StateFlow<PeriodoAcademicoUiState> = _uiState.asStateFlow()

    val puedeCrear: Boolean get() = sesion.getRol() in Rol.ADMINISTRATIVOS
    val puedeCerrar: Boolean get() = sesion.getRol() == Rol.DIRECTOR

    init { cargar() }

    fun cargar() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val resp = api.listarPorAnio(_uiState.value.anioSeleccionado)
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        periodos = resp.body()?.data ?: emptyList()
                    )
                } else {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = resp.errorMessage()
                    )
                }
            } catch (e: Exception) {
                Log.w("PeriodoVM", "Error cargando períodos", e)
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message ?: "Error de conexión"
                )
            }
        }
    }

    fun cambiarAnio(anio: Int) {
        _uiState.value = _uiState.value.copy(anioSeleccionado = anio)
        cargar()
    }

    fun abrirDialogCrear() {
        _uiState.value = _uiState.value.copy(dialogAbierto = true, errorGuardado = null)
    }

    fun cerrarDialog() {
        _uiState.value = _uiState.value.copy(dialogAbierto = false, errorGuardado = null)
    }

    fun crearPeriodo(nombre: String, nivel: String, orden: Int, fechaInicio: String?, fechaFin: String?) {
        if (nombre.isBlank()) {
            _uiState.value = _uiState.value.copy(errorGuardado = "El nombre es obligatorio")
            return
        }
        if (nivel.isBlank()) {
            _uiState.value = _uiState.value.copy(errorGuardado = "El nivel es obligatorio")
            return
        }
        _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null)
        viewModelScope.launch {
            try {
                val resp = api.crear(
                    CrearPeriodoRequest(
                        nombre = nombre.trim(),
                        nivel = nivel,
                        anio = _uiState.value.anioSeleccionado,
                        orden = orden,
                        fechaInicio = fechaInicio,
                        fechaFin = fechaFin
                    )
                )
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(guardando = false, dialogAbierto = false, mensajeExito = "Período creado correctamente")
                    cargar()
                } else {
                    _uiState.value = _uiState.value.copy(
                        guardando = false,
                        errorGuardado = resp.errorMessage()
                    )
                }
            } catch (e: Exception) {
                Log.w("PeriodoVM", "Error creando período", e)
                _uiState.value = _uiState.value.copy(
                    guardando = false,
                    errorGuardado = e.message ?: "Error"
                )
            }
        }
    }

    fun cerrarPeriodo(id: Int) {
        _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null)
        viewModelScope.launch {
            try {
                val resp = api.cerrar(id)
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(
                        guardando = false,
                        resultadoCierre = resp.body()?.data
                    )
                    cargar()
                } else {
                    _uiState.value = _uiState.value.copy(
                        guardando = false,
                        errorGuardado = resp.errorMessage()
                    )
                }
            } catch (e: Exception) {
                Log.w("PeriodoVM", "Error cerrando período", e)
                _uiState.value = _uiState.value.copy(
                    guardando = false,
                    errorGuardado = e.message ?: "Error"
                )
            }
        }
    }

    fun descartarResultadoCierre() {
        _uiState.value = _uiState.value.copy(resultadoCierre = null)
    }

    fun limpiarMensajeExito() {
        _uiState.value = _uiState.value.copy(mensajeExito = null)
    }

    fun limpiarErrorGuardado() {
        _uiState.value = _uiState.value.copy(errorGuardado = null)
    }
}
