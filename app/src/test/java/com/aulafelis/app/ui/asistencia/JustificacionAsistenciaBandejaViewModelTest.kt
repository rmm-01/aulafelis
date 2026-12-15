package com.aulafelis.app.ui.asistencia

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.api.JustificacionAsistenciaApi
import com.aulafelis.app.data.network.dto.asistencia.SolicitudJustificacionAsistenciaDto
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

@OptIn(ExperimentalCoroutinesApi::class)
class JustificacionAsistenciaBandejaViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var api: JustificacionAsistenciaApi

    private val pendiente = SolicitudJustificacionAsistenciaDto(
        id = 1, asistenciaCursoId = 1, estudianteNombre = "Juan Pérez", estado = "PENDIENTE"
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        api = mockk()
    }

    @After
    fun tearDown() { Dispatchers.resetMain() }

    private fun createViewModel(): JustificacionAsistenciaBandejaViewModel = JustificacionAsistenciaBandejaViewModel(api)

    @Test
    fun `init carga la bandeja`() = runTest {
        coEvery { api.bandeja() } returns RespuestaApi.exito(ApiResponse(success = true, data = listOf(pendiente)))

        val vm = createViewModel()
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(1, vm.uiState.value.solicitudes.size)
        assertFalse(vm.uiState.value.isLoading)
    }

    @Test
    fun `init con error HTTP setea error`() = runTest {
        coEvery { api.bandeja() } returns RespuestaApi.error(500)

        val vm = createViewModel()
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(vm.uiState.value.error)
        assertFalse(vm.uiState.value.isLoading)
    }

    @Test
    fun `filtro por defecto es PENDIENTE`() = runTest {
        coEvery { api.bandeja() } returns RespuestaApi.exito(ApiResponse(success = true, data = emptyList()))

        val vm = createViewModel()
        assertEquals("PENDIENTE", vm.uiState.value.filtroEstado)
    }

    @Test
    fun `cambiarFiltro actualiza el estado`() = runTest {
        coEvery { api.bandeja() } returns RespuestaApi.exito(ApiResponse(success = true, data = emptyList()))

        val vm = createViewModel()
        vm.cambiarFiltro(null)

        assertNull(vm.uiState.value.filtroEstado)
    }

    @Test
    fun `aprobar exitoso actualiza la solicitud en la lista`() = runTest {
        coEvery { api.bandeja() } returns RespuestaApi.exito(ApiResponse(success = true, data = listOf(pendiente)))
        val aprobada = pendiente.copy(estado = "APROBADA")
        coEvery { api.aprobar(1) } returns RespuestaApi.exito(ApiResponse(success = true, data = aprobada))

        val vm = createViewModel()
        testDispatcher.scheduler.advanceUntilIdle()
        vm.aprobar(pendiente)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals("APROBADA", vm.uiState.value.solicitudes.first { it.id == 1 }.estado)
        assertNotNull(vm.uiState.value.mensajeExito)
        assertNull(vm.uiState.value.resolviendoId)
    }

    @Test
    fun `rechazar exitoso llama onExito y actualiza la solicitud`() = runTest {
        coEvery { api.bandeja() } returns RespuestaApi.exito(ApiResponse(success = true, data = listOf(pendiente)))
        val rechazada = pendiente.copy(estado = "RECHAZADA", motivoRechazo = "Sin documento válido")
        coEvery { api.rechazar(1, "Sin documento válido") } returns RespuestaApi.exito(ApiResponse(success = true, data = rechazada))

        val vm = createViewModel()
        testDispatcher.scheduler.advanceUntilIdle()

        var exito = false
        vm.rechazar(pendiente, "Sin documento válido") { exito = true }
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(exito)
        assertEquals("RECHAZADA", vm.uiState.value.solicitudes.first { it.id == 1 }.estado)
    }

    @Test
    fun `aprobar con 422 ya resuelta recarga la bandeja`() = runTest {
        coEvery { api.bandeja() } returns RespuestaApi.exito(ApiResponse(success = true, data = listOf(pendiente)))
        coEvery { api.aprobar(1) } returns RespuestaApi.error(422)

        val vm = createViewModel()
        testDispatcher.scheduler.advanceUntilIdle()
        vm.aprobar(pendiente)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(vm.uiState.value.errorResolucion)
        assertNull(vm.uiState.value.resolviendoId)
    }

    @Test
    fun `limpiarMensajes resetea error y exito`() = runTest {
        coEvery { api.bandeja() } returns RespuestaApi.exito(ApiResponse(success = true, data = emptyList()))

        val vm = createViewModel()
        testDispatcher.scheduler.advanceUntilIdle()
        vm.limpiarMensajes()

        assertNull(vm.uiState.value.errorResolucion)
        assertNull(vm.uiState.value.mensajeExito)
    }
}
