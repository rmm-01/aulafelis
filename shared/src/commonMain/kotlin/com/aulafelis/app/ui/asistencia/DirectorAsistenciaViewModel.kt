package com.aulafelis.app.ui.asistencia

import kotlinx.datetime.number
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aulafelis.app.core.logging.Log
import com.aulafelis.app.data.network.api.AsistenciaApi
import com.aulafelis.app.data.network.dto.asistencia.AsistenciaAsistenteAdminDto
import com.aulafelis.app.data.network.dto.asistencia.AsistenciaDiaDto
import com.aulafelis.app.data.network.dto.asistencia.AsistenciaProfesorDto
import com.aulafelis.app.data.network.dto.asistencia.AsistenciaDetalleDto
import com.aulafelis.app.data.network.dto.asistencia.JustificarAsistenciaRequest
import com.aulafelis.app.data.network.dto.asistencia.EstadisticasDiaDto
import com.aulafelis.app.data.network.dto.asistencia.EstadisticasMultiRolDiaDto
import com.aulafelis.app.data.network.dto.asistencia.EstudianteAsistenciaDto
import com.aulafelis.app.data.network.dto.asistencia.EstadisticasSalonDto
import com.aulafelis.app.data.network.dto.asistencia.ProfesorSedeDto
import com.aulafelis.app.data.network.dto.asistencia.ReporteFiltradoAsistenciaDto
import com.aulafelis.app.data.network.dto.asistencia.SalonDto
import com.aulafelis.app.data.network.dto.asistencia.BimestreAsistenciaDto
import com.aulafelis.app.core.archivos.MimeTypes
import com.aulafelis.app.core.archivos.VisorArchivos
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import com.aulafelis.app.core.util.DateFormatters
import kotlinx.datetime.LocalDate
import com.aulafelis.app.data.network.extensions.errorMessage

enum class VistaAsistencia { DIA, MES }

fun esVeranoActual(): Boolean {
    val mes = DateFormatters.hoyLocal().month.number
    return mes == 1 || mes == 2
}

data class ParametrosRango(val rango: String, val fecha: String, val bimestreId: Int?)

data class DirectorAsistenciaState(
    val isLoading: Boolean = false,
    val error: String? = null,

    val vista: VistaAsistencia = VistaAsistencia.DIA,

    // Salones
    val salones: List<SalonDto> = emptyList(),
    val salonSeleccionado: SalonDto? = null,

    // Filtro período
    val esVerano: Boolean = esVeranoActual(),
    val salonesFiltrados: List<SalonDto> = emptyList(),

    // Vista Día
    val estadisticasGlobales: EstadisticasDiaDto? = null,
    val estadisticasMultiRol: EstadisticasMultiRolDiaDto? = null,
    val fechaSeleccionada: LocalDate = DateFormatters.hoyLocal(),
    val asistenciaSalon: AsistenciaDiaDto? = null,
    val cargandoSalon: Boolean = false,

    // Vista Mes — reporte matriz
    val mesSeleccionado: Int = DateFormatters.hoyLocal().month.number,
    val anioSeleccionado: Int = DateFormatters.hoyLocal().year,
    val rangoReporte: String = "mes", // "mes" | "semana" | "bimestre" — ver ReportesAsistenciaController
    val bimestres: List<BimestreAsistenciaDto> = emptyList(),
    val bimestreSeleccionado: BimestreAsistenciaDto? = null,
    val fechaSemana: LocalDate = DateFormatters.hoyLocal(), // fecha ancla cuando rangoReporte == "semana"
    val asistenciaMensual: List<EstudianteAsistenciaDto> = emptyList(),
    val cargandoMes: Boolean = false,
    val filtroReporte: String = "todos",
    val reporteMensual: ReporteFiltradoAsistenciaDto? = null,
    val reporteMensualProfesores: ReporteFiltradoAsistenciaDto? = null,
    val reporteMensualAdmin: ReporteFiltradoAsistenciaDto? = null,
    val cargandoMesProfesores: Boolean = false,
    val cargandoMesAdmin: Boolean = false,

    // Profesores - lista
    val profesores: List<ProfesorSedeDto> = emptyList(),
    val profesoresCargados: Boolean = false,

    // Profesores - asistencia del día
    val asistenciaProfesores: List<AsistenciaProfesorDto> = emptyList(),
    val estadisticasProfesores: EstadisticasSalonDto? = null,
    val cargandoProfesoresAsistencia: Boolean = false,

    // Asistentes Admin - asistencia del día (tab 2, día-only)
    val asistenciaAsistentesAdmin: List<AsistenciaAsistenteAdminDto> = emptyList(),
    val estadisticasAsistentesAdmin: EstadisticasSalonDto? = null,
    val cargandoAsistentesAdmin: Boolean = false,

    // Staff genérico — Coordinadores (C), Promotores (M), Directores (D)
    val asistenciaCoordinadores: List<AsistenciaAsistenteAdminDto> = emptyList(),
    val estadisticasCoordinadores: EstadisticasSalonDto? = null,
    val cargandoCoordinadores: Boolean = false,

    val asistenciaPromotores: List<AsistenciaAsistenteAdminDto> = emptyList(),
    val estadisticasPromotores: EstadisticasSalonDto? = null,
    val cargandoPromotores: Boolean = false,

    val asistenciaDirectores: List<AsistenciaAsistenteAdminDto> = emptyList(),
    val estadisticasDirectores: EstadisticasSalonDto? = null,
    val cargandoDirectores: Boolean = false,

    val reporteMensualCoordinadores: ReporteFiltradoAsistenciaDto? = null,
    val cargandoMesCoordinadores: Boolean = false,
    val reporteMensualPromotores: ReporteFiltradoAsistenciaDto? = null,
    val cargandoMesPromotores: Boolean = false,
    val reporteMensualDirectores: ReporteFiltradoAsistenciaDto? = null,
    val cargandoMesDirectores: Boolean = false,

    // Justificación
    val guardando: Boolean = false,
    val errorGuardado: String? = null,
    val mensajeExito: String? = null
)

class DirectorAsistenciaViewModel(
    private val asistenciaApi: AsistenciaApi,
    private val visorArchivos: VisorArchivos
) : ViewModel() {

    private val _state = MutableStateFlow(DirectorAsistenciaState(isLoading = true))
    val state: StateFlow<DirectorAsistenciaState> = _state.asStateFlow()

    private val dateFormatter = DateFormatters.API_DATE

    init {
        cargarDatosIniciales()
        cargarBimestres()
    }

    fun recargar() { cargarDatosIniciales() }

    private fun cargarDatosIniciales() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null)
            try {
                val fechaStr = _state.value.fechaSeleccionada.toString()
                val salonesDeferred = async { asistenciaApi.getSalonesDirector() }
                val estadDeferred = async { asistenciaApi.getEstadisticasDia(fechaStr) }
                val multiRolDeferred = async { asistenciaApi.getEstadisticasMultiRol(fechaStr) }

                val salonesResp = salonesDeferred.await()
                val estadResp = estadDeferred.await()
                val multiRolResp = multiRolDeferred.await()

                val todosSalones = if (salonesResp.isSuccessful)
                    (salonesResp.body()?.data ?: emptyList())
                        .sortedWith(compareBy({ it.graOrden }, { it.seccion }))
                else emptyList()

                _state.value = _state.value.copy(
                    isLoading = false,
                    salones = todosSalones,
                    salonesFiltrados = filtrarSalonesPorPeriodo(todosSalones, _state.value.esVerano),
                    estadisticasGlobales = if (estadResp.isSuccessful) estadResp.body()?.data else null,
                    estadisticasMultiRol = if (multiRolResp.isSuccessful) multiRolResp.body()?.data else null
                )
            } catch (e: Exception) {
                Log.w("DirectorAsistenciaVM", "Error cargando datos iniciales", e)
                _state.value = _state.value.copy(isLoading = false, error = e.message)
            }
        }
    }

    fun cambiarPeriodo(esVerano: Boolean) {
        _state.value = _state.value.copy(
            esVerano = esVerano,
            salonesFiltrados = filtrarSalonesPorPeriodo(_state.value.salones, esVerano),
            salonSeleccionado = null,
            asistenciaSalon = null
        )
    }

    private fun filtrarSalonesPorPeriodo(salones: List<SalonDto>, esVerano: Boolean): List<SalonDto> {
        return salones.filter { salon ->
            if (esVerano) salon.seccion.uppercase() == "V"
            else salon.seccion.uppercase() != "V"
        }
    }

    fun cambiarVista(vista: VistaAsistencia) {
        if (_state.value.vista == vista) return
        _state.value = _state.value.copy(
            vista = vista,
            asistenciaSalon = null,
            asistenciaMensual = emptyList()
        )
        val salon = _state.value.salonSeleccionado ?: return
        if (vista == VistaAsistencia.DIA) {
            cargarDiaSalon(salon)
        } else {
            cargarMesSalon(salon)
        }
    }

    fun cambiarFecha(fecha: LocalDate, tabActivo: Int = 0) {
        _state.value = _state.value.copy(
            fechaSeleccionada = fecha,
            asistenciaSalon = null,
            estadisticasGlobales = null,
            estadisticasMultiRol = null,
            asistenciaProfesores = emptyList(),
            estadisticasProfesores = null
        )
        viewModelScope.launch {
            try {
                val fechaStr = fecha.toString()
                val estadDeferred = async { asistenciaApi.getEstadisticasDia(fechaStr) }
                val multiRolDeferred = async { asistenciaApi.getEstadisticasMultiRol(fechaStr) }
                val estadResp = estadDeferred.await()
                val multiRolResp = multiRolDeferred.await()
                _state.value = _state.value.copy(
                    estadisticasGlobales = if (estadResp.isSuccessful) estadResp.body()?.data else null,
                    estadisticasMultiRol = if (multiRolResp.isSuccessful) multiRolResp.body()?.data else null
                )
            } catch (e: Exception) {
                Log.w("DirectorAsistenciaVM", "Error cargando estadísticas del día", e)
            }
        }
        when (tabActivo) {
            1 -> cargarProfesoresAsistencia()
            2 -> cargarAsistentesAdmin()
            3 -> cargarStaff("C")
            4 -> cargarStaff("M")
            5 -> cargarStaff("D")
            else -> {
                val salon = _state.value.salonSeleccionado
                if (salon != null && salon.tieneBiometrico) cargarDiaSalon(salon)
            }
        }
    }

    /**
     * Rango, fecha ancla y bimestre de un reporte. El backend solo acepta `bimestre` para
     * estudiantes (REPORTE_BIMESTRE_SOLO_ESTUDIANTES): las pestañas de personal caen a `mes`.
     */
    private fun parametrosRango(s: DirectorAsistenciaState, tipoPersona: String): ParametrosRango {
        val bimestre = s.bimestreSeleccionado
        return when {
            s.rangoReporte == "bimestre" && tipoPersona == "E" && bimestre != null ->
                ParametrosRango("bimestre", bimestre.fechaInicio.take(10), bimestre.id)
            s.rangoReporte == "semana" -> ParametrosRango("semana", s.fechaSemana.toString(), null)
            else -> ParametrosRango("mes", LocalDate(s.anioSeleccionado, s.mesSeleccionado, 1).toString(), null)
        }
    }

    fun seleccionarBimestre(bimestre: BimestreAsistenciaDto, tabActivo: Int = 0) {
        _state.value = _state.value.copy(rangoReporte = "bimestre", bimestreSeleccionado = bimestre)
        recargarReporteTab(tabActivo)
    }

    private fun cargarBimestres() {
        viewModelScope.launch {
            try {
                val resp = asistenciaApi.getBimestres(_state.value.anioSeleccionado)
                val lista = if (resp.isSuccessful) resp.body()?.data.orEmpty() else emptyList()
                val hoy = DateFormatters.hoyLocal().toString()
                _state.value = _state.value.copy(
                    bimestres = lista,
                    // Por defecto el bimestre en curso, o el último ya iniciado.
                    bimestreSeleccionado = lista.firstOrNull { hoy in it.fechaInicio.take(10)..it.fechaFin.take(10) }
                        ?: lista.lastOrNull { it.fechaInicio.take(10) <= hoy }
                )
            } catch (e: Exception) {
                Log.w("DirectorAsistenciaVM", "Error cargando bimestres", e)
            }
        }
    }

    fun cambiarRangoReporte(rango: String, tabActivo: Int = 0) {
        _state.value = _state.value.copy(rangoReporte = rango)
        recargarReporteTab(tabActivo)
    }

    fun cambiarFechaSemana(fecha: LocalDate, tabActivo: Int = 0) {
        _state.value = _state.value.copy(fechaSemana = fecha)
        recargarReporteTab(tabActivo)
    }

    private fun recargarReporteTab(tabActivo: Int) {
        when (tabActivo) {
            0 -> {
                val salon = _state.value.salonSeleccionado
                if (salon != null && salon.tieneBiometrico) cargarMesSalon(salon)
            }
            1 -> cargarMesProfesores()
            2 -> cargarMesAdmin()
            3 -> cargarMesStaff("C")
            4 -> cargarMesStaff("M")
            5 -> cargarMesStaff("D")
        }
    }

    fun cambiarMes(mes: Int, anio: Int) {
        _state.value = _state.value.copy(
            mesSeleccionado = mes,
            anioSeleccionado = anio,
            asistenciaMensual = emptyList()
        )
        val salon = _state.value.salonSeleccionado ?: return
        if (salon.tieneBiometrico) cargarMesSalon(salon)
    }

    fun seleccionarSalon(salon: SalonDto) {
        _state.value = _state.value.copy(
            salonSeleccionado = salon,
            asistenciaSalon = null,
            asistenciaMensual = emptyList(),
            cargandoSalon = false,
            cargandoMes = false
        )
        if (!salon.tieneBiometrico) return  // INV-C11

        if (_state.value.vista == VistaAsistencia.DIA) {
            cargarDiaSalon(salon)
        } else {
            cargarMesSalon(salon)
        }
    }

    fun deseleccionarSalon() {
        _state.value = _state.value.copy(
            salonSeleccionado = null,
            asistenciaSalon = null,
            asistenciaMensual = emptyList()
        )
    }

    private fun cargarDiaSalon(salon: SalonDto) {
        _state.value = _state.value.copy(cargandoSalon = true, error = null)
        viewModelScope.launch {
            try {
                val fecha = _state.value.fechaSeleccionada.toString()
                val resp = asistenciaApi.getAsistenciaDiaSalon(
                    grado = salon.grado,
                    seccion = salon.seccion,
                    fecha = fecha
                )
                _state.value = _state.value.copy(
                    cargandoSalon = false,
                    asistenciaSalon = if (resp.isSuccessful) resp.body()?.data else null,
                    error = if (!resp.isSuccessful) resp.errorMessage() else null
                )
            } catch (e: Exception) {
                Log.w("DirectorAsistenciaVM", "Error cargando asistencia del salón", e)
                _state.value = _state.value.copy(cargandoSalon = false, error = e.message)
            }
        }
    }

    private fun cargarMesSalon(salon: SalonDto) {
        _state.value = _state.value.copy(cargandoMes = true, error = null)
        viewModelScope.launch {
            try {
                val s = _state.value
                val rango = parametrosRango(s, "E")
                val salonParam = "${salon.grado} ${salon.seccion}"
                val resp = asistenciaApi.getReporteAsistencia(
                    filtro = s.filtroReporte,
                    rango = rango.rango,
                    fecha = rango.fecha, bimestreId = rango.bimestreId,
                    salones = salonParam,
                    tipoPersona = "E"
                )
                val reporte = if (resp.isSuccessful) resp.body()?.data else null
                val estudiantes = reporte?.salones?.firstOrNull()?.estudiantes ?: emptyList()
                _state.value = _state.value.copy(
                    cargandoMes = false,
                    reporteMensual = reporte,
                    asistenciaMensual = emptyList(),
                    error = if (!resp.isSuccessful) resp.errorMessage() else null
                )
            } catch (e: Exception) {
                Log.w("DirectorAsistenciaVM", "Error cargando reporte mensual", e)
                _state.value = _state.value.copy(cargandoMes = false, error = e.message)
            }
        }
    }

    fun cargarMesProfesores() {
        _state.value = _state.value.copy(cargandoMesProfesores = true, error = null)
        viewModelScope.launch {
            try {
                val s = _state.value
                val rango = parametrosRango(s, "P")
                val resp = asistenciaApi.getReporteAsistencia(
                    filtro = s.filtroReporte,
                    rango = rango.rango,
                    fecha = rango.fecha, bimestreId = rango.bimestreId,
                    salones = null,
                    tipoPersona = "P"
                )
                _state.value = _state.value.copy(
                    cargandoMesProfesores = false,
                    reporteMensualProfesores = if (resp.isSuccessful) resp.body()?.data else null,
                    error = if (!resp.isSuccessful) resp.errorMessage() else null
                )
            } catch (e: Exception) {
                Log.w("DirectorAsistenciaVM", "Error cargando reporte mensual de profesores", e)
                _state.value = _state.value.copy(cargandoMesProfesores = false, error = e.message)
            }
        }
    }

    fun cargarMesAdmin() {
        _state.value = _state.value.copy(cargandoMesAdmin = true, error = null)
        viewModelScope.launch {
            try {
                val s = _state.value
                val rango = parametrosRango(s, "A")
                val resp = asistenciaApi.getReporteAsistencia(
                    filtro = s.filtroReporte,
                    rango = rango.rango,
                    fecha = rango.fecha, bimestreId = rango.bimestreId,
                    salones = null,
                    tipoPersona = "A"
                )
                _state.value = _state.value.copy(
                    cargandoMesAdmin = false,
                    reporteMensualAdmin = if (resp.isSuccessful) resp.body()?.data else null,
                    error = if (!resp.isSuccessful) resp.errorMessage() else null
                )
            } catch (e: Exception) {
                Log.w("DirectorAsistenciaVM", "Error cargando reporte mensual de admin", e)
                _state.value = _state.value.copy(cargandoMesAdmin = false, error = e.message)
            }
        }
    }

    fun cambiarFiltroReporte(filtro: String, tabActivo: Int = 0) {
        _state.value = _state.value.copy(filtroReporte = filtro)
        recargarReporteTab(tabActivo)
    }

    fun cargarProfesoresAsistencia() {
        _state.value = _state.value.copy(cargandoProfesoresAsistencia = true, error = null)
        viewModelScope.launch {
            try {
                val fecha = _state.value.fechaSeleccionada.toString()
                val resp = asistenciaApi.getAsistenciaDiaProfesores(fecha)
                val body = if (resp.isSuccessful) resp.body()?.data else null
                _state.value = _state.value.copy(
                    cargandoProfesoresAsistencia = false,
                    asistenciaProfesores = body?.profesores?.sortedBy { it.nombreCompleto } ?: emptyList(),
                    estadisticasProfesores = body?.estadisticas
                )
            } catch (e: Exception) {
                Log.w("DirectorAsistenciaVM", "Error cargando asistencia de profesores del día", e)
                _state.value = _state.value.copy(cargandoProfesoresAsistencia = false, error = e.message)
            }
        }
    }

    fun cargarAsistentesAdmin() {
        _state.value = _state.value.copy(cargandoAsistentesAdmin = true, error = null)
        viewModelScope.launch {
            try {
                val fecha = _state.value.fechaSeleccionada.toString()
                val resp = asistenciaApi.getAsistenciaDiaAsistentesAdmin(fecha)
                val body = if (resp.isSuccessful) resp.body()?.data else null
                _state.value = _state.value.copy(
                    cargandoAsistentesAdmin = false,
                    asistenciaAsistentesAdmin = body?.asistentesAdmin?.sortedBy { it.nombreCompleto } ?: emptyList(),
                    estadisticasAsistentesAdmin = body?.estadisticas
                )
            } catch (e: Exception) {
                Log.w("DirectorAsistenciaVM", "Error cargando asistencia de asistentes admin del día", e)
                _state.value = _state.value.copy(cargandoAsistentesAdmin = false, error = e.message)
            }
        }
    }

    fun cargarProfesores() {
        if (_state.value.profesoresCargados) return
        viewModelScope.launch {
            try {
                val resp = asistenciaApi.getProfesoresDirector()
                _state.value = _state.value.copy(
                    profesores = if (resp.isSuccessful)
                        (resp.body()?.data ?: emptyList()).sortedBy { it.nombreCompleto }
                    else emptyList(),
                    profesoresCargados = true
                )
            } catch (e: Exception) {
                Log.w("DirectorAsistenciaVM", "Error cargando profesores director", e)
                _state.value = _state.value.copy(error = e.message)
            }
        }
    }

    fun cargarStaff(tipoPersona: String) {
        val cargandoUpdate: DirectorAsistenciaState.() -> DirectorAsistenciaState = when (tipoPersona) {
            "C" -> { { copy(cargandoCoordinadores = true, error = null) } }
            "M" -> { { copy(cargandoPromotores = true, error = null) } }
            else -> { { copy(cargandoDirectores = true, error = null) } }
        }
        _state.value = _state.value.cargandoUpdate()
        viewModelScope.launch {
            try {
                val fecha = _state.value.fechaSeleccionada.toString()
                val resp = asistenciaApi.getAsistenciaDiaStaff(tipoPersona, fecha)
                val body = if (resp.isSuccessful) resp.body()?.data else null
                val lista = body?.staff?.sortedBy { it.nombreCompleto } ?: emptyList()
                val est = body?.estadisticas
                _state.value = when (tipoPersona) {
                    "C" -> _state.value.copy(cargandoCoordinadores = false, asistenciaCoordinadores = lista, estadisticasCoordinadores = est)
                    "M" -> _state.value.copy(cargandoPromotores = false, asistenciaPromotores = lista, estadisticasPromotores = est)
                    else -> _state.value.copy(cargandoDirectores = false, asistenciaDirectores = lista, estadisticasDirectores = est)
                }
            } catch (e: Exception) {
                Log.w("DirectorAsistenciaVM", "Error cargando staff $tipoPersona", e)
                _state.value = when (tipoPersona) {
                    "C" -> _state.value.copy(cargandoCoordinadores = false)
                    "M" -> _state.value.copy(cargandoPromotores = false)
                    else -> _state.value.copy(cargandoDirectores = false)
                }
            }
        }
    }

    fun cargarMesStaff(tipoPersona: String) {
        val cargandoUpdate: DirectorAsistenciaState.() -> DirectorAsistenciaState = when (tipoPersona) {
            "C" -> { { copy(cargandoMesCoordinadores = true, error = null) } }
            "M" -> { { copy(cargandoMesPromotores = true, error = null) } }
            else -> { { copy(cargandoMesDirectores = true, error = null) } }
        }
        _state.value = _state.value.cargandoUpdate()
        viewModelScope.launch {
            try {
                val s = _state.value
                val rango = parametrosRango(s, tipoPersona)
                val resp = asistenciaApi.getReporteAsistencia(
                    filtro = s.filtroReporte,
                    rango = rango.rango,
                    fecha = rango.fecha, bimestreId = rango.bimestreId,
                    salones = null,
                    tipoPersona = tipoPersona
                )
                val reporte = if (resp.isSuccessful) resp.body()?.data else null
                _state.value = when (tipoPersona) {
                    "C" -> _state.value.copy(cargandoMesCoordinadores = false, reporteMensualCoordinadores = reporte)
                    "M" -> _state.value.copy(cargandoMesPromotores = false, reporteMensualPromotores = reporte)
                    else -> _state.value.copy(cargandoMesDirectores = false, reporteMensualDirectores = reporte)
                }
            } catch (e: Exception) {
                Log.w("DirectorAsistenciaVM", "Error cargando mes staff $tipoPersona", e)
                _state.value = when (tipoPersona) {
                    "C" -> _state.value.copy(cargandoMesCoordinadores = false)
                    "M" -> _state.value.copy(cargandoMesPromotores = false)
                    else -> _state.value.copy(cargandoMesDirectores = false)
                }
            }
        }
    }

    fun justificarAsistencia(estudianteId: Int, fecha: String, observacion: String) {
        _state.value = _state.value.copy(guardando = true, errorGuardado = null)
        viewModelScope.launch {
            try {
                val resp = asistenciaApi.justificarAsistencia(
                    JustificarAsistenciaRequest(
                        estudianteId = estudianteId,
                        fecha = fecha,
                        observacion = observacion
                    )
                )
                if (resp.isSuccessful) {
                    _state.value = _state.value.copy(
                        guardando = false,
                        mensajeExito = "Asistencia justificada"
                    )
                    _state.value.salonSeleccionado?.let { cargarDiaSalon(it) }
                } else {
                    _state.value = _state.value.copy(guardando = false, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("DirectorAsistenciaVM", "Error justificando asistencia", e)
                _state.value = _state.value.copy(guardando = false, errorGuardado = e.message)
            }
        }
    }

    fun quitarJustificacion(estudianteId: Int, fecha: String) {
        _state.value = _state.value.copy(guardando = true, errorGuardado = null)
        viewModelScope.launch {
            try {
                val resp = asistenciaApi.justificarAsistencia(
                    JustificarAsistenciaRequest(
                        estudianteId = estudianteId,
                        fecha = fecha,
                        observacion = "",
                        quitar = true
                    )
                )
                if (resp.isSuccessful) {
                    _state.value = _state.value.copy(
                        guardando = false,
                        mensajeExito = "Justificación removida"
                    )
                    _state.value.salonSeleccionado?.let { cargarDiaSalon(it) }
                } else {
                    _state.value = _state.value.copy(guardando = false, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("DirectorAsistenciaVM", "Error quitando justificación", e)
                _state.value = _state.value.copy(guardando = false, errorGuardado = e.message)
            }
        }
    }

    fun descargarReportePdf(tipoPersona: String = "E", salones: String? = null) {
        _state.value = _state.value.copy(guardando = true, errorGuardado = null)
        viewModelScope.launch {
            try {
                val s = _state.value
                val rango = parametrosRango(s, tipoPersona)
                val resp = asistenciaApi.descargarReportePdf(
                    filtro = s.filtroReporte, rango = rango.rango, fecha = rango.fecha, bimestreId = rango.bimestreId,
                    salones = salones, tipoPersona = tipoPersona
                )
                if (resp.isSuccessful) {
                    val bytes = resp.body() ?: return@launch
                    visorArchivos.abrirDescarga(
                        bytes = bytes,
                        nombre = "reporte_asistencia_${s.mesSeleccionado}_${s.anioSeleccionado}.pdf",
                        mimeType = MimeTypes.PDF
                    )
                    _state.value = _state.value.copy(guardando = false)
                } else {
                    _state.value = _state.value.copy(guardando = false, errorGuardado = "Error descargando PDF")
                }
            } catch (e: Exception) {
                Log.w("DirectorAsistenciaVM", "Error descargando reporte PDF", e)
                _state.value = _state.value.copy(guardando = false, errorGuardado = e.message)
            }
        }
    }

    fun descargarReporteExcel(tipoPersona: String = "E", salones: String? = null) {
        _state.value = _state.value.copy(guardando = true, errorGuardado = null)
        viewModelScope.launch {
            try {
                val s = _state.value
                val rango = parametrosRango(s, tipoPersona)
                val resp = asistenciaApi.descargarReporteExcel(
                    filtro = s.filtroReporte, rango = rango.rango, fecha = rango.fecha, bimestreId = rango.bimestreId,
                    salones = salones, tipoPersona = tipoPersona
                )
                if (resp.isSuccessful) {
                    val bytes = resp.body() ?: return@launch
                    visorArchivos.abrirDescarga(
                        bytes = bytes,
                        nombre = "reporte_asistencia_${s.mesSeleccionado}_${s.anioSeleccionado}.xlsx",
                        mimeType = MimeTypes.EXCEL
                    )
                    _state.value = _state.value.copy(guardando = false)
                } else {
                    _state.value = _state.value.copy(guardando = false, errorGuardado = "Error descargando Excel")
                }
            } catch (e: Exception) {
                Log.w("DirectorAsistenciaVM", "Error descargando reporte Excel", e)
                _state.value = _state.value.copy(guardando = false, errorGuardado = e.message)
            }
        }
    }

    fun limpiarMensajes() {
        _state.value = _state.value.copy(errorGuardado = null, mensajeExito = null)
    }
}

/** Paridad con web (Cowork F-008): "A" (asistió) nunca se justifica aunque el backend diga lo contrario. */
fun puedeJustificar(detalle: AsistenciaDetalleDto?): Boolean =
    detalle != null && detalle.puedeJustificar && detalle.estadoCodigo != "A"
