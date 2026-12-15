package com.aulafelis.app.ui.aprobacion

import androidx.compose.runtime.Stable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aulafelis.app.core.logging.Log
import com.aulafelis.app.core.session.Sesion
import com.aulafelis.app.core.util.DateFormatters
import com.aulafelis.app.data.network.api.AprobacionApi
import com.aulafelis.app.data.network.api.PeriodoAcademicoApi
import com.aulafelis.app.data.network.dto.aprobacion.AprobacionEstudianteListDto
import com.aulafelis.app.data.network.dto.aprobacion.AprobacionItemRequest
import com.aulafelis.app.data.network.dto.aprobacion.AprobacionMasivaRequest
import com.aulafelis.app.data.network.dto.aprobacion.AprobarEstudianteRequest
import com.aulafelis.app.data.network.dto.aprobacion.EstadoAprobacion
import com.aulafelis.app.data.network.dto.aprobacion.SalonAprobacionListDto
import com.aulafelis.app.data.network.dto.configuracion.PeriodoAcademicoDto
import com.aulafelis.app.data.network.extensions.errorMessage
import com.aulafelis.app.domain.model.Rol
import com.aulafelis.app.domain.repository.PermisosRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/** Totales de todos los salones del año, como la cabecera de "Resumen de Salones" del web. */
data class ResumenAprobacion(
    val salones: Int = 0,
    val estudiantes: Int = 0,
    val aprobados: Int = 0,
    val desaprobados: Int = 0,
    val pendientes: Int = 0
)

@Stable
data class AprobacionUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val anio: Int = DateFormatters.hoyLocal().year,
    val salones: List<SalonAprobacionListDto> = emptyList(),
    val periodos: List<PeriodoAcademicoDto> = emptyList(),
    val salonSeleccionado: SalonAprobacionListDto? = null,
    val cargandoEstudiantes: Boolean = false,
    val estudiantes: List<AprobacionEstudianteListDto> = emptyList(),
    val errorEstudiantes: String? = null,
    /** Estudiantes marcados para aprobar o desaprobar en bloque. */
    val seleccionados: Set<Int> = emptySet(),
    /** `APROBADO` o `DESAPROBADO` mientras se pide confirmación del lote. */
    val confirmarLote: String? = null,
    val guardando: Boolean = false,
    val errorGuardado: String? = null,
    val mensajeExito: String? = null
) {
    val resumen: ResumenAprobacion
        get() = ResumenAprobacion(
            salones = salones.size,
            estudiantes = salones.sumOf { it.totalEstudiantes },
            aprobados = salones.sumOf { it.aprobados },
            desaprobados = salones.sumOf { it.desaprobados },
            pendientes = salones.sumOf { it.pendientes }
        )

    /** Periodo del salón abierto: el del nivel del salón en el año elegido. */
    val periodoActual: PeriodoAcademicoDto?
        get() = salonSeleccionado?.let { periodoDe(it, periodos, anio) }
}

/** Mismo corte que `determinarNivelPorOrden` del web. */
fun nivelPorOrden(gradoOrden: Int): String = when (gradoOrden) {
    in 1..3 -> "Inicial"
    in 4..9 -> "Primaria"
    else -> "Secundaria"
}

fun periodoDe(salon: SalonAprobacionListDto, periodos: List<PeriodoAcademicoDto>, anio: Int): PeriodoAcademicoDto? =
    periodos.firstOrNull { it.nivel.equals(nivelPorOrden(salon.gradoOrden), ignoreCase = true) && it.anio == anio }

fun periodoCerrado(periodo: PeriodoAcademicoDto?): Boolean = periodo?.estadoCierre.equals("CERRADO", ignoreCase = true)

/** Rango del promedio que el backend acepta en una aprobación (paridad con web). */
fun promedioValido(promedio: Double?): Boolean = promedio == null || promedio in 0.0..20.0

class AprobacionViewModel(
    private val aprobacionApi: AprobacionApi,
    private val periodoApi: PeriodoAcademicoApi,
    private val sesion: Sesion,
    private val permisosRepository: PermisosRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AprobacionUiState())
    val uiState: StateFlow<AprobacionUiState> = _uiState

    /**
     * Aprobar exige `APROBACION_MANAGE`, que en el catálogo solo tienen los administrativos. Sin ella
     * la pantalla queda en consulta: así un profesor no toca botones que el backend rechazaría con 403.
     */
    val puedeAprobar: Boolean get() = permisosRepository.tieneCapability(CAP_GESTIONAR)

    /** Los accesos a asistencia y notas apuntan a pantallas del profesor. */
    val esProfesor: Boolean get() = sesion.getRol() == Rol.PROFESOR

    init {
        cargarSalones()
    }

    fun cambiarAnio(anio: Int) {
        if (anio == _uiState.value.anio) return
        _uiState.value = _uiState.value.copy(anio = anio, salonSeleccionado = null, estudiantes = emptyList(), seleccionados = emptySet())
        cargarSalones()
    }

    private fun cargarSalones() {
        val anio = _uiState.value.anio
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val periodosAsync = async { runCatching { periodoApi.listarPorAnio(anio) }.getOrNull() }
                val resp = if (sesion.getRol() in Rol.ADMINISTRATIVOS)
                    aprobacionApi.getSalonesAdmin(anio)
                else
                    aprobacionApi.getSalonesProfesor(anio)
                val periodos = periodosAsync.await()?.takeIf { it.isSuccessful }?.body()?.data.orEmpty()
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        // Los salones sin estudiantes no tienen nada que aprobar (igual que el web)
                        salones = resp.body()?.data.orEmpty()
                            .filter { it.totalEstudiantes > 0 }
                            .sortedWith(compareBy({ it.gradoOrden }, { it.seccion })),
                        periodos = periodos
                    )
                } else {
                    _uiState.value = _uiState.value.copy(isLoading = false, error = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("AprobacionVM", "Error cargando salones", e)
                _uiState.value = _uiState.value.copy(isLoading = false, error = e.message ?: "Error de conexión")
            }
        }
    }

    fun seleccionarSalon(salon: SalonAprobacionListDto) {
        _uiState.value = _uiState.value.copy(salonSeleccionado = salon, estudiantes = emptyList(), seleccionados = emptySet())
        cargarEstudiantes()
    }

    private fun cargarEstudiantes() {
        val s = _uiState.value
        val salon = s.salonSeleccionado ?: return
        val periodo = s.periodoActual
        if (periodo == null) {
            _uiState.value = s.copy(errorEstudiantes = "No hay un periodo académico de ${nivelPorOrden(salon.gradoOrden)} para ${s.anio}.")
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(cargandoEstudiantes = true, errorEstudiantes = null)
            try {
                val resp = aprobacionApi.getEstudiantesSalon(salon.id, periodo.id)
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(
                        cargandoEstudiantes = false,
                        estudiantes = resp.body()?.data.orEmpty().sortedBy { it.estudianteNombre }
                    )
                } else {
                    _uiState.value = _uiState.value.copy(cargandoEstudiantes = false, errorEstudiantes = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("AprobacionVM", "Error cargando estudiantes", e)
                _uiState.value = _uiState.value.copy(cargandoEstudiantes = false, errorEstudiantes = e.message)
            }
        }
    }

    /** [estado] es [EstadoAprobacion.APROBADO] o [EstadoAprobacion.DESAPROBADO]. */
    fun aprobar(est: AprobacionEstudianteListDto, estado: String) {
        val s = _uiState.value
        val salon = s.salonSeleccionado ?: return
        val periodo = s.periodoActual?.takeIf { periodoCerrado(it) } ?: return
        if (!promedioValido(est.promedioFinal)) {
            _uiState.value = s.copy(errorGuardado = "El promedio de ${est.estudianteNombre} está fuera de 0–20")
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null, mensajeExito = null)
            try {
                val resp = aprobacionApi.aprobarEstudiante(
                    AprobarEstudianteRequest(
                        estudianteId = est.estudianteId, salonId = salon.id, periodoId = periodo.id,
                        estado = estado, promedioFinal = est.promedioFinal
                    )
                )
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(guardando = false, mensajeExito = "Estado actualizado")
                    recargarTodo()
                } else {
                    _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("AprobacionVM", "Error aprobando", e)
                _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = e.message)
            }
        }
    }

    fun alternarSeleccion(estudianteId: Int) {
        val actual = _uiState.value.seleccionados
        _uiState.value = _uiState.value.copy(
            seleccionados = if (estudianteId in actual) actual - estudianteId else actual + estudianteId
        )
    }

    /** El atajo habitual de fin de año: marcar a todos los que siguen pendientes. */
    fun seleccionarPendientes() {
        _uiState.value = _uiState.value.copy(
            seleccionados = _uiState.value.estudiantes
                .filter { it.estado.ifBlank { EstadoAprobacion.PENDIENTE }.equals(EstadoAprobacion.PENDIENTE, ignoreCase = true) }
                .map { it.estudianteId }.toSet()
        )
    }

    fun limpiarSeleccion() {
        _uiState.value = _uiState.value.copy(seleccionados = emptySet())
    }

    fun pedirConfirmacionLote(estado: String) {
        if (_uiState.value.seleccionados.isNotEmpty()) _uiState.value = _uiState.value.copy(confirmarLote = estado)
    }

    fun cancelarLote() {
        _uiState.value = _uiState.value.copy(confirmarLote = null)
    }

    fun confirmarLote() {
        val s = _uiState.value
        val estado = s.confirmarLote ?: return
        val salon = s.salonSeleccionado ?: return
        val periodo = s.periodoActual?.takeIf { periodoCerrado(it) } ?: return
        val lote = s.estudiantes.filter { it.estudianteId in s.seleccionados }
        val invalidos = lote.filterNot { promedioValido(it.promedioFinal) }
        if (invalidos.isNotEmpty()) {
            _uiState.value = s.copy(
                confirmarLote = null,
                errorGuardado = "Promedio fuera de 0–20: ${invalidos.joinToString { it.estudianteNombre }}"
            )
            return
        }
        _uiState.value = s.copy(confirmarLote = null)
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null, mensajeExito = null)
            try {
                val resp = aprobacionApi.aprobarMasivo(
                    AprobacionMasivaRequest(
                        salonId = salon.id,
                        periodoId = periodo.id,
                        aprobaciones = lote.map { AprobacionItemRequest(it.estudianteId, estado, promedioFinal = it.promedioFinal) }
                    )
                )
                if (resp.isSuccessful) {
                    val r = resp.body()?.data
                    _uiState.value = _uiState.value.copy(
                        guardando = false,
                        seleccionados = emptySet(),
                        // El lote no es atómico: si algo falló hay que decirlo, no solo "listo"
                        mensajeExito = if (r == null || r.failed == 0) "${lote.size} estudiantes actualizados" else null,
                        errorGuardado = if (r != null && r.failed > 0) "Se actualizaron ${r.succeeded} de ${r.total}; ${r.failed} fallaron" else null
                    )
                    recargarTodo()
                } else {
                    _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("AprobacionVM", "Error en aprobación masiva", e)
                _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = e.message)
            }
        }
    }

    /** Tras aprobar cambian la lista del salón y los totales de la cabecera. */
    private fun recargarTodo() {
        cargarEstudiantes()
        cargarSalonesSinPerderSeleccion()
    }

    private fun cargarSalonesSinPerderSeleccion() {
        val anio = _uiState.value.anio
        viewModelScope.launch {
            try {
                val resp = if (sesion.getRol() in Rol.ADMINISTRATIVOS) aprobacionApi.getSalonesAdmin(anio)
                else aprobacionApi.getSalonesProfesor(anio)
                if (resp.isSuccessful) {
                    val salones = resp.body()?.data.orEmpty().filter { it.totalEstudiantes > 0 }
                        .sortedWith(compareBy({ it.gradoOrden }, { it.seccion }))
                    _uiState.value = _uiState.value.copy(
                        salones = salones,
                        salonSeleccionado = _uiState.value.salonSeleccionado?.let { sel -> salones.firstOrNull { it.id == sel.id } ?: sel }
                    )
                }
            } catch (e: Exception) {
                Log.w("AprobacionVM", "Error refrescando totales", e)
            }
        }
    }

    fun volverASalones() {
        _uiState.value = _uiState.value.copy(salonSeleccionado = null, estudiantes = emptyList(), seleccionados = emptySet())
    }

    fun limpiarMensajes() {
        _uiState.value = _uiState.value.copy(errorGuardado = null, mensajeExito = null)
    }

    fun recargar() {
        if (_uiState.value.salonSeleccionado != null) cargarEstudiantes() else cargarSalones()
    }

    private companion object {
        const val CAP_GESTIONAR = "APROBACION_MANAGE"
    }
}
