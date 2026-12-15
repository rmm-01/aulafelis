package com.aulafelis.app.ui.calendario

import com.aulafelis.app.data.network.api.EventosCalendarioApi
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.sistema.EventoCalendarioDto
import io.mockk.coEvery
import io.mockk.coVerify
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

@OptIn(ExperimentalCoroutinesApi::class)
class CalendarioViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var api: EventosCalendarioApi
    private lateinit var viewModel: CalendarioViewModel

    private val evento = EventoCalendarioDto(
        id = 1, titulo = "Día del Maestro", descripcion = "Feriado",
        tipo = "Feriado", fechaInicio = "2026-07-06T00:00:00Z"
    )

    private val evento2 = EventoCalendarioDto(
        id = 2, titulo = "Exámenes Finales", descripcion = "Evaluaciones",
        tipo = "Académico", fechaInicio = "2026-12-15T00:00:00Z"
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        api = mockk()
    }

    @After
    fun tearDown() { Dispatchers.resetMain() }

    @Test
    fun `carga eventos exitosamente`() = runTest {
        coEvery { api.getEventosActivos(any()) } returns RespuestaApi.exito(ApiResponse(data = listOf(evento)))
        viewModel = CalendarioViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(1, state.eventos.size)
        assertEquals("Día del Maestro", state.eventos[0].titulo)
    }

    @Test
    fun `error HTTP setea error`() = runTest {
        coEvery { api.getEventosActivos(any()) } returns RespuestaApi.error(500)
        viewModel = CalendarioViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.error)
    }

    @Test
    fun `busqueda filtra por titulo`() = runTest {
        coEvery { api.getEventosActivos(any()) } returns RespuestaApi.exito(ApiResponse(data = listOf(evento, evento2)))
        viewModel = CalendarioViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.buscar("Exámenes")
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(1, viewModel.listaFiltrada.value.size)
        assertEquals("Exámenes Finales", viewModel.listaFiltrada.value[0].titulo)
    }

    @Test
    fun `filtrar por mes funciona`() = runTest {
        coEvery { api.getEventosActivos(any()) } returns RespuestaApi.exito(ApiResponse(data = listOf(evento, evento2)))
        viewModel = CalendarioViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.filtrarMes(7)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(1, viewModel.listaFiltrada.value.size)
        assertEquals("Día del Maestro", viewModel.listaFiltrada.value[0].titulo)
    }

    @Test
    fun `filtrar mes null muestra todos`() = runTest {
        coEvery { api.getEventosActivos(any()) } returns RespuestaApi.exito(ApiResponse(data = listOf(evento, evento2)))
        viewModel = CalendarioViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.filtrarMes(7)
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.filtrarMes(null)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(2, viewModel.listaFiltrada.value.size)
    }

    @Test
    fun `cambiar anio recarga eventos`() = runTest {
        coEvery { api.getEventosActivos(any()) } returns RespuestaApi.exito(ApiResponse(data = listOf(evento)))
        viewModel = CalendarioViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.cambiarAnio(2025)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(2025, viewModel.uiState.value.anioSeleccionado)
        coVerify(exactly = 2) { api.getEventosActivos(any()) }
    }

    @Test
    fun `lista vacia muestra filtrados vacios`() = runTest {
        coEvery { api.getEventosActivos(any()) } returns RespuestaApi.exito(ApiResponse(data = emptyList()))
        viewModel = CalendarioViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(viewModel.listaFiltrada.value.isEmpty())
    }
}
