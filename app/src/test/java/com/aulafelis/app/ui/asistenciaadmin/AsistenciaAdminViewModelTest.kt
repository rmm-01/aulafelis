package com.aulafelis.app.ui.asistenciaadmin

import com.aulafelis.app.core.session.Sesion
import com.aulafelis.app.data.network.api.AsistenciaAdminApi
import com.aulafelis.app.data.network.dto.asistencia.*
import com.aulafelis.app.data.network.dto.common.ApiResponse
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import com.aulafelis.app.data.network.RespuestaApi
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull

@OptIn(ExperimentalCoroutinesApi::class)
class AsistenciaAdminViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var api: AsistenciaAdminApi
    private lateinit var sesion: Sesion
    private lateinit var asistenciaApi: com.aulafelis.app.data.network.api.AsistenciaApi
    private lateinit var visorArchivos: com.aulafelis.app.core.archivos.VisorArchivos
    private lateinit var viewModel: AsistenciaAdminViewModel

    private val registro = AsistenciaAdminListaDto(
        asistenciaId = 1, estudianteId = 10, dni = "12345678",
        nombreCompleto = "García Pedro", fecha = "2026-06-12",
        horaEntrada = "2026-06-12T07:30:00", estado = "Completa",
        estadoCodigo = "C", rowVersion = "abc", tipoPersona = "E"
    )

    private val stats = AsistenciaAdminEstadisticasDto(
        fecha = "2026-06-12", totalRegistros = 5, completas = 3, incompletas = 2,
        asistio = 40, falta = 5, tardanza = 3, total = 48, porcentajeAsistencia = 83.3
    )

    private val tendencia = TendenciaAsistenciaDto(
        nombreSede = "Sede Central", rango = "semana",
        fechaInicio = "2026-06-08", fechaFin = "2026-06-14",
        puntos = listOf(
            PuntoTendenciaAsistenciaDto("2026-06-09", porcentajesPorTipo = mapOf("E" to 85.0, "P" to 90.0, "A" to 100.0, "C" to 80.0, "M" to 75.0)),
            PuntoTendenciaAsistenciaDto("2026-06-10", porcentajesPorTipo = mapOf("E" to 88.0, "P" to 92.0, "A" to 100.0, "C" to 82.0, "M" to 78.0))
        )
    )

    private fun mockCargaExitosa(registros: List<AsistenciaAdminListaDto> = listOf(registro)) {
        coEvery { api.getAsistenciaDia(any(), any(), any(), any()) } returns RespuestaApi.exito(ApiResponse(data = registros))
        coEvery { api.getEstadisticas(any(), any(), any()) } returns RespuestaApi.exito(ApiResponse(data = stats))
        coEvery { api.getEstadosValidos() } returns RespuestaApi.exito(ApiResponse(data = emptyList()))
        coEvery { api.getTendencia(any(), any(), any()) } returns RespuestaApi.exito(ApiResponse(data = tendencia))
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        api = mockk()
        sesion = mockk()
        asistenciaApi = mockk(relaxed = true)
        visorArchivos = mockk(relaxed = true)
        every { sesion.getSedeId() } returns 1
    }

    @After
    fun tearDown() { Dispatchers.resetMain() }

    @Test
    fun `carga registros exitosamente`() = runTest {
        mockCargaExitosa()
        viewModel = AsistenciaAdminViewModel(api, sesion, asistenciaApi, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(1, state.registros.size)
        assertNotNull(state.estadisticas)
        assertEquals(5, state.estadisticas!!.totalRegistros)
    }

    @Test
    fun `error HTTP setea error`() = runTest {
        coEvery { api.getAsistenciaDia(any(), any(), any(), any()) } returns RespuestaApi.error(500)
        coEvery { api.getEstadisticas(any(), any(), any()) } returns RespuestaApi.error(500)
        coEvery { api.getEstadosValidos() } returns RespuestaApi.error(500)
        coEvery { api.getTendencia(any(), any(), any()) } returns RespuestaApi.error(500)
        viewModel = AsistenciaAdminViewModel(api, sesion, asistenciaApi, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.error)
    }

    @Test
    fun `busqueda filtra por nombre`() = runTest {
        val reg2 = registro.copy(asistenciaId = 2, nombreCompleto = "López María", dni = "87654321")
        mockCargaExitosa(listOf(registro, reg2))
        viewModel = AsistenciaAdminViewModel(api, sesion, asistenciaApi, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.buscar("López")
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.filtrados.size)
    }

    @Test
    fun `crear entrada exitosamente cierra dialog`() = runTest {
        mockCargaExitosa()
        coEvery { api.crearEntrada(any()) } returns RespuestaApi.exito(ApiResponse<JsonElement>(data = JsonNull))
        viewModel = AsistenciaAdminViewModel(api, sesion, asistenciaApi, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.abrirDialogCrear()
        assertTrue(viewModel.uiState.value.dialogAbierto)

        viewModel.crearEntrada(CrearEntradaManualRequest(estudianteId = 10, sedeId = 1, horaEntrada = "2026-06-12T07:30:00"))
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.dialogAbierto)
    }

    @Test
    fun `crear entrada con error setea errorGuardado`() = runTest {
        mockCargaExitosa()
        coEvery { api.crearEntrada(any()) } returns RespuestaApi.error(400)
        viewModel = AsistenciaAdminViewModel(api, sesion, asistenciaApi, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.crearEntrada(CrearEntradaManualRequest(estudianteId = 10, sedeId = 1, horaEntrada = "2026-06-12T07:30:00"))
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.errorGuardado)
    }

    @Test
    fun `crear salida exitosamente`() = runTest {
        mockCargaExitosa()
        coEvery { api.crearSalida(any()) } returns RespuestaApi.exito(ApiResponse<JsonElement>(data = JsonNull))
        viewModel = AsistenciaAdminViewModel(api, sesion, asistenciaApi, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.crearSalida(CrearSalidaManualRequest(asistenciaId = 1, horaSalida = "2026-06-12T14:00:00"))
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.guardando)
    }

    @Test
    fun `crear completa exitosamente`() = runTest {
        mockCargaExitosa()
        coEvery { api.crearCompleta(any()) } returns RespuestaApi.exito(ApiResponse<JsonElement>(data = JsonNull))
        viewModel = AsistenciaAdminViewModel(api, sesion, asistenciaApi, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.crearCompleta(CrearAsistenciaCompletaRequest(
            estudianteId = 10, sedeId = 1, horaEntrada = "2026-06-12T07:30:00", horaSalida = "2026-06-12T14:00:00"
        ))
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.dialogAbierto)
    }

    @Test
    fun `actualizar horas exitosamente`() = runTest {
        mockCargaExitosa()
        coEvery { api.actualizarHoras(eq(1), any()) } returns RespuestaApi.exito(ApiResponse<JsonElement>(data = JsonNull))
        viewModel = AsistenciaAdminViewModel(api, sesion, asistenciaApi, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.abrirDialogEditar(registro)
        viewModel.actualizarHoras(1, ActualizarHorasRequest(horaEntrada = "2026-06-12T08:00:00", rowVersion = "abc"))
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.dialogAbierto)
    }

    @Test
    fun `eliminar setea y limpia operandoId`() = runTest {
        mockCargaExitosa()
        coEvery { api.eliminar(1) } returns RespuestaApi.exito(ApiResponse<JsonElement>(data = JsonNull))
        viewModel = AsistenciaAdminViewModel(api, sesion, asistenciaApi, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.eliminar(1)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNull(viewModel.uiState.value.operandoId)
        coVerify { api.eliminar(1) }
    }

    @Test
    fun `doble click eliminar es ignorado`() = runTest {
        mockCargaExitosa()
        coEvery { api.eliminar(1) } returns RespuestaApi.exito(ApiResponse<JsonElement>(data = JsonNull))
        viewModel = AsistenciaAdminViewModel(api, sesion, asistenciaApi, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.eliminar(1)
        viewModel.eliminar(1)
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 1) { api.eliminar(1) }
    }

    @Test
    fun `buscar personas llama API`() = runTest {
        mockCargaExitosa()
        coEvery { api.getPersonas(any(), any(), any()) } returns RespuestaApi.exito(
            ApiResponse(data = listOf(PersonaParaSeleccionDto(estudianteId = 1, dni = "12345678", nombreCompleto = "Test")))
        )
        viewModel = AsistenciaAdminViewModel(api, sesion, asistenciaApi, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.buscarPersonas("Test")
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.personas.size)
    }

    @Test
    fun `cambiar tipo persona recarga`() = runTest {
        mockCargaExitosa()
        viewModel = AsistenciaAdminViewModel(api, sesion, asistenciaApi, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.cambiarTipoPersona("P")
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals("P", viewModel.uiState.value.tipoPersona)
    }

    @Test
    fun `cerrar dialog limpia estado`() = runTest {
        mockCargaExitosa()
        viewModel = AsistenciaAdminViewModel(api, sesion, asistenciaApi, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.abrirDialogEditar(registro)
        assertTrue(viewModel.uiState.value.dialogAbierto)

        viewModel.cerrarDialog()
        assertFalse(viewModel.uiState.value.dialogAbierto)
        assertNull(viewModel.uiState.value.editando)
    }

    @Test
    fun `crear entrada exitoso setea mensajeExito`() = runTest {
        mockCargaExitosa()
        coEvery { api.crearEntrada(any()) } returns RespuestaApi.exito(ApiResponse<JsonElement>(data = JsonNull))
        viewModel = AsistenciaAdminViewModel(api, sesion, asistenciaApi, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.crearEntrada(CrearEntradaManualRequest(estudianteId = 10, sedeId = 1, horaEntrada = "2026-06-12T07:30:00"))
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals("Entrada registrada", viewModel.uiState.value.mensajeExito)
    }

    @Test
    fun `limpiarMensajeExito limpia mensajeExito`() = runTest {
        mockCargaExitosa()
        coEvery { api.crearEntrada(any()) } returns RespuestaApi.exito(ApiResponse<JsonElement>(data = JsonNull))
        viewModel = AsistenciaAdminViewModel(api, sesion, asistenciaApi, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.crearEntrada(CrearEntradaManualRequest(estudianteId = 10, sedeId = 1, horaEntrada = "2026-06-12T07:30:00"))
        testDispatcher.scheduler.advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.mensajeExito)

        viewModel.limpiarMensajeExito()
        assertNull(viewModel.uiState.value.mensajeExito)
    }

    // --- Dashboard ---

    @Test
    fun `dashboard dia carga KPIs con porcentaje asistencia`() = runTest {
        mockCargaExitosa()
        viewModel = AsistenciaAdminViewModel(api, sesion, asistenciaApi, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()

        val kpi = viewModel.uiState.value.kpi
        assertEquals(83.3, kpi.porcentajeAsistencia, 0.01)
        assertEquals(5, kpi.ausencias)
        assertEquals(3, kpi.tardanzas)
        assertTrue(kpi.conteosDisponibles)
    }

    @Test
    fun `dashboard dia carga breakdown por tipo persona`() = runTest {
        mockCargaExitosa()
        viewModel = AsistenciaAdminViewModel(api, sesion, asistenciaApi, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()

        val breakdown = viewModel.uiState.value.breakdown
        assertEquals(5, breakdown.size)
        assertEquals("E", breakdown[0].tipo)
        assertEquals("Estudiantes", breakdown[0].label)
    }

    @Test
    fun `cambiar rango a semana carga tendencia`() = runTest {
        mockCargaExitosa()
        viewModel = AsistenciaAdminViewModel(api, sesion, asistenciaApi, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.cambiarRango(RangoDashboard.SEMANA)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(RangoDashboard.SEMANA, viewModel.uiState.value.rango)
        assertFalse(viewModel.uiState.value.kpi.conteosDisponibles)
        assertNull(viewModel.uiState.value.kpi.ausencias)
        assertNotNull(viewModel.uiState.value.tendencia)
    }

    @Test
    fun `dashboard tendencia calcula promedios por tipo`() = runTest {
        mockCargaExitosa()
        viewModel = AsistenciaAdminViewModel(api, sesion, asistenciaApi, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.cambiarRango(RangoDashboard.MES)
        testDispatcher.scheduler.advanceUntilIdle()

        val breakdown = viewModel.uiState.value.breakdown
        assertTrue(breakdown.isNotEmpty())
        val estudiantesBreakdown = breakdown.first { it.tipo == "E" }
        assertEquals(86.5, estudiantesBreakdown.porcentaje, 0.1)
    }

    // ─── Reporte por persona ─────────────────────────────────────────────────

    @Test
    fun `rangos rapidos del reporte por persona`() {
        val hoy = kotlinx.datetime.LocalDate(2026, 11, 11)
        assertEquals(kotlinx.datetime.LocalDate(2026, 11, 1) to hoy, RangoReportePersona.MES_ACTUAL.fechas(hoy))
        assertEquals(kotlinx.datetime.LocalDate(2026, 10, 13) to hoy, RangoReportePersona.ULTIMOS_30.fechas(hoy))
        assertEquals(kotlinx.datetime.LocalDate(2026, 1, 1) to hoy, RangoReportePersona.ANIO_ESCOLAR.fechas(hoy))
    }

    @Test
    fun `descargar reporte por persona usa su id, tipo y abre el PDF`() = runTest {
        viewModel = AsistenciaAdminViewModel(api, sesion, asistenciaApi, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()
        val persona = PersonaParaSeleccionDto(estudianteId = 77, dni = "12345678", nombreCompleto = "Ana Ruiz", tipoPersona = "P")
        coEvery { asistenciaApi.descargarReporteUsuarioPdf(77, "P", "Ana Ruiz", any(), any()) } returns RespuestaApi.exito(byteArrayOf(1, 2))

        viewModel.abrirReporte()
        viewModel.seleccionarPersonaReporte(persona)
        viewModel.descargarReportePersona(RangoReportePersona.MES_ACTUAL, excel = false)
        testDispatcher.scheduler.advanceUntilIdle()

        io.mockk.coVerify { visorArchivos.abrirDescarga(any(), match { it.startsWith("asistencia_12345678_") && it.endsWith(".pdf") }, any()) }
        assertFalse(viewModel.uiState.value.descargandoReporte)
    }
}
