package com.aulafelis.app.ui.eventos

import com.aulafelis.app.core.session.Sesion
import com.aulafelis.app.data.network.api.EventosCalendarioApi
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.sistema.EventoCalendarioListaDto
import com.aulafelis.app.data.network.dto.sistema.EventosEstadisticasDto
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
class EventosCalendarioViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var api: EventosCalendarioApi
    private lateinit var sesion: Sesion
    private lateinit var viewModel: EventosCalendarioViewModel

    @Before fun setUp() {
        Dispatchers.setMain(testDispatcher)
        api = mockk(relaxed = true)
        sesion = mockk(relaxed = true)
    }

    @After fun tearDown() { Dispatchers.resetMain() }

    private val eventos = listOf(
        EventoCalendarioListaDto(id = 1, titulo = "Día del Maestro", descripcion = "Feriado nacional", tipo = "Feriado", icono = "Event", fechaInicio = "2026-07-06", anio = 2026, estado = true),
        EventoCalendarioListaDto(id = 2, titulo = "Exámenes Bimestrales", descripcion = "Período de evaluaciones", tipo = "Académico", icono = "Event", fechaInicio = "2026-07-15", fechaFin = "2026-07-19", anio = 2026, estado = true),
        EventoCalendarioListaDto(id = 3, titulo = "Evento Pasado", descripcion = "Ya inactivo", tipo = "Cultural", icono = "Event", fechaInicio = "2026-03-01", anio = 2026, estado = false)
    )

    private val stats = EventosEstadisticasDto(total = 3, activos = 2, inactivos = 1, proximosMes = 1)

    private fun setupCargarExitoso() {
        coEvery { api.listar(anio = any()) } returns RespuestaApi.exito(ApiResponse(success = true, data = eventos))
        coEvery { api.getEstadisticas(any()) } returns RespuestaApi.exito(ApiResponse(success = true, data = stats))
    }

    @Test fun `cargar eventos exitoso`() = runTest {
        setupCargarExitoso()
        viewModel = EventosCalendarioViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertNull(state.error)
        assertEquals(3, state.todos.size)
        assertEquals(3, state.estadisticas?.total)
    }

    @Test fun `cargar eventos con error HTTP setea error`() = runTest {
        coEvery { api.listar(anio = any()) } returns RespuestaApi.error(500)
        viewModel = EventosCalendarioViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isLoading)
        assertNotNull(viewModel.uiState.value.error)
        assertTrue(viewModel.uiState.value.todos.isEmpty())
    }

    @Test fun `cambiar año recarga eventos`() = runTest {
        setupCargarExitoso()
        viewModel = EventosCalendarioViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.cambiarAnio(2025)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(2025, viewModel.uiState.value.anioSeleccionado)
        coVerify(exactly = 2) { api.listar(anio = any()) }
    }

    @Test fun `guardar evento nuevo exitoso cierra diálogo`() = runTest {
        setupCargarExitoso()
        coEvery { api.crear(any()) } returns RespuestaApi.exito(ApiResponse<JsonElement>(success = true, data = JsonNull))
        viewModel = EventosCalendarioViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.abrirDialogCrear()
        assertTrue(viewModel.uiState.value.dialogAbierto)
        assertNull(viewModel.uiState.value.editandoEvento)

        viewModel.guardar("Evento Test", "Descripción", "Feriado", "Event", "2026-08-01", null, null, null)
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.dialogAbierto)
        assertFalse(viewModel.uiState.value.guardando)
        coVerify { api.crear(any()) }
    }

    @Test fun `guardar evento edición exitoso`() = runTest {
        setupCargarExitoso()
        coEvery { api.actualizar(any(), any()) } returns RespuestaApi.exito(ApiResponse<JsonElement>(success = true, data = JsonNull))
        viewModel = EventosCalendarioViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.abrirDialogEditar(eventos[0])
        assertTrue(viewModel.uiState.value.dialogAbierto)
        assertNotNull(viewModel.uiState.value.editandoEvento)

        viewModel.guardar("Nuevo Título", "Nueva Desc", "Feriado", "Event", "2026-07-06", null, null, null)
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.dialogAbierto)
        coVerify { api.actualizar(1, any()) }
    }

    @Test fun `guardar con título vacío setea error`() = runTest {
        setupCargarExitoso()
        viewModel = EventosCalendarioViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.abrirDialogCrear()
        viewModel.guardar("", "Desc", "Feriado", "", "2026-08-01", null, null, null)

        assertEquals("El título es obligatorio", viewModel.uiState.value.errorGuardado)
        coVerify(exactly = 0) { api.crear(any()) }
    }

    @Test fun `guardar con descripción vacía setea error`() = runTest {
        setupCargarExitoso()
        viewModel = EventosCalendarioViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.abrirDialogCrear()
        viewModel.guardar("Título", "", "Feriado", "", "2026-08-01", null, null, null)

        assertEquals("La descripción es obligatoria", viewModel.uiState.value.errorGuardado)
    }

    @Test fun `guardar con tipo vacío setea error`() = runTest {
        setupCargarExitoso()
        viewModel = EventosCalendarioViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.abrirDialogCrear()
        viewModel.guardar("Título", "Desc", "", "", "2026-08-01", null, null, null)

        assertEquals("El tipo es obligatorio", viewModel.uiState.value.errorGuardado)
    }

    @Test fun `guardar con fecha vacía setea error`() = runTest {
        setupCargarExitoso()
        viewModel = EventosCalendarioViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.abrirDialogCrear()
        viewModel.guardar("Título", "Desc", "Feriado", "", "", null, null, null)

        assertEquals("La fecha de inicio es obligatoria", viewModel.uiState.value.errorGuardado)
    }

    @Test fun `toggle estado actualiza localmente`() = runTest {
        setupCargarExitoso()
        coEvery { api.toggleEstado(1) } returns RespuestaApi.exito(ApiResponse(success = true, data = Unit))
        viewModel = EventosCalendarioViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.toggleEstado(eventos[0])
        testDispatcher.scheduler.advanceUntilIdle()

        val eventoActualizado = viewModel.uiState.value.todos.first { it.id == 1 }
        assertFalse(eventoActualizado.estado)
        assertNull(viewModel.uiState.value.operandoId)
    }

    @Test fun `toggle estado evita doble click`() = runTest {
        setupCargarExitoso()
        coEvery { api.toggleEstado(1) } returns RespuestaApi.exito(ApiResponse(success = true, data = Unit))
        viewModel = EventosCalendarioViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.toggleEstado(eventos[0])
        assertEquals(1, viewModel.uiState.value.operandoId)

        viewModel.toggleEstado(eventos[0])
        testDispatcher.scheduler.advanceUntilIdle()
        coVerify(exactly = 1) { api.toggleEstado(1) }
    }

    @Test fun `eliminar evento exitoso lo remueve de la lista`() = runTest {
        setupCargarExitoso()
        coEvery { api.eliminar(2) } returns RespuestaApi.exito(ApiResponse(success = true, data = Unit))
        viewModel = EventosCalendarioViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(3, viewModel.uiState.value.todos.size)

        viewModel.eliminar(2)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(2, viewModel.uiState.value.todos.size)
        assertNull(viewModel.uiState.value.todos.find { it.id == 2 })
        assertNull(viewModel.uiState.value.operandoId)
    }

    @Test fun `cerrar diálogo limpia estado`() = runTest {
        setupCargarExitoso()
        viewModel = EventosCalendarioViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.abrirDialogEditar(eventos[0])
        assertTrue(viewModel.uiState.value.dialogAbierto)
        assertNotNull(viewModel.uiState.value.editandoEvento)

        viewModel.cerrarDialog()
        assertFalse(viewModel.uiState.value.dialogAbierto)
        assertNull(viewModel.uiState.value.editandoEvento)
    }

    @Test fun `puedeEditar es true para Director`() = runTest {
        every { sesion.getRol() } returns "Director"
        setupCargarExitoso()
        viewModel = EventosCalendarioViewModel(api, sesion)

        assertTrue(viewModel.puedeEditar)
    }

    @Test fun `eliminar evento exitoso setea mensajeExito`() = runTest {
        setupCargarExitoso()
        coEvery { api.eliminar(2) } returns RespuestaApi.exito(ApiResponse(success = true, data = Unit))
        viewModel = EventosCalendarioViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.eliminar(2)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals("Evento eliminado", viewModel.uiState.value.mensajeExito)
    }

    @Test fun `limpiarMensajeExito limpia mensajeExito`() = runTest {
        setupCargarExitoso()
        coEvery { api.eliminar(2) } returns RespuestaApi.exito(ApiResponse(success = true, data = Unit))
        viewModel = EventosCalendarioViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.eliminar(2)
        testDispatcher.scheduler.advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.mensajeExito)

        viewModel.limpiarMensajeExito()
        assertNull(viewModel.uiState.value.mensajeExito)
    }

    @Test fun `puedeEditar es false para Estudiante`() = runTest {
        every { sesion.getRol() } returns "Estudiante"
        setupCargarExitoso()
        viewModel = EventosCalendarioViewModel(api, sesion)

        assertFalse(viewModel.puedeEditar)
    }
}
