package com.aulafelis.app.ui.videoconferencias

import com.aulafelis.app.core.archivos.VisorArchivos
import com.aulafelis.app.core.session.Sesion
import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.api.HorarioApi
import com.aulafelis.app.data.network.api.VideoconferenciaApi
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.horario.EstudianteHorarioItemDto
import com.aulafelis.app.data.network.dto.horario.HorarioItemDto
import com.aulafelis.app.data.network.dto.videoconferencia.VideoTokenDto
import com.aulafelis.app.domain.model.Rol
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.isoDayNumber
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class VideoconferenciasViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var horarioApi: HorarioApi
    private lateinit var videoconferenciaApi: VideoconferenciaApi
    private lateinit var sesion: Sesion
    private lateinit var visorArchivos: VisorArchivos

    private val horarioEstudiante = EstudianteHorarioItemDto(
        id = 1, cursoNombre = "Matemática", salonDescripcion = "5to A",
        diaSemana = 1, horaInicio = "08:00", horaFin = "09:00", cantidadEstudiantes = 5, habilitada = true
    )
    private val horarioProfesor = HorarioItemDto(
        id = 2, cursoNombre = "Comunicación", profesorId = 15, profesorNombre = "Ana Ríos",
        salonDescripcion = "5to A", cantidadEstudiantes = 20,
        grado = "5to", seccion = "A", diaSemana = 1, horaInicio = "10:00", horaFin = "11:00", habilitada = false
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        horarioApi = mockk()
        videoconferenciaApi = mockk()
        sesion = mockk()
        visorArchivos = mockk(relaxed = true)
    }

    @After
    fun tearDown() { Dispatchers.resetMain() }

    private fun createViewModel(): VideoconferenciasViewModel =
        VideoconferenciasViewModel(horarioApi, videoconferenciaApi, sesion, visorArchivos)

    // ─── Carga por rol ────────────────────────────────────────────────────────

    @Test
    fun `estudiante carga desde getMisHorarios`() = runTest {
        every { sesion.getRol() } returns Rol.ESTUDIANTE
        coEvery { horarioApi.getMisHorarios() } returns RespuestaApi.exito(
            ApiResponse(success = true, data = listOf(horarioEstudiante))
        )

        val vm = createViewModel()
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(1, vm.uiState.value.items.size)
        assertEquals("Matemática", vm.uiState.value.items[0].cursoNombre)
        assertEquals(5, vm.uiState.value.items[0].cantidadEstudiantes)
        assertFalse(vm.uiState.value.isLoading)
    }

    @Test
    fun `profesor carga desde getHorarios filtrado por su propio id`() = runTest {
        every { sesion.getRol() } returns Rol.PROFESOR
        every { sesion.getEntityId() } returns 15
        coEvery { horarioApi.getHorarios(profesorId = 15) } returns RespuestaApi.exito(
            ApiResponse(success = true, data = listOf(horarioProfesor, horarioProfesor.copy(id = 3, profesorId = 99)))
        )

        val vm = createViewModel()
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(1, vm.uiState.value.items.size)
        assertEquals(2, vm.uiState.value.items[0].horarioId)
    }

    @Test
    fun `admin carga getHorarios sin filtro`() = runTest {
        every { sesion.getRol() } returns Rol.DIRECTOR
        coEvery { horarioApi.getHorarios() } returns RespuestaApi.exito(
            ApiResponse(success = true, data = listOf(horarioProfesor))
        )

        val vm = createViewModel()
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(1, vm.uiState.value.items.size)
        assertEquals("5to A", vm.uiState.value.items[0].salonDescripcion)
    }

    @Test
    fun `error HTTP setea error`() = runTest {
        every { sesion.getRol() } returns Rol.ESTUDIANTE
        coEvery { horarioApi.getMisHorarios() } returns RespuestaApi.error(500)

        val vm = createViewModel()
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(vm.uiState.value.error)
        assertFalse(vm.uiState.value.isLoading)
    }

    // ─── Resolución de estado de sala ────────────────────────────────────────

    @Test
    fun `estadoDe disponible dentro de la ventana horaria`() = runTest {
        every { sesion.getRol() } returns Rol.ESTUDIANTE
        coEvery { horarioApi.getMisHorarios() } returns RespuestaApi.exito(ApiResponse(success = true, data = emptyList()))
        val vm = createViewModel()

        val ahora = LocalDateTime(2026, 8, 24, 10, 0)
        val dia = ahora.dayOfWeek.isoDayNumber % 7
        val item = VideoconferenciaItem(1, "X", "", null, null, dia, "09:00", "11:00", habilitada = true)

        assertEquals(EstadoSala.DISPONIBLE, vm.estadoDe(item, ahora))
    }

    @Test
    fun `estadoDe fuera de horario cuando la hora actual no cae en la ventana`() = runTest {
        every { sesion.getRol() } returns Rol.ESTUDIANTE
        coEvery { horarioApi.getMisHorarios() } returns RespuestaApi.exito(ApiResponse(success = true, data = emptyList()))
        val vm = createViewModel()

        val ahora = LocalDateTime(2026, 8, 24, 20, 0)
        val dia = ahora.dayOfWeek.isoDayNumber % 7
        val item = VideoconferenciaItem(1, "X", "", null, null, dia, "09:00", "11:00", habilitada = false)

        assertEquals(EstadoSala.FUERA_DE_HORARIO, vm.estadoDe(item, ahora))
    }

    @Test
    fun `estadoDe no habilitada para no moderador aunque este dentro de la ventana`() = runTest {
        every { sesion.getRol() } returns Rol.ESTUDIANTE
        coEvery { horarioApi.getMisHorarios() } returns RespuestaApi.exito(ApiResponse(success = true, data = emptyList()))
        val vm = createViewModel()

        val ahora = LocalDateTime(2026, 8, 24, 10, 0)
        val dia = ahora.dayOfWeek.isoDayNumber % 7
        val item = VideoconferenciaItem(1, "X", "", null, null, dia, "09:00", "11:00", habilitada = false)

        assertEquals(EstadoSala.NO_HABILITADA, vm.estadoDe(item, ahora))
    }

    @Test
    fun `estadoDe moderador entra con gracia aunque este cerca del horario`() = runTest {
        every { sesion.getRol() } returns Rol.PROFESOR
        every { sesion.getEntityId() } returns 15
        coEvery { horarioApi.getHorarios(profesorId = 15) } returns RespuestaApi.exito(ApiResponse(success = true, data = emptyList()))
        val vm = createViewModel()

        // 10 minutos antes del inicio: fuera de ventana para no-moderador, dentro con gracia (15 min) para moderador.
        val ahora = LocalDateTime(2026, 8, 24, 8, 50)
        val dia = ahora.dayOfWeek.isoDayNumber % 7
        val item = VideoconferenciaItem(1, "X", "", null, null, dia, "09:00", "11:00", habilitada = false)

        assertEquals(EstadoSala.DISPONIBLE, vm.estadoDe(item, ahora))
    }

    // ─── Habilitación ─────────────────────────────────────────────────────────

    @Test
    fun `toggleHabilitacion exitoso actualiza el item`() = runTest {
        every { sesion.getRol() } returns Rol.PROFESOR
        every { sesion.getEntityId() } returns 15
        coEvery { horarioApi.getHorarios(profesorId = 15) } returns RespuestaApi.exito(
            ApiResponse(success = true, data = listOf(horarioProfesor))
        )
        coEvery { videoconferenciaApi.setHabilitacion(2, true) } returns RespuestaApi.exito(
            ApiResponse(success = true, data = true)
        )

        val vm = createViewModel()
        testDispatcher.scheduler.advanceUntilIdle()
        // Lunes 10:30, dentro del horario de clase (lunes 10:00–11:00): no pide motivo.
        vm.toggleHabilitacion(vm.uiState.value.items[0], LocalDateTime(2026, 8, 24, 10, 30))
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(vm.uiState.value.items[0].habilitada)
        assertNull(vm.uiState.value.resolviendoHabilitacionId)
    }

    @Test
    fun `habilitar fuera del horario de clase pide motivo antes de llamar al backend`() = runTest {
        every { sesion.getRol() } returns Rol.PROFESOR
        every { sesion.getEntityId() } returns 15
        coEvery { horarioApi.getHorarios(profesorId = 15) } returns RespuestaApi.exito(
            ApiResponse(success = true, data = listOf(horarioProfesor))
        )
        coEvery { videoconferenciaApi.setHabilitacion(2, true, any(), any(), any()) } returns RespuestaApi.exito(
            ApiResponse(success = true, data = true)
        )

        val vm = createViewModel()
        testDispatcher.scheduler.advanceUntilIdle()
        vm.toggleHabilitacion(vm.uiState.value.items[0], LocalDateTime(2026, 8, 24, 18, 0))

        assertEquals(2, vm.uiState.value.aperturaItem?.horarioId)
        coVerify(exactly = 0) { videoconferenciaApi.setHabilitacion(any(), any(), any(), any(), any()) }

        vm.confirmarApertura("  Repaso para el examen  ", 2.hours)
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify {
            videoconferenciaApi.setHabilitacion(2, true, match { it != null }, match { it != null }, "Repaso para el examen")
        }
        assertNull(vm.uiState.value.aperturaItem)
        assertTrue(vm.uiState.value.items[0].habilitada)
    }

    @Test
    fun `apertura sin duracion no manda intervalo`() = runTest {
        every { sesion.getRol() } returns Rol.PROFESOR
        every { sesion.getEntityId() } returns 15
        coEvery { horarioApi.getHorarios(profesorId = 15) } returns RespuestaApi.exito(
            ApiResponse(success = true, data = listOf(horarioProfesor))
        )
        coEvery { videoconferenciaApi.setHabilitacion(2, true, null, null, "Reunión de padres") } returns RespuestaApi.exito(
            ApiResponse(success = true, data = true)
        )

        val vm = createViewModel()
        testDispatcher.scheduler.advanceUntilIdle()
        vm.toggleHabilitacion(vm.uiState.value.items[0], LocalDateTime(2026, 8, 24, 18, 0))
        vm.confirmarApertura("Reunión de padres", null)
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 1) { videoconferenciaApi.setHabilitacion(2, true, null, null, "Reunión de padres") }
    }

    @Test
    fun `intervaloDesdeAhora usa la hora de Peru sin offset`() {
        // 20:00 UTC = 15:00 en Lima (UTC-5), sin importar la zona del equipo.
        val (desde, hasta) = intervaloDesdeAhora(2.hours, Instant.parse("2026-11-11T20:00:00Z"))
        assertEquals("2026-11-11T15:00", desde)
        assertEquals("2026-11-11T17:00", hasta)
    }

    @Test
    fun `estudiante fuera de horario espera la apertura del profesor`() = runTest {
        every { sesion.getRol() } returns Rol.ESTUDIANTE
        coEvery { horarioApi.getMisHorarios() } returns RespuestaApi.exito(ApiResponse(success = true, data = emptyList()))
        val vm = createViewModel()

        val ahora = LocalDateTime(2026, 8, 24, 20, 0)
        val dia = ahora.dayOfWeek.isoDayNumber % 7
        val cerrada = VideoconferenciaItem(1, "X", "", null, null, dia, "09:00", "11:00", habilitada = true)

        assertEquals(EstadoSala.ESPERANDO_APERTURA, vm.estadoDe(cerrada, ahora))
        assertEquals(EstadoSala.DISPONIBLE, vm.estadoDe(cerrada.copy(aperturaFueraDeHorario = true), ahora))
    }

    // ─── Excepción ────────────────────────────────────────────────────────────

    @Test
    fun `confirmarExcepcion exitoso abre la sala y cierra el dialogo`() = runTest {
        every { sesion.getRol() } returns Rol.PROFESOR
        every { sesion.getEntityId() } returns 15
        coEvery { horarioApi.getHorarios(profesorId = 15) } returns RespuestaApi.exito(
            ApiResponse(success = true, data = listOf(horarioProfesor))
        )
        coEvery { videoconferenciaApi.getTokenConExcepcion(any(), "Clase de recuperación") } returns RespuestaApi.exito(
            VideoTokenDto(jwt = "abc", appId = "app1")
        )

        coEvery { videoconferenciaApi.registrarPresencia(2) } returns RespuestaApi.exito(
            ApiResponse(success = true, data = true)
        )

        val vm = createViewModel()
        testDispatcher.scheduler.advanceUntilIdle()
        vm.abrirExcepcion(vm.uiState.value.items[0])
        vm.confirmarExcepcion("Clase de recuperación")
        // runCurrent y no advanceUntilIdle: el latido de presencia es un bucle sin fin.
        testDispatcher.scheduler.runCurrent()

        assertNull(vm.uiState.value.excepcionItem)
        assertFalse(vm.uiState.value.excepcionGuardando)
        verify { visorArchivos.abrirUrl(match { it.contains("app1") && it.contains("jwt=abc") }) }

        // El moderador que entra a la sala avisa su presencia de inmediato y cada 45 s.
        assertEquals(2, vm.uiState.value.presenciaHorarioId)
        coVerify(exactly = 1) { videoconferenciaApi.registrarPresencia(2) }
        testDispatcher.scheduler.advanceTimeBy(PRESENCIA_INTERVALO_MS)
        testDispatcher.scheduler.runCurrent()
        coVerify(exactly = 2) { videoconferenciaApi.registrarPresencia(2) }

        vm.detenerPresencia()
        testDispatcher.scheduler.advanceTimeBy(PRESENCIA_INTERVALO_MS * 3)
        testDispatcher.scheduler.runCurrent()
        coVerify(exactly = 2) { videoconferenciaApi.registrarPresencia(2) }
        assertNull(vm.uiState.value.presenciaHorarioId)
    }

    @Test
    fun `confirmarExcepcion con error setea errorAccion y mantiene el dialogo`() = runTest {
        every { sesion.getRol() } returns Rol.PROFESOR
        every { sesion.getEntityId() } returns 15
        coEvery { horarioApi.getHorarios(profesorId = 15) } returns RespuestaApi.exito(
            ApiResponse(success = true, data = listOf(horarioProfesor))
        )
        coEvery { videoconferenciaApi.getTokenConExcepcion(any(), any()) } returns RespuestaApi.error(
            403, """{"errorCode":"VIDEOCONF_ACCESS_DENIED"}"""
        )

        val vm = createViewModel()
        testDispatcher.scheduler.advanceUntilIdle()
        vm.abrirExcepcion(vm.uiState.value.items[0])
        vm.confirmarExcepcion("motivo")
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(vm.uiState.value.errorAccion)
        assertFalse(vm.uiState.value.excepcionGuardando)
    }

    @Test
    fun `unirse con exito abre la sala`() = runTest {
        every { sesion.getRol() } returns Rol.ESTUDIANTE
        coEvery { horarioApi.getMisHorarios() } returns RespuestaApi.exito(
            ApiResponse(success = true, data = listOf(horarioEstudiante))
        )
        coEvery { videoconferenciaApi.getToken(any()) } returns RespuestaApi.exito(VideoTokenDto("jwt1", "app1"))

        val vm = createViewModel()
        testDispatcher.scheduler.advanceUntilIdle()
        vm.unirse(vm.uiState.value.items[0])
        testDispatcher.scheduler.advanceUntilIdle()

        verify { visorArchivos.abrirUrl(match { it.startsWith("https://8x8.vc/app1/") && it.contains("jwt=jwt1") }) }
    }
}
