package com.aulafelis.app.ui.salones

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aulafelis.app.core.logging.Log
import com.aulafelis.app.core.session.Sesion
import com.aulafelis.app.data.network.api.HorarioApi
import com.aulafelis.app.data.network.api.SalonesApi
import com.aulafelis.app.data.network.dto.salones.ActualizarSalonRequest
import com.aulafelis.app.data.network.dto.salones.CrearSalonRequest
import com.aulafelis.app.data.network.dto.salones.EstudianteDisponibleDto
import com.aulafelis.app.data.network.dto.salones.GradoConSeccionesDto
import com.aulafelis.app.data.network.dto.salones.RetirarEstudianteRequest
import com.aulafelis.app.data.network.dto.salones.SalonEstudianteListDto
import com.aulafelis.app.data.network.dto.salones.SalonListDto
import com.aulafelis.app.data.network.dto.salones.TransferirEstudianteRequest
import com.aulafelis.app.domain.model.Rol
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import com.aulafelis.app.data.network.extensions.errorMessage
import androidx.compose.runtime.Stable

data class EstudianteSalonItem(
    val salonId: Int,
    val salonDescripcion: String,
    val cursos: List<CursoEnSalon>
)

data class CursoEnSalon(
    val cursoNombre: String,
    val profesorNombre: String?
)

@Stable
data class SalonesUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val salones: List<SalonListDto> = emptyList(),
    val grados: List<GradoConSeccionesDto> = emptyList(),
    val guardando: Boolean = false,
    val errorGuardado: String? = null,
    val mensajeExito: String? = null,
    val salonesEstudiante: List<EstudianteSalonItem> = emptyList(),
    val estudiantesSalon: List<SalonEstudianteListDto> = emptyList(),
    val estudiantesDisponibles: List<EstudianteDisponibleDto> = emptyList(),
    val cargandoEstudiantes: Boolean = false,
    val salonSeleccionadoId: Int? = null,
    val advertenciasConfirmacion: List<String> = emptyList()
)

class SalonesViewModel(
    private val api: SalonesApi,
    private val horarioApi: HorarioApi,
    private val sesion: Sesion
) : ViewModel() {

    private val _uiState = MutableStateFlow(SalonesUiState(isLoading = true))
    val uiState: StateFlow<SalonesUiState> = _uiState.asStateFlow()

    val sedeId: Int get() = sesion.getSedeId().let { if (it == -1) 1 else it }

    val puedeEditar: Boolean get() = sesion.getRol() in Rol.ADMINISTRATIVOS

    val esEstudiante: Boolean get() = sesion.getRol() == Rol.ESTUDIANTE

    init {
        cargar()
        if (!esEstudiante) cargarGrados()
    }

    fun cargar() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                if (esEstudiante) {
                    cargarSalonesEstudiante()
                } else {
                    cargarSalonesAdmin()
                }
            } catch (e: Exception) {
                Log.w("SalonesVM", "Error cargando salones", e)
                _uiState.value = _uiState.value.copy(isLoading = false, error = e.message)
            }
        }
    }

    private suspend fun cargarSalonesAdmin() {
        val resp = api.listar()
        if (resp.isSuccessful) {
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                salones = resp.body()?.data ?: emptyList()
            )
        } else {
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                error = resp.errorMessage()
            )
        }
    }

    private suspend fun cargarSalonesEstudiante() {
        val resp = horarioApi.getMisHorarios()
        if (resp.isSuccessful) {
            val horarios = resp.body()?.data ?: emptyList()
            val agrupados = horarios
                .groupBy { it.salonId }
                .map { (salonId, items) ->
                    EstudianteSalonItem(
                        salonId = salonId,
                        salonDescripcion = items.first().salonDescripcion,
                        cursos = items
                            .map { CursoEnSalon(it.cursoNombre, it.profesorNombreCompleto) }
                            .distinctBy { it.cursoNombre }
                    )
                }
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                salonesEstudiante = agrupados
            )
        } else {
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                error = resp.errorMessage()
            )
        }
    }

    private fun cargarGrados() {
        viewModelScope.launch {
            try {
                val resp = api.getGrados()
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(grados = resp.body()?.data ?: emptyList())
                }
            } catch (e: Exception) { Log.w("SalonesVM", "Error cargando grados", e) }
        }
    }

    fun crear(gradoId: Int, seccionId: Int, anio: Int, onExito: () -> Unit) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null)
            try {
                val resp = api.crear(CrearSalonRequest(gradoId, seccionId, sedeId, anio))
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(guardando = false, mensajeExito = "Salón creado exitosamente")
                    cargar()
                    onExito()
                } else {
                    _uiState.value = _uiState.value.copy(
                        guardando = false,
                        errorGuardado = resp.errorMessage()
                    )
                }
            } catch (e: Exception) {
                Log.w("SalonesVM", "Error creando salón", e)
                _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = e.message)
            }
        }
    }

    fun actualizar(id: Int, gradoId: Int, seccionId: Int, anio: Int, onExito: () -> Unit) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null)
            try {
                val resp = api.actualizar(id, ActualizarSalonRequest(gradoId, seccionId, sedeId, anio))
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(guardando = false, mensajeExito = "Salón actualizado exitosamente")
                    cargar()
                    onExito()
                } else {
                    _uiState.value = _uiState.value.copy(
                        guardando = false,
                        errorGuardado = resp.errorMessage()
                    )
                }
            } catch (e: Exception) {
                Log.w("SalonesVM", "Error actualizando salón", e)
                _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = e.message)
            }
        }
    }

    fun eliminar(id: Int) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null)
            try {
                val resp = api.eliminar(id)
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(
                        guardando = false,
                        mensajeExito = "Salón eliminado exitosamente",
                        salones = _uiState.value.salones.filter { it.salonId != id }
                    )
                } else {
                    _uiState.value = _uiState.value.copy(
                        guardando = false,
                        errorGuardado = resp.errorMessage()
                    )
                }
            } catch (e: Exception) {
                Log.w("SalonesVM", "Error eliminando salón", e)
                _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = e.message)
            }
        }
    }

    fun limpiarErrorGuardado() {
        _uiState.value = _uiState.value.copy(errorGuardado = null)
    }

    fun limpiarMensajeExito() {
        _uiState.value = _uiState.value.copy(mensajeExito = null)
    }

    fun cargarEstudiantesSalon(salonId: Int) {
        _uiState.value = _uiState.value.copy(
            cargandoEstudiantes = true,
            salonSeleccionadoId = salonId,
            estudiantesSalon = emptyList(),
            estudiantesDisponibles = emptyList(),
            advertenciasConfirmacion = emptyList()
        )
        viewModelScope.launch {
            try {
                val resp = api.listarEstudiantes(salonId)
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(
                        cargandoEstudiantes = false,
                        estudiantesSalon = resp.body()?.data ?: emptyList()
                    )
                } else {
                    _uiState.value = _uiState.value.copy(
                        cargandoEstudiantes = false,
                        errorGuardado = resp.errorMessage()
                    )
                }
            } catch (e: Exception) {
                Log.w("SalonesVM", "Error cargando estudiantes de salón", e)
                _uiState.value = _uiState.value.copy(
                    cargandoEstudiantes = false,
                    errorGuardado = e.message
                )
            }
        }
    }

    fun buscarEstudiantesSinSalon(query: String) {
        viewModelScope.launch {
            try {
                val resp = api.buscarEstudiantesSinSalon(query)
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(
                        estudiantesDisponibles = resp.body()?.data ?: emptyList()
                    )
                }
            } catch (e: Exception) {
                Log.w("SalonesVM", "Error buscando estudiantes", e)
            }
        }
    }

    fun agregarEstudiante(estudianteId: Int) {
        val salonId = _uiState.value.salonSeleccionadoId ?: return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null)
            try {
                val resp = api.agregarEstudiante(salonId, estudianteId)
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(
                        guardando = false,
                        mensajeExito = "Estudiante agregado exitosamente",
                        estudiantesDisponibles = _uiState.value.estudiantesDisponibles.filter { it.estudianteId != estudianteId }
                    )
                    cargarEstudiantesSalon(salonId)
                    cargar()
                } else {
                    _uiState.value = _uiState.value.copy(
                        guardando = false,
                        errorGuardado = resp.errorMessage()
                    )
                }
            } catch (e: Exception) {
                Log.w("SalonesVM", "Error agregando estudiante", e)
                _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = e.message)
            }
        }
    }

    fun transferirEstudiante(estudianteId: Int, salonDestinoId: Int, confirmar: Boolean = false) {
        val salonId = _uiState.value.salonSeleccionadoId ?: return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null, advertenciasConfirmacion = emptyList())
            try {
                val resp = api.transferirEstudiante(salonId, estudianteId, TransferirEstudianteRequest(salonDestinoId, confirmar))
                if (resp.isSuccessful) {
                    val result = resp.body()?.data
                    if (result != null && result.requiereConfirmacion && !result.ejecutado) {
                        _uiState.value = _uiState.value.copy(
                            guardando = false,
                            advertenciasConfirmacion = result.advertencias
                        )
                    } else {
                        _uiState.value = _uiState.value.copy(
                            guardando = false,
                            mensajeExito = "Estudiante transferido exitosamente",
                            advertenciasConfirmacion = emptyList()
                        )
                        cargarEstudiantesSalon(salonId)
                        cargar()
                    }
                } else {
                    _uiState.value = _uiState.value.copy(
                        guardando = false,
                        errorGuardado = resp.errorMessage()
                    )
                }
            } catch (e: Exception) {
                Log.w("SalonesVM", "Error transfiriendo estudiante", e)
                _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = e.message)
            }
        }
    }

    fun retirarEstudiante(estudianteId: Int, motivo: String, confirmar: Boolean = false) {
        val salonId = _uiState.value.salonSeleccionadoId ?: return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null, advertenciasConfirmacion = emptyList())
            try {
                val resp = api.retirarEstudiante(salonId, estudianteId, RetirarEstudianteRequest(motivo, confirmar))
                if (resp.isSuccessful) {
                    val result = resp.body()?.data
                    if (result != null && result.requiereConfirmacion && !result.ejecutado) {
                        _uiState.value = _uiState.value.copy(
                            guardando = false,
                            advertenciasConfirmacion = result.advertencias
                        )
                    } else {
                        _uiState.value = _uiState.value.copy(
                            guardando = false,
                            mensajeExito = "Estudiante retirado exitosamente",
                            advertenciasConfirmacion = emptyList()
                        )
                        cargarEstudiantesSalon(salonId)
                        cargar()
                    }
                } else {
                    _uiState.value = _uiState.value.copy(
                        guardando = false,
                        errorGuardado = resp.errorMessage()
                    )
                }
            } catch (e: Exception) {
                Log.w("SalonesVM", "Error retirando estudiante", e)
                _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = e.message)
            }
        }
    }

    fun limpiarAdvertencias() {
        _uiState.value = _uiState.value.copy(advertenciasConfirmacion = emptyList())
    }

    fun cerrarEstudiantes() {
        _uiState.value = _uiState.value.copy(
            salonSeleccionadoId = null,
            estudiantesSalon = emptyList(),
            estudiantesDisponibles = emptyList(),
            advertenciasConfirmacion = emptyList()
        )
    }
}
