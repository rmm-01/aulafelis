package com.aulafelis.app.ui.asistencia

import com.aulafelis.app.core.session.SesionEfectiva
import com.aulafelis.app.data.network.api.AsistenciaCursoApi
import com.aulafelis.app.data.network.api.HorarioApi
import com.aulafelis.app.data.network.dto.asistencia.AsistenciaCursoEstudianteDto
import com.aulafelis.app.data.network.dto.asistencia.AsistenciaCursoFechaDto
import com.aulafelis.app.data.network.dto.asistencia.AsistenciaCursoResumenDto
import com.aulafelis.app.data.network.dto.asistencia.AsistenciaCursoResumenEstudianteDto
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.horario.HorarioItemDto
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
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import com.aulafelis.app.data.network.RespuestaApi
import kotlinx.datetime.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class AsistenciaCursoViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var asistenciaCursoApi: AsistenciaCursoApi
    private lateinit var horarioApi: HorarioApi
    private lateinit var sesionEfectiva: SesionEfectiva

    private val horarioPropio = HorarioItemDto(
        id = 1, cursoNombre = "Matemática", diaSemana = 1,
        horaInicio = "08:00", horaFin = "09:00",
        profesorId = 15, grado = "5to", seccion = "A"
    )

    private val horarioAjeno = HorarioItemDto(
        id = 2, cursoNombre = "Lenguaje", diaSemana = 2,
        horaInicio = "09:00", horaFin = "10:00",
        profesorId = 28, grado = "5to", seccion = "A"
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        asistenciaCursoApi = mockk()
        horarioApi = mockk()
        sesionEfectiva = mockk()
        every { sesionEfectiva.entityId() } returns 15
    }

    @After
    fun tearDown() { Dispatchers.resetMain() }

    private fun createViewModel(): AsistenciaCursoViewModel {
        return AsistenciaCursoViewModel(asistenciaCursoApi, horarioApi, sesionEfectiva)
    }

    // ─── Carga de horarios ───────────────────────────────────────────────────

    @Test
    fun `init carga horarios y filtra solo los del profesor`() = runTest {
        coEvery { horarioApi.getHorarios(profesorId = 15) } returns RespuestaApi.exito(
            ApiResponse(success = true, data = listOf(horarioPropio, horarioAjeno))
        )

        val vm = createViewModel()
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(1, vm.state.value.horarios.size)
        assertEquals("Matemática", vm.state.value.horarios[0].cursoNombre)
        assertFalse(vm.state.value.isLoading)
    }

    @Test
    fun `init con respuesta vacía muestra lista vacía sin error`() = runTest {
        coEvery { horarioApi.getHorarios(profesorId = 15) } returns RespuestaApi.exito(
            ApiResponse(success = true, data = emptyList())
        )

        val vm = createViewModel()
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(vm.state.value.horarios.isEmpty())
        assertNull(vm.state.value.error)
    }

    @Test
    fun `init con error HTTP muestra lista vacía sin crash`() = runTest {
        coEvery { horarioApi.getHorarios(profesorId = 15) } returns RespuestaApi.error(500)

        val vm = createViewModel()
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(vm.state.value.horarios.isEmpty())
        assertFalse(vm.state.value.isLoading)
    }

    // ─── Seleccionar horario y cargar asistencia ─────────────────────────────

    @Test
    fun `seleccionar horario carga estudiantes de la fecha actual`() = runTest {
        coEvery { horarioApi.getHorarios(profesorId = 15) } returns RespuestaApi.exito(
            ApiResponse(success = true, data = listOf(horarioPropio))
        )
        coEvery { asistenciaCursoApi.getAsistenciaPorFecha(1, any()) } returns RespuestaApi.exito(
            ApiResponse(success = true, data = AsistenciaCursoFechaDto(
                horarioId = 1, cursoNombre = "Matemática", salonDescripcion = "5to A",
                estudiantes = listOf(
                    AsistenciaCursoEstudianteDto(1, "12345678", "Juan Pérez", "P"),
                    AsistenciaCursoEstudianteDto(2, "87654321", "María López", "T", "Llegó tarde")
                )
            ))
        )

        val vm = createViewModel()
        testDispatcher.scheduler.advanceUntilIdle()
        vm.seleccionarHorario(horarioPropio)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(2, vm.state.value.estudiantes.size)
        assertEquals("P", vm.state.value.estudiantes[0].estado)
        assertEquals("T", vm.state.value.estudiantes[1].estado)
        assertEquals("Llegó tarde", vm.state.value.estudiantes[1].justificacion)
    }

    @Test
    fun `sin registros guardados tieneRegistros es false`() = runTest {
        coEvery { horarioApi.getHorarios(profesorId = 15) } returns RespuestaApi.exito(
            ApiResponse(success = true, data = listOf(horarioPropio))
        )
        coEvery { asistenciaCursoApi.getAsistenciaPorFecha(1, any()) } returns RespuestaApi.exito(
            ApiResponse(success = true, data = AsistenciaCursoFechaDto(
                horarioId = 1, tieneRegistros = false,
                estudiantes = listOf(AsistenciaCursoEstudianteDto(1, "12345678", "Juan Pérez", "P"))
            ))
        )

        val vm = createViewModel()
        testDispatcher.scheduler.advanceUntilIdle()
        vm.seleccionarHorario(horarioPropio)
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(vm.state.value.tieneRegistros)
    }

    @Test
    fun `con registros guardados tieneRegistros es true`() = runTest {
        coEvery { horarioApi.getHorarios(profesorId = 15) } returns RespuestaApi.exito(
            ApiResponse(success = true, data = listOf(horarioPropio))
        )
        coEvery { asistenciaCursoApi.getAsistenciaPorFecha(1, any()) } returns RespuestaApi.exito(
            ApiResponse(success = true, data = AsistenciaCursoFechaDto(
                horarioId = 1, tieneRegistros = true,
                estudiantes = listOf(AsistenciaCursoEstudianteDto(1, "12345678", "Juan Pérez", "F"))
            ))
        )

        val vm = createViewModel()
        testDispatcher.scheduler.advanceUntilIdle()
        vm.seleccionarHorario(horarioPropio)
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(vm.state.value.tieneRegistros)
    }

    @Test
    fun `seleccionar horario con error HTTP setea error`() = runTest {
        coEvery { horarioApi.getHorarios(profesorId = 15) } returns RespuestaApi.exito(
            ApiResponse(success = true, data = listOf(horarioPropio))
        )
        coEvery { asistenciaCursoApi.getAsistenciaPorFecha(1, any()) } returns RespuestaApi.error(500)

        val vm = createViewModel()
        testDispatcher.scheduler.advanceUntilIdle()
        vm.seleccionarHorario(horarioPropio)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(vm.state.value.error)
        assertTrue(vm.state.value.estudiantes.isEmpty())
    }

    // ─── Cambiar estado y justificación ──────────────────────────────────────

    @Test
    fun `cambiar estado de estudiante actualiza correctamente`() = runTest {
        coEvery { horarioApi.getHorarios(profesorId = 15) } returns RespuestaApi.exito(
            ApiResponse(success = true, data = listOf(horarioPropio))
        )
        coEvery { asistenciaCursoApi.getAsistenciaPorFecha(1, any()) } returns RespuestaApi.exito(
            ApiResponse(success = true, data = AsistenciaCursoFechaDto(
                estudiantes = listOf(AsistenciaCursoEstudianteDto(1, "12345678", "Juan", "P"))
            ))
        )

        val vm = createViewModel()
        testDispatcher.scheduler.advanceUntilIdle()
        vm.seleccionarHorario(horarioPropio)
        testDispatcher.scheduler.advanceUntilIdle()

        vm.cambiarEstado(1, "F")
        assertEquals("F", vm.state.value.estudiantes[0].estado)
    }

    @Test
    fun `cambiar estado a P limpia justificación`() = runTest {
        coEvery { horarioApi.getHorarios(profesorId = 15) } returns RespuestaApi.exito(
            ApiResponse(success = true, data = listOf(horarioPropio))
        )
        coEvery { asistenciaCursoApi.getAsistenciaPorFecha(1, any()) } returns RespuestaApi.exito(
            ApiResponse(success = true, data = AsistenciaCursoFechaDto(
                estudiantes = listOf(AsistenciaCursoEstudianteDto(1, "12345678", "Juan", "F", "Enfermo"))
            ))
        )

        val vm = createViewModel()
        testDispatcher.scheduler.advanceUntilIdle()
        vm.seleccionarHorario(horarioPropio)
        testDispatcher.scheduler.advanceUntilIdle()

        vm.cambiarEstado(1, "P")
        assertEquals("P", vm.state.value.estudiantes[0].estado)
        assertNull(vm.state.value.estudiantes[0].justificacion)
    }

    @Test
    fun `cambiar justificación actualiza solo el estudiante correcto`() = runTest {
        coEvery { horarioApi.getHorarios(profesorId = 15) } returns RespuestaApi.exito(
            ApiResponse(success = true, data = listOf(horarioPropio))
        )
        coEvery { asistenciaCursoApi.getAsistenciaPorFecha(1, any()) } returns RespuestaApi.exito(
            ApiResponse(success = true, data = AsistenciaCursoFechaDto(
                estudiantes = listOf(
                    AsistenciaCursoEstudianteDto(1, "11111111", "Juan", "T"),
                    AsistenciaCursoEstudianteDto(2, "22222222", "María", "F")
                )
            ))
        )

        val vm = createViewModel()
        testDispatcher.scheduler.advanceUntilIdle()
        vm.seleccionarHorario(horarioPropio)
        testDispatcher.scheduler.advanceUntilIdle()

        vm.cambiarJustificacion(2, "Médico")
        assertNull(vm.state.value.estudiantes[0].justificacion)
        assertEquals("Médico", vm.state.value.estudiantes[1].justificacion)
    }

    // ─── Guardar asistencia ──────────────────────────────────────────────────

    @Test
    fun `guardar asistencia exitosa setea mensajeExito`() = runTest {
        coEvery { horarioApi.getHorarios(profesorId = 15) } returns RespuestaApi.exito(
            ApiResponse(success = true, data = listOf(horarioPropio))
        )
        coEvery { asistenciaCursoApi.getAsistenciaPorFecha(1, any()) } returns RespuestaApi.exito(
            ApiResponse(success = true, data = AsistenciaCursoFechaDto(
                estudiantes = listOf(AsistenciaCursoEstudianteDto(1, "12345678", "Juan", "P"))
            ))
        )
        coEvery { asistenciaCursoApi.registrarAsistencia(1, any()) } returns RespuestaApi.exito(
            ApiResponse(success = true, data = null)
        )

        val vm = createViewModel()
        testDispatcher.scheduler.advanceUntilIdle()
        vm.seleccionarHorario(horarioPropio)
        testDispatcher.scheduler.advanceUntilIdle()

        vm.guardarAsistencia()
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals("Asistencia guardada correctamente", vm.state.value.mensajeExito)
        assertFalse(vm.state.value.guardando)
    }

    @Test
    fun `guardar asistencia con error HTTP setea error`() = runTest {
        coEvery { horarioApi.getHorarios(profesorId = 15) } returns RespuestaApi.exito(
            ApiResponse(success = true, data = listOf(horarioPropio))
        )
        coEvery { asistenciaCursoApi.getAsistenciaPorFecha(1, any()) } returns RespuestaApi.exito(
            ApiResponse(success = true, data = AsistenciaCursoFechaDto(
                estudiantes = listOf(AsistenciaCursoEstudianteDto(1, "12345678", "Juan", "P"))
            ))
        )
        coEvery { asistenciaCursoApi.registrarAsistencia(1, any()) } returns RespuestaApi.error(400, """{"mensaje":"Fecha futura no permitida"}""")

        val vm = createViewModel()
        testDispatcher.scheduler.advanceUntilIdle()
        vm.seleccionarHorario(horarioPropio)
        testDispatcher.scheduler.advanceUntilIdle()

        vm.guardarAsistencia()
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(vm.state.value.error)
        assertFalse(vm.state.value.guardando)
    }

    @Test
    fun `guardar sin horario seleccionado no hace nada`() = runTest {
        coEvery { horarioApi.getHorarios(profesorId = 15) } returns RespuestaApi.exito(
            ApiResponse(success = true, data = emptyList())
        )

        val vm = createViewModel()
        testDispatcher.scheduler.advanceUntilIdle()

        vm.guardarAsistencia()
        testDispatcher.scheduler.advanceUntilIdle()

        assertNull(vm.state.value.mensajeExito)
        assertNull(vm.state.value.error)
    }

    // ─── Resumen ─────────────────────────────────────────────────────────────

    @Test
    fun `cargar resumen exitoso setea datos de resumen`() = runTest {
        coEvery { horarioApi.getHorarios(profesorId = 15) } returns RespuestaApi.exito(
            ApiResponse(success = true, data = listOf(horarioPropio))
        )
        coEvery { asistenciaCursoApi.getAsistenciaPorFecha(1, any()) } returns RespuestaApi.exito(
            ApiResponse(success = true, data = AsistenciaCursoFechaDto())
        )
        coEvery { asistenciaCursoApi.getResumen(1, any(), any()) } returns RespuestaApi.exito(
            ApiResponse(success = true, data = AsistenciaCursoResumenDto(
                horarioId = 1, cursoNombre = "Matemática", totalClases = 10,
                estudiantes = listOf(
                    AsistenciaCursoResumenEstudianteDto(1, "12345678", "Juan", 8, 1, 1, 10)
                )
            ))
        )

        val vm = createViewModel()
        testDispatcher.scheduler.advanceUntilIdle()
        vm.seleccionarHorario(horarioPropio)
        testDispatcher.scheduler.advanceUntilIdle()

        vm.cargarResumen()
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(vm.state.value.resumen)
        assertEquals(10, vm.state.value.resumen!!.totalClases)
        assertEquals(1, vm.state.value.resumen!!.estudiantes.size)
        assertFalse(vm.state.value.resumenLoading)
    }

    @Test
    fun `cargar resumen con error HTTP setea error`() = runTest {
        coEvery { horarioApi.getHorarios(profesorId = 15) } returns RespuestaApi.exito(
            ApiResponse(success = true, data = listOf(horarioPropio))
        )
        coEvery { asistenciaCursoApi.getAsistenciaPorFecha(1, any()) } returns RespuestaApi.exito(
            ApiResponse(success = true, data = AsistenciaCursoFechaDto())
        )
        coEvery { asistenciaCursoApi.getResumen(1, any(), any()) } returns RespuestaApi.error(500)

        val vm = createViewModel()
        testDispatcher.scheduler.advanceUntilIdle()
        vm.seleccionarHorario(horarioPropio)
        testDispatcher.scheduler.advanceUntilIdle()

        vm.cargarResumen()
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(vm.state.value.error)
        assertFalse(vm.state.value.resumenLoading)
    }

    // ─── Utilidades ──────────────────────────────────────────────────────────

    @Test
    fun `limpiarMensajeExito resetea el campo`() = runTest {
        coEvery { horarioApi.getHorarios(profesorId = 15) } returns RespuestaApi.exito(
            ApiResponse(success = true, data = emptyList())
        )

        val vm = createViewModel()
        testDispatcher.scheduler.advanceUntilIdle()

        vm.limpiarMensajeExito()
        assertNull(vm.state.value.mensajeExito)
    }

    @Test
    fun `limpiarError resetea el campo`() = runTest {
        coEvery { horarioApi.getHorarios(profesorId = 15) } returns RespuestaApi.exito(
            ApiResponse(success = true, data = emptyList())
        )

        val vm = createViewModel()
        testDispatcher.scheduler.advanceUntilIdle()

        vm.limpiarError()
        assertNull(vm.state.value.error)
    }

    // ─── warning fecha-día de semana ───────────────────────────────────────

    @Test
    fun `cambiarFecha a dia diferente del horario setea warningFecha`() = runTest {
        coEvery { horarioApi.getHorarios(profesorId = 15) } returns RespuestaApi.exito(
            ApiResponse(success = true, data = listOf(horarioPropio))
        )
        coEvery { asistenciaCursoApi.getAsistenciaPorFecha(any(), any()) } returns RespuestaApi.exito(
            ApiResponse(success = true, data = AsistenciaCursoFechaDto())
        )

        val vm = createViewModel()
        testDispatcher.scheduler.advanceUntilIdle()
        vm.seleccionarHorario(horarioPropio)
        testDispatcher.scheduler.advanceUntilIdle()

        // horarioPropio.diaSemana=1 (Lunes). Elegir un domingo:
        val domingo = LocalDate(2026, 7, 12) // domingo
        vm.cambiarFecha(domingo)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(vm.state.value.warningFecha)
        assertTrue(vm.state.value.warningFecha!!.contains("Domingo"))
    }

    @Test
    fun `cambiarFecha al dia correcto del horario no setea warning`() = runTest {
        coEvery { horarioApi.getHorarios(profesorId = 15) } returns RespuestaApi.exito(
            ApiResponse(success = true, data = listOf(horarioPropio))
        )
        coEvery { asistenciaCursoApi.getAsistenciaPorFecha(any(), any()) } returns RespuestaApi.exito(
            ApiResponse(success = true, data = AsistenciaCursoFechaDto())
        )

        val vm = createViewModel()
        testDispatcher.scheduler.advanceUntilIdle()
        vm.seleccionarHorario(horarioPropio)
        testDispatcher.scheduler.advanceUntilIdle()

        // horarioPropio.diaSemana=1 (Lunes). Elegir un lunes:
        val lunes = LocalDate(2026, 7, 13) // lunes
        vm.cambiarFecha(lunes)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNull(vm.state.value.warningFecha)
    }

    @Test
    fun `guardar se bloquea sin confirmar la fecha atipica`() = runTest {
        coEvery { horarioApi.getHorarios(profesorId = 15) } returns RespuestaApi.exito(
            ApiResponse(success = true, data = listOf(horarioPropio))
        )
        coEvery { asistenciaCursoApi.getAsistenciaPorFecha(any(), any()) } returns RespuestaApi.exito(
            ApiResponse(success = true, data = AsistenciaCursoFechaDto(
                estudiantes = listOf(AsistenciaCursoEstudianteDto(1, "12345678", "Juan", "P"))
            ))
        )

        val vm = createViewModel()
        testDispatcher.scheduler.advanceUntilIdle()
        vm.seleccionarHorario(horarioPropio)
        testDispatcher.scheduler.advanceUntilIdle()

        val domingo = LocalDate(2026, 7, 12) // horarioPropio es Lunes (1)
        vm.cambiarFecha(domingo)
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(vm.state.value.puedeGuardar)

        vm.guardarAsistencia()
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 0) { asistenciaCursoApi.registrarAsistencia(any(), any()) }
        assertNull(vm.state.value.mensajeExito)
    }

    @Test
    fun `recuperacion con motivo desbloquea el guardado y lo envia (INV-AC10)`() = runTest {
        coEvery { horarioApi.getHorarios(profesorId = 15) } returns RespuestaApi.exito(
            ApiResponse(success = true, data = listOf(horarioPropio))
        )
        coEvery { asistenciaCursoApi.getAsistenciaPorFecha(any(), any()) } returns RespuestaApi.exito(
            ApiResponse(success = true, data = AsistenciaCursoFechaDto(
                estudiantes = listOf(AsistenciaCursoEstudianteDto(1, "12345678", "Juan", "P"))
            ))
        )
        coEvery { asistenciaCursoApi.registrarAsistencia(1, any()) } returns RespuestaApi.exito(
            ApiResponse(success = true, data = null)
        )

        val vm = createViewModel()
        testDispatcher.scheduler.advanceUntilIdle()
        vm.seleccionarHorario(horarioPropio)
        testDispatcher.scheduler.advanceUntilIdle()

        val domingo = LocalDate(2026, 7, 12)
        vm.cambiarFecha(domingo)
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(vm.confirmarRecuperacion("  Feriado del lunes  "))
        assertTrue(vm.state.value.puedeGuardar)

        vm.guardarAsistencia()
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 1) {
            asistenciaCursoApi.registrarAsistencia(1, match { it.esRecuperacion && it.motivo == "Feriado del lunes" })
        }
        assertEquals("Asistencia guardada correctamente", vm.state.value.mensajeExito)
    }

    @Test
    fun `motivo de recuperacion corto no desbloquea el guardado`() = runTest {
        coEvery { horarioApi.getHorarios(profesorId = 15) } returns RespuestaApi.exito(
            ApiResponse(success = true, data = listOf(horarioPropio))
        )
        coEvery { asistenciaCursoApi.getAsistenciaPorFecha(any(), any()) } returns RespuestaApi.exito(
            ApiResponse(success = true, data = AsistenciaCursoFechaDto())
        )

        val vm = createViewModel()
        testDispatcher.scheduler.advanceUntilIdle()
        vm.seleccionarHorario(horarioPropio)
        testDispatcher.scheduler.advanceUntilIdle()
        vm.cambiarFecha(LocalDate(2026, 7, 12))
        testDispatcher.scheduler.advanceUntilIdle()

        // 9 caracteres tras recortar: el backend lo rechazaría con MOTIVO_RECUPERACION_INSUFICIENTE
        assertFalse(vm.confirmarRecuperacion("   123456789   "))
        assertFalse(vm.state.value.puedeGuardar)
    }

    @Test
    fun `dia de horario normal no se envia como recuperacion`() = runTest {
        coEvery { horarioApi.getHorarios(profesorId = 15) } returns RespuestaApi.exito(
            ApiResponse(success = true, data = listOf(horarioPropio))
        )
        coEvery { asistenciaCursoApi.getAsistenciaPorFecha(any(), any()) } returns RespuestaApi.exito(
            ApiResponse(success = true, data = AsistenciaCursoFechaDto(
                estudiantes = listOf(AsistenciaCursoEstudianteDto(1, "12345678", "Juan", "P"))
            ))
        )
        coEvery { asistenciaCursoApi.registrarAsistencia(1, any()) } returns RespuestaApi.exito(
            ApiResponse(success = true, data = null)
        )

        val vm = createViewModel()
        testDispatcher.scheduler.advanceUntilIdle()
        vm.seleccionarHorario(horarioPropio)
        testDispatcher.scheduler.advanceUntilIdle()
        vm.cambiarFecha(LocalDate(2026, 7, 13)) // lunes = día del horario
        testDispatcher.scheduler.advanceUntilIdle()

        vm.guardarAsistencia()
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 1) {
            asistenciaCursoApi.registrarAsistencia(1, match { !it.esRecuperacion && it.motivo == null })
        }
    }

    @Test
    fun `cambiar de fecha vuelve a pedir confirmacion`() = runTest {
        coEvery { horarioApi.getHorarios(profesorId = 15) } returns RespuestaApi.exito(
            ApiResponse(success = true, data = listOf(horarioPropio))
        )
        coEvery { asistenciaCursoApi.getAsistenciaPorFecha(any(), any()) } returns RespuestaApi.exito(
            ApiResponse(success = true, data = AsistenciaCursoFechaDto())
        )

        val vm = createViewModel()
        testDispatcher.scheduler.advanceUntilIdle()
        vm.seleccionarHorario(horarioPropio)
        testDispatcher.scheduler.advanceUntilIdle()

        val domingo = LocalDate(2026, 7, 12)
        vm.cambiarFecha(domingo)
        testDispatcher.scheduler.advanceUntilIdle()
        vm.confirmarRecuperacion("Clase reprogramada")
        assertTrue(vm.state.value.fechaAtipicaConfirmada)

        val otroDomingo = LocalDate(2026, 7, 19)
        vm.cambiarFecha(otroDomingo)
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(vm.state.value.fechaAtipicaConfirmada)
        assertFalse(vm.state.value.puedeGuardar)
    }

    @Test
    fun `horarios ajenos con profesorId distinto se filtran`() = runTest {
        coEvery { horarioApi.getHorarios(profesorId = 15) } returns RespuestaApi.exito(
            ApiResponse(success = true, data = listOf(horarioAjeno))
        )

        val vm = createViewModel()
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(vm.state.value.horarios.isEmpty())
    }
}
