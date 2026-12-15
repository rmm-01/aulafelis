package com.aulafelis.app.ui.ayuda

import com.aulafelis.app.data.network.api.AyudaApi
import com.aulafelis.app.data.network.dto.ayuda.EstadoSaludSedeDto
import com.aulafelis.app.data.network.dto.ayuda.FaqDto
import com.aulafelis.app.data.network.dto.ayuda.TicketDto
import com.aulafelis.app.data.network.dto.ayuda.TicketTipoDto
import com.aulafelis.app.data.network.dto.common.ApiResponse
import io.mockk.coEvery
import io.mockk.coVerify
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
class AyudaViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var api: AyudaApi
    private lateinit var viewModel: AyudaViewModel

    private val faq = FaqDto(id = 1, pregunta = "¿Cómo entro?", respuesta = "Con tu DNI y contraseña", categoria = null, wizard = null)
    private val tipo = TicketTipoDto(id = 1, nombre = "Error técnico")
    private val ticket = TicketDto(
        id = 1, tipoNombre = "Error técnico", descripcion = "No puedo iniciar sesión desde ayer",
        propuesta = null, estado = "PENDIENTE", fechaReg = "2026-08-01T00:00:00Z", fechaMod = null
    )
    private val estadoSede = EstadoSaludSedeDto(dimension = "Infraestructura", rating = "Bien", fechaCalculo = "2026-08-01T00:00:00Z")

    private fun mockCargaExitosa() {
        coEvery { api.getFaqs(any(), any()) } returns RespuestaApi.exito(ApiResponse(success = true, data = listOf(faq)))
        coEvery { api.getTicketTipos() } returns RespuestaApi.exito(ApiResponse(success = true, data = listOf(tipo)))
        coEvery { api.getMisTickets() } returns RespuestaApi.exito(ApiResponse(success = true, data = listOf(ticket)))
        coEvery { api.getEstadoSaludSede() } returns RespuestaApi.exito(ApiResponse(success = true, data = listOf(estadoSede)))
    }

    @Before fun setUp() {
        Dispatchers.setMain(testDispatcher)
        api = mockk()
    }

    @After fun tearDown() { Dispatchers.resetMain() }

    @Test fun `carga inicial puebla faqs tipos tickets y estado de sede`() = runTest {
        mockCargaExitosa()

        viewModel = AyudaViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isLoading)
        assertNull(viewModel.uiState.value.error)
        assertEquals(1, viewModel.uiState.value.faqs.size)
        assertEquals(1, viewModel.uiState.value.ticketTipos.size)
        assertEquals(1, viewModel.uiState.value.misTickets.size)
        assertEquals(1, viewModel.uiState.value.estadoSaludSede.size)
    }

    @Test fun `error de servidor en carga inicial setea error`() = runTest {
        coEvery { api.getFaqs(any(), any()) } returns RespuestaApi.error(500)
        coEvery { api.getTicketTipos() } returns RespuestaApi.exito(ApiResponse(success = true, data = emptyList()))
        coEvery { api.getMisTickets() } returns RespuestaApi.exito(ApiResponse(success = true, data = emptyList()))
        coEvery { api.getEstadoSaludSede() } returns RespuestaApi.exito(ApiResponse(success = true, data = emptyList()))

        viewModel = AyudaViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isLoading)
        assertNotNull(viewModel.uiState.value.error)
    }

    @Test fun `descripcion menor a 20 caracteres no envia y setea error local`() = runTest {
        mockCargaExitosa()
        viewModel = AyudaViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.crearTicket(1, "muy corto", null)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.errorEnvioTicket)
        coVerify(exactly = 0) { api.crearTicket(any()) }
    }

    @Test fun `crear ticket exitoso limpia error y recarga mis tickets`() = runTest {
        mockCargaExitosa()
        coEvery { api.crearTicket(any()) } returns RespuestaApi.exito(ApiResponse(success = true, data = ticket))

        viewModel = AyudaViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.crearTicket(1, "No puedo iniciar sesión desde ayer por la tarde", "Revisar el servidor")
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.enviandoTicket)
        assertNull(viewModel.uiState.value.errorEnvioTicket)
        assertEquals("Ticket enviado", viewModel.uiState.value.mensajeExito)
        coVerify { api.crearTicket(any()) }
    }

    @Test fun `error de servidor al crear ticket setea errorEnvioTicket sin afectar errorEnvioReporte`() = runTest {
        mockCargaExitosa()
        coEvery { api.crearTicket(any()) } returns RespuestaApi.error(400)

        viewModel = AyudaViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.crearTicket(1, "No puedo iniciar sesión desde ayer por la tarde", null)
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.enviandoTicket)
        assertNotNull(viewModel.uiState.value.errorEnvioTicket)
        assertNull(viewModel.uiState.value.errorEnvioReporte)
    }

    @Test fun `crear reporte de salud exitoso recarga estado y no toca errorEnvioTicket`() = runTest {
        mockCargaExitosa()
        coEvery { api.crearReporteSalud(any()) } returns RespuestaApi.exito(ApiResponse(success = true, data = Unit))

        viewModel = AyudaViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.crearReporteSalud("Infraestructura", "Bien")
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.enviandoReporte)
        assertNull(viewModel.uiState.value.errorEnvioReporte)
        assertNull(viewModel.uiState.value.errorEnvioTicket)
        assertEquals("Reporte enviado", viewModel.uiState.value.mensajeExito)
    }

    @Test fun `error de servidor al crear reporte de salud setea errorEnvioReporte`() = runTest {
        mockCargaExitosa()
        coEvery { api.crearReporteSalud(any()) } returns RespuestaApi.error(500)

        viewModel = AyudaViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.crearReporteSalud("Infraestructura", "Critico")
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.enviandoReporte)
        assertNotNull(viewModel.uiState.value.errorEnvioReporte)
    }
}
