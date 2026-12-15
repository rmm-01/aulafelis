package com.aulafelis.app.ui.rendimiento

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.api.ReportesRendimientoApi
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.rendimiento.ReporteRendimientoDto
import com.aulafelis.app.data.network.dto.rendimiento.RendimientoPeriodoDto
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

@OptIn(ExperimentalCoroutinesApi::class)
class RendimientoAdminViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var api: ReportesRendimientoApi

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        api = mockk()
    }

    @After
    fun tearDown() { Dispatchers.resetMain() }

    private fun periodo(
        orden: Int,
        promedio: Double? = null,
        outlierPeriodo: Double? = null,
        outlierAnio: Double? = null,
    ) = RendimientoPeriodoDto(
        periodoId = orden, periodoNombre = "P$orden", periodoOrden = orden,
        promedioCurso = promedio, totalEstudiantesConNota = 10,
        outlierVsPeriodoAnterior = outlierPeriodo, outlierVsAnioAnterior = outlierAnio
    )

    private fun curso(id: Int, nombre: String, periodos: List<RendimientoPeriodoDto>) = ReporteRendimientoDto(
        cursoContenidoId = id, cursoNombre = nombre, salonDescripcion = "5to A", periodos = periodos
    )

    @Test
    fun `carga inicial trae los cursos institucionales`() = runTest {
        coEvery { api.getInstitucional(null, null, null) } returns RespuestaApi.exito(
            ApiResponse(success = true, data = listOf(curso(1, "Matemática", listOf(periodo(1, 15.0)))))
        )

        val vm = RendimientoAdminViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(1, vm.uiState.value.cursos.size)
        assertFalse(vm.uiState.value.isLoading)
    }

    @Test
    fun `error HTTP setea error`() = runTest {
        coEvery { api.getInstitucional(null, null, null) } returns RespuestaApi.error(500)

        val vm = RendimientoAdminViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(vm.uiState.value.error)
        assertFalse(vm.uiState.value.isLoading)
    }

    // ── outlierScore / ordenarPorOutlier / calcularKpis (funciones puras) ────────

    @Test
    fun `outlierScore toma la mayor magnitud absoluta entre ambos outliers`() {
        val c = curso(1, "X", listOf(periodo(1, outlierPeriodo = -3.0, outlierAnio = 1.0)))
        assertEquals(3.0, RendimientoAdminViewModel.outlierScore(c), 0.001)
    }

    @Test
    fun `outlierScore es 0 cuando no hay outliers`() {
        val c = curso(1, "X", listOf(periodo(1)))
        assertEquals(0.0, RendimientoAdminViewModel.outlierScore(c), 0.001)
    }

    @Test
    fun `ordenarPorOutlier pone primero el curso con mayor desvio`() {
        val bajo = curso(1, "Bajo", listOf(periodo(1, outlierPeriodo = 0.5)))
        val alto = curso(2, "Alto", listOf(periodo(1, outlierPeriodo = -4.0)))
        val ordenados = RendimientoAdminViewModel.ordenarPorOutlier(listOf(bajo, alto))
        assertEquals("Alto", ordenados.first().cursoNombre)
    }

    @Test
    fun `calcularKpis cuenta cursos con outlier y promedia el ultimo periodo`() {
        val cursos = listOf(
            curso(1, "A", listOf(periodo(1, promedio = 10.0), periodo(2, promedio = 14.0, outlierPeriodo = -2.0))),
            curso(2, "B", listOf(periodo(1, promedio = 16.0))),
        )
        val kpis = RendimientoAdminViewModel.calcularKpis(cursos)
        assertEquals(2, kpis.totalCursos)
        assertEquals(1, kpis.cursosConOutlier)
        assertEquals(15.0, kpis.promedioInstitucional!!, 0.001) // (14.0 + 16.0) / 2, ultimo periodo de cada curso
    }

    @Test
    fun `calcularKpis con cursos sin promedio da promedioInstitucional null`() {
        val kpis = RendimientoAdminViewModel.calcularKpis(listOf(curso(1, "A", emptyList())))
        assertNull(kpis.promedioInstitucional)
    }
}
