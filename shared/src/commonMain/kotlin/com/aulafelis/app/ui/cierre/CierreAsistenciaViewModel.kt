package com.aulafelis.app.ui.cierre

import kotlinx.io.IOException
import androidx.compose.runtime.Stable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aulafelis.app.core.logging.Log
import com.aulafelis.app.core.session.Sesion
import com.aulafelis.app.data.network.api.CierreAsistenciaApi
import com.aulafelis.app.data.network.dto.asistencia.CierreMensualListaDto
import com.aulafelis.app.data.network.dto.asistencia.CrearCierreMensualDto
import com.aulafelis.app.data.network.dto.asistencia.RegistroManualDto
import com.aulafelis.app.data.network.dto.asistencia.RevertirCierreMensualDto
import com.aulafelis.app.data.network.extensions.errorMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import com.aulafelis.app.core.util.DateFormatters

@Stable
data class CierreAsistenciaUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val cierres: List<CierreMensualListaDto> = emptyList(),
    val anioSeleccionado: Int = DateFormatters.hoyLocal().year,
    val sedeId: Int = -1,
    // Crear cierre
    val guardando: Boolean = false,
    val errorGuardado: String? = null,
    val mensajeExito: String? = null,
    // Registro manual
    val registrando: Boolean = false,
    val errorRegistro: String? = null,
    val mensajeRegistro: String? = null
)

class CierreAsistenciaViewModel(
    private val api: CierreAsistenciaApi,
    private val sesion: Sesion
) : ViewModel() {

    private val _uiState = MutableStateFlow(CierreAsistenciaUiState())
    val uiState: StateFlow<CierreAsistenciaUiState> = _uiState.asStateFlow()

    init {
        val sedeId = sesion.getSedeId()
        _uiState.value = _uiState.value.copy(sedeId = sedeId)
        cargarCierres()
    }

    fun cargarCierres() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val state = _uiState.value
                val resp = api.listarCierres(sedeId = state.sedeId, anio = state.anioSeleccionado)
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        cierres = resp.body()?.data ?: emptyList()
                    )
                } else {
                    _uiState.value = _uiState.value.copy(isLoading = false, error = resp.errorMessage())
                }
            } catch (e: IOException) {
                _uiState.value = _uiState.value.copy(isLoading = false, error = "Error de conexión")
            } catch (e: Exception) {
                Log.w("CierreAsistenciaVM", "Error cargando cierres", e)
                _uiState.value = _uiState.value.copy(isLoading = false, error = e.message)
            }
        }
    }

    fun cambiarAnio(anio: Int) {
        _uiState.value = _uiState.value.copy(anioSeleccionado = anio)
        cargarCierres()
    }

    fun crearCierre(mes: Int, observacion: String?) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null, mensajeExito = null)
            try {
                val state = _uiState.value
                val resp = api.crearCierre(
                    CrearCierreMensualDto(
                        sedeId = state.sedeId,
                        anio = state.anioSeleccionado,
                        mes = mes,
                        observacion = observacion?.takeIf { it.isNotBlank() }
                    )
                )
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(guardando = false, mensajeExito = "Mes cerrado exitosamente")
                    cargarCierres()
                } else {
                    _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = resp.errorMessage())
                }
            } catch (e: IOException) {
                _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = "Error de conexión")
            } catch (e: Exception) {
                Log.w("CierreAsistenciaVM", "Error creando cierre", e)
                _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = e.message)
            }
        }
    }

    fun revertirCierre(cierreId: Int, observacion: String, rowVersion: String?) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null, mensajeExito = null)
            try {
                val resp = api.revertirCierre(
                    cierreId,
                    RevertirCierreMensualDto(observacion = observacion, rowVersion = rowVersion)
                )
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(guardando = false, mensajeExito = "Cierre revertido")
                    cargarCierres()
                } else {
                    _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = resp.errorMessage())
                }
            } catch (e: IOException) {
                _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = "Error de conexión")
            } catch (e: Exception) {
                Log.w("CierreAsistenciaVM", "Error revirtiendo cierre", e)
                _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = e.message)
            }
        }
    }

    fun registrarManual(dni: String, fecha: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(registrando = true, errorRegistro = null, mensajeRegistro = null)
            try {
                val resp = api.registrarManual(RegistroManualDto(dni = dni, fecha = fecha))
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(
                        registrando = false,
                        mensajeRegistro = resp.body()?.message ?: "Asistencia registrada"
                    )
                } else {
                    _uiState.value = _uiState.value.copy(registrando = false, errorRegistro = resp.errorMessage())
                }
            } catch (e: IOException) {
                _uiState.value = _uiState.value.copy(registrando = false, errorRegistro = "Error de conexión")
            } catch (e: Exception) {
                Log.w("CierreAsistenciaVM", "Error registrando asistencia manual", e)
                _uiState.value = _uiState.value.copy(registrando = false, errorRegistro = e.message)
            }
        }
    }

    fun limpiarMensajes() {
        _uiState.value = _uiState.value.copy(
            mensajeExito = null, errorGuardado = null,
            mensajeRegistro = null, errorRegistro = null
        )
    }
}
