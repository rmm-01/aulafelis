package com.aulafelis.app.ui.asistencia

import kotlin.math.roundToInt
import androidx.compose.runtime.Stable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aulafelis.app.core.archivos.ArchivoRef
import com.aulafelis.app.core.archivos.LectorArchivos
import com.aulafelis.app.core.logging.Log
import com.aulafelis.app.data.network.api.HorarioApi
import com.aulafelis.app.data.network.api.JustificacionAsistenciaApi
import com.aulafelis.app.data.network.dto.asistencia.MiAsistenciaCursoResumenDto
import com.aulafelis.app.data.network.dto.asistencia.SolicitudJustificacionAsistenciaDto
import com.aulafelis.app.data.network.dto.horario.EstudianteHorarioItemDto
import com.aulafelis.app.data.network.extensions.errorMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@Stable
data class AsistenciaCursoEstudianteUiState(
    val isLoading: Boolean = false,
    val horarios: List<EstudianteHorarioItemDto> = emptyList(),
    val horarioSeleccionado: EstudianteHorarioItemDto? = null,
    val resumen: MiAsistenciaCursoResumenDto? = null,
    val resumenLoading: Boolean = false,
    val error: String? = null,
    val solicitudes: List<SolicitudJustificacionAsistenciaDto> = emptyList(),
    val guardandoJustificacion: Boolean = false,
    val errorJustificacion: String? = null
)

class AsistenciaCursoEstudianteViewModel(
    private val horarioApi: HorarioApi,
    private val justificacionApi: JustificacionAsistenciaApi,
    private val lectorArchivos: LectorArchivos
) : ViewModel() {

    private val _state = MutableStateFlow(AsistenciaCursoEstudianteUiState(isLoading = true))
    val state: StateFlow<AsistenciaCursoEstudianteUiState> = _state.asStateFlow()

    init {
        cargarAsistenciaActiva()
        cargarSolicitudes()
    }

    private fun cargarAsistenciaActiva() {
        viewModelScope.launch {
            try {
                val resp = horarioApi.getMiAsistenciaActiva()
                if (resp.isSuccessful) {
                    val resolucion = resp.body()?.data
                    val resumen = resolucion?.resumen
                    if (resumen != null) {
                        // Único curso activo: el backend ya resolvió y devolvió el resumen directo,
                        // ahorrando el segundo round-trip que hacía el selector manual.
                        _state.value = _state.value.copy(
                            isLoading = false,
                            horarios = listOf(),
                            horarioSeleccionado = EstudianteHorarioItemDto(
                                id = resumen.horarioId,
                                cursoNombre = resumen.cursoNombre,
                                salonDescripcion = resumen.salonDescripcion,
                                diaSemana = 0,
                                horaInicio = "",
                                horaFin = ""
                            ),
                            resumen = resumen
                        )
                    } else {
                        _state.value = _state.value.copy(
                            isLoading = false,
                            horarios = resolucion?.horarios ?: emptyList()
                        )
                    }
                } else {
                    _state.value = _state.value.copy(isLoading = false, error = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("AsistCursoEstVM", "Error cargando asistencia activa", e)
                _state.value = _state.value.copy(isLoading = false, error = e.message)
            }
        }
    }

    private fun cargarSolicitudes() {
        viewModelScope.launch {
            try {
                val resp = justificacionApi.misSolicitudes()
                if (resp.isSuccessful) {
                    _state.value = _state.value.copy(solicitudes = resp.body()?.data ?: emptyList())
                }
            } catch (e: Exception) {
                Log.w("AsistCursoEstVM", "Error cargando solicitudes de justificación", e)
            }
        }
    }

    fun seleccionarHorario(horario: EstudianteHorarioItemDto) {
        _state.value = _state.value.copy(
            horarioSeleccionado = horario,
            resumen = null,
            error = null
        )
        cargarResumen(horario.id)
    }

    private fun cargarResumen(horarioId: Int) {
        viewModelScope.launch {
            _state.value = _state.value.copy(resumenLoading = true, error = null)
            try {
                val resp = horarioApi.getMiAsistenciaCurso(horarioId)
                if (resp.isSuccessful) {
                    _state.value = _state.value.copy(resumenLoading = false, resumen = resp.body()?.data)
                } else {
                    _state.value = _state.value.copy(resumenLoading = false, error = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("AsistCursoEstVM", "Error cargando resumen de asistencia", e)
                _state.value = _state.value.copy(resumenLoading = false, error = e.message)
            }
        }
    }

    fun justificar(
        asistenciaCursoId: Int,
        comentario: String?,
        documento: ArchivoRef,
        onExito: () -> Unit
    ) {
        viewModelScope.launch {
            _state.value = _state.value.copy(guardandoJustificacion = true, errorJustificacion = null)
            try {
                val metadatos = lectorArchivos.metadatos(documento)
                val resp = justificacionApi.crearSolicitud(
                    asistenciaCursoId = asistenciaCursoId,
                    comentario = comentario?.takeIf { it.isNotBlank() },
                    documento = lectorArchivos.leerBytes(documento),
                    nombreDocumento = metadatos.nombre,
                    mimeDocumento = metadatos.mimeType,
                )
                if (resp.isSuccessful) {
                    val solicitud = resp.body()?.data
                    _state.value = _state.value.copy(
                        guardandoJustificacion = false,
                        solicitudes = if (solicitud != null) _state.value.solicitudes + solicitud else _state.value.solicitudes
                    )
                    _state.value.horarioSeleccionado?.let { cargarResumen(it.id) }
                    onExito()
                } else {
                    _state.value = _state.value.copy(guardandoJustificacion = false, errorJustificacion = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("AsistCursoEstVM", "Error creando solicitud de justificación", e)
                _state.value = _state.value.copy(guardandoJustificacion = false, errorJustificacion = e.message)
            }
        }
    }

    fun limpiarError() {
        _state.value = _state.value.copy(error = null)
    }

    fun limpiarErrorJustificacion() {
        _state.value = _state.value.copy(errorJustificacion = null)
    }
}

/**
 * INV-AC11 — % de asistencia de un estudiante: la tardanza cuenta como asistencia,
 * `round((presentes + tardanzas) / total)`. Devuelve null sin clases registradas, para mostrar
 * "Sin registros" en vez de un 0 % que parece una falta total. Misma fórmula que la web.
 */
fun porcentajeAsistencia(presentes: Int, tardanzas: Int, totalClases: Int): Int? =
    if (totalClases <= 0) null else ((presentes + tardanzas) * 100.0 / totalClases).roundToInt()
