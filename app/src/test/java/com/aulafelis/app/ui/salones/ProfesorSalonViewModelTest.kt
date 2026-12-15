package com.aulafelis.app.ui.salones

import androidx.lifecycle.SavedStateHandle
import com.aulafelis.app.data.network.api.ProfesorSalonApi
import com.aulafelis.app.data.network.api.SalonesApi
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.salones.AsignarProfesorSalonRequest
import com.aulafelis.app.data.network.dto.salones.ProfesorSalonDetalleDto
import com.aulafelis.app.data.network.dto.salones.SalonListDto
import io.mockk.coEvery
import io.mockk.coVerify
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
class ProfesorSalonViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var api: ProfesorSalonApi
    private lateinit var salonesApi: SalonesApi
    private lateinit var viewModel: ProfesorSalonViewModel

    private val savedState = SavedStateHandle(mapOf("profesorId" to 5))

    private val asignacion = ProfesorSalonDetalleDto(
        id = 1, profesorId = 5, profesorNombre = "Juan",
        salonId = 10, salonNombre = "3A", esTutor = true
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        api = mockk()
        salonesApi = mockk(relaxed = true)
    }

    @After
    fun tearDown() { Dispatchers.resetMain() }

    @Test
    fun `carga asignaciones exitosamente`() = runTest {
        coEvery { api.getAsignaciones(5) } returns RespuestaApi.exito(ApiResponse(data = listOf(asignacion)))
        viewModel = ProfesorSalonViewModel(api, salonesApi, savedState)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(1, state.asignaciones.size)
        assertEquals("3A", state.asignaciones[0].salonNombre)
    }

    @Test
    fun `error HTTP setea error en state`() = runTest {
        coEvery { api.getAsignaciones(5) } returns RespuestaApi.error(500)
        viewModel = ProfesorSalonViewModel(api, salonesApi, savedState)
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isLoading)
        assertNotNull(viewModel.uiState.value.error)
    }

    @Test
    fun `profesorId 0 no carga`() = runTest {
        val emptyState = SavedStateHandle(mapOf("profesorId" to 0))
        viewModel = ProfesorSalonViewModel(api, salonesApi, emptyState)
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isLoading)
        coVerify(exactly = 0) { api.getAsignaciones(any()) }
    }

    @Test
    fun `asignar salon exitosamente cierra dialog y recarga`() = runTest {
        coEvery { api.getAsignaciones(5) } returns RespuestaApi.exito(ApiResponse(data = listOf(asignacion)))
        coEvery { api.asignar(any()) } returns RespuestaApi.exito(ApiResponse<JsonElement>(data = JsonNull))
        viewModel = ProfesorSalonViewModel(api, salonesApi, savedState)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.asignar(20, false)
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.dialogAbierto)
        assertFalse(viewModel.uiState.value.guardando)
        coVerify { api.asignar(AsignarProfesorSalonRequest(5, 20, false)) }
    }

    @Test
    fun `asignar salon con error setea errorGuardado`() = runTest {
        coEvery { api.getAsignaciones(5) } returns RespuestaApi.exito(ApiResponse(data = emptyList()))
        coEvery { api.asignar(any()) } returns RespuestaApi.error(400)
        viewModel = ProfesorSalonViewModel(api, salonesApi, savedState)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.asignar(20, true)
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.guardando)
        assertNotNull(viewModel.uiState.value.errorGuardado)
    }

    @Test
    fun `eliminar setea operandoId y luego lo limpia`() = runTest {
        coEvery { api.getAsignaciones(5) } returns RespuestaApi.exito(ApiResponse(data = listOf(asignacion)))
        coEvery { api.eliminar(5) } returns RespuestaApi.exito(ApiResponse(data = Unit))
        viewModel = ProfesorSalonViewModel(api, salonesApi, savedState)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.eliminar(5)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNull(viewModel.uiState.value.operandoId)
    }

    @Test
    fun `doble click en eliminar es ignorado`() = runTest {
        coEvery { api.getAsignaciones(5) } returns RespuestaApi.exito(ApiResponse(data = listOf(asignacion)))
        coEvery { api.eliminar(5) } returns RespuestaApi.exito(ApiResponse(data = Unit))
        viewModel = ProfesorSalonViewModel(api, salonesApi, savedState)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.eliminar(5)
        viewModel.eliminar(5)
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 1) { api.eliminar(5) }
    }

    @Test
    fun `abrirDialogAsignar abre dialog y carga salones`() = runTest {
        coEvery { api.getAsignaciones(5) } returns RespuestaApi.exito(ApiResponse(data = listOf(asignacion)))
        coEvery { salonesApi.listar() } returns RespuestaApi.exito(ApiResponse(data = listOf(
            SalonListDto(salonId = 10, gradoId = 1, grado = "3°", gradoOrden = 3, seccionId = 1, seccion = "A", sedeId = 1, sede = "Principal", nombreSalon = "3A", anio = 2026),
            SalonListDto(salonId = 20, gradoId = 2, grado = "4°", gradoOrden = 4, seccionId = 1, seccion = "A", sedeId = 1, sede = "Principal", nombreSalon = "4A", anio = 2026)
        )))
        viewModel = ProfesorSalonViewModel(api, salonesApi, savedState)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.abrirDialogAsignar()
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(viewModel.uiState.value.dialogAbierto)
        assertEquals(1, viewModel.uiState.value.salonesDisponibles.size)
        assertEquals(20, viewModel.uiState.value.salonesDisponibles[0].salonId)
    }

    @Test
    fun `asignar exitoso setea mensajeExito`() = runTest {
        coEvery { api.getAsignaciones(5) } returns RespuestaApi.exito(ApiResponse(data = listOf(asignacion)))
        coEvery { api.asignar(any()) } returns RespuestaApi.exito(ApiResponse<JsonElement>(data = JsonNull))
        viewModel = ProfesorSalonViewModel(api, salonesApi, savedState)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.asignar(20, false)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals("Salón asignado correctamente", viewModel.uiState.value.mensajeExito)
    }

    @Test
    fun `limpiarMensajeExito limpia mensajeExito`() = runTest {
        coEvery { api.getAsignaciones(5) } returns RespuestaApi.exito(ApiResponse(data = listOf(asignacion)))
        coEvery { api.asignar(any()) } returns RespuestaApi.exito(ApiResponse<JsonElement>(data = JsonNull))
        viewModel = ProfesorSalonViewModel(api, salonesApi, savedState)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.asignar(20, false)
        testDispatcher.scheduler.advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.mensajeExito)

        viewModel.limpiarMensajeExito()
        assertNull(viewModel.uiState.value.mensajeExito)
    }

    @Test
    fun `cerrarDialog limpia estado`() = runTest {
        coEvery { api.getAsignaciones(5) } returns RespuestaApi.exito(ApiResponse(data = emptyList()))
        viewModel = ProfesorSalonViewModel(api, salonesApi, savedState)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.abrirDialogAsignar()
        viewModel.cerrarDialog()

        assertFalse(viewModel.uiState.value.dialogAbierto)
    }
}
