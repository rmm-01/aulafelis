package com.aulafelis.app.ui.asistencia

import com.aulafelis.app.core.archivos.ArchivoMetadatos
import com.aulafelis.app.core.archivos.ArchivoRef
import com.aulafelis.app.core.archivos.LectorArchivos
import com.aulafelis.app.data.network.api.HorarioApi
import com.aulafelis.app.data.network.api.JustificacionAsistenciaApi
import com.aulafelis.app.data.network.dto.asistencia.MiAsistenciaCursoItemDto
import com.aulafelis.app.data.network.dto.asistencia.MiAsistenciaCursoResumenDto
import com.aulafelis.app.data.network.dto.asistencia.MiAsistenciaResolucionDto
import com.aulafelis.app.data.network.dto.asistencia.SolicitudJustificacionAsistenciaDto
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.horario.EstudianteHorarioItemDto
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import com.aulafelis.app.data.network.RespuestaApi

@OptIn(ExperimentalCoroutinesApi::class)
class AsistenciaCursoEstudianteViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var horarioApi: HorarioApi
    private lateinit var justificacionApi: JustificacionAsistenciaApi
    private lateinit var lectorArchivos: LectorArchivos

    private val horario = EstudianteHorarioItemDto(
        id = 5, cursoNombre = "Matemática", diaSemana = 1,
        horaInicio = "08:00", horaFin = "09:00",
        salonDescripcion = "5to A"
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        horarioApi = mockk()
        justificacionApi = mockk()
        lectorArchivos = mockk(relaxed = true)
        // Los mocks relajados no pueden fabricar un default para tipos array primitivos (ByteArray)
        // — MockK devuelve un Object y el cast revienta con ClassCastException en runtime.
        coEvery { lectorArchivos.leerBytes(any()) } returns ByteArray(1)
        coEvery { lectorArchivos.metadatos(any()) } returns ArchivoMetadatos("doc.pdf", "application/pdf", 1L)
        coEvery { justificacionApi.misSolicitudes() } returns RespuestaApi.exito(
            ApiResponse(success = true, data = emptyList())
        )
    }

    @After
    fun tearDown() { Dispatchers.resetMain() }

    private fun createViewModel(): AsistenciaCursoEstudianteViewModel {
        return AsistenciaCursoEstudianteViewModel(horarioApi, justificacionApi, lectorArchivos)
    }

    // ─── Carga de la asistencia activa ───────────────────────────────────────

    @Test
    fun `init con un solo curso activo salta directo al resumen`() = runTest {
        val resumen = MiAsistenciaCursoResumenDto(
            horarioId = 5, cursoNombre = "Matemática", salonDescripcion = "5to A",
            totalPresente = 18, totalTarde = 2, totalFalto = 1, totalClases = 21,
            detalle = listOf(MiAsistenciaCursoItemDto(1, "2026-05-28", "P"))
        )
        coEvery { horarioApi.getMiAsistenciaActiva() } returns RespuestaApi.exito(
            ApiResponse(success = true, data = MiAsistenciaResolucionDto(resumen = resumen))
        )

        val vm = createViewModel()
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(vm.state.value.resumen)
        assertEquals(21, vm.state.value.resumen!!.totalClases)
        assertEquals(5, vm.state.value.horarioSeleccionado!!.id)
        assertFalse(vm.state.value.isLoading)
    }

    @Test
    fun `init con varios cursos activos cae al selector manual`() = runTest {
        coEvery { horarioApi.getMiAsistenciaActiva() } returns RespuestaApi.exito(
            ApiResponse(success = true, data = MiAsistenciaResolucionDto(horarios = listOf(horario)))
        )

        val vm = createViewModel()
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(1, vm.state.value.horarios.size)
        assertNull(vm.state.value.horarioSeleccionado)
        assertFalse(vm.state.value.isLoading)
    }

    @Test
    fun `init con error HTTP setea error`() = runTest {
        coEvery { horarioApi.getMiAsistenciaActiva() } returns RespuestaApi.error(500)

        val vm = createViewModel()
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(vm.state.value.error)
        assertFalse(vm.state.value.isLoading)
    }

    @Test
    fun `init carga tambien mis solicitudes de justificacion`() = runTest {
        val solicitud = SolicitudJustificacionAsistenciaDto(id = 9, asistenciaCursoId = 1, estado = "PENDIENTE")
        coEvery { horarioApi.getMiAsistenciaActiva() } returns RespuestaApi.exito(
            ApiResponse(success = true, data = MiAsistenciaResolucionDto(horarios = listOf(horario)))
        )
        coEvery { justificacionApi.misSolicitudes() } returns RespuestaApi.exito(
            ApiResponse(success = true, data = listOf(solicitud))
        )

        val vm = createViewModel()
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(1, vm.state.value.solicitudes.size)
        assertEquals("PENDIENTE", vm.state.value.solicitudes[0].estado)
    }

    // ─── Selección de horario y carga de resumen ─────────────────────────────

    @Test
    fun `seleccionar horario carga resumen de asistencia`() = runTest {
        coEvery { horarioApi.getMiAsistenciaActiva() } returns RespuestaApi.exito(
            ApiResponse(success = true, data = MiAsistenciaResolucionDto(horarios = listOf(horario)))
        )
        coEvery { horarioApi.getMiAsistenciaCurso(5) } returns RespuestaApi.exito(
            ApiResponse(success = true, data = MiAsistenciaCursoResumenDto(
                horarioId = 5, cursoNombre = "Matemática", salonDescripcion = "5to A",
                totalPresente = 18, totalTarde = 2, totalFalto = 1, totalClases = 21,
                detalle = listOf(
                    MiAsistenciaCursoItemDto(1, "2026-05-28", "P"),
                    MiAsistenciaCursoItemDto(2, "2026-05-27", "T", "Tráfico")
                )
            ))
        )

        val vm = createViewModel()
        testDispatcher.scheduler.advanceUntilIdle()
        vm.seleccionarHorario(horario)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(vm.state.value.resumen)
        assertEquals(21, vm.state.value.resumen!!.totalClases)
        assertEquals(18, vm.state.value.resumen!!.totalPresente)
        assertEquals(2, vm.state.value.resumen!!.detalle.size)
        assertFalse(vm.state.value.resumenLoading)
    }

    @Test
    fun `seleccionar horario con error HTTP setea error`() = runTest {
        coEvery { horarioApi.getMiAsistenciaActiva() } returns RespuestaApi.exito(
            ApiResponse(success = true, data = MiAsistenciaResolucionDto(horarios = listOf(horario)))
        )
        coEvery { horarioApi.getMiAsistenciaCurso(5) } returns RespuestaApi.error(401, """{"detail":"No tienes acceso"}""")

        val vm = createViewModel()
        testDispatcher.scheduler.advanceUntilIdle()
        vm.seleccionarHorario(horario)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(vm.state.value.error)
        assertNull(vm.state.value.resumen)
        assertFalse(vm.state.value.resumenLoading)
    }

    // ─── Justificar inasistencia ──────────────────────────────────────────────

    @Test
    fun `justificar exitoso agrega la solicitud y recarga el resumen`() = runTest {
        coEvery { horarioApi.getMiAsistenciaActiva() } returns RespuestaApi.exito(
            ApiResponse(success = true, data = MiAsistenciaResolucionDto(horarios = listOf(horario)))
        )
        coEvery { horarioApi.getMiAsistenciaCurso(5) } returns RespuestaApi.exito(
            ApiResponse(success = true, data = MiAsistenciaCursoResumenDto(horarioId = 5, totalClases = 1))
        )
        val nuevaSolicitud = SolicitudJustificacionAsistenciaDto(id = 1, asistenciaCursoId = 1, estado = "PENDIENTE")
        coEvery {
            justificacionApi.crearSolicitud(1, "Cita médica", any(), any(), any())
        } returns RespuestaApi.exito(ApiResponse(success = true, data = nuevaSolicitud))

        val vm = createViewModel()
        testDispatcher.scheduler.advanceUntilIdle()
        vm.seleccionarHorario(horario)
        testDispatcher.scheduler.advanceUntilIdle()

        var exito = false
        vm.justificar(1, "Cita médica", ArchivoRef("file://doc.pdf")) { exito = true }
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(exito)
        assertFalse(vm.state.value.guardandoJustificacion)
        assertTrue(vm.state.value.solicitudes.any { it.id == 1 })
        assertNull(vm.state.value.errorJustificacion)
    }

    @Test
    fun `justificar con error de negocio setea errorJustificacion`() = runTest {
        coEvery { horarioApi.getMiAsistenciaActiva() } returns RespuestaApi.exito(
            ApiResponse(success = true, data = MiAsistenciaResolucionDto(horarios = listOf(horario)))
        )
        coEvery {
            justificacionApi.crearSolicitud(any(), any(), any(), any(), any())
        } returns RespuestaApi.error(400, """{"errorCode":"JUSTIFICACION_ASISTENCIA_ACTIVA_EXISTENTE"}""")

        val vm = createViewModel()
        testDispatcher.scheduler.advanceUntilIdle()

        var exito = false
        vm.justificar(1, null, ArchivoRef("file://doc.pdf")) { exito = true }
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(exito)
        assertFalse(vm.state.value.guardandoJustificacion)
        assertNotNull(vm.state.value.errorJustificacion)
    }

    @Test
    fun `limpiarErrorJustificacion resetea el campo`() = runTest {
        coEvery { horarioApi.getMiAsistenciaActiva() } returns RespuestaApi.exito(
            ApiResponse(success = true, data = MiAsistenciaResolucionDto(horarios = emptyList()))
        )

        val vm = createViewModel()
        testDispatcher.scheduler.advanceUntilIdle()

        vm.limpiarErrorJustificacion()
        assertNull(vm.state.value.errorJustificacion)
    }

    // ─── Utilidades ──────────────────────────────────────────────────────────

    @Test
    fun `limpiarError resetea el campo`() = runTest {
        coEvery { horarioApi.getMiAsistenciaActiva() } returns RespuestaApi.exito(
            ApiResponse(success = true, data = MiAsistenciaResolucionDto(horarios = emptyList()))
        )

        val vm = createViewModel()
        testDispatcher.scheduler.advanceUntilIdle()

        vm.limpiarError()
        assertNull(vm.state.value.error)
    }

    @Test
    fun `estado inicial tiene isLoading true`() = runTest {
        coEvery { horarioApi.getMiAsistenciaActiva() } returns RespuestaApi.exito(
            ApiResponse(success = true, data = MiAsistenciaResolucionDto(horarios = emptyList()))
        )

        val vm = createViewModel()
        assertTrue(vm.state.value.isLoading)

        testDispatcher.scheduler.advanceUntilIdle()
        assertFalse(vm.state.value.isLoading)
    }

    @Test
    fun `porcentajeAsistencia cuenta tardanzas y es null sin clases (INV-AC11)`() {
        assertEquals(80, porcentajeAsistencia(presentes = 6, tardanzas = 2, totalClases = 10))
        assertEquals(67, porcentajeAsistencia(presentes = 1, tardanzas = 1, totalClases = 3))
        assertNull(porcentajeAsistencia(presentes = 0, tardanzas = 0, totalClases = 0))
    }
}
