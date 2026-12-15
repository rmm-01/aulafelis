package com.aulafelis.app.ui.rendimiento

import com.aulafelis.app.data.network.api.ReportesRendimientoApi
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.rendimiento.RendimientoPeriodoEstudianteDto
import com.aulafelis.app.data.network.dto.rendimiento.RendimientoPropioCursoDto
import com.aulafelis.app.data.network.dto.rendimiento.ReporteRendimientoPropioDto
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
class MiRendimientoViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var api: ReportesRendimientoApi
    private lateinit var viewModel: MiRendimientoViewModel

    @Before fun setUp() {
        Dispatchers.setMain(testDispatcher)
        api = mockk()
    }

    @After fun tearDown() { Dispatchers.resetMain() }

    @Test fun `carga exitosa puebla los cursos con periodos`() = runTest {
        val reporte = ReporteRendimientoPropioDto(
            cursos = listOf(
                RendimientoPropioCursoDto(
                    cursoContenidoId = 1,
                    cursoNombre = "Matemática",
                    anio = 2026,
                    periodos = listOf(
                        RendimientoPeriodoEstudianteDto(
                            periodoId = 1, periodoNombre = "Bimestre 1", periodoOrden = 1,
                            promedio = 15.5, outlierVsPeriodoAnterior = null, outlierVsAnioAnterior = null
                        )
                    )
                )
            )
        )
        coEvery { api.getMiRendimiento() } returns RespuestaApi.exito(ApiResponse(success = true, data = reporte))

        viewModel = MiRendimientoViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isLoading)
        assertNull(viewModel.uiState.value.error)
        assertEquals(1, viewModel.uiState.value.cursos.size)
        assertEquals("Matemática", viewModel.uiState.value.cursos[0].cursoNombre)
    }

    @Test fun `error de servidor setea mensaje de error`() = runTest {
        coEvery { api.getMiRendimiento() } returns RespuestaApi.error(500)

        viewModel = MiRendimientoViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isLoading)
        assertNotNull(viewModel.uiState.value.error)
        assertTrue(viewModel.uiState.value.cursos.isEmpty())
    }

    @Test fun `curso sin periodos con calificaciones queda con promedio null`() = runTest {
        val reporte = ReporteRendimientoPropioDto(
            cursos = listOf(
                RendimientoPropioCursoDto(
                    cursoContenidoId = 2,
                    cursoNombre = "Comunicación",
                    anio = 2026,
                    periodos = listOf(
                        RendimientoPeriodoEstudianteDto(
                            periodoId = 2, periodoNombre = "Bimestre 1", periodoOrden = 1,
                            promedio = null, outlierVsPeriodoAnterior = null, outlierVsAnioAnterior = null
                        )
                    )
                )
            )
        )
        coEvery { api.getMiRendimiento() } returns RespuestaApi.exito(ApiResponse(success = true, data = reporte))

        viewModel = MiRendimientoViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNull(viewModel.uiState.value.cursos[0].periodos[0].promedio)
    }

    @Test fun `recargar vuelve a llamar a la API`() = runTest {
        coEvery { api.getMiRendimiento() } returns RespuestaApi.exito(ApiResponse(success = true, data = ReporteRendimientoPropioDto()))

        viewModel = MiRendimientoViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.cargar()
        testDispatcher.scheduler.advanceUntilIdle()

        io.mockk.coVerify(exactly = 2) { api.getMiRendimiento() }
    }
}
