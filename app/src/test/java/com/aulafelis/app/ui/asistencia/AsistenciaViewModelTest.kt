/**
 * Tests para AsistenciaViewModel.
 *
 * Cubre los 4 roles que usan esta pantalla (ASISTENCIA route):
 *   - Estudiante: vista propia mensual con conteo de estados
 *   - Apoderado: selección de hijo y carga de su asistencia
 *   - Profesor: solo muestra mensaje orientativo (usa AsistenciaCurso)
 *   - Otros roles van a ASISTENCIA_DIRECTOR — no pasan por este VM
 *
 * Patrón: StandardTestDispatcher congela coroutines hasta advanceUntilIdle(),
 * lo que permite capturar estados intermedios (isLoading=true antes de resolver).
 */
package com.aulafelis.app.ui.asistencia

import com.aulafelis.app.core.session.Sesion
import com.aulafelis.app.data.network.dto.asistencia.AsistenciaDetalleDto
import com.aulafelis.app.data.network.dto.asistencia.ConteoEstadosDto
import com.aulafelis.app.data.network.dto.asistencia.ConteoEstadosMensualDto
import com.aulafelis.app.data.network.dto.asistencia.HijoApoderadoDto
import com.aulafelis.app.data.network.dto.asistencia.ResumenAsistenciaDto
import com.aulafelis.app.data.repository.AsistenciaOfflineRepository
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AsistenciaViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var repo: AsistenciaOfflineRepository
    private lateinit var sesion: Sesion
    private lateinit var viewModel: AsistenciaViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        repo = mockk()
        sesion = mockk()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    // --- Estudiante ---

    @Test
    fun `estudiante carga asistencias correctamente`() = runTest {
        val detalle = listOf(
            AsistenciaDetalleDto(fecha = "2026-05-01", estadoCodigo = "A")
        )
        val resumen = ResumenAsistenciaDto(
            detalle = detalle,
            totalDias = 1,
            graOrden = 5,
            conteoEstados = ConteoEstadosMensualDto(
                ingresos = ConteoEstadosDto(asistio = 1),
                salidas = ConteoEstadosDto()
            )
        )
        every { sesion.getRol() } returns "Estudiante"
        every { sesion.getEntityId() } returns 1
        coEvery { repo.getMisAsistenciasEstudiante(any(), any(), any()) } returns Result.success(resumen)

        viewModel = AsistenciaViewModel(repo, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(1, state.detalle.size)
        assertEquals(1, state.totalDias)
        assertEquals(5, state.graOrden)
        assertNull(state.error)
    }

    @Test
    fun `estudiante error API muestra error en estado`() = runTest {
        every { sesion.getRol() } returns "Estudiante"
        every { sesion.getEntityId() } returns 1
        coEvery { repo.getMisAsistenciasEstudiante(any(), any(), any()) } returns
            Result.failure(Exception("Error 500"))

        viewModel = AsistenciaViewModel(repo, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.error)
    }

    // --- Apoderado ---

    @Test
    fun `apoderado carga lista de hijos`() = runTest {
        val hijos = listOf(
            HijoApoderadoDto(estudianteId = 1, nombreCompleto = "Juan Pérez", grado = "3RO", seccion = "A")
        )
        every { sesion.getRol() } returns "Apoderado"
        coEvery { repo.getHijosApoderado() } returns Result.success(hijos)

        viewModel = AsistenciaViewModel(repo, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.hijos.size)
        assertEquals("Juan Pérez", viewModel.uiState.value.hijos[0].nombreCompleto)
    }

    @Test
    fun `apoderado selecciona hijo carga su asistencia`() = runTest {
        val hijos = listOf(HijoApoderadoDto(estudianteId = 42, nombreCompleto = "Ana", grado = "1RO", seccion = "B"))
        val resumen = ResumenAsistenciaDto(
            detalle = emptyList(),
            totalDias = 10,
            graOrden = null,
            conteoEstados = ConteoEstadosMensualDto(
                ingresos = ConteoEstadosDto(asistio = 8, falta = 2),
                salidas = ConteoEstadosDto()
            )
        )
        every { sesion.getRol() } returns "Apoderado"
        coEvery { repo.getHijosApoderado() } returns Result.success(hijos)
        coEvery { repo.getAsistenciaHijo(42, any(), any()) } returns Result.success(resumen)

        viewModel = AsistenciaViewModel(repo, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.seleccionarHijo(hijos[0])
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(10, state.totalDias)
        assertEquals(8, state.conteo.asistio)
        assertEquals(hijos[0], state.hijoSeleccionado)
    }

    @Test
    fun `apoderado volver a hijos limpia estado hijo`() = runTest {
        val hijos = listOf(HijoApoderadoDto(estudianteId = 1, nombreCompleto = "Ana", grado = "2DO", seccion = "A"))
        every { sesion.getRol() } returns "Apoderado"
        coEvery { repo.getHijosApoderado() } returns Result.success(hijos)
        coEvery { repo.getAsistenciaHijo(any(), any(), any()) } returns Result.success(
            ResumenAsistenciaDto(
                detalle = emptyList(), totalDias = 5, graOrden = null,
                conteoEstados = ConteoEstadosMensualDto(ConteoEstadosDto(), ConteoEstadosDto())
            )
        )

        viewModel = AsistenciaViewModel(repo, sesion)
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.seleccionarHijo(hijos[0])
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.volverAHijos()

        assertNull(viewModel.uiState.value.hijoSeleccionado)
        assertTrue(viewModel.uiState.value.detalle.isEmpty())
    }

    // --- Profesor ---

    @Test
    fun `profesor muestra mensaje de rol`() = runTest {
        every { sesion.getRol() } returns "Profesor"

        viewModel = AsistenciaViewModel(repo, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.mensajeRol)
    }

    // --- cambiarMes ---

    @Test
    fun `cambiarMes recarga datos con nuevo mes`() = runTest {
        every { sesion.getRol() } returns "Estudiante"
        every { sesion.getEntityId() } returns 1
        coEvery { repo.getMisAsistenciasEstudiante(any(), any(), any()) } returns Result.success(
            ResumenAsistenciaDto(
                detalle = emptyList(), totalDias = 0, graOrden = null,
                conteoEstados = ConteoEstadosMensualDto(ConteoEstadosDto(), ConteoEstadosDto())
            )
        )

        viewModel = AsistenciaViewModel(repo, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.cambiarMes(3, 2026)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(3, viewModel.uiState.value.mes)
        assertEquals(2026, viewModel.uiState.value.anio)
    }

    // --- StateFlow emission ---

    @Test
    fun `estado inicial es isLoading true antes de resolver coroutine`() = runTest {
        every { sesion.getRol() } returns "Estudiante"
        every { sesion.getEntityId() } returns 1
        coEvery { repo.getMisAsistenciasEstudiante(any(), any(), any()) } returns Result.success(
            ResumenAsistenciaDto(
                detalle = emptyList(), totalDias = 0, graOrden = null,
                conteoEstados = ConteoEstadosMensualDto(ConteoEstadosDto(), ConteoEstadosDto())
            )
        )

        viewModel = AsistenciaViewModel(repo, sesion)
        // StandardTestDispatcher no avanza automáticamente — estado aún es isLoading = true
        assertTrue(viewModel.uiState.value.isLoading)
        testDispatcher.scheduler.advanceUntilIdle()
        // Después de resolver, isLoading = false
        assertTrue(!viewModel.uiState.value.isLoading)
    }
}
