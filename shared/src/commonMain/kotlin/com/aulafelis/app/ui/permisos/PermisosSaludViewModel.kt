package com.aulafelis.app.ui.permisos

import com.aulafelis.app.core.archivos.ArchivoRef
import com.aulafelis.app.core.archivos.LectorArchivos
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aulafelis.app.core.logging.Log
import com.aulafelis.app.core.session.Sesion
import com.aulafelis.app.data.network.api.HorarioApi
import com.aulafelis.app.data.network.api.PermisosSaludApi
import com.aulafelis.app.data.network.dto.permisos.CrearPermisoSaludSalidaDto
import com.aulafelis.app.data.network.dto.permisos.ValidarFechasJustificacionDto
import com.aulafelis.app.data.network.dto.permisos.HealthPermissionSummaryDto
import com.aulafelis.app.data.network.dto.permisos.SalonParaSaludDto
import com.aulafelis.app.data.network.dto.permisos.StudentForHealthDto
import com.aulafelis.app.data.network.dto.permisos.SymptomDto
import com.aulafelis.app.domain.model.Rol
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import com.aulafelis.app.data.network.extensions.errorMessage
import androidx.compose.runtime.Stable

@Stable
data class PermisosSaludUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    // Selección de salón
    val salones: List<SalonParaSaludDto> = emptyList(),
    val salonSeleccionado: SalonParaSaludDto? = null,
    // Datos del salón
    val estudiantes: List<StudentForHealthDto> = emptyList(),
    val sintomas: List<SymptomDto> = emptyList(),
    val resumen: HealthPermissionSummaryDto? = null,
    // Operaciones
    val guardando: Boolean = false,
    val errorGuardado: String? = null
)

class PermisosSaludViewModel(
    private val api: PermisosSaludApi,
    private val horarioApi: HorarioApi,
    private val sesion: Sesion,
    private val lectorArchivos: LectorArchivos
) : ViewModel() {

    private val _uiState = MutableStateFlow(PermisosSaludUiState(isLoading = true))
    val uiState: StateFlow<PermisosSaludUiState> = _uiState.asStateFlow()

    val esAdministrativo: Boolean get() = sesion.getRol() in Rol.ADMINISTRATIVOS

    init { inicializar() }

    private fun inicializar() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                // Cargar síntomas siempre
                val sintomasResp = api.getSintomas()
                val sintomas = if (sintomasResp.isSuccessful) sintomasResp.body()?.data ?: emptyList() else emptyList()

                if (esAdministrativo) {
                    // Admin: carga lista de salones para elegir
                    val salonesResp = api.getSalones()
                    val salones = if (salonesResp.isSuccessful) salonesResp.body()?.data ?: emptyList() else emptyList()
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        salones = salones,
                        sintomas = sintomas
                    )
                } else {
                    // Profesor: obtener su salonId desde sus horarios
                    val horariosResp = horarioApi.getHorarios()
                    val salonId = horariosResp.body()?.data?.firstOrNull { it.salonId != null }?.salonId
                    if (salonId != null) {
                        val salon = SalonParaSaludDto(id = salonId, descripcion = "Mi salón")
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            sintomas = sintomas,
                            salonSeleccionado = salon
                        )
                        cargarDatosSalon(salonId)
                    } else {
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            sintomas = sintomas,
                            error = "No tienes un salón asignado"
                        )
                    }
                }
            } catch (e: Exception) {
                Log.w("PermisosSaludVM", "Error inicializando permisos de salud", e)
                _uiState.value = _uiState.value.copy(isLoading = false, error = e.message)
            }
        }
    }

    fun seleccionarSalon(salon: SalonParaSaludDto) {
        _uiState.value = _uiState.value.copy(salonSeleccionado = salon, resumen = null, estudiantes = emptyList())
        cargarDatosSalon(salon.id)
    }

    private fun cargarDatosSalon(salonId: Int) {
        viewModelScope.launch {
            try {
                val estudiantesResp = api.getEstudiantes(salonId)
                if (estudiantesResp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(estudiantes = estudiantesResp.body()?.data ?: emptyList())
                }
            } catch (e: Exception) { Log.w("PermisosSaludVM", "Error cargando estudiantes", e) }
        }
        viewModelScope.launch {
            try {
                val resumenResp = api.getResumen(salonId)
                if (resumenResp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(resumen = resumenResp.body()?.data)
                }
            } catch (e: Exception) { Log.w("PermisosSaludVM", "Error cargando resumen", e) }
        }
    }

    fun recargarResumen() {
        val salonId = _uiState.value.salonSeleccionado?.id ?: return
        viewModelScope.launch {
            try {
                val resp = api.getResumen(salonId)
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(resumen = resp.body()?.data)
                }
            } catch (e: Exception) { Log.w("PermisosSaludVM", "Error recargando resumen", e) }
        }
    }

    fun crearSalida(
        estudianteId: Int,
        sintomas: List<String>,
        sintomaDetalle: String?,
        observacion: String?,
        onExito: () -> Unit
    ) {
        val salonId = _uiState.value.salonSeleccionado?.id ?: return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null)
            try {
                val resp = api.crearSalida(
                    CrearPermisoSaludSalidaDto(
                        estudianteId = estudianteId,
                        salonId = salonId,
                        sintomas = sintomas,
                        sintomaDetalle = sintomaDetalle?.takeIf { it.isNotBlank() },
                        observacion = observacion?.takeIf { it.isNotBlank() }
                    )
                )
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(guardando = false)
                    recargarResumen()
                    onExito()
                } else {
                    _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("PermisosSaludVM", "Error creando salida", e)
                _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = e.message)
            }
        }
    }

    fun eliminarSalida(id: Int) {
        viewModelScope.launch {
            try {
                val resp = api.eliminarSalida(id)
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(
                        resumen = _uiState.value.resumen?.copy(
                            permisosSalida = _uiState.value.resumen!!.permisosSalida.filter { it.id != id }
                        )
                    )
                } else {
                    _uiState.value = _uiState.value.copy(errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("PermisosSaludVM", "Error eliminando salida", e)
                _uiState.value = _uiState.value.copy(errorGuardado = e.message ?: "Error")
            }
        }
    }

    fun crearJustificacion(
        estudianteId: Int,
        fechas: List<String>,
        observacion: String?,
        documento: ArchivoRef,
        onExito: () -> Unit
    ) {
        val salonId = _uiState.value.salonSeleccionado?.id ?: return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null)
            try {
                val validacion = api.validarFechas(ValidarFechasJustificacionDto(estudianteId, fechas))
                if (validacion.isSuccessful) {
                    val invalidas = validacion.body()?.data?.fechas?.filter { !it.valida }
                    if (!invalidas.isNullOrEmpty()) {
                        val razones = invalidas.joinToString("\n") { "${it.fecha}: ${it.razon ?: "fecha no válida"}" }
                        _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = razones)
                        return@launch
                    }
                }

                val metadatos = lectorArchivos.metadatos(documento)

                val resp = api.crearJustificacion(
                    estudianteId = estudianteId,
                    salonId = salonId,
                    observacion = observacion?.takeIf { it.isNotBlank() },
                    fechas = fechas,
                    documento = lectorArchivos.leerBytes(documento),
                    nombreDocumento = metadatos.nombre,
                    mimeDocumento = metadatos.mimeType,
                )
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(guardando = false)
                    recargarResumen()
                    onExito()
                } else {
                    _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("PermisosSaludVM", "Error creando justificación", e)
                _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = e.message)
            }
        }
    }

    fun eliminarJustificacion(id: Int) {
        viewModelScope.launch {
            try {
                val resp = api.eliminarJustificacion(id)
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(
                        resumen = _uiState.value.resumen?.copy(
                            justificaciones = _uiState.value.resumen!!.justificaciones.filter { it.id != id }
                        )
                    )
                } else {
                    _uiState.value = _uiState.value.copy(errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("PermisosSaludVM", "Error eliminando justificacion", e)
                _uiState.value = _uiState.value.copy(errorGuardado = e.message ?: "Error")
            }
        }
    }

    fun limpiarErrorGuardado() {
        _uiState.value = _uiState.value.copy(errorGuardado = null)
    }
}
