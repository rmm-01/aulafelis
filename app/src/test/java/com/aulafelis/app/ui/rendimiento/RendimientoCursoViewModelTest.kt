package com.aulafelis.app.ui.rendimiento

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.api.ReportesRendimientoApi
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.rendimiento.RendimientoEstudianteDto
import com.aulafelis.app.data.network.dto.rendimiento.RendimientoPeriodoEstudianteDto
import com.aulafelis.app.data.network.dto.rendimiento.ReporteRendimientoDto
import com.aulafelis.app.data.network.dto.rendimiento.ReporteRendimientoEstudiantesDto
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

@OptIn(ExperimentalCoroutinesApi::class)
class RendimientoCursoViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var api: ReportesRendimientoApi

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        api = mockk()
    }

    @After
    fun tearDown() { Dispatchers.resetMain() }

    private fun periodoEstudiante(
        orden: Int,
        promedio: Double? = null,
        outlierPeriodo: Double? = null,
        outlierAnio: Double? = null,
    ) = RendimientoPeriodoEstudianteDto(
        periodoId = orden, periodoNombre = "P$orden", periodoOrden = orden,
        promedio = promedio, outlierVsPeriodoAnterior = outlierPeriodo, outlierVsAnioAnterior = outlierAnio
    )

    private val cursoDto = ReporteRendimientoDto(1, "Matemática", "5to A", emptyList())
    private val estudiantesDto = ReporteRendimientoEstudiantesDto(1, "Matemática", "5to A", emptyList())

    @Test
    fun `cargar pide ambos endpoints en paralelo y llena el estado`() = runTest {
        coEvery { api.getPorCurso(1) } returns RespuestaApi.exito(ApiResponse(success = true, data = cursoDto))
        coEvery { api.getPorCursoEstudiantes(1) } returns RespuestaApi.exito(ApiResponse(success = true, data = estudiantesDto))

        val vm = RendimientoCursoViewModel(api)
        vm.cargar(1)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(cursoDto, vm.uiState.value.curso)
        assertEquals(estudiantesDto, vm.uiState.value.estudiantes)
        assertFalse(vm.uiState.value.isLoading)
        coVerify(exactly = 1) { api.getPorCurso(1) }
        coVerify(exactly = 1) { api.getPorCursoEstudiantes(1) }
    }

    @Test
    fun `error en cualquiera de los dos endpoints setea error`() = runTest {
        coEvery { api.getPorCurso(1) } returns RespuestaApi.error(500)
        coEvery { api.getPorCursoEstudiantes(1) } returns RespuestaApi.exito(ApiResponse(success = true, data = estudiantesDto))

        val vm = RendimientoCursoViewModel(api)
        vm.cargar(1)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(vm.uiState.value.error)
        assertFalse(vm.uiState.value.isLoading)
    }

    @Test
    fun `cargar con el mismo cursoContenidoId ya cargado no repite el request`() = runTest {
        coEvery { api.getPorCurso(1) } returns RespuestaApi.exito(ApiResponse(success = true, data = cursoDto))
        coEvery { api.getPorCursoEstudiantes(1) } returns RespuestaApi.exito(ApiResponse(success = true, data = estudiantesDto))

        val vm = RendimientoCursoViewModel(api)
        vm.cargar(1)
        testDispatcher.scheduler.advanceUntilIdle()
        vm.cargar(1)
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 1) { api.getPorCurso(1) }
    }

    @Test
    fun `cargar con un cursoContenidoId distinto si vuelve a pedir`() = runTest {
        coEvery { api.getPorCurso(any()) } returns RespuestaApi.exito(ApiResponse(success = true, data = cursoDto))
        coEvery { api.getPorCursoEstudiantes(any()) } returns RespuestaApi.exito(ApiResponse(success = true, data = estudiantesDto))

        val vm = RendimientoCursoViewModel(api)
        vm.cargar(1)
        testDispatcher.scheduler.advanceUntilIdle()
        vm.cargar(2)
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 1) { api.getPorCurso(1) }
        coVerify(exactly = 1) { api.getPorCurso(2) }
    }

    // ── esEnRiesgo (función pura) ─────────────────────────────────────────────

    private fun estudiante(vararg periodos: RendimientoPeriodoEstudianteDto) =
        RendimientoEstudianteDto(1, "Juan Pérez", periodos.toList())

    @Test
    fun `sin periodos no esta en riesgo`() {
        assertFalse(RendimientoCursoViewModel.esEnRiesgo(estudiante()))
    }

    @Test
    fun `outlier negativo vs periodo anterior marca riesgo`() {
        val e = estudiante(periodoEstudiante(1, outlierPeriodo = -1.5))
        assertTrue(RendimientoCursoViewModel.esEnRiesgo(e))
    }

    @Test
    fun `outlier negativo vs anio anterior marca riesgo`() {
        val e = estudiante(periodoEstudiante(1, outlierAnio = -0.5))
        assertTrue(RendimientoCursoViewModel.esEnRiesgo(e))
    }

    @Test
    fun `outlier positivo no marca riesgo`() {
        val e = estudiante(periodoEstudiante(1, outlierPeriodo = 2.0))
        assertFalse(RendimientoCursoViewModel.esEnRiesgo(e))
    }

    @Test
    fun `solo el periodo mas reciente decide el riesgo`() {
        val e = estudiante(
            periodoEstudiante(1, outlierPeriodo = -5.0),
            periodoEstudiante(2, outlierPeriodo = 1.0),
        )
        assertFalse(RendimientoCursoViewModel.esEnRiesgo(e))
    }
}
