/**
 * Tests para DirectorAsistenciaViewModel.
 *
 * Usado por Director, AsistenteAdministrativo, Promotor y CoordinadorAcademico
 * (brief 143 — vista unificada).
 *
 * Casos críticos cubiertos:
 *   - Carga inicial en paralelo (async): salones + estadísticas simultáneos
 *   - Orden de salones: por graOrden ASC, luego sección ASC
 *   - INV-C11: salones con graOrden < 8 NO tienen biométrico → seleccionarSalon
 *     no llama la API de asistencia (evita 404/datos vacíos confusos)
 *   - Guard profesoresCargados: getProfesoresDirector solo se llama una vez
 *   - Nota: excepciones en async{} sin supervisorScope escapan del try/catch
 *     y fallan runTest — testear error con HTTP response, no con throws
 */
package com.aulafelis.app.ui.asistencia

import com.aulafelis.app.data.network.api.AsistenciaApi
import com.aulafelis.app.data.network.dto.asistencia.BimestreAsistenciaDto
import com.aulafelis.app.data.network.dto.asistencia.AsistenciaAsistenteAdminDto
import com.aulafelis.app.data.network.dto.asistencia.AsistenciaDiaAsistentesAdminDto
import com.aulafelis.app.data.network.dto.asistencia.AsistenciaDiaMatrizDto
import com.aulafelis.app.data.network.dto.asistencia.AsistenciaDiaProfesoresDto
import com.aulafelis.app.data.network.dto.asistencia.AsistenciaDiaStaffDto
import com.aulafelis.app.data.network.dto.asistencia.EstadisticasDiaDto
import com.aulafelis.app.data.network.dto.asistencia.EstadisticasMultiRolDiaDto
import com.aulafelis.app.data.network.dto.asistencia.EstadisticasMultiRolDto
import com.aulafelis.app.data.network.dto.asistencia.EstadisticasReporteDto
import com.aulafelis.app.data.network.dto.asistencia.EstadisticasSalonDto
import com.aulafelis.app.data.network.dto.asistencia.AsistenciaProfesorDto
import com.aulafelis.app.data.network.dto.asistencia.PersonaReporteDto
import com.aulafelis.app.data.network.dto.asistencia.ProfesorSedeDto
import com.aulafelis.app.data.network.dto.asistencia.ReporteFiltradoAsistenciaDto
import com.aulafelis.app.data.network.dto.asistencia.SalonDto
import com.aulafelis.app.data.network.dto.asistencia.SalonReporteFiltradoDto
import com.aulafelis.app.data.network.dto.common.ApiResponse
import io.mockk.coEvery
import io.mockk.coVerify
import com.aulafelis.app.core.archivos.VisorArchivos
import io.mockk.mockk
import io.mockk.every
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import com.aulafelis.app.data.network.RespuestaApi
import kotlinx.datetime.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class DirectorAsistenciaViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var api: AsistenciaApi
    private val visorArchivos: VisorArchivos = mockk(relaxed = true)
    private lateinit var viewModel: DirectorAsistenciaViewModel

    // Salón sin biométrico (graOrden < 8, INV-C11)
    private val salonSinBio = SalonDto(
        salonId = 1, grado = "1RO PRIMARIA", gradoCodigo = "1P",
        graOrden = 3, seccion = "A", nombreSalon = "1RO A",
        anio = 2026, totalEstudiantes = 20
    )

    // Salón con biométrico (graOrden >= 8)
    private val salonConBio = SalonDto(
        salonId = 2, grado = "5TO PRIMARIA", gradoCodigo = "5P",
        graOrden = 8, seccion = "A", nombreSalon = "5TO A",
        anio = 2026, totalEstudiantes = 25
    )

    private val reporteVacio = ReporteFiltradoAsistenciaDto(
        nombreSede = "Sede Test",
        salones = listOf(SalonReporteFiltradoDto(grado = "5TO PRIMARIA", seccion = "A", diasEnMes = 31, nombreMes = "Mayo")),
        estadisticas = EstadisticasReporteDto()
    )

    private val estadisticas = EstadisticasDiaDto(
        fecha = "2026-05-13",
        totalEstudiantes = 100,
        conEntrada = 80,
        asistenciasCompletas = 60,
        faltas = 20,
        porcentajeAsistencia = 80.0
    )

    private val multiRolStats = EstadisticasMultiRolDiaDto(
        fecha = "2026-05-13",
        roles = listOf(
            EstadisticasMultiRolDto(total = 100, conEntrada = 80, completas = 60, faltas = 20, porcentaje = 80.0, tipoPersona = "Estudiante"),
            EstadisticasMultiRolDto(total = 10, conEntrada = 9, completas = 8, faltas = 1, porcentaje = 90.0, tipoPersona = "Profesor")
        ),
        totalSalones = 7,
        salonesConRegistro = 5
    )

    // Salones para tests de filtro período
    private val salonVerano = SalonDto(
        salonId = 10, grado = "1RO PRIMARIA", gradoCodigo = "1P",
        graOrden = 4, seccion = "V", nombreSalon = "1RO V",
        anio = 2026, totalEstudiantes = 15
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        api = mockk()
        coEvery { api.getSalonesDirector() } returns
            RespuestaApi.exito(ApiResponse(success = true, data = listOf(salonConBio, salonSinBio)))
        coEvery { api.getEstadisticasDia(any()) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = estadisticas))
        coEvery { api.getEstadisticasMultiRol(any(), any()) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = multiRolStats))
    }

    @After
    fun tearDown() { Dispatchers.resetMain() }

    // --- cargarDatosIniciales ---

    @Test
    fun `carga inicial trae salones y estadisticas en paralelo`() = runTest {
        viewModel = DirectorAsistenciaViewModel(api, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.state.value
        assertFalse(state.isLoading)
        assertEquals(2, state.salones.size)
        assertNotNull(state.estadisticasGlobales)
        assertEquals(80.0, state.estadisticasGlobales!!.porcentajeAsistencia, 0.01)
    }

    @Test
    fun `salones se ordenan por graOrden luego seccion`() = runTest {
        val salon8B = salonConBio.copy(salonId = 3, seccion = "B", graOrden = 8)
        coEvery { api.getSalonesDirector() } returns
            RespuestaApi.exito(ApiResponse(success = true, data = listOf(salon8B, salonConBio, salonSinBio)))

        viewModel = DirectorAsistenciaViewModel(api, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()

        val salones = viewModel.state.value.salones
        assertEquals(salonSinBio.salonId, salones[0].salonId)  // graOrden=3 primero
        assertEquals(salonConBio.salonId, salones[1].salonId)  // graOrden=8 seccion A
        assertEquals(salon8B.salonId, salones[2].salonId)      // graOrden=8 seccion B
    }

    @Test
    fun `error HTTP en carga inicial deja salones vacios y estadisticas null`() = runTest {
        coEvery { api.getSalonesDirector() } returns
            RespuestaApi.error(500)
        coEvery { api.getEstadisticasDia(any()) } returns
            RespuestaApi.error(500)

        viewModel = DirectorAsistenciaViewModel(api, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.state.value
        assertFalse(state.isLoading)
        assertTrue(state.salones.isEmpty())
        assertNull(state.estadisticasGlobales)
    }

    // --- seleccionarSalon + INV-C11 ---

    @Test
    fun `seleccionarSalon con biometrico carga asistencia dia`() = runTest {
        coEvery { api.getAsistenciaDiaSalon(any(), any(), any()) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = null))

        viewModel = DirectorAsistenciaViewModel(api, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.seleccionarSalon(salonConBio)
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify { api.getAsistenciaDiaSalon(salonConBio.grado, salonConBio.seccion, any()) }
        assertEquals(salonConBio, viewModel.state.value.salonSeleccionado)
    }

    @Test
    fun `seleccionarSalon sin biometrico NO llama API asistencia (INV-C11)`() = runTest {
        viewModel = DirectorAsistenciaViewModel(api, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.seleccionarSalon(salonSinBio)
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 0) { api.getAsistenciaDiaSalon(any(), any(), any()) }
        assertEquals(salonSinBio, viewModel.state.value.salonSeleccionado)
    }

    // --- deseleccionarSalon ---

    @Test
    fun `deseleccionarSalon limpia salon y asistencias`() = runTest {
        coEvery { api.getAsistenciaDiaSalon(any(), any(), any()) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = null))

        viewModel = DirectorAsistenciaViewModel(api, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.seleccionarSalon(salonConBio)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.deseleccionarSalon()

        assertNull(viewModel.state.value.salonSeleccionado)
        assertNull(viewModel.state.value.asistenciaSalon)
        assertTrue(viewModel.state.value.asistenciaMensual.isEmpty())
    }

    // --- cambiarVista ---

    @Test
    fun `cambiarVista a MES con salon biometrico carga reporte`() = runTest {
        coEvery { api.getAsistenciaDiaSalon(any(), any(), any()) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = null))
        coEvery { api.getReporteAsistencia(any(), any(), any(), any(), any()) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = reporteVacio))

        viewModel = DirectorAsistenciaViewModel(api, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.seleccionarSalon(salonConBio)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.cambiarVista(VistaAsistencia.MES)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(VistaAsistencia.MES, viewModel.state.value.vista)
        coVerify { api.getReporteAsistencia(any(), eq("mes"), any(), any(), eq("E")) }
    }

    @Test
    fun `cambiarVista a misma vista no recarga`() = runTest {
        viewModel = DirectorAsistenciaViewModel(api, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.cambiarVista(VistaAsistencia.DIA) // ya está en DIA
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 0) { api.getAsistenciaDiaSalon(any(), any(), any()) }
    }

    // --- cargarProfesoresAsistencia ---

    @Test
    fun `cargarProfesoresAsistencia ordena profesores por nombre`() = runTest {
        val profDto = AsistenciaDiaProfesoresDto(
            profesores = listOf(
                AsistenciaProfesorDto(profesorId = 2, nombreCompleto = "Zelda R.", dni = "00000002", asistencias = emptyList()),
                AsistenciaProfesorDto(profesorId = 1, nombreCompleto = "Ana M.", dni = "00000001", asistencias = emptyList())
            ),
            estadisticas = EstadisticasSalonDto(total = 2, asistio = 1, tardanza = 0, falta = 1, justificado = 0, pendiente = 0)
        )
        coEvery { api.getAsistenciaDiaProfesores(any()) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = profDto))

        viewModel = DirectorAsistenciaViewModel(api, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.cargarProfesoresAsistencia()
        testDispatcher.scheduler.advanceUntilIdle()

        val profesores = viewModel.state.value.asistenciaProfesores
        assertEquals("Ana M.", profesores[0].nombreCompleto)
        assertEquals("Zelda R.", profesores[1].nombreCompleto)
    }

    // --- cargarProfesores (guard profesoresCargados) ---

    @Test
    fun `cargarProfesores solo llama API una vez`() = runTest {
        coEvery { api.getProfesoresDirector() } returns
            RespuestaApi.exito(ApiResponse(success = true, data = emptyList()))

        viewModel = DirectorAsistenciaViewModel(api, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.cargarProfesores()
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.cargarProfesores() // segunda llamada — debe ignorarse
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 1) { api.getProfesoresDirector() }
    }

    // --- cambiarMes ---

    @Test
    fun `cambiarMes con salon sin biometrico no llama API`() = runTest {
        viewModel = DirectorAsistenciaViewModel(api, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.seleccionarSalon(salonSinBio)

        viewModel.cambiarMes(3, 2026)
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 0) { api.getReporteAsistencia(any(), any(), any(), any(), any()) }
        assertEquals(3, viewModel.state.value.mesSeleccionado)
        assertEquals(2026, viewModel.state.value.anioSeleccionado)
    }

    // --- cargarMesSalon con nuevo endpoint (T11) ---

    @Test
    fun `cargarMesSalon exitoso guarda reporteMensual con feriados`() = runTest {
        val reporte = reporteVacio.copy(diasFeriados = listOf(1, 25))
        coEvery { api.getAsistenciaDiaSalon(any(), any(), any()) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = null))
        coEvery { api.getReporteAsistencia(any(), any(), any(), any(), any()) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = reporte))

        viewModel = DirectorAsistenciaViewModel(api, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.seleccionarSalon(salonConBio)
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.cambiarVista(VistaAsistencia.MES)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.state.value
        assertNotNull(state.reporteMensual)
        assertEquals(listOf(1, 25), state.reporteMensual!!.diasFeriados)
        assertFalse(state.cargandoMes)
    }

    @Test
    fun `cargarMesSalon error HTTP setea error`() = runTest {
        coEvery { api.getAsistenciaDiaSalon(any(), any(), any()) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = null))
        coEvery { api.getReporteAsistencia(any(), any(), any(), any(), any()) } returns
            RespuestaApi.error(500)

        viewModel = DirectorAsistenciaViewModel(api, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.seleccionarSalon(salonConBio)
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.cambiarVista(VistaAsistencia.MES)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.state.value
        assertNull(state.reporteMensual)
        assertFalse(state.cargandoMes)
    }

    @Test
    fun `cargarMesSalon envia filtro seleccionado`() = runTest {
        coEvery { api.getAsistenciaDiaSalon(any(), any(), any()) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = null))
        coEvery { api.getReporteAsistencia(any(), any(), any(), any(), any()) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = reporteVacio))

        viewModel = DirectorAsistenciaViewModel(api, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.seleccionarSalon(salonConBio)
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.cambiarVista(VistaAsistencia.MES)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.cambiarFiltroReporte("faltando", 0)
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify { api.getReporteAsistencia(eq("faltando"), eq("mes"), any(), any(), eq("E")) }
    }

    // --- cargarMesProfesores / cargarMesAdmin (T12) ---

    @Test
    fun `cargarMesProfesores guarda reporteMensualProfesores`() = runTest {
        val reporte = reporteVacio.copy(
            profesores = listOf(PersonaReporteDto(nombreCompleto = "Prof 1")),
            tipoPersona = "P"
        )
        coEvery { api.getReporteAsistencia(any(), any(), any(), any(), eq("P")) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = reporte))

        viewModel = DirectorAsistenciaViewModel(api, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.cargarMesProfesores()
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.state.value
        assertNotNull(state.reporteMensualProfesores)
        assertEquals(1, state.reporteMensualProfesores!!.profesores?.size)
        assertFalse(state.cargandoMesProfesores)
    }

    @Test
    fun `cargarMesAdmin guarda reporteMensualAdmin`() = runTest {
        val reporte = reporteVacio.copy(
            asistentesAdmin = listOf(PersonaReporteDto(nombreCompleto = "Admin 1")),
            tipoPersona = "A"
        )
        coEvery { api.getReporteAsistencia(any(), any(), any(), any(), eq("A")) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = reporte))

        viewModel = DirectorAsistenciaViewModel(api, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.cargarMesAdmin()
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.state.value
        assertNotNull(state.reporteMensualAdmin)
        assertEquals(1, state.reporteMensualAdmin!!.asistentesAdmin?.size)
        assertFalse(state.cargandoMesAdmin)
    }

    @Test
    fun `cargarMesProfesores error HTTP deja reporte null`() = runTest {
        coEvery { api.getReporteAsistencia(any(), any(), any(), any(), eq("P")) } returns
            RespuestaApi.error(500)

        viewModel = DirectorAsistenciaViewModel(api, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.cargarMesProfesores()
        testDispatcher.scheduler.advanceUntilIdle()

        assertNull(viewModel.state.value.reporteMensualProfesores)
    }

    // --- cambiarFiltroReporte (T13) ---

    @Test
    fun `cambiarFiltroReporte actualiza filtro y recarga profesores`() = runTest {
        coEvery { api.getReporteAsistencia(any(), any(), any(), any(), eq("P")) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = reporteVacio))

        viewModel = DirectorAsistenciaViewModel(api, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.cambiarFiltroReporte("tarde", 1)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals("tarde", viewModel.state.value.filtroReporte)
        coVerify { api.getReporteAsistencia(eq("tarde"), eq("mes"), any(), isNull(), eq("P")) }
    }

    @Test
    fun `cambiarFiltroReporte tab 0 sin salon no llama API`() = runTest {
        viewModel = DirectorAsistenciaViewModel(api, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.cambiarFiltroReporte("faltando", 0)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals("faltando", viewModel.state.value.filtroReporte)
        coVerify(exactly = 0) { api.getReporteAsistencia(any(), any(), any(), any(), any()) }
    }

    // --- cambiarRangoReporte / cambiarFechaSemana ---

    @Test
    fun `cambiarRangoReporte a semana usa rango=semana en la API`() = runTest {
        coEvery { api.getReporteAsistencia(any(), any(), any(), any(), eq("P")) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = reporteVacio))

        viewModel = DirectorAsistenciaViewModel(api, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.cambiarRangoReporte("semana", 1)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals("semana", viewModel.state.value.rangoReporte)
        coVerify { api.getReporteAsistencia(any(), eq("semana"), any(), isNull(), eq("P")) }
    }

    @Test
    fun `cambiarFechaSemana actualiza fecha ancla y recarga con esa fecha`() = runTest {
        coEvery { api.getReporteAsistencia(any(), any(), any(), any(), eq("P")) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = reporteVacio))

        viewModel = DirectorAsistenciaViewModel(api, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.cambiarRangoReporte("semana", 1)
        testDispatcher.scheduler.advanceUntilIdle()

        val fecha = LocalDate(2026, 6, 29)
        viewModel.cambiarFechaSemana(fecha, 1)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(fecha, viewModel.state.value.fechaSemana)
        coVerify { api.getReporteAsistencia(any(), eq("semana"), eq("2026-06-29"), isNull(), eq("P")) }
    }

    @Test
    fun `cambiarRangoReporte tab 0 sin salon biometrico no llama API`() = runTest {
        viewModel = DirectorAsistenciaViewModel(api, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.seleccionarSalon(salonSinBio)

        viewModel.cambiarRangoReporte("semana", 0)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals("semana", viewModel.state.value.rangoReporte)
        coVerify(exactly = 0) { api.getReporteAsistencia(any(), any(), any(), any(), any()) }
    }

    // --- cargarStaff (Coordinadores / Promotores / Directores) ---

    @Test
    fun `cargarStaff coordinadores ordena por nombre y guarda estadisticas`() = runTest {
        val staffDto = AsistenciaDiaStaffDto(
            staff = listOf(
                AsistenciaAsistenteAdminDto(asistenteAdminId = 2, nombreCompleto = "Zelda C.", dni = "00000002", tipoPersona = "C"),
                AsistenciaAsistenteAdminDto(asistenteAdminId = 1, nombreCompleto = "Ana C.", dni = "00000001", tipoPersona = "C")
            ),
            estadisticas = EstadisticasSalonDto(total = 2, asistio = 2)
        )
        coEvery { api.getAsistenciaDiaStaff(eq("C"), any()) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = staffDto))

        viewModel = DirectorAsistenciaViewModel(api, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.cargarStaff("C")
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals(2, state.asistenciaCoordinadores.size)
        assertEquals("Ana C.", state.asistenciaCoordinadores[0].nombreCompleto)
        assertEquals(2, state.estadisticasCoordinadores?.asistio)
        assertFalse(state.cargandoCoordinadores)
    }

    @Test
    fun `cargarStaff promotores guarda en campo correcto`() = runTest {
        val staffDto = AsistenciaDiaStaffDto(
            staff = listOf(
                AsistenciaAsistenteAdminDto(asistenteAdminId = 1, nombreCompleto = "Promo 1", dni = "00000001", tipoPersona = "M")
            ),
            estadisticas = EstadisticasSalonDto(total = 1, asistio = 1)
        )
        coEvery { api.getAsistenciaDiaStaff(eq("M"), any()) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = staffDto))

        viewModel = DirectorAsistenciaViewModel(api, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.cargarStaff("M")
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(1, viewModel.state.value.asistenciaPromotores.size)
        assertTrue(viewModel.state.value.asistenciaCoordinadores.isEmpty())
    }

    @Test
    fun `cargarStaff directores guarda en campo correcto`() = runTest {
        val staffDto = AsistenciaDiaStaffDto(
            staff = listOf(
                AsistenciaAsistenteAdminDto(asistenteAdminId = 1, nombreCompleto = "Dir 1", dni = "00000001", tipoPersona = "D")
            ),
            estadisticas = EstadisticasSalonDto(total = 1)
        )
        coEvery { api.getAsistenciaDiaStaff(eq("D"), any()) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = staffDto))

        viewModel = DirectorAsistenciaViewModel(api, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.cargarStaff("D")
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(1, viewModel.state.value.asistenciaDirectores.size)
        assertFalse(viewModel.state.value.cargandoDirectores)
    }

    @Test
    fun `cargarStaff error HTTP deja lista vacia sin crash`() = runTest {
        coEvery { api.getAsistenciaDiaStaff(eq("C"), any()) } returns
            RespuestaApi.error(403)

        viewModel = DirectorAsistenciaViewModel(api, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.cargarStaff("C")
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(viewModel.state.value.asistenciaCoordinadores.isEmpty())
        assertFalse(viewModel.state.value.cargandoCoordinadores)
    }

    // --- cargarMesStaff ---

    @Test
    fun `cargarMesStaff coordinadores guarda reporte mensual`() = runTest {
        val reporte = reporteVacio.copy(
            coordinadores = listOf(PersonaReporteDto(nombreCompleto = "Coord 1")),
            tipoPersona = "C"
        )
        coEvery { api.getReporteAsistencia(any(), any(), any(), any(), eq("C")) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = reporte))

        viewModel = DirectorAsistenciaViewModel(api, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.cargarMesStaff("C")
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.state.value
        assertNotNull(state.reporteMensualCoordinadores)
        assertEquals(1, state.reporteMensualCoordinadores!!.coordinadores?.size)
        assertFalse(state.cargandoMesCoordinadores)
    }

    @Test
    fun `cargarMesStaff promotores guarda reporte mensual`() = runTest {
        val reporte = reporteVacio.copy(
            promotores = listOf(PersonaReporteDto(nombreCompleto = "Promo 1")),
            tipoPersona = "M"
        )
        coEvery { api.getReporteAsistencia(any(), any(), any(), any(), eq("M")) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = reporte))

        viewModel = DirectorAsistenciaViewModel(api, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.cargarMesStaff("M")
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.state.value.reporteMensualPromotores)
        assertFalse(viewModel.state.value.cargandoMesPromotores)
    }

    @Test
    fun `cambiarFiltroReporte tab 3 recarga coordinadores`() = runTest {
        coEvery { api.getReporteAsistencia(any(), any(), any(), any(), eq("C")) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = reporteVacio))

        viewModel = DirectorAsistenciaViewModel(api, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.cambiarFiltroReporte("faltando", 3)
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify { api.getReporteAsistencia(eq("faltando"), eq("mes"), any(), isNull(), eq("C")) }
    }

    @Test
    fun `cambiarFecha tab 3 recarga staff coordinadores`() = runTest {
        coEvery { api.getAsistenciaDiaStaff(eq("C"), any()) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = AsistenciaDiaStaffDto()))

        viewModel = DirectorAsistenciaViewModel(api, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.cambiarFecha(LocalDate(2026, 6, 5), tabActivo = 3)
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify { api.getAsistenciaDiaStaff(eq("C"), eq("2026-06-05")) }
    }

    // --- estadísticas multi-rol ---

    @Test
    fun `carga inicial trae estadisticas multi-rol`() = runTest {
        viewModel = DirectorAsistenciaViewModel(api, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.state.value
        assertNotNull(state.estadisticasMultiRol)
        assertEquals(2, state.estadisticasMultiRol!!.roles.size)
        assertEquals(7, state.estadisticasMultiRol!!.totalSalones)
        assertEquals("Estudiante", state.estadisticasMultiRol!!.roles[0].tipoPersona)
    }

    @Test
    fun `cambiarFecha recarga estadisticas multi-rol`() = runTest {
        viewModel = DirectorAsistenciaViewModel(api, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.cambiarFecha(LocalDate(2026, 6, 10))
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify { api.getEstadisticasMultiRol(eq("2026-06-10"), any()) }
        assertNotNull(viewModel.state.value.estadisticasMultiRol)
    }

    @Test
    fun `estadisticas multi-rol error HTTP deja null sin crash`() = runTest {
        coEvery { api.getEstadisticasMultiRol(any(), any()) } returns
            RespuestaApi.error(500)

        viewModel = DirectorAsistenciaViewModel(api, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNull(viewModel.state.value.estadisticasMultiRol)
        assertFalse(viewModel.state.value.isLoading)
    }

    // --- filtro período (verano / regular) ---

    @Test
    fun `filtro periodo regular excluye salones con seccion V`() = runTest {
        coEvery { api.getSalonesDirector() } returns
            RespuestaApi.exito(ApiResponse(success = true, data = listOf(salonConBio, salonSinBio, salonVerano)))

        viewModel = DirectorAsistenciaViewModel(api, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.cambiarPeriodo(false)
        val filtrados = viewModel.state.value.salonesFiltrados
        assertEquals(2, filtrados.size)
        assertTrue(filtrados.none { it.seccion.uppercase() == "V" })
    }

    @Test
    fun `filtro periodo verano solo muestra salones con seccion V`() = runTest {
        coEvery { api.getSalonesDirector() } returns
            RespuestaApi.exito(ApiResponse(success = true, data = listOf(salonConBio, salonSinBio, salonVerano)))

        viewModel = DirectorAsistenciaViewModel(api, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.cambiarPeriodo(true)
        val filtrados = viewModel.state.value.salonesFiltrados
        assertEquals(1, filtrados.size)
        assertEquals("V", filtrados[0].seccion)
    }

    @Test
    fun `cambiarPeriodo limpia salon seleccionado`() = runTest {
        coEvery { api.getAsistenciaDiaSalon(any(), any(), any()) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = null))

        viewModel = DirectorAsistenciaViewModel(api, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.seleccionarSalon(salonConBio)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.cambiarPeriodo(true)
        assertNull(viewModel.state.value.salonSeleccionado)
    }

    @Test
    fun `rango bimestre se envia solo para estudiantes y el personal cae a mes`() = runTest {
        val bim = BimestreAsistenciaDto(id = 3, anio = 2026, numero = 3, nombre = "III Bimestre", fechaInicio = "2026-08-03T00:00:00", fechaFin = "2026-10-09T00:00:00")
        coEvery { api.getBimestres(any()) } returns RespuestaApi.exito(ApiResponse(success = true, data = listOf(bim)))
        coEvery { api.getReporteAsistencia(any(), any(), any(), any(), any(), any()) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = reporteVacio))

        viewModel = DirectorAsistenciaViewModel(api, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.seleccionarBimestre(bim, tabActivo = 1)
        viewModel.cargarMesProfesores()
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals("bimestre", viewModel.state.value.rangoReporte)
        coVerify { api.getReporteAsistencia(any(), eq("mes"), any(), any(), eq("P"), isNull()) }
        coVerify(exactly = 0) { api.getReporteAsistencia(any(), any(), any(), any(), eq("P"), eq(3)) }
    }

    @Test
    fun `puedeJustificar respeta al backend y nunca justifica un asistio`() {
        val base = com.aulafelis.app.data.network.dto.asistencia.AsistenciaDetalleDto(fecha = "2026-11-12", puedeJustificar = true, estadoCodigo = "F")
        assertTrue(puedeJustificar(base))
        assertFalse(puedeJustificar(base.copy(estadoCodigo = "A")))
        assertFalse(puedeJustificar(base.copy(puedeJustificar = false)))
        assertFalse(puedeJustificar(null))
    }
}
