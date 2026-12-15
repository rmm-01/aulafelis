package com.aulafelis.app.ui.reportes

import com.aulafelis.app.data.network.api.ReportesUsuarioApi
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.sistema.ReporteUsuarioResponseDto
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
class ReportesUsuarioViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var api: ReportesUsuarioApi
    private lateinit var viewModel: ReportesUsuarioViewModel

    @Before fun setUp() {
        Dispatchers.setMain(testDispatcher)
        api = mockk()
    }

    @After fun tearDown() { Dispatchers.resetMain() }

    @Test fun `enviar reporte exitoso setea enviado true`() = runTest {
        coEvery { api.crearReporte(any()) } returns RespuestaApi.exito(
            ApiResponse(success = true, data = ReporteUsuarioResponseDto(id = 1, mensaje = "ok"))
        )
        viewModel = ReportesUsuarioViewModel(api)

        viewModel.enviarReporte("Bug", "Descripción suficientemente larga para pasar", null)
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(viewModel.uiState.value.enviado)
        assertFalse(viewModel.uiState.value.enviando)
    }

    @Test fun `enviar reporte con descripcion corta setea error`() = runTest {
        viewModel = ReportesUsuarioViewModel(api)

        viewModel.enviarReporte("Bug", "Corta", null)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.errorEnvio)
        assertFalse(viewModel.uiState.value.enviado)
        coVerify(exactly = 0) { api.crearReporte(any()) }
    }

    @Test fun `enviar reporte HTTP error setea errorEnvio`() = runTest {
        coEvery { api.crearReporte(any()) } returns RespuestaApi.error(400)
        viewModel = ReportesUsuarioViewModel(api)

        viewModel.enviarReporte("Bug", "Descripción suficientemente larga para pasar", null)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.errorEnvio)
        assertFalse(viewModel.uiState.value.enviado)
    }

    @Test fun `resetear vuelve al estado inicial`() = runTest {
        coEvery { api.crearReporte(any()) } returns RespuestaApi.exito(
            ApiResponse(success = true, data = ReporteUsuarioResponseDto(id = 1))
        )
        viewModel = ReportesUsuarioViewModel(api)
        viewModel.enviarReporte("Bug", "Descripción suficientemente larga para pasar", null)
        testDispatcher.scheduler.advanceUntilIdle()
        assertTrue(viewModel.uiState.value.enviado)

        viewModel.resetear()
        assertFalse(viewModel.uiState.value.enviado)
        assertNull(viewModel.uiState.value.errorEnvio)
    }

    @Test fun `limpiarError borra errorEnvio`() = runTest {
        viewModel = ReportesUsuarioViewModel(api)
        viewModel.enviarReporte("Bug", "Corta", null)

        viewModel.limpiarError()
        assertNull(viewModel.uiState.value.errorEnvio)
    }

    @Test fun `enviar reporte con propuesta la incluye en request`() = runTest {
        coEvery { api.crearReporte(match { it.propuesta == "Mi propuesta" }) } returns RespuestaApi.exito(
            ApiResponse(success = true, data = ReporteUsuarioResponseDto(id = 2))
        )
        viewModel = ReportesUsuarioViewModel(api)

        viewModel.enviarReporte("Mejora", "Descripción suficientemente larga para el test", "Mi propuesta")
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(viewModel.uiState.value.enviado)
    }
}
