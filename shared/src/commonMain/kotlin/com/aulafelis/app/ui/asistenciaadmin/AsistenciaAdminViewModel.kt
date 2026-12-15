package com.aulafelis.app.ui.asistenciaadmin

import kotlin.math.roundToLong
import androidx.compose.runtime.Stable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aulafelis.app.core.logging.Log
import com.aulafelis.app.core.session.Sesion
import com.aulafelis.app.core.util.DateFormatters
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.minus
import com.aulafelis.app.data.network.api.AsistenciaAdminApi
import com.aulafelis.app.data.network.api.AsistenciaApi
import com.aulafelis.app.core.archivos.MimeTypes
import com.aulafelis.app.core.archivos.VisorArchivos
import com.aulafelis.app.data.network.dto.asistencia.*
import com.aulafelis.app.data.network.dto.asistencia.EnviarCorreosAsistenciaRequest
import com.aulafelis.app.data.network.dto.asistencia.CrossChexSyncStatusDto
import com.aulafelis.app.data.network.dto.asistencia.EstadoAsistenciaDto
import com.aulafelis.app.data.network.extensions.errorMessage
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

enum class RangoDashboard(val label: String, val apiValue: String) {
    DIA("Día", "dia"),
    SEMANA("Semana", "semana"),
    MES("Mes", "mes")
}

data class KpiData(
    val porcentajeAsistencia: Double = 0.0,
    val ausencias: Int? = null,
    val tardanzas: Int? = null,
    val deltaPorcentaje: Double? = null,
    val deltaAusencias: Int? = null,
    val deltaTardanzas: Int? = null,
    val comparacionDisponible: Boolean = false,
    val conteosDisponibles: Boolean = true
)

data class BreakdownTipo(
    val tipo: String,
    val label: String,
    val porcentaje: Double
)

@Stable
data class AsistenciaAdminUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val registros: List<AsistenciaAdminListaDto> = emptyList(),
    val filtrados: List<AsistenciaAdminListaDto> = emptyList(),
    val estadisticas: AsistenciaAdminEstadisticasDto? = null,
    val fecha: String = DateFormatters.hoy(),
    val tipoPersona: String? = null,
    // Dashboard
    val rango: RangoDashboard = RangoDashboard.DIA,
    val kpi: KpiData = KpiData(),
    val breakdown: List<BreakdownTipo> = emptyList(),
    val cargandoDashboard: Boolean = false,
    val tendencia: TendenciaAsistenciaDto? = null,
    // CRUD
    val guardando: Boolean = false,
    val errorGuardado: String? = null,
    val operandoId: Int? = null,
    // Dialog
    val dialogAbierto: Boolean = false,
    val editando: AsistenciaAdminListaDto? = null,
    // Personas para selector
    val personas: List<PersonaParaSeleccionDto> = emptyList(),
    val buscandoPersonas: Boolean = false,
    val mensajeExito: String? = null,
    val sincronizando: Boolean = false,
    val syncStatus: CrossChexSyncStatusDto? = null,
    val estadosValidos: List<EstadoAsistenciaDto> = emptyList(),
    // Reporte de asistencia de una persona (PDF/Excel)
    val reporteAbierto: Boolean = false,
    val reportePersona: PersonaParaSeleccionDto? = null,
    val descargandoReporte: Boolean = false
)

/** Rangos rápidos del reporte por persona; el backend acepta hasta 366 días. */
enum class RangoReportePersona(val etiqueta: String) {
    MES_ACTUAL("Este mes"), ULTIMOS_30("Últimos 30 días"), ANIO_ESCOLAR("En lo que va del año")
}

fun RangoReportePersona.fechas(hoy: LocalDate): Pair<LocalDate, LocalDate> = when (this) {
    RangoReportePersona.MES_ACTUAL -> LocalDate(hoy.year, hoy.month, 1) to hoy
    RangoReportePersona.ULTIMOS_30 -> hoy.minus(29, DateTimeUnit.DAY) to hoy
    RangoReportePersona.ANIO_ESCOLAR -> LocalDate(hoy.year, 1, 1) to hoy
}

@OptIn(FlowPreview::class)
class AsistenciaAdminViewModel(
    private val api: AsistenciaAdminApi,
    sesion: Sesion,
    private val asistenciaApi: AsistenciaApi,
    private val visorArchivos: VisorArchivos
) : ViewModel() {

    val sedeId: Int = sesion.getSedeId().let { if (it == -1) 1 else it }

    private val _uiState = MutableStateFlow(AsistenciaAdminUiState(isLoading = true))
    val uiState: StateFlow<AsistenciaAdminUiState> = _uiState.asStateFlow()

    private val _busqueda = MutableStateFlow("")
    val busqueda: StateFlow<String> = _busqueda.asStateFlow()

    init {
        cargar()
        cargarDashboard()
        cargarEstadosValidos()
        viewModelScope.launch {
            combine(
                _busqueda.debounce(300),
                _uiState.map { it.registros }.distinctUntilChanged()
            ) { query, lista ->
                if (query.isBlank()) lista
                else lista.filter {
                    it.nombreCompleto.contains(query, ignoreCase = true) ||
                    it.dni.contains(query)
                }
            }.collect { filtrados ->
                _uiState.value = _uiState.value.copy(filtrados = filtrados)
            }
        }
    }

    fun buscar(query: String) { _busqueda.value = query }

    fun cambiarFecha(fecha: String) {
        _uiState.value = _uiState.value.copy(fecha = fecha)
        cargar()
        cargarDashboard()
    }

    fun cambiarTipoPersona(tipo: String?) {
        _uiState.value = _uiState.value.copy(tipoPersona = tipo)
        cargar()
    }

    fun cambiarRango(rango: RangoDashboard) {
        _uiState.value = _uiState.value.copy(rango = rango)
        cargarDashboard()
    }

    fun cargar() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val state = _uiState.value
                val respDia = api.getAsistenciaDia(state.fecha, sedeId, tipoPersona = state.tipoPersona)
                val respStats = api.getEstadisticas(state.fecha, sedeId, tipoPersona = state.tipoPersona)
                if (respDia.isSuccessful) {
                    val lista = respDia.body()?.data ?: emptyList()
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        registros = lista, filtrados = lista,
                        estadisticas = respStats.body()?.data
                    )
                } else {
                    _uiState.value = _uiState.value.copy(isLoading = false, error = respDia.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("AsistAdminVM", "Error cargando asistencia admin", e)
                _uiState.value = _uiState.value.copy(isLoading = false, error = e.message ?: "Error de conexión")
            }
        }
    }

    fun abrirDialogCrear() {
        _uiState.value = _uiState.value.copy(dialogAbierto = true, editando = null, errorGuardado = null)
    }

    fun abrirDialogEditar(registro: AsistenciaAdminListaDto) {
        _uiState.value = _uiState.value.copy(dialogAbierto = true, editando = registro, errorGuardado = null)
    }

    fun cerrarDialog() {
        _uiState.value = _uiState.value.copy(dialogAbierto = false, editando = null, errorGuardado = null, personas = emptyList())
    }

    // ─── Reporte por persona ──────────────────────────────────────────────────

    fun abrirReporte() {
        _uiState.value = _uiState.value.copy(reporteAbierto = true, reportePersona = null, personas = emptyList())
    }

    fun cerrarReporte() {
        _uiState.value = _uiState.value.copy(reporteAbierto = false, reportePersona = null, personas = emptyList())
    }

    fun seleccionarPersonaReporte(persona: PersonaParaSeleccionDto?) {
        _uiState.value = _uiState.value.copy(reportePersona = persona)
    }

    fun descargarReportePersona(rango: RangoReportePersona, excel: Boolean) {
        val persona = _uiState.value.reportePersona ?: return
        val (desde, hasta) = rango.fechas(DateFormatters.hoyLocal())
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(descargandoReporte = true, errorGuardado = null)
            try {
                val resp = if (excel) asistenciaApi.descargarReporteUsuarioExcel(
                    persona.estudianteId, persona.tipoPersona, persona.nombreCompleto, desde.toString(), hasta.toString()
                ) else asistenciaApi.descargarReporteUsuarioPdf(
                    persona.estudianteId, persona.tipoPersona, persona.nombreCompleto, desde.toString(), hasta.toString()
                )
                val bytes = resp.body()
                if (resp.isSuccessful && bytes != null) {
                    visorArchivos.abrirDescarga(
                        bytes = bytes,
                        nombre = "asistencia_${persona.dni}_${desde}_$hasta.${if (excel) "xlsx" else "pdf"}",
                        mimeType = if (excel) MimeTypes.EXCEL else MimeTypes.PDF
                    )
                    _uiState.value = _uiState.value.copy(descargandoReporte = false)
                } else {
                    _uiState.value = _uiState.value.copy(descargandoReporte = false, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("AsistAdminVM", "Error descargando reporte por persona", e)
                _uiState.value = _uiState.value.copy(descargandoReporte = false, errorGuardado = e.message)
            }
        }
    }

    fun buscarPersonas(termino: String, tipoPersona: String? = null) {
        if (termino.length < 2) return
        _uiState.value = _uiState.value.copy(buscandoPersonas = true)
        viewModelScope.launch {
            try {
                val resp = api.getPersonas(sedeId, termino, tipoPersona)
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(
                        buscandoPersonas = false,
                        personas = resp.body()?.data ?: emptyList()
                    )
                } else {
                    _uiState.value = _uiState.value.copy(buscandoPersonas = false)
                }
            } catch (e: Exception) {
                Log.w("AsistAdminVM", "Error buscando personas", e)
                _uiState.value = _uiState.value.copy(buscandoPersonas = false)
            }
        }
    }

    fun crearEntrada(request: CrearEntradaManualRequest) {
        _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null)
        viewModelScope.launch {
            try {
                val resp = api.crearEntrada(request)
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(guardando = false, dialogAbierto = false, mensajeExito = "Entrada registrada")
                    cargar()
                } else {
                    _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("AsistAdminVM", "Error creando entrada", e)
                _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = e.message ?: "Error")
            }
        }
    }

    fun crearSalida(request: CrearSalidaManualRequest) {
        _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null)
        viewModelScope.launch {
            try {
                val resp = api.crearSalida(request)
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(guardando = false, dialogAbierto = false, mensajeExito = "Salida registrada")
                    cargar()
                } else {
                    _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("AsistAdminVM", "Error creando salida", e)
                _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = e.message ?: "Error")
            }
        }
    }

    fun crearCompleta(request: CrearAsistenciaCompletaRequest) {
        _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null)
        viewModelScope.launch {
            try {
                val resp = api.crearCompleta(request)
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(guardando = false, dialogAbierto = false, mensajeExito = "Asistencia registrada")
                    cargar()
                } else {
                    _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("AsistAdminVM", "Error creando asistencia completa", e)
                _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = e.message ?: "Error")
            }
        }
    }

    fun actualizarHoras(id: Int, request: ActualizarHorasRequest) {
        _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null)
        viewModelScope.launch {
            try {
                val resp = api.actualizarHoras(id, request)
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(guardando = false, dialogAbierto = false, editando = null, mensajeExito = "Horas actualizadas")
                    cargar()
                } else {
                    _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("AsistAdminVM", "Error actualizando horas", e)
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
                _uiState.value = _uiState.value.copy(operandoId = null)
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(mensajeExito = "Registro eliminado")
                    cargar()
                }
            } catch (e: Exception) {
                Log.w("AsistAdminVM", "Error eliminando registro", e)
                _uiState.value = _uiState.value.copy(operandoId = null)
            }
        }
    }

    fun enviarCorreos(asistenciaIds: List<Int>) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null)
            try {
                val resp = api.enviarCorreos(EnviarCorreosAsistenciaRequest(asistenciaIds))
                if (resp.isSuccessful) {
                    val result = resp.body()?.data
                    _uiState.value = _uiState.value.copy(
                        guardando = false,
                        mensajeExito = "Correos encolados: ${result?.encolados ?: 0}"
                    )
                } else {
                    _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("AsistAdminVM", "Error enviando correos", e)
                _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = e.message ?: "Error")
            }
        }
    }

    fun sincronizarCrossChex() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(sincronizando = true, errorGuardado = null)
            try {
                val resp = api.sincronizarCrossChex(_uiState.value.fecha)
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(mensajeExito = "Sincronización iniciada")
                    consultarSyncActivo()
                } else {
                    _uiState.value = _uiState.value.copy(sincronizando = false, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("AsistAdminVM", "Error sincronizando CrossChex", e)
                _uiState.value = _uiState.value.copy(sincronizando = false, errorGuardado = e.message ?: "Error")
            }
        }
    }

    fun consultarSyncActivo() {
        viewModelScope.launch {
            try {
                val resp = api.getSyncActivo()
                if (resp.isSuccessful) {
                    val status = resp.body()?.data
                    _uiState.value = _uiState.value.copy(
                        syncStatus = status,
                        sincronizando = status != null && status.estado in listOf("QUEUED", "RUNNING")
                    )
                } else {
                    _uiState.value = _uiState.value.copy(sincronizando = false, syncStatus = null)
                }
            } catch (e: Exception) {
                Log.w("AsistAdminVM", "Error consultando sync activo", e)
                _uiState.value = _uiState.value.copy(sincronizando = false)
            }
        }
    }

    private fun cargarEstadosValidos() {
        viewModelScope.launch {
            try {
                val resp = api.getEstadosValidos()
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(estadosValidos = resp.body()?.data ?: emptyList())
                }
            } catch (e: Exception) {
                Log.w("AsistAdminVM", "Error cargando estados válidos", e)
            }
        }
    }

    private fun cargarDashboard() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(cargandoDashboard = true)
            try {
                val state = _uiState.value
                val fecha = state.fecha
                val rango = state.rango

                when (rango) {
                    RangoDashboard.DIA -> cargarDashboardDia(fecha)
                    RangoDashboard.SEMANA, RangoDashboard.MES -> cargarDashboardTendencia(fecha, rango)
                }
            } catch (e: Exception) {
                Log.w("AsistAdminVM", "Error cargando dashboard", e)
                _uiState.value = _uiState.value.copy(cargandoDashboard = false)
            }
        }
    }

    private suspend fun cargarDashboardDia(fecha: String) {
        val tipos = listOf("E" to "Estudiantes", "P" to "Profesores", "A" to "Asist. Admin.", "C" to "Coordinadores", "M" to "Promotores")
        val fechaAnterior = fechaPeriodoAnterior(fecha, RangoDashboard.DIA)

        val statsActual = api.getEstadisticas(fecha, sedeId)
        val statsAnterior = try {
            fechaAnterior?.let { api.getEstadisticas(it, sedeId) }
        } catch (_: Exception) { null }

        val breakdownResults = tipos.map { (tipo, label) ->
            try {
                val resp = api.getEstadisticas(fecha, sedeId, tipoPersona = tipo)
                BreakdownTipo(tipo, label, resp.body()?.data?.porcentajeAsistencia ?: 0.0)
            } catch (_: Exception) {
                BreakdownTipo(tipo, label, 0.0)
            }
        }

        val actual = statsActual.body()?.data
        val anterior = statsAnterior?.body()?.data
        val comparacionOk = anterior != null

        _uiState.value = _uiState.value.copy(
            cargandoDashboard = false,
            kpi = KpiData(
                porcentajeAsistencia = actual?.porcentajeAsistencia ?: 0.0,
                ausencias = actual?.falta,
                tardanzas = actual?.tardanza,
                deltaPorcentaje = if (comparacionOk) (actual?.porcentajeAsistencia ?: 0.0) - (anterior?.porcentajeAsistencia ?: 0.0) else null,
                deltaAusencias = if (comparacionOk && actual != null && anterior != null) actual.falta - anterior.falta else null,
                deltaTardanzas = if (comparacionOk && actual != null && anterior != null) actual.tardanza - anterior.tardanza else null,
                comparacionDisponible = comparacionOk,
                conteosDisponibles = true
            ),
            breakdown = breakdownResults
        )
    }

    private suspend fun cargarDashboardTendencia(fecha: String, rango: RangoDashboard) {
        val tipos = listOf("E" to "Estudiantes", "P" to "Profesores", "A" to "Asist. Admin.", "C" to "Coordinadores", "M" to "Promotores")
        val fechaAnterior = fechaPeriodoAnterior(fecha, rango)

        val respActual = api.getTendencia(rango.apiValue, fecha, sedeId)
        val respAnterior = try {
            fechaAnterior?.let { api.getTendencia(rango.apiValue, it, sedeId) }
        } catch (_: Exception) { null }

        val tendencia = respActual.body()?.data
        val tendenciaAnterior = respAnterior?.body()?.data
        val comparacionOk = tendenciaAnterior != null

        val promedio = promedioTendencia(tendencia)
        val promedioAnterior = if (comparacionOk) promedioTendencia(tendenciaAnterior) else null

        val breakdownResults = tipos.map { (tipo, label) ->
            val avg = tendencia?.puntos
                ?.mapNotNull { it.porcentajesPorTipo[tipo] }
                ?.takeIf { it.isNotEmpty() }
                ?.average() ?: 0.0
            BreakdownTipo(tipo, label, (avg * 10).roundToLong() / 10.0)
        }

        _uiState.value = _uiState.value.copy(
            cargandoDashboard = false,
            tendencia = tendencia,
            kpi = KpiData(
                porcentajeAsistencia = promedio,
                ausencias = null,
                tardanzas = null,
                deltaPorcentaje = if (comparacionOk && promedioAnterior != null) promedio - promedioAnterior else null,
                comparacionDisponible = comparacionOk,
                conteosDisponibles = false
            ),
            breakdown = breakdownResults
        )
    }

    private fun promedioTendencia(tendencia: TendenciaAsistenciaDto?): Double {
        val puntos = tendencia?.puntos ?: return 0.0
        if (puntos.isEmpty()) return 0.0
        val todos = puntos.flatMap { it.porcentajesPorTipo.values }
        if (todos.isEmpty()) return 0.0
        return (todos.average() * 10).roundToLong() / 10.0
    }

    private fun fechaPeriodoAnterior(fecha: String, rango: RangoDashboard): String? {
        return try {
            val date = LocalDate.parse(fecha)
            val anterior = when (rango) {
                RangoDashboard.DIA -> date.minus(1, DateTimeUnit.DAY)
                RangoDashboard.SEMANA -> date.minus(1, DateTimeUnit.WEEK)
                RangoDashboard.MES -> date.minus(1, DateTimeUnit.MONTH)
            }
            anterior.toString()
        } catch (_: Exception) { null }
    }

    fun limpiarMensajeExito() {
        _uiState.value = _uiState.value.copy(mensajeExito = null)
    }

    fun limpiarErrorGuardado() {
        _uiState.value = _uiState.value.copy(errorGuardado = null)
    }
}
