package com.aulafelis.app.ui.profesor

import com.aulafelis.app.data.network.api.ProfesorApi
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.profesor.ProfesorEstudianteDetalleDto
import com.aulafelis.app.data.network.dto.profesor.ProfesorEstudianteSalonDto
import com.aulafelis.app.data.network.dto.profesor.ProfesorMisSalonesConEstudiantesDto
import com.aulafelis.app.data.network.dto.profesor.ProfesorSalonConEstudiantesDto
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
class MisEstudiantesViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var api: ProfesorApi
    private lateinit var viewModel: MisEstudiantesViewModel

    @Before fun setUp() {
        Dispatchers.setMain(testDispatcher)
        api = mockk(relaxed = true)
    }

    @After fun tearDown() { Dispatchers.resetMain() }

    private val salones = listOf(
        ProfesorSalonConEstudiantesDto(
            salonId = 1, nombreSalon = "3° A", grado = "3°", seccion = "A",
            cantidadEstudiantes = 2, esTutor = true,
            estudiantes = listOf(
                ProfesorEstudianteSalonDto(estudianteId = 10, dni = "12345678", nombreCompleto = "Ana López"),
                ProfesorEstudianteSalonDto(estudianteId = 11, dni = "87654321", nombreCompleto = "Carlos Ruiz")
            )
        )
    )

    @Test fun `cargar exitoso popula salones`() = runTest {
        coEvery { api.getMisEstudiantes() } returns RespuestaApi.exito(
            ApiResponse(success = true, data = ProfesorMisSalonesConEstudiantesDto(salones = salones, totalEstudiantes = 2, totalSalones = 1))
        )
        viewModel = MisEstudiantesViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.salones.size)
        assertEquals(2, viewModel.uiState.value.totalEstudiantes)
        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test fun `cargar HTTP error setea error`() = runTest {
        coEvery { api.getMisEstudiantes() } returns RespuestaApi.error(500)
        viewModel = MisEstudiantesViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.error)
        assertTrue(viewModel.uiState.value.salones.isEmpty())
    }

    @Test fun `verDetalle exitoso popula estudianteDetalle`() = runTest {
        coEvery { api.getMisEstudiantes() } returns RespuestaApi.exito(
            ApiResponse(success = true, data = ProfesorMisSalonesConEstudiantesDto(salones = salones))
        )
        coEvery { api.getEstudiante(10) } returns RespuestaApi.exito(
            ApiResponse(success = true, data = ProfesorEstudianteDetalleDto(
                id = 10, dni = "12345678", nombres = "Ana", apellidos = "López",
                nombreCompleto = "Ana López", nombreApoderado = "María López"
            ))
        )
        viewModel = MisEstudiantesViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.verDetalle(10)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.estudianteDetalle)
        assertEquals("Ana López", viewModel.uiState.value.estudianteDetalle!!.nombreCompleto)
        assertEquals("María López", viewModel.uiState.value.estudianteDetalle!!.nombreApoderado)
    }

    @Test fun `verDetalle HTTP error setea errorDetalle`() = runTest {
        coEvery { api.getMisEstudiantes() } returns RespuestaApi.exito(
            ApiResponse(success = true, data = ProfesorMisSalonesConEstudiantesDto(salones = salones))
        )
        coEvery { api.getEstudiante(10) } returns RespuestaApi.error(404)
        viewModel = MisEstudiantesViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.verDetalle(10)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.errorDetalle)
        assertNull(viewModel.uiState.value.estudianteDetalle)
    }

    @Test fun `cerrarDetalle limpia estado`() = runTest {
        coEvery { api.getMisEstudiantes() } returns RespuestaApi.exito(
            ApiResponse(success = true, data = ProfesorMisSalonesConEstudiantesDto(salones = salones))
        )
        coEvery { api.getEstudiante(10) } returns RespuestaApi.exito(
            ApiResponse(success = true, data = ProfesorEstudianteDetalleDto(id = 10, nombreCompleto = "Ana"))
        )
        viewModel = MisEstudiantesViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.verDetalle(10)
        testDispatcher.scheduler.advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.estudianteDetalle)

        viewModel.cerrarDetalle()
        assertNull(viewModel.uiState.value.estudianteDetalle)
    }

    @Test fun `sin salones deja lista vacia`() = runTest {
        coEvery { api.getMisEstudiantes() } returns RespuestaApi.exito(
            ApiResponse(success = true, data = ProfesorMisSalonesConEstudiantesDto())
        )
        viewModel = MisEstudiantesViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(viewModel.uiState.value.salones.isEmpty())
        assertEquals(0, viewModel.uiState.value.totalEstudiantes)
        assertNull(viewModel.uiState.value.error)
    }
}
