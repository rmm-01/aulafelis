package com.aulafelis.app.ui.asistencia

import kotlinx.datetime.number
import kotlinx.datetime.isoDayNumber
import androidx.compose.runtime.Stable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aulafelis.app.core.logging.Log
import com.aulafelis.app.core.session.SesionEfectiva
import com.aulafelis.app.core.util.DateFormatters
import com.aulafelis.app.data.network.api.AsistenciaCursoApi
import com.aulafelis.app.data.network.api.HorarioApi
import com.aulafelis.app.data.network.dto.asistencia.AsistenciaCursoEstudianteDto
import com.aulafelis.app.data.network.dto.asistencia.AsistenciaCursoItemRequest
import com.aulafelis.app.data.network.dto.asistencia.AsistenciaCursoResumenDto
import com.aulafelis.app.data.network.dto.asistencia.RegistrarAsistenciaCursoRequest
import com.aulafelis.app.data.network.dto.horario.HorarioItemDto
import com.aulafelis.app.data.network.extensions.errorMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

@Stable
data class AsistenciaCursoUiState(
    val isLoading: Boolean = false,
    val horarios: List<HorarioItemDto> = emptyList(),
    val horarioSeleccionado: HorarioItemDto? = null,

    // Tab Registrar
    val fecha: LocalDate = DateFormatters.hoyLocal(),
    val estudiantes: List<EstudianteAsistencia> = emptyList(),
    // false cuando la lista de [estudiantes] es el default "P" sin persistir (no hay ningún
    // registro guardado para horario+fecha) — distingue eso de una asistencia ya confirmada.
    val tieneRegistros: Boolean = false,
    val guardando: Boolean = false,
    val mensajeExito: String? = null,

    // Tab Resumen
    val fechaInicio: LocalDate = DateFormatters.hoyLocal().let { LocalDate(it.year, it.month.number, 1) },
    val fechaFin: LocalDate = DateFormatters.hoyLocal(),
    val resumen: AsistenciaCursoResumenDto? = null,
    val resumenLoading: Boolean = false,

    val error: String? = null,
    val warningFecha: String? = null,
    // Fuera del día de horario el backend solo acepta la fecha como clase de recuperación
    // (INV-AC10): `esRecuperacion = true` + motivo de ≥10 caracteres, si no responde
    // ASISTENCIA_FECHA_DIA_INCORRECTO. El diálogo de la pantalla pide el motivo y lo deja aquí;
    // el guardado queda bloqueado hasta entonces. El backend sigue siendo la autoridad.
    val motivoRecuperacion: String? = null
) {
    val fechaAtipicaConfirmada: Boolean get() = motivoRecuperacion != null
    val puedeGuardar: Boolean get() = warningFecha == null || fechaAtipicaConfirmada
}

/** INV-AC10 — mismo mínimo que valida el backend, sobre el texto ya recortado. */
const val MIN_MOTIVO_RECUPERACION = 10

@Stable
data class EstudianteAsistencia(
    val estudianteId: Int,
    val dni: String,
    val nombreCompleto: String,
    var estado: String = "P",
    var justificacion: String? = null
)

class AsistenciaCursoViewModel(
    private val asistenciaCursoApi: AsistenciaCursoApi,
    private val horarioApi: HorarioApi,
    private val sesionEfectiva: SesionEfectiva
) : ViewModel() {

    private val _state = MutableStateFlow(AsistenciaCursoUiState(isLoading = true))
    val state: StateFlow<AsistenciaCursoUiState> = _state.asStateFlow()

    private val fmt = DateFormatters.API_DATE

    init { cargarHorarios() }

    private fun cargarHorarios() {
        viewModelScope.launch {
            try {
                val profesorId = sesionEfectiva.entityId()
                val resp = horarioApi.getHorarios(profesorId = profesorId)
                val todos = if (resp.isSuccessful) resp.body()?.data ?: emptyList() else emptyList()
                val horarios = todos.filter { it.profesorId == profesorId }
                _state.value = _state.value.copy(isLoading = false, horarios = horarios)
            } catch (e: Exception) {
                Log.w("AsistCursoVM", "Error cargando horarios", e)
                _state.value = _state.value.copy(isLoading = false, error = e.message)
            }
        }
    }

    fun seleccionarHorario(horario: HorarioItemDto) {
        _state.value = _state.value.copy(
            horarioSeleccionado = horario,
            estudiantes = emptyList(),
            resumen = null,
            error = null,
            mensajeExito = null
        )
        cargarAsistenciaFecha()
    }

    fun cambiarFecha(fecha: LocalDate) {
        val warning = verificarDiaSemana(fecha)
        _state.value = _state.value.copy(
            fecha = fecha,
            mensajeExito = null,
            warningFecha = warning,
            motivoRecuperacion = null
        )
        cargarAsistenciaFecha()
    }

    /** Declara la fecha atípica como clase de recuperación. Devuelve `false` (y no cambia nada)
     * si el motivo no llega al mínimo. Ver [AsistenciaCursoUiState.puedeGuardar]. */
    fun confirmarRecuperacion(motivo: String): Boolean {
        val limpio = motivo.trim()
        if (limpio.length < MIN_MOTIVO_RECUPERACION) return false
        _state.value = _state.value.copy(motivoRecuperacion = limpio)
        return true
    }

    private fun verificarDiaSemana(fecha: LocalDate): String? {
        val horario = _state.value.horarioSeleccionado ?: return null
        val diaSemanaFecha = fecha.dayOfWeek.isoDayNumber % 7 // Monday=1..Sunday=7 → Sunday=0, Monday=1..Saturday=6
        val diaSemanaHorario = if (horario.diaSemana == 7) 0 else horario.diaSemana
        if (diaSemanaFecha != diaSemanaHorario) {
            val dias = arrayOf("Domingo", "Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado")
            return "La fecha seleccionada es ${dias[diaSemanaFecha]}, pero este horario corresponde a ${dias[diaSemanaHorario]}"
        }
        return null
    }

    private fun cargarAsistenciaFecha() {
        val horario = _state.value.horarioSeleccionado ?: return
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null)
            try {
                val resp = asistenciaCursoApi.getAsistenciaPorFecha(
                    horarioId = horario.id,
                    fecha = _state.value.fecha.toString()
                )
                if (resp.isSuccessful) {
                    val data = resp.body()?.data
                    _state.value = _state.value.copy(
                        isLoading = false,
                        estudiantes = data?.estudiantes?.map {
                            EstudianteAsistencia(it.estudianteId, it.dni, it.nombreCompleto, it.estado, it.justificacion)
                        } ?: emptyList(),
                        tieneRegistros = data?.tieneRegistros ?: false
                    )
                } else {
                    _state.value = _state.value.copy(isLoading = false, error = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("AsistCursoVM", "Error cargando asistencia por fecha", e)
                _state.value = _state.value.copy(isLoading = false, error = e.message)
            }
        }
    }

    fun cambiarEstado(estudianteId: Int, estado: String) {
        _state.value = _state.value.copy(
            estudiantes = _state.value.estudiantes.map {
                if (it.estudianteId == estudianteId) it.copy(
                    estado = estado,
                    justificacion = if (estado == "P") null else it.justificacion
                ) else it
            },
            mensajeExito = null
        )
    }

    fun cambiarJustificacion(estudianteId: Int, justificacion: String) {
        _state.value = _state.value.copy(
            estudiantes = _state.value.estudiantes.map {
                if (it.estudianteId == estudianteId) it.copy(justificacion = justificacion) else it
            }
        )
    }

    fun guardarAsistencia() {
        val horario = _state.value.horarioSeleccionado ?: return
        val s = _state.value
        if (!s.puedeGuardar) return
        viewModelScope.launch {
            _state.value = s.copy(guardando = true, error = null, mensajeExito = null)
            try {
                val request = RegistrarAsistenciaCursoRequest(
                    fecha = s.fecha.toString(),
                    asistencias = s.estudiantes.map {
                        AsistenciaCursoItemRequest(it.estudianteId, it.estado, it.justificacion)
                    },
                    esRecuperacion = s.warningFecha != null && s.motivoRecuperacion != null,
                    motivo = s.motivoRecuperacion.takeIf { s.warningFecha != null }
                )
                val resp = asistenciaCursoApi.registrarAsistencia(horario.id, request)
                if (resp.isSuccessful) {
                    _state.value = _state.value.copy(guardando = false, mensajeExito = "Asistencia guardada correctamente")
                } else {
                    _state.value = _state.value.copy(guardando = false, error = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("AsistCursoVM", "Error guardando asistencia", e)
                _state.value = _state.value.copy(guardando = false, error = e.message)
            }
        }
    }

    // ─── Resumen ─────────────────────────────────────────────────────────────

    fun cambiarFechaInicio(fecha: LocalDate) {
        _state.value = _state.value.copy(fechaInicio = fecha)
    }

    fun cambiarFechaFin(fecha: LocalDate) {
        _state.value = _state.value.copy(fechaFin = fecha)
    }

    fun cargarResumen() {
        val horario = _state.value.horarioSeleccionado ?: return
        val s = _state.value
        viewModelScope.launch {
            _state.value = s.copy(resumenLoading = true, error = null)
            try {
                val resp = asistenciaCursoApi.getResumen(
                    horarioId = horario.id,
                    fechaInicio = s.fechaInicio.toString(),
                    fechaFin = s.fechaFin.toString()
                )
                if (resp.isSuccessful) {
                    _state.value = _state.value.copy(resumenLoading = false, resumen = resp.body()?.data)
                } else {
                    _state.value = _state.value.copy(resumenLoading = false, error = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("AsistCursoVM", "Error cargando resumen", e)
                _state.value = _state.value.copy(resumenLoading = false, error = e.message)
            }
        }
    }

    fun limpiarMensajeExito() {
        _state.value = _state.value.copy(mensajeExito = null)
    }

    fun limpiarError() {
        _state.value = _state.value.copy(error = null)
    }
}
