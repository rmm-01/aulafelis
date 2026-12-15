package com.aulafelis.app.ui.asistencia

import com.aulafelis.app.data.network.api.AsistenciaApi
import com.aulafelis.app.data.network.dto.asistencia.AsistenciaDetalleDto
import com.aulafelis.app.data.network.dto.asistencia.AsistenciaProfesorDto
import com.aulafelis.app.data.network.dto.common.ApiResponse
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
class MiAsistenciaProfesorViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var api: AsistenciaApi
    private lateinit var viewModel: MiAsistenciaProfesorViewModel

    @Before fun setUp() {
        Dispatchers.setMain(testDispatcher)
        api = mockk(relaxed = true)
    }

    @After fun tearDown() { Dispatchers.resetMain() }

    private val asistencias = listOf(
        AsistenciaDetalleDto(fecha = "2026-06-01", estadoCodigo = "A", estadoDescripcion = "Asistió"),
        AsistenciaDetalleDto(fecha = "2026-06-02", estadoCodigo = "T", estadoDescripcion = "Tardanza"),
        AsistenciaDetalleDto(fecha = "2026-06-03", estadoCodigo = "F", estadoDescripcion = "Falta")
    )

    @Test fun `cargar exitoso popula asistencias`() = runTest {
        coEvery { api.getMiAsistenciaProfesorMes(any(), any()) } returns RespuestaApi.exito(
            ApiResponse(success = true, data = AsistenciaProfesorDto(
                nombreCompleto = "Juan Pérez",
                asistencias = asistencias
            ))
        )

        viewModel = MiAsistenciaProfesorViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(3, viewModel.uiState.value.asistencias.size)
        assertEquals("Juan Pérez", viewModel.uiState.value.nombreCompleto)
        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test fun `cargar HTTP error setea error`() = runTest {
        coEvery { api.getMiAsistenciaProfesorMes(any(), any()) } returns RespuestaApi.error(500)

        viewModel = MiAsistenciaProfesorViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.error)
        assertTrue(viewModel.uiState.value.asistencias.isEmpty())
    }

    @Test fun `cambiarMes recarga datos`() = runTest {
        coEvery { api.getMiAsistenciaProfesorMes(any(), any()) } returns RespuestaApi.exito(
            ApiResponse(success = true, data = AsistenciaProfesorDto(asistencias = asistencias))
        )

        viewModel = MiAsistenciaProfesorViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.cambiarMes(3)
        assertEquals(3, viewModel.uiState.value.mesSeleccionado)
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test fun `cambiarAnio recarga datos`() = runTest {
        coEvery { api.getMiAsistenciaProfesorMes(any(), any()) } returns RespuestaApi.exito(
            ApiResponse(success = true, data = AsistenciaProfesorDto(asistencias = asistencias))
        )

        viewModel = MiAsistenciaProfesorViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.cambiarAnio(2025)
        assertEquals(2025, viewModel.uiState.value.anioSeleccionado)
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test fun `sin asistencias deja lista vacia`() = runTest {
        coEvery { api.getMiAsistenciaProfesorMes(any(), any()) } returns RespuestaApi.exito(
            ApiResponse(success = true, data = AsistenciaProfesorDto())
        )

        viewModel = MiAsistenciaProfesorViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(viewModel.uiState.value.asistencias.isEmpty())
        assertNull(viewModel.uiState.value.error)
    }
}
