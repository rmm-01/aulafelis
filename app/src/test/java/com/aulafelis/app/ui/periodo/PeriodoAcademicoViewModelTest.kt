package com.aulafelis.app.ui.periodo

import com.aulafelis.app.core.session.Sesion
import com.aulafelis.app.data.network.api.PeriodoAcademicoApi
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.configuracion.CerrarPeriodoResultDto
import com.aulafelis.app.data.network.dto.configuracion.CrearPeriodoRequest
import com.aulafelis.app.data.network.dto.configuracion.PeriodoAcademicoDto
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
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
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull

@OptIn(ExperimentalCoroutinesApi::class)
class PeriodoAcademicoViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var api: PeriodoAcademicoApi
    private lateinit var sesion: Sesion
    private lateinit var viewModel: PeriodoAcademicoViewModel

    @Before fun setUp() {
        Dispatchers.setMain(testDispatcher)
        api = mockk(relaxed = true)
        sesion = mockk(relaxed = true)
    }

    @After fun tearDown() { Dispatchers.resetMain() }

    private val periodos = listOf(
        PeriodoAcademicoDto(id = 1, nombre = "Bimestre 1", nivel = "Primaria", anio = 2026, orden = 1, estadoCierre = "ABIERTO"),
        PeriodoAcademicoDto(id = 2, nombre = "Bimestre 2", nivel = "Primaria", anio = 2026, orden = 2, estadoCierre = "CERRADO"),
        PeriodoAcademicoDto(id = 3, nombre = "Trimestre 1", nivel = "Secundaria", anio = 2026, orden = 1, estadoCierre = "ABIERTO")
    )

    @Test fun `cargar períodos exitoso`() = runTest {
        coEvery { api.listarPorAnio(any()) } returns RespuestaApi.exito(ApiResponse(success = true, data = periodos))
        viewModel = PeriodoAcademicoViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertNull(state.error)
        assertEquals(3, state.periodos.size)
    }

    @Test fun `cargar períodos con error HTTP setea error`() = runTest {
        coEvery { api.listarPorAnio(any()) } returns RespuestaApi.error(500)
        viewModel = PeriodoAcademicoViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertNotNull(state.error)
        assertTrue(state.periodos.isEmpty())
    }

    @Test fun `cargar períodos con excepción setea error`() = runTest {
        coEvery { api.listarPorAnio(any()) } returns RespuestaApi.error(500)
        viewModel = PeriodoAcademicoViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.error)
    }

    @Test fun `cambiar año recarga períodos`() = runTest {
        coEvery { api.listarPorAnio(any()) } returns RespuestaApi.exito(ApiResponse(success = true, data = periodos))
        viewModel = PeriodoAcademicoViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.cambiarAnio(2025)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(2025, viewModel.uiState.value.anioSeleccionado)
        coVerify(exactly = 2) { api.listarPorAnio(any()) }
    }

    @Test fun `crear período exitoso cierra diálogo y recarga`() = runTest {
        coEvery { api.listarPorAnio(any()) } returns RespuestaApi.exito(ApiResponse(success = true, data = periodos))
        coEvery { api.crear(any()) } returns RespuestaApi.exito(ApiResponse<JsonElement>(success = true, data = JsonNull))
        viewModel = PeriodoAcademicoViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.abrirDialogCrear()
        assertTrue(viewModel.uiState.value.dialogAbierto)

        viewModel.crearPeriodo("Bimestre 3", "Primaria", 3, null, null)
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.dialogAbierto)
        assertFalse(viewModel.uiState.value.guardando)
        coVerify { api.crear(any()) }
    }

    @Test fun `crear período con nombre vacío setea error`() = runTest {
        coEvery { api.listarPorAnio(any()) } returns RespuestaApi.exito(ApiResponse(success = true, data = emptyList()))
        viewModel = PeriodoAcademicoViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.abrirDialogCrear()
        viewModel.crearPeriodo("", "Primaria", 1, null, null)

        assertEquals("El nombre es obligatorio", viewModel.uiState.value.errorGuardado)
        coVerify(exactly = 0) { api.crear(any()) }
    }

    @Test fun `crear período con nivel vacío setea error`() = runTest {
        coEvery { api.listarPorAnio(any()) } returns RespuestaApi.exito(ApiResponse(success = true, data = emptyList()))
        viewModel = PeriodoAcademicoViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.abrirDialogCrear()
        viewModel.crearPeriodo("Bimestre 1", "", 1, null, null)

        assertEquals("El nivel es obligatorio", viewModel.uiState.value.errorGuardado)
    }

    @Test fun `cerrar período exitoso muestra resultado`() = runTest {
        val resultado = CerrarPeriodoResultDto(salonesCreados = 5, estudiantesPendientes = 2, mensaje = "Período cerrado")
        coEvery { api.listarPorAnio(any()) } returns RespuestaApi.exito(ApiResponse(success = true, data = periodos))
        coEvery { api.cerrar(1) } returns RespuestaApi.exito(ApiResponse(success = true, data = resultado))
        viewModel = PeriodoAcademicoViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.cerrarPeriodo(1)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.guardando)
        assertNotNull(state.resultadoCierre)
        assertEquals(5, state.resultadoCierre!!.salonesCreados)
        assertEquals("Período cerrado", state.resultadoCierre!!.mensaje)
    }

    @Test fun `cerrar período con error HTTP setea errorGuardado`() = runTest {
        coEvery { api.listarPorAnio(any()) } returns RespuestaApi.exito(ApiResponse(success = true, data = periodos))
        coEvery { api.cerrar(1) } returns RespuestaApi.error(403)
        viewModel = PeriodoAcademicoViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.cerrarPeriodo(1)
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.guardando)
        assertNotNull(viewModel.uiState.value.errorGuardado)
    }

    @Test fun `descartar resultado cierre limpia estado`() = runTest {
        val resultado = CerrarPeriodoResultDto(salonesCreados = 1, estudiantesPendientes = 0, mensaje = "OK")
        coEvery { api.listarPorAnio(any()) } returns RespuestaApi.exito(ApiResponse(success = true, data = periodos))
        coEvery { api.cerrar(1) } returns RespuestaApi.exito(ApiResponse(success = true, data = resultado))
        viewModel = PeriodoAcademicoViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.cerrarPeriodo(1)
        testDispatcher.scheduler.advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.resultadoCierre)

        viewModel.descartarResultadoCierre()
        assertNull(viewModel.uiState.value.resultadoCierre)
    }

    @Test fun `puedeCrear es true para Director`() = runTest {
        every { sesion.getRol() } returns "Director"
        coEvery { api.listarPorAnio(any()) } returns RespuestaApi.exito(ApiResponse(success = true, data = emptyList()))
        viewModel = PeriodoAcademicoViewModel(api, sesion)

        assertTrue(viewModel.puedeCrear)
        assertTrue(viewModel.puedeCerrar)
    }

    @Test fun `puedeCrear es false para Profesor`() = runTest {
        every { sesion.getRol() } returns "Profesor"
        coEvery { api.listarPorAnio(any()) } returns RespuestaApi.exito(ApiResponse(success = true, data = emptyList()))
        viewModel = PeriodoAcademicoViewModel(api, sesion)

        assertFalse(viewModel.puedeCrear)
        assertFalse(viewModel.puedeCerrar)
    }

    @Test fun `crear período exitoso setea mensajeExito`() = runTest {
        coEvery { api.listarPorAnio(any()) } returns RespuestaApi.exito(ApiResponse(success = true, data = periodos))
        coEvery { api.crear(any()) } returns RespuestaApi.exito(ApiResponse<JsonElement>(success = true, data = JsonNull))
        viewModel = PeriodoAcademicoViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.abrirDialogCrear()
        viewModel.crearPeriodo("Bimestre 3", "Primaria", 3, null, null)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals("Período creado correctamente", viewModel.uiState.value.mensajeExito)
    }

    @Test fun `limpiarMensajeExito limpia mensajeExito`() = runTest {
        coEvery { api.listarPorAnio(any()) } returns RespuestaApi.exito(ApiResponse(success = true, data = periodos))
        coEvery { api.crear(any()) } returns RespuestaApi.exito(ApiResponse<JsonElement>(success = true, data = JsonNull))
        viewModel = PeriodoAcademicoViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.abrirDialogCrear()
        viewModel.crearPeriodo("Bimestre 3", "Primaria", 3, null, null)
        testDispatcher.scheduler.advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.mensajeExito)

        viewModel.limpiarMensajeExito()
        assertNull(viewModel.uiState.value.mensajeExito)
    }
}
