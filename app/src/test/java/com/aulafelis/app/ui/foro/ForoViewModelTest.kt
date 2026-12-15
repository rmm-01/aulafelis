/**
 * Tests para ForoViewModel.
 *
 * El foro es un subconjunto de Mensajería — conversaciones agrupadas por horario/curso.
 *
 * Comportamientos por rol:
 *   - Profesor/Admin: getHorarios() → filtra salonId != null (sin salón no hay foro)
 *   - Estudiante: getMisHorarios() → deduplica por cursoNombre (un foro por curso)
 *
 * Guardias de envío (enviarMensaje):
 *   - Contenido en blanco → no llama API
 *   - Sin conversación activa → no llama API
 *   Ambas guardan el estado clean (sin spinner, sin error).
 *
 * abrirConversacion: llama marcarLeido automáticamente al abrir.
 */
package com.aulafelis.app.ui.foro

import com.aulafelis.app.core.mensajeria.CanalChat
import com.aulafelis.app.core.mensajeria.TypingEvent
import com.aulafelis.app.core.session.Sesion
import com.aulafelis.app.data.network.dto.mensajeria.MensajeDto
import com.aulafelis.app.data.network.api.HorarioApi
import com.aulafelis.app.data.network.api.MensajeriaApi
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.horario.EstudianteHorarioItemDto
import com.aulafelis.app.data.network.dto.horario.HorarioItemDto
import com.aulafelis.app.data.network.dto.mensajeria.ConversacionDetalleDto
import com.aulafelis.app.data.network.dto.mensajeria.ConversacionListDto
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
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
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull

@OptIn(ExperimentalCoroutinesApi::class)
class ForoViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var horarioApi: HorarioApi
    private lateinit var mensajeriaApi: MensajeriaApi
    private lateinit var hubManager: CanalChat
    private lateinit var sesion: Sesion
    private lateinit var viewModel: ForoViewModel

    private val horarioDto = HorarioItemDto(
        id = 10, cursoNombre = "Matemáticas", diaSemana = 2,
        horaInicio = "08:00", horaFin = "09:00", salonId = 5, grado = "5TO", seccion = "A"
    )

    private val estudianteHorarioDto = EstudianteHorarioItemDto(
        id = 20, cursoNombre = "Lenguaje",
        diaSemana = 2, horaInicio = "09:00", horaFin = "10:00"
    )

    private val conversacionList = ConversacionListDto(
        id = 1, asunto = "Tema 1", creadorDni = "12345678",
        creadorNombre = "Juan", fechaCreacion = "2026-05-13T08:00:00"
    )

    private val conversacionDetalle = ConversacionDetalleDto(
        id = 1, asunto = "Tema 1", creadorDni = "12345678", fechaCreacion = "2026-05-13T08:00:00"
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        horarioApi = mockk()
        mensajeriaApi = mockk(relaxed = true)
        hubManager = mockk(relaxed = true)
        every { hubManager.conectado } returns MutableStateFlow(false)
        every { hubManager.reconectando } returns MutableStateFlow(false)
        every { hubManager.recienReconectado } returns MutableSharedFlow<Unit>()
        every { hubManager.mensajes } returns MutableSharedFlow<MensajeDto>()
        every { hubManager.typing } returns MutableSharedFlow<TypingEvent>()
        sesion = mockk()
        every { sesion.getRol() } returns "Profesor"
    }

    @After
    fun tearDown() { Dispatchers.resetMain() }

    // --- cargarHorarios por rol ---

    @Test
    fun `profesor carga horarios con getHorarios y filtra sin salonId`() = runTest {
        val sinSalon = horarioDto.copy(id = 99, salonId = null)
        coEvery { horarioApi.getHorarios() } returns
            RespuestaApi.exito(ApiResponse(success = true, data = listOf(horarioDto, sinSalon)))

        viewModel = ForoViewModel(horarioApi, mensajeriaApi, hubManager, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        val horarios = viewModel.uiState.value.horarios
        assertEquals(1, horarios.size)
        assertEquals(10, horarios.first().id)
    }

    @Test
    fun `estudiante carga horarios con getMisHorarios y deduplica por cursoNombre`() = runTest {
        every { sesion.getRol() } returns "Estudiante"
        val duplicado = estudianteHorarioDto.copy(id = 21)
        coEvery { horarioApi.getMisHorarios() } returns
            RespuestaApi.exito(ApiResponse(success = true, data = listOf(estudianteHorarioDto, duplicado)))

        viewModel = ForoViewModel(horarioApi, mensajeriaApi, hubManager, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify { horarioApi.getMisHorarios() }
        coVerify(exactly = 0) { horarioApi.getHorarios() }
        assertEquals(1, viewModel.uiState.value.horarios.size) // deduplicado por cursoNombre
    }

    @Test
    fun `error HTTP en carga setea error en estado`() = runTest {
        coEvery { horarioApi.getHorarios() } returns
            RespuestaApi.error(500)

        viewModel = ForoViewModel(horarioApi, mensajeriaApi, hubManager, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.error)
        assertFalse(viewModel.uiState.value.isLoading)
    }

    // --- seleccionarHorario ---

    @Test
    fun `seleccionarHorario carga conversaciones del horario`() = runTest {
        coEvery { horarioApi.getHorarios() } returns
            RespuestaApi.exito(ApiResponse(success = true, data = listOf(horarioDto)))
        coEvery { mensajeriaApi.listarConversaciones(horarioId = 10) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = listOf(conversacionList)))

        viewModel = ForoViewModel(horarioApi, mensajeriaApi, hubManager, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        val horario = HorarioForoItem(10, "Matemáticas", "5TO", "A", 5)
        viewModel.seleccionarHorario(horario)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(horario, viewModel.uiState.value.horarioSeleccionado)
        assertEquals(1, viewModel.uiState.value.conversaciones.size)
    }

    // --- volverAHorarios ---

    @Test
    fun `volverAHorarios limpia seleccion y conversaciones`() = runTest {
        coEvery { horarioApi.getHorarios() } returns
            RespuestaApi.exito(ApiResponse(success = true, data = listOf(horarioDto)))
        coEvery { mensajeriaApi.listarConversaciones(any()) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = listOf(conversacionList)))

        viewModel = ForoViewModel(horarioApi, mensajeriaApi, hubManager, sesion)
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.seleccionarHorario(HorarioForoItem(10, "Matemáticas", "5TO", "A", 5))
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.volverAHorarios()

        assertNull(viewModel.uiState.value.horarioSeleccionado)
        assertTrue(viewModel.uiState.value.conversaciones.isEmpty())
        assertNull(viewModel.uiState.value.conversacionActual)
    }

    // --- abrirConversacion ---

    @Test
    fun `abrirConversacion carga detalle y marca como leido`() = runTest {
        coEvery { horarioApi.getHorarios() } returns
            RespuestaApi.exito(ApiResponse(success = true, data = emptyList()))
        coEvery { mensajeriaApi.getConversacion(1) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = conversacionDetalle))

        viewModel = ForoViewModel(horarioApi, mensajeriaApi, hubManager, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.abrirConversacion(1)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.conversacionActual)
        assertEquals("Tema 1", viewModel.uiState.value.conversacionActual!!.asunto)
        assertFalse(viewModel.uiState.value.cargandoDetalle)
        coVerify { mensajeriaApi.marcarLeido(1) }
    }

    // --- cerrarConversacion ---

    @Test
    fun `cerrarConversacion limpia conversacionActual`() = runTest {
        coEvery { horarioApi.getHorarios() } returns
            RespuestaApi.exito(ApiResponse(success = true, data = emptyList()))
        coEvery { mensajeriaApi.getConversacion(1) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = conversacionDetalle))

        viewModel = ForoViewModel(horarioApi, mensajeriaApi, hubManager, sesion)
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.abrirConversacion(1)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.cerrarConversacion()

        assertNull(viewModel.uiState.value.conversacionActual)
    }

    // --- enviarMensaje ---

    @Test
    fun `enviarMensaje vacio no envia`() = runTest {
        coEvery { horarioApi.getHorarios() } returns
            RespuestaApi.exito(ApiResponse(success = true, data = emptyList()))
        coEvery { mensajeriaApi.getConversacion(1) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = conversacionDetalle))

        viewModel = ForoViewModel(horarioApi, mensajeriaApi, hubManager, sesion)
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.abrirConversacion(1)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.enviarMensaje("   ")
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 0) { mensajeriaApi.enviarMensaje(any()) }
    }

    @Test
    fun `enviarMensaje sin conversacion activa no envia`() = runTest {
        coEvery { horarioApi.getHorarios() } returns
            RespuestaApi.exito(ApiResponse(success = true, data = emptyList()))

        viewModel = ForoViewModel(horarioApi, mensajeriaApi, hubManager, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.enviarMensaje("Hola")
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 0) { mensajeriaApi.enviarMensaje(any()) }
    }

    // --- crearForoConversacion ---

    @Test
    fun `crearForoConversacion con asunto vacio no envia`() = runTest {
        coEvery { horarioApi.getHorarios() } returns
            RespuestaApi.exito(ApiResponse(success = true, data = emptyList()))

        viewModel = ForoViewModel(horarioApi, mensajeriaApi, hubManager, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        var exitoCalled = false
        viewModel.crearForoConversacion("", "mensaje", 10) { exitoCalled = true }
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(exitoCalled)
        coVerify(exactly = 0) { mensajeriaApi.crearConversacion(any()) }
    }

    @Test
    fun `crearForoConversacion exitoso llama onExito y recarga conversaciones`() = runTest {
        coEvery { horarioApi.getHorarios() } returns
            RespuestaApi.exito(ApiResponse(success = true, data = emptyList()))
        coEvery { mensajeriaApi.crearConversacion(any()) } returns
            RespuestaApi.exito(ApiResponse<JsonElement>(success = true, data = JsonNull))
        coEvery { mensajeriaApi.listarConversaciones(horarioId = 10) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = emptyList()))

        viewModel = ForoViewModel(horarioApi, mensajeriaApi, hubManager, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        var exitoCalled = false
        viewModel.crearForoConversacion("Nuevo tema", "Mensaje inicial", 10) { exitoCalled = true }
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(exitoCalled)
        assertFalse(viewModel.uiState.value.enviando)
    }

    @Test
    fun `crearForoConversacion sin mensaje inicial manda null (foro de salon puede nacer vacio)`() = runTest {
        coEvery { horarioApi.getHorarios() } returns
            RespuestaApi.exito(ApiResponse(success = true, data = emptyList()))
        coEvery { mensajeriaApi.crearConversacion(any()) } returns
            RespuestaApi.exito(ApiResponse<JsonElement>(success = true, data = JsonNull))
        coEvery { mensajeriaApi.listarConversaciones(horarioId = 10) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = emptyList()))

        viewModel = ForoViewModel(horarioApi, mensajeriaApi, hubManager, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        var exitoCalled = false
        viewModel.crearForoConversacion("Dudas del examen", "   ", 10) { exitoCalled = true }
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(exitoCalled)
        coVerify { mensajeriaApi.crearConversacion(match { it.mensajeInicial == null && it.horarioId == 10 }) }
    }
}
