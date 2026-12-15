package com.aulafelis.app.ui.cierre

import com.aulafelis.app.core.session.Sesion
import com.aulafelis.app.data.network.api.CierreAsistenciaApi
import com.aulafelis.app.data.network.dto.asistencia.CierreMensualListaDto
import com.aulafelis.app.data.network.dto.common.ApiResponse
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
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import com.aulafelis.app.data.network.RespuestaApi

@OptIn(ExperimentalCoroutinesApi::class)
class CierreAsistenciaViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var api: CierreAsistenciaApi
    private lateinit var sesion: Sesion
    private lateinit var viewModel: CierreAsistenciaViewModel

    private val cierresMock = listOf(
        CierreMensualListaDto(
            cierreId = 1, sedeId = 1, sede = "Principal", anio = 2026, mes = 1,
            fechaCierre = "2026-02-01T10:00:00Z", usuarioCierre = "Admin",
            observacion = null, activo = true, rowVersion = "AAAA"
        ),
        CierreMensualListaDto(
            cierreId = 2, sedeId = 1, sede = "Principal", anio = 2026, mes = 2,
            fechaCierre = "2026-03-01T10:00:00Z", usuarioCierre = "Admin",
            observacion = "Cierre febrero", activo = false, rowVersion = "BBBB"
        )
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        api = mockk()
        sesion = mockk()
        every { sesion.getSedeId() } returns 1
    }

    @After
    fun tearDown() { Dispatchers.resetMain() }

    @Test
    fun `init carga cierres exitosamente`() = runTest {
        coEvery { api.listarCierres(any(), any()) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = cierresMock))

        viewModel = CierreAsistenciaViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isLoading)
        assertEquals(2, viewModel.uiState.value.cierres.size)
        assertEquals(1, viewModel.uiState.value.sedeId)
        assertNull(viewModel.uiState.value.error)
    }

    @Test
    fun `init con error HTTP setea error`() = runTest {
        coEvery { api.listarCierres(any(), any()) } returns
            RespuestaApi.error(500)

        viewModel = CierreAsistenciaViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isLoading)
        assertNotNull(viewModel.uiState.value.error)
    }

    @Test
    fun `init con excepcion de red setea error de conexion`() = runTest {
        coEvery { api.listarCierres(any(), any()) } throws java.io.IOException("timeout")

        viewModel = CierreAsistenciaViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals("Error de conexión", viewModel.uiState.value.error)
    }

    @Test
    fun `cambiarAnio recarga cierres con nuevo anio`() = runTest {
        coEvery { api.listarCierres(any(), any()) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = cierresMock))

        viewModel = CierreAsistenciaViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.cambiarAnio(2025)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(2025, viewModel.uiState.value.anioSeleccionado)
        coVerify(exactly = 2) { api.listarCierres(any(), any()) }
    }

    @Test
    fun `crearCierre exitoso setea mensajeExito`() = runTest {
        coEvery { api.listarCierres(any(), any()) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = cierresMock))
        coEvery { api.crearCierre(any()) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = cierresMock[0]))

        viewModel = CierreAsistenciaViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.crearCierre(3, "Cierre marzo")
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.guardando)
        assertEquals("Mes cerrado exitosamente", viewModel.uiState.value.mensajeExito)
    }

    @Test
    fun `crearCierre con error setea errorGuardado`() = runTest {
        coEvery { api.listarCierres(any(), any()) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = cierresMock))
        coEvery { api.crearCierre(any()) } returns
            RespuestaApi.error(400)

        viewModel = CierreAsistenciaViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.crearCierre(1, null)
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.guardando)
        assertNotNull(viewModel.uiState.value.errorGuardado)
    }

    @Test
    fun `revertirCierre exitoso setea mensajeExito`() = runTest {
        coEvery { api.listarCierres(any(), any()) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = cierresMock))
        coEvery { api.revertirCierre(any(), any()) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = cierresMock[0].copy(activo = false)))

        viewModel = CierreAsistenciaViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.revertirCierre(1, "Motivo de reversión del cierre", "AAAA")
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.guardando)
        assertEquals("Cierre revertido", viewModel.uiState.value.mensajeExito)
    }

    @Test
    fun `revertirCierre con error setea errorGuardado`() = runTest {
        coEvery { api.listarCierres(any(), any()) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = cierresMock))
        coEvery { api.revertirCierre(any(), any()) } returns
            RespuestaApi.error(403)

        viewModel = CierreAsistenciaViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.revertirCierre(1, "Motivo de reversión del cierre", "AAAA")
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.errorGuardado)
    }

    @Test
    fun `registrarManual exitoso setea mensajeRegistro`() = runTest {
        coEvery { api.listarCierres(any(), any()) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = emptyList()))
        coEvery { api.registrarManual(any()) } returns
            RespuestaApi.exito(ApiResponse(success = true, message = "Asistencia registrada"))

        viewModel = CierreAsistenciaViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.registrarManual("12345678", "2026-06-09T08:00:00")
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.registrando)
        assertEquals("Asistencia registrada", viewModel.uiState.value.mensajeRegistro)
    }

    @Test
    fun `registrarManual con error setea errorRegistro`() = runTest {
        coEvery { api.listarCierres(any(), any()) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = emptyList()))
        coEvery { api.registrarManual(any()) } returns
            RespuestaApi.error(400)

        viewModel = CierreAsistenciaViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.registrarManual("12345678", "2026-06-09T08:00:00")
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.errorRegistro)
    }

    @Test
    fun `registrarManual con error de conexion`() = runTest {
        coEvery { api.listarCierres(any(), any()) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = emptyList()))
        coEvery { api.registrarManual(any()) } throws java.io.IOException("network")

        viewModel = CierreAsistenciaViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.registrarManual("12345678", "2026-06-09T08:00:00")
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals("Error de conexión", viewModel.uiState.value.errorRegistro)
    }

    @Test
    fun `limpiarMensajes limpia todos los mensajes`() = runTest {
        coEvery { api.listarCierres(any(), any()) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = emptyList()))
        coEvery { api.crearCierre(any()) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = cierresMock[0]))

        viewModel = CierreAsistenciaViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.crearCierre(1, null)
        testDispatcher.scheduler.advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.mensajeExito)

        viewModel.limpiarMensajes()
        assertNull(viewModel.uiState.value.mensajeExito)
        assertNull(viewModel.uiState.value.errorGuardado)
        assertNull(viewModel.uiState.value.mensajeRegistro)
        assertNull(viewModel.uiState.value.errorRegistro)
    }

    @Test
    fun `init con data null retorna lista vacia`() = runTest {
        coEvery { api.listarCierres(any(), any()) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = null))

        viewModel = CierreAsistenciaViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(viewModel.uiState.value.cierres.isEmpty())
        assertNull(viewModel.uiState.value.error)
    }
}
