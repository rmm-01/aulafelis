/**
 * Tests para MensajeriaViewModel.
 *
 * Casos cubiertos:
 *   - cargarConversaciones: éxito y error HTTP
 *   - abrirConversacion: carga detalle + marca como leído + resetea badge mensajesNoLeidos
 *   - cerrarConversacion: limpia conversacionActual
 *   - enviarMensaje: guardias (vacío, sin conversación activa), éxito recarga detalle, error HTTP
 *   - cargarDestinatarios: guard (no llama API si ya cargados)
 *   - crearConversacion: guardias (asunto/mensaje vacío, sin destinatarios), éxito recarga lista
 */
package com.aulafelis.app.ui.mensajeria

import androidx.lifecycle.SavedStateHandle
import com.aulafelis.app.core.session.Sesion
import com.aulafelis.app.data.network.api.MensajeriaApi
import com.aulafelis.app.core.mensajeria.CanalChat
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.mensajeria.ConversacionDetalleDto
import com.aulafelis.app.data.network.dto.mensajeria.ConversacionListDto
import com.aulafelis.app.data.network.dto.mensajeria.DestinatariosDisponiblesDto
import com.aulafelis.app.data.network.dto.mensajeria.MensajeDto
import com.aulafelis.app.core.mensajeria.TypingEvent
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
class MensajeriaViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var api: MensajeriaApi
    private lateinit var hubManager: CanalChat
    private lateinit var sesion: Sesion
    private lateinit var savedStateHandle: SavedStateHandle
    private lateinit var viewModel: MensajeriaViewModel

    private val convList = ConversacionListDto(
        id = 1, asunto = "Consulta", creadorDni = "12345678",
        creadorNombre = "Juan", fechaCreacion = "2026-05-13T08:00:00",
        mensajesNoLeidos = 3
    )

    private val convDetalle = ConversacionDetalleDto(
        id = 1, asunto = "Consulta", creadorDni = "12345678",
        fechaCreacion = "2026-05-13T08:00:00"
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        api = mockk(relaxed = true)
        hubManager = mockk(relaxed = true)
        every { hubManager.conectado } returns MutableStateFlow(false)
        every { hubManager.reconectando } returns MutableStateFlow(false)
        every { hubManager.recienReconectado } returns MutableSharedFlow<Unit>()
        every { hubManager.mensajes } returns MutableSharedFlow<MensajeDto>()
        every { hubManager.typing } returns MutableSharedFlow<TypingEvent>()
        sesion = mockk(relaxed = true)
        savedStateHandle = mockk(relaxed = true)
        every { savedStateHandle.get<String>("profesorNombre") } returns null
        coEvery { api.listarConversaciones() } returns
            RespuestaApi.exito(ApiResponse(success = true, data = listOf(convList)))
    }

    @After
    fun tearDown() { Dispatchers.resetMain() }

    // --- cargarConversaciones ---

    @Test
    fun `carga inicial trae lista de conversaciones`() = runTest {
        viewModel = MensajeriaViewModel(api, hubManager, sesion, savedStateHandle, com.aulafelis.app.data.repository.CacheRespuestas(io.mockk.mockk(relaxed = true)))
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.conversaciones.size)
        assertFalse(viewModel.uiState.value.isLoading)
        assertNull(viewModel.uiState.value.error)
    }

    @Test
    fun `error HTTP en carga setea error y lista vacia`() = runTest {
        coEvery { api.listarConversaciones() } returns
            RespuestaApi.error(500)

        viewModel = MensajeriaViewModel(api, hubManager, sesion, savedStateHandle, com.aulafelis.app.data.repository.CacheRespuestas(io.mockk.mockk(relaxed = true)))
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.error)
        assertTrue(viewModel.uiState.value.conversaciones.isEmpty())
    }

    // --- abrirConversacion ---

    @Test
    fun `abrirConversacion carga detalle y marca como leido`() = runTest {
        coEvery { api.getConversacion(1) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = convDetalle))

        viewModel = MensajeriaViewModel(api, hubManager, sesion, savedStateHandle, com.aulafelis.app.data.repository.CacheRespuestas(io.mockk.mockk(relaxed = true)))
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.abrirConversacion(1)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.conversacionActual)
        assertFalse(viewModel.uiState.value.cargandoDetalle)
        coVerify { api.marcarLeido(1) }
    }

    @Test
    fun `abrirConversacion resetea badge mensajesNoLeidos a 0`() = runTest {
        coEvery { api.getConversacion(1) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = convDetalle))

        viewModel = MensajeriaViewModel(api, hubManager, sesion, savedStateHandle, com.aulafelis.app.data.repository.CacheRespuestas(io.mockk.mockk(relaxed = true)))
        testDispatcher.scheduler.advanceUntilIdle()

        // Verificar que tiene 3 no leídos antes
        assertEquals(3, viewModel.uiState.value.conversaciones.first().mensajesNoLeidos)

        viewModel.abrirConversacion(1)
        testDispatcher.scheduler.advanceUntilIdle()

        // Después de abrir debe quedar en 0
        assertEquals(0, viewModel.uiState.value.conversaciones.first().mensajesNoLeidos)
    }

    // --- cerrarConversacion ---

    @Test
    fun `cerrarConversacion limpia conversacionActual`() = runTest {
        coEvery { api.getConversacion(1) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = convDetalle))

        viewModel = MensajeriaViewModel(api, hubManager, sesion, savedStateHandle, com.aulafelis.app.data.repository.CacheRespuestas(io.mockk.mockk(relaxed = true)))
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.abrirConversacion(1)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.cerrarConversacion()

        assertNull(viewModel.uiState.value.conversacionActual)
    }

    // --- enviarMensaje ---

    @Test
    fun `enviarMensaje vacio no llama API`() = runTest {
        coEvery { api.getConversacion(1) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = convDetalle))

        viewModel = MensajeriaViewModel(api, hubManager, sesion, savedStateHandle, com.aulafelis.app.data.repository.CacheRespuestas(io.mockk.mockk(relaxed = true)))
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.abrirConversacion(1)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.enviarMensaje("   ")
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 0) { api.enviarMensaje(any()) }
    }

    @Test
    fun `enviarMensaje sin conversacion activa no llama API`() = runTest {
        viewModel = MensajeriaViewModel(api, hubManager, sesion, savedStateHandle, com.aulafelis.app.data.repository.CacheRespuestas(io.mockk.mockk(relaxed = true)))
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.enviarMensaje("Hola")
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 0) { api.enviarMensaje(any()) }
    }

    @Test
    fun `enviarMensaje exitoso marca enviando false`() = runTest {
        coEvery { api.getConversacion(1) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = convDetalle))
        coEvery { api.enviarMensaje(any()) } returns
            RespuestaApi.exito(ApiResponse<JsonElement>(success = true, data = JsonNull))

        viewModel = MensajeriaViewModel(api, hubManager, sesion, savedStateHandle, com.aulafelis.app.data.repository.CacheRespuestas(io.mockk.mockk(relaxed = true)))
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.abrirConversacion(1)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.enviarMensaje("Hola profe")
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.enviando)
        assertNull(viewModel.uiState.value.errorEnvio)
        coVerify { api.enviarMensaje(any()) }
    }

    @Test
    fun `enviarMensaje error HTTP setea errorEnvio`() = runTest {
        coEvery { api.getConversacion(1) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = convDetalle))
        coEvery { api.enviarMensaje(any()) } returns
            RespuestaApi.error(400)

        viewModel = MensajeriaViewModel(api, hubManager, sesion, savedStateHandle, com.aulafelis.app.data.repository.CacheRespuestas(io.mockk.mockk(relaxed = true)))
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.abrirConversacion(1)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.enviarMensaje("Hola")
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.errorEnvio)
        assertFalse(viewModel.uiState.value.enviando)
    }

    // --- cargarDestinatarios ---

    @Test
    fun `cargarDestinatarios solo llama API una vez`() = runTest {
        val dest = DestinatariosDisponiblesDto()
        coEvery { api.getDestinatarios() } returns
            RespuestaApi.exito(ApiResponse(success = true, data = dest))

        viewModel = MensajeriaViewModel(api, hubManager, sesion, savedStateHandle, com.aulafelis.app.data.repository.CacheRespuestas(io.mockk.mockk(relaxed = true)))
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.cargarDestinatarios()
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.cargarDestinatarios() // segunda llamada — debe ignorarse
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 1) { api.getDestinatarios() }
    }

    @Test
    fun `profesorPreseleccionado se decodifica desde SavedStateHandle`() = runTest {
        every { savedStateHandle.get<String>("profesorNombre") } returns "Juan+P%C3%A9rez"

        viewModel = MensajeriaViewModel(api, hubManager, sesion, savedStateHandle, com.aulafelis.app.data.repository.CacheRespuestas(io.mockk.mockk(relaxed = true)))
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals("Juan Pérez", viewModel.profesorPreseleccionado)
    }

    @Test
    fun `profesorPreseleccionado es null cuando no viene en SavedStateHandle`() = runTest {
        viewModel = MensajeriaViewModel(api, hubManager, sesion, savedStateHandle, com.aulafelis.app.data.repository.CacheRespuestas(io.mockk.mockk(relaxed = true)))
        testDispatcher.scheduler.advanceUntilIdle()

        assertNull(viewModel.profesorPreseleccionado)
    }

    // --- crearConversacion ---

    @Test
    fun `crearConversacion con asunto vacio no llama API`() = runTest {
        viewModel = MensajeriaViewModel(api, hubManager, sesion, savedStateHandle, com.aulafelis.app.data.repository.CacheRespuestas(io.mockk.mockk(relaxed = true)))
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.crearConversacion("", listOf("12345678"), "Hola")
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 0) { api.crearConversacion(any()) }
    }

    @Test
    fun `crearConversacion sin destinatarios no llama API`() = runTest {
        viewModel = MensajeriaViewModel(api, hubManager, sesion, savedStateHandle, com.aulafelis.app.data.repository.CacheRespuestas(io.mockk.mockk(relaxed = true)))
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.crearConversacion("Asunto", emptyList(), "Hola")
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 0) { api.crearConversacion(any()) }
    }

    @Test
    fun `crearConversacion exitoso recarga lista`() = runTest {
        coEvery { api.crearConversacion(any()) } returns
            RespuestaApi.exito(ApiResponse<JsonElement>(success = true, data = JsonNull))

        viewModel = MensajeriaViewModel(api, hubManager, sesion, savedStateHandle, com.aulafelis.app.data.repository.CacheRespuestas(io.mockk.mockk(relaxed = true)))
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.crearConversacion("Nuevo tema", listOf("12345678"), "Mensaje inicial")
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.enviando)
        coVerify(exactly = 2) { api.listarConversaciones() } // init + post-crear
    }
}
