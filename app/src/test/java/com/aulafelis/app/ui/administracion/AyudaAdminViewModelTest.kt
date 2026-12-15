package com.aulafelis.app.ui.administracion

import com.aulafelis.app.data.network.api.AyudaAdminApi
import com.aulafelis.app.data.network.dto.ayuda.*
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
class AyudaAdminViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var api: AyudaAdminApi
    private lateinit var viewModel: AyudaAdminViewModel

    private val faq = FaqAdminDto(
        id = 1, pregunta = "¿Cómo entro?", respuesta = "Con tu DNI", categoria = null,
        capabilityId = null, capabilityCodigo = null, estado = true, wizard = null, rowVersion = "v1"
    )
    private val ticket = TicketAdminDto(
        id = 1, tipoNombre = "Error técnico", descripcion = "No entra al sistema", propuesta = null,
        estado = TicketEstados.PENDIENTE, usuarioNombre = "Juan Pérez", fechaReg = "2026-08-01T00:00:00Z",
        fechaMod = null, rowVersion = "v1"
    )
    private val tipo = TicketTipoAdminDto(id = 1, nombre = "Error técnico", estado = true, rowVersion = "v1")

    private fun mockCargaExitosa() {
        coEvery { api.getFaqsAdmin() } returns RespuestaApi.exito(ApiResponse(success = true, data = listOf(faq)))
        coEvery { api.getTicketsAdmin(any()) } returns RespuestaApi.exito(ApiResponse(success = true, data = listOf(ticket)))
        coEvery { api.getTicketTiposAdmin() } returns RespuestaApi.exito(ApiResponse(success = true, data = listOf(tipo)))
    }

    @Before fun setUp() {
        Dispatchers.setMain(testDispatcher)
        api = mockk()
    }

    @After fun tearDown() { Dispatchers.resetMain() }

    @Test fun `carga inicial puebla faqs tickets y tipos`() = runTest {
        mockCargaExitosa()

        viewModel = AyudaAdminViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isLoading)
        assertEquals(1, viewModel.uiState.value.faqs.size)
        assertEquals(1, viewModel.uiState.value.tickets.size)
        assertEquals(1, viewModel.uiState.value.tipos.size)
    }

    @Test fun `crear FAQ exitosa cierra dialog y recarga`() = runTest {
        mockCargaExitosa()
        coEvery { api.crearFaq(any()) } returns RespuestaApi.exito(ApiResponse(success = true, data = faq))

        viewModel = AyudaAdminViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.abrirDialogCrearFaq()

        viewModel.crearFaq(CrearFaqDto("¿Nueva?", "Respuesta", null, null, null))
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.dialogFaqAbierto)
        assertEquals("FAQ creada", viewModel.uiState.value.mensajeExito)
    }

    @Test fun `error de servidor al crear FAQ setea errorGuardado y mantiene dialog abierto`() = runTest {
        mockCargaExitosa()
        coEvery { api.crearFaq(any()) } returns RespuestaApi.error(400)

        viewModel = AyudaAdminViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.abrirDialogCrearFaq()

        viewModel.crearFaq(CrearFaqDto("¿Nueva?", "Respuesta", null, null, null))
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(viewModel.uiState.value.dialogFaqAbierto)
        assertNotNull(viewModel.uiState.value.errorGuardado)
    }

    @Test fun `eliminar FAQ exitosa recarga lista`() = runTest {
        mockCargaExitosa()
        coEvery { api.eliminarFaq(1) } returns RespuestaApi.exito(ApiResponse(success = true, data = Unit))

        viewModel = AyudaAdminViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.eliminarFaq(1)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNull(viewModel.uiState.value.operandoId)
        assertEquals("FAQ eliminada", viewModel.uiState.value.mensajeExito)
        coVerify(exactly = 2) { api.getFaqsAdmin() }
    }

    @Test fun `cambiar estado de ticket exitoso recarga bandeja con el filtro actual`() = runTest {
        mockCargaExitosa()
        coEvery { api.actualizarEstadoTicket(1, any()) } returns RespuestaApi.exito(
            ApiResponse(success = true, data = ticket.copy(estado = TicketEstados.EN_REVISION))
        )

        viewModel = AyudaAdminViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.actualizarEstadoTicket(1, TicketEstados.EN_REVISION, "v1")
        testDispatcher.scheduler.advanceUntilIdle()

        assertNull(viewModel.uiState.value.operandoId)
        assertEquals("Estado actualizado", viewModel.uiState.value.mensajeExito)
        coVerify { api.actualizarEstadoTicket(1, ActualizarEstadoTicketDto(TicketEstados.EN_REVISION, "v1")) }
    }

    @Test fun `filtrar tickets por estado llama a la API con el filtro`() = runTest {
        mockCargaExitosa()

        viewModel = AyudaAdminViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.filtrarTicketsPorEstado(TicketEstados.RESUELTO)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(TicketEstados.RESUELTO, viewModel.uiState.value.filtroEstadoTicket)
        coVerify { api.getTicketsAdmin(TicketEstados.RESUELTO) }
    }

    @Test fun `crear tipo de ticket exitoso cierra dialog y recarga`() = runTest {
        mockCargaExitosa()
        coEvery { api.crearTicketTipo(any()) } returns RespuestaApi.exito(ApiResponse(success = true, data = tipo))

        viewModel = AyudaAdminViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.abrirDialogCrearTipo()

        viewModel.crearTipo("Nuevo tipo")
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.dialogTipoAbierto)
        assertEquals("Tipo creado", viewModel.uiState.value.mensajeExito)
    }

    @Test fun `cambiar estado de tipo exitoso invierte el estado enviado`() = runTest {
        mockCargaExitosa()
        coEvery { api.cambiarEstadoTicketTipo(1, any()) } returns RespuestaApi.exito(ApiResponse(success = true, data = tipo.copy(estado = false)))

        viewModel = AyudaAdminViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.toggleEstadoTipo(tipo)
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify { api.cambiarEstadoTicketTipo(1, CambiarEstadoTicketTipoDto(false, "v1")) }
        assertEquals("Tipo desactivado", viewModel.uiState.value.mensajeExito)
    }
}
