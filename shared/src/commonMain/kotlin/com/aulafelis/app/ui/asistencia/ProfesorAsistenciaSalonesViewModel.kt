package com.aulafelis.app.ui.asistencia

import androidx.compose.runtime.Stable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aulafelis.app.core.logging.Log
import com.aulafelis.app.core.util.DateFormatters
import com.aulafelis.app.data.network.api.AsistenciaApi
import com.aulafelis.app.data.network.dto.asistencia.AsistenciaDiaDto
import com.aulafelis.app.data.network.dto.asistencia.AsistenciaDiaMatrizDto
import com.aulafelis.app.data.network.dto.asistencia.EstudianteAsistenciaDto
import com.aulafelis.app.data.network.dto.asistencia.JustificarAsistenciaRequest
import com.aulafelis.app.data.network.dto.asistencia.PersonaReporteDto
import com.aulafelis.app.data.network.dto.asistencia.SalonDto
import com.aulafelis.app.data.network.extensions.errorMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.number

/**
 * Asistencia biométrica (CrossChex) de los salones del profesor: el día con justificación y el mes
 * en matriz. Paridad con `attendance-profesor-estudiantes` del web.
 */
@Stable
data class ProfesorAsistenciaSalonesUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val salones: List<SalonDto> = emptyList(),
    val salonSeleccionado: SalonDto? = null,
    val vista: VistaAsistencia = VistaAsistencia.DIA,
    val fecha: LocalDate = DateFormatters.hoyLocal(),
    val cargandoDetalle: Boolean = false,
    val asistenciaDia: AsistenciaDiaDto? = null,
    val asistenciaMes: List<EstudianteAsistenciaDto> = emptyList(),
    val guardando: Boolean = false,
    val errorGuardado: String? = null,
    val mensajeExito: String? = null
)

class ProfesorAsistenciaSalonesViewModel(
    private val asistenciaApi: AsistenciaApi
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfesorAsistenciaSalonesUiState())
    val uiState: StateFlow<ProfesorAsistenciaSalonesUiState> = _uiState.asStateFlow()

    init { cargarSalones() }

    fun cargarSalones() {
        _uiState.value = _uiState.value.copy(isLoading = true, error = null)
        viewModelScope.launch {
            try {
                val resp = asistenciaApi.getSalonesProfesor()
                _uiState.value = if (resp.isSuccessful) {
                    val salones = resp.body()?.data.orEmpty().sortedWith(compareBy({ it.ordenEfectivo }, { it.seccion }))
                    _uiState.value.copy(isLoading = false, salones = salones)
                } else {
                    _uiState.value.copy(isLoading = false, error = resp.errorMessage())
                }
                // Con un solo salón no hay nada que elegir
                _uiState.value.salones.singleOrNull()?.let { seleccionarSalon(it) }
            } catch (e: Exception) {
                Log.w("ProfAsistSalonesVM", "Error cargando salones", e)
                _uiState.value = _uiState.value.copy(isLoading = false, error = e.message ?: "Error de conexión")
            }
        }
    }

    /** Deslizar para recargar: dentro de un salón refresca su asistencia, en la lista los salones. */
    fun recargar() {
        if (_uiState.value.salonSeleccionado != null) cargarDetalle() else cargarSalones()
    }

    fun seleccionarSalon(salon: SalonDto) {
        _uiState.value = _uiState.value.copy(salonSeleccionado = salon, asistenciaDia = null, asistenciaMes = emptyList())
        cargarDetalle()
    }

    fun volverASalones() {
        _uiState.value = _uiState.value.copy(salonSeleccionado = null, asistenciaDia = null, asistenciaMes = emptyList())
    }

    fun cambiarVista(vista: VistaAsistencia) {
        if (vista == _uiState.value.vista) return
        _uiState.value = _uiState.value.copy(vista = vista)
        cargarDetalle()
    }

    fun cambiarFecha(fecha: LocalDate) {
        _uiState.value = _uiState.value.copy(fecha = fecha)
        cargarDetalle()
    }

    /** Avanza o retrocede un mes; el día se fija en el 1 para no caer en un 31 inexistente. */
    fun moverMes(delta: Int) {
        val f = _uiState.value.fecha
        val total = f.year * 12 + (f.month.number - 1) + delta
        cambiarFecha(LocalDate(total / 12, total % 12 + 1, 1))
    }

    private fun cargarDetalle() {
        val s = _uiState.value
        val salon = s.salonSeleccionado ?: return
        if (!salon.tieneBiometrico) return // INV-C11: el backend no tiene marcas para estos grados
        _uiState.value = s.copy(cargandoDetalle = true, error = null)
        viewModelScope.launch {
            try {
                if (s.vista == VistaAsistencia.DIA) {
                    val resp = asistenciaApi.getAsistenciaDiaProfesor(salon.grado, salon.seccion, s.fecha.toString())
                    _uiState.value = _uiState.value.copy(
                        cargandoDetalle = false,
                        asistenciaDia = if (resp.isSuccessful) resp.body()?.data else null,
                        error = if (resp.isSuccessful) null else resp.errorMessage()
                    )
                } else {
                    val resp = asistenciaApi.getAsistenciaGradoProfesor(salon.grado, salon.seccion, s.fecha.month.number, s.fecha.year)
                    _uiState.value = _uiState.value.copy(
                        cargandoDetalle = false,
                        asistenciaMes = if (resp.isSuccessful) resp.body()?.data.orEmpty() else emptyList(),
                        error = if (resp.isSuccessful) null else resp.errorMessage()
                    )
                }
            } catch (e: Exception) {
                Log.w("ProfAsistSalonesVM", "Error cargando asistencia del salón", e)
                _uiState.value = _uiState.value.copy(cargandoDetalle = false, error = e.message ?: "Error de conexión")
            }
        }
    }

    fun justificar(estudianteId: Int, observacion: String) = enviarJustificacion(estudianteId, observacion, quitar = false)

    fun quitarJustificacion(estudianteId: Int) = enviarJustificacion(estudianteId, "", quitar = true)

    private fun enviarJustificacion(estudianteId: Int, observacion: String, quitar: Boolean) {
        _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null)
        viewModelScope.launch {
            try {
                val resp = asistenciaApi.justificarAsistencia(
                    JustificarAsistenciaRequest(estudianteId, _uiState.value.fecha.toString(), observacion, quitar)
                )
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(
                        guardando = false,
                        mensajeExito = if (quitar) "Justificación removida" else "Asistencia justificada"
                    )
                    cargarDetalle()
                } else {
                    _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("ProfAsistSalonesVM", "Error justificando asistencia", e)
                _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = e.message ?: "Error de conexión")
            }
        }
    }

    fun limpiarMensajes() {
        _uiState.value = _uiState.value.copy(mensajeExito = null, errorGuardado = null)
    }
}

/**
 * `profesor/grado` trae cada estudiante con sus registros del mes; la matriz del Director espera
 * [PersonaReporteDto] con una celda por día y los totales A/F/T/J. Los días sin registro quedan fuera
 * (la matriz los pinta como "—").
 */
fun aMatrizMensual(estudiantes: List<EstudianteAsistenciaDto>): List<PersonaReporteDto> =
    estudiantes.map { est ->
        val celdas = est.asistencias.mapNotNull { a ->
            val dia = a.fecha.take(10).let { runCatching { LocalDate.parse(it).day }.getOrNull() } ?: return@mapNotNull null
            AsistenciaDiaMatrizDto(dia = dia, estadoCodigo = a.estadoCodigo.ifBlank { "-" })
        }.sortedBy { it.dia }
        val codigos = celdas.groupingBy { it.estadoCodigo }.eachCount()
        PersonaReporteDto(
            dni = est.dni,
            nombreCompleto = est.nombreCompleto,
            asistenciasDiarias = celdas,
            totalAsistencias = codigos["A"] ?: 0,
            totalFaltas = codigos["F"] ?: 0,
            totalTardanzas = codigos["T"] ?: 0,
            totalJustificados = codigos["J"] ?: 0
        )
    }.sortedBy { it.nombreCompleto }
