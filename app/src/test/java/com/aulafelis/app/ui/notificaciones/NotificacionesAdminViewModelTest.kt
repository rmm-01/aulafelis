package com.aulafelis.app.ui.notificaciones

import com.aulafelis.app.core.session.Sesion
import com.aulafelis.app.data.network.api.NotificacionesAdminApi
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.notificaciones.NotificacionListaDto
import com.aulafelis.app.data.network.dto.notificaciones.NotificacionesEstadisticasDto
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
class NotificacionesAdminViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var api: NotificacionesAdminApi
    private lateinit var sesion: Sesion
    private lateinit var viewModel: NotificacionesAdminViewModel

    @Before fun setUp() {
        Dispatchers.setMain(testDispatcher)
        api = mockk(relaxed = true)
        sesion = mockk(relaxed = true)
    }

    @After fun tearDown() { Dispatchers.resetMain() }

    private val notificaciones = listOf(
        NotificacionListaDto(id = 1, titulo = "Inicio de clases", mensaje = "Las clases inician el lunes", tipo = "Informativa", prioridad = "Alta", icono = "Info", fechaInicio = "2026-03-01", fechaFin = "2026-03-05", anio = 2026, estado = true),
        NotificacionListaDto(id = 2, titulo = "Pago de matrícula", mensaje = "Recordatorio de pago", tipo = "Administrativa", prioridad = "Alta", icono = "Info", fechaInicio = "2026-02-15", fechaFin = "2026-02-28", anio = 2026, estado = true, dismissible = false),
        NotificacionListaDto(id = 3, titulo = "Evento deportivo", mensaje = "Campeonato interescolar", tipo = "Informativa", prioridad = "Baja", icono = "Info", fechaInicio = "2026-05-10", fechaFin = "2026-05-10", anio = 2026, estado = false)
    )

    private val stats = NotificacionesEstadisticasDto(total = 3, activas = 2, inactivas = 1, vigentesHoy = 1)

    private fun setupCargarExitoso() {
        coEvery { api.listar(anio = any()) } returns RespuestaApi.exito(ApiResponse(success = true, data = notificaciones))
        coEvery { api.getEstadisticas(any()) } returns RespuestaApi.exito(ApiResponse(success = true, data = stats))
    }

    @Test fun `cargar notificaciones exitoso`() = runTest {
        setupCargarExitoso()
        viewModel = NotificacionesAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertNull(state.error)
        assertEquals(3, state.todos.size)
        assertEquals(3, state.estadisticas?.total)
        assertEquals(1, state.estadisticas?.vigentesHoy)
    }

    @Test fun `cargar con error HTTP setea error`() = runTest {
        coEvery { api.listar(anio = any()) } returns RespuestaApi.error(500)
        viewModel = NotificacionesAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isLoading)
        assertNotNull(viewModel.uiState.value.error)
    }

    @Test fun `cambiar año recarga`() = runTest {
        setupCargarExitoso()
        viewModel = NotificacionesAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.cambiarAnio(2025)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(2025, viewModel.uiState.value.anioSeleccionado)
        coVerify(exactly = 2) { api.listar(anio = any()) }
    }

    @Test fun `crear notificación exitoso cierra diálogo`() = runTest {
        setupCargarExitoso()
        coEvery { api.crear(any()) } returns RespuestaApi.exito(ApiResponse<JsonElement>(success = true, data = JsonNull))
        viewModel = NotificacionesAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.abrirDialogCrear()
        assertTrue(viewModel.uiState.value.dialogAbierto)

        viewModel.guardar("Test", "Mensaje test", "Informativa", "Media", "Info",
            "2026-06-01", "2026-06-15", null, null, true, null, null, null)
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.dialogAbierto)
        coVerify { api.crear(any()) }
    }

    @Test fun `editar notificación exitoso`() = runTest {
        setupCargarExitoso()
        coEvery { api.actualizar(any(), any()) } returns RespuestaApi.exito(ApiResponse<JsonElement>(success = true, data = JsonNull))
        viewModel = NotificacionesAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.abrirDialogEditar(notificaciones[0])
        assertNotNull(viewModel.uiState.value.editandoNotificacion)

        viewModel.guardar("Editado", "Mensaje editado", "Informativa", "Alta", "Info",
            "2026-03-01", "2026-03-05", null, null, true, null, null, null)
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.dialogAbierto)
        coVerify { api.actualizar(1, any()) }
    }

    @Test fun `guardar con título vacío setea error`() = runTest {
        setupCargarExitoso()
        viewModel = NotificacionesAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.abrirDialogCrear()
        viewModel.guardar("", "Mensaje", "Informativa", "Media", "", "2026-06-01", "2026-06-15",
            null, null, true, null, null, null)

        assertEquals("El título es obligatorio", viewModel.uiState.value.errorGuardado)
        coVerify(exactly = 0) { api.crear(any()) }
    }

    @Test fun `guardar con mensaje vacío setea error`() = runTest {
        setupCargarExitoso()
        viewModel = NotificacionesAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.abrirDialogCrear()
        viewModel.guardar("Título", "", "Informativa", "Media", "", "2026-06-01", "2026-06-15",
            null, null, true, null, null, null)

        assertEquals("El mensaje es obligatorio", viewModel.uiState.value.errorGuardado)
    }

    @Test fun `guardar con tipo vacío setea error`() = runTest {
        setupCargarExitoso()
        viewModel = NotificacionesAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.abrirDialogCrear()
        viewModel.guardar("Título", "Mensaje", "", "Media", "", "2026-06-01", "2026-06-15",
            null, null, true, null, null, null)

        assertEquals("El tipo es obligatorio", viewModel.uiState.value.errorGuardado)
    }

    @Test fun `guardar con fechas vacías setea error`() = runTest {
        setupCargarExitoso()
        viewModel = NotificacionesAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.abrirDialogCrear()
        viewModel.guardar("Título", "Mensaje", "Informativa", "Media", "", "", "",
            null, null, true, null, null, null)

        assertEquals("Las fechas son obligatorias", viewModel.uiState.value.errorGuardado)
    }

    @Test fun `toggle estado actualiza localmente`() = runTest {
        setupCargarExitoso()
        coEvery { api.toggleEstado(1) } returns RespuestaApi.exito(ApiResponse(success = true, data = Unit))
        viewModel = NotificacionesAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.toggleEstado(notificaciones[0])
        testDispatcher.scheduler.advanceUntilIdle()

        val actualizada = viewModel.uiState.value.todos.first { it.id == 1 }
        assertFalse(actualizada.estado)
        assertNull(viewModel.uiState.value.operandoId)
    }

    @Test fun `toggle evita doble click`() = runTest {
        setupCargarExitoso()
        coEvery { api.toggleEstado(1) } returns RespuestaApi.exito(ApiResponse(success = true, data = Unit))
        viewModel = NotificacionesAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.toggleEstado(notificaciones[0])
        assertEquals(1, viewModel.uiState.value.operandoId)

        viewModel.toggleEstado(notificaciones[0])
        testDispatcher.scheduler.advanceUntilIdle()
        coVerify(exactly = 1) { api.toggleEstado(1) }
    }

    @Test fun `eliminar remueve de la lista`() = runTest {
        setupCargarExitoso()
        coEvery { api.eliminar(2) } returns RespuestaApi.exito(ApiResponse(success = true, data = Unit))
        viewModel = NotificacionesAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.eliminar(2)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(2, viewModel.uiState.value.todos.size)
        assertNull(viewModel.uiState.value.todos.find { it.id == 2 })
    }

    @Test fun `cerrar diálogo limpia estado`() = runTest {
        setupCargarExitoso()
        viewModel = NotificacionesAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.abrirDialogEditar(notificaciones[1])
        assertTrue(viewModel.uiState.value.dialogAbierto)

        viewModel.cerrarDialog()
        assertFalse(viewModel.uiState.value.dialogAbierto)
        assertNull(viewModel.uiState.value.editandoNotificacion)
    }

    @Test fun `eliminar exitoso setea mensajeExito`() = runTest {
        setupCargarExitoso()
        coEvery { api.eliminar(2) } returns RespuestaApi.exito(ApiResponse(success = true, data = Unit))
        viewModel = NotificacionesAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.eliminar(2)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals("Notificación eliminada", viewModel.uiState.value.mensajeExito)
    }

    @Test fun `limpiarMensajeExito limpia mensajeExito`() = runTest {
        setupCargarExitoso()
        coEvery { api.eliminar(2) } returns RespuestaApi.exito(ApiResponse(success = true, data = Unit))
        viewModel = NotificacionesAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.eliminar(2)
        testDispatcher.scheduler.advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.mensajeExito)

        viewModel.limpiarMensajeExito()
        assertNull(viewModel.uiState.value.mensajeExito)
    }

    @Test fun `puedeEditar true para AsistenteAdministrativo`() = runTest {
        every { sesion.getRol() } returns "Asistente Administrativo"
        setupCargarExitoso()
        viewModel = NotificacionesAdminViewModel(api, sesion)

        assertTrue(viewModel.puedeEditar)
    }

    @Test fun `puedeEditar false para Profesor`() = runTest {
        every { sesion.getRol() } returns "Profesor"
        setupCargarExitoso()
        viewModel = NotificacionesAdminViewModel(api, sesion)

        assertFalse(viewModel.puedeEditar)
    }
}
