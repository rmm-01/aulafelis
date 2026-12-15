package com.aulafelis.app.ui.gap

import com.aulafelis.app.data.network.api.EmailOutboxApi
import com.aulafelis.app.data.network.dto.asistencia.AsistenciaSinCorreoDto
import com.aulafelis.app.data.network.dto.asistencia.EmailOutboxListaDto
import com.aulafelis.app.data.network.dto.common.ApiResponse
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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import com.aulafelis.app.data.network.RespuestaApi
import kotlinx.datetime.LocalDate
import com.aulafelis.app.core.util.DateFormatters

@OptIn(ExperimentalCoroutinesApi::class)
class GapAsistenciaViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var api: EmailOutboxApi
    private lateinit var viewModel: GapAsistenciaViewModel

    private val gapsMock = listOf(
        AsistenciaSinCorreoDto(
            alumno = "Juan Pérez", grado = "3° Primaria", tipo = "Entrada",
            horaRegistro = "08:15", outboxId = null, outboxEstado = null,
            estudianteId = 1, salonId = 10, salonNombre = "3A"
        ),
        AsistenciaSinCorreoDto(
            alumno = "María López", grado = "5° Primaria", tipo = "Salida",
            horaRegistro = "13:00", outboxId = 5, outboxEstado = "FAILED",
            estudianteId = 2, salonId = 11, salonNombre = "5B"
        )
    )

    private val emailsMock = listOf(
        EmailOutboxListaDto(
            id = 100, tipo = "Asistencia", estado = "SENT",
            destinatario = "padre@mail.com", asunto = "Asistencia - Juan Pérez",
            intentos = 1, maxIntentos = 3, usuarioReg = "Sistema", fechaReg = "2026-06-09T08:00:00Z"
        ),
        EmailOutboxListaDto(
            id = 101, tipo = "Asistencia", estado = "FAILED",
            destinatario = "padre@mail.com", asunto = "Asistencia - Juan Pérez",
            intentos = 3, maxIntentos = 3, ultimoError = "SMTP timeout",
            usuarioReg = "Sistema", fechaReg = "2026-06-09T09:00:00Z"
        )
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        api = mockk()
    }

    @After
    fun tearDown() { Dispatchers.resetMain() }

    @Test
    fun `init carga gaps exitosamente`() = runTest {
        coEvery { api.getAsistenciasSinCorreo(any(), any()) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = gapsMock))

        viewModel = GapAsistenciaViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isLoading)
        assertEquals(2, viewModel.uiState.value.gaps.size)
        assertNull(viewModel.uiState.value.error)
    }

    @Test
    fun `init con error HTTP setea error`() = runTest {
        coEvery { api.getAsistenciasSinCorreo(any(), any()) } returns
            RespuestaApi.error(500)

        viewModel = GapAsistenciaViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isLoading)
        assertTrue(viewModel.uiState.value.error != null)
    }

    @Test
    fun `init con excepcion de red setea error de conexion`() = runTest {
        coEvery { api.getAsistenciasSinCorreo(any(), any()) } throws java.io.IOException("timeout")

        viewModel = GapAsistenciaViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals("Error de conexión", viewModel.uiState.value.error)
    }

    @Test
    fun `cambiarFecha recarga gaps con nueva fecha`() = runTest {
        coEvery { api.getAsistenciasSinCorreo(any(), any()) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = gapsMock))

        viewModel = GapAsistenciaViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        val nuevaFecha = LocalDate(2026, 6, 1)
        viewModel.cambiarFecha(nuevaFecha)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(nuevaFecha, viewModel.uiState.value.fecha)
        coVerify(exactly = 2) { api.getAsistenciasSinCorreo(any(), any()) }
    }

    @Test
    fun `seleccionarEstudiante carga emails del estudiante`() = runTest {
        coEvery { api.getAsistenciasSinCorreo(any(), any()) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = gapsMock))
        coEvery { api.getEmailOutboxLista(estudianteId = 1, pageSize = 50) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = emailsMock))

        viewModel = GapAsistenciaViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.seleccionarEstudiante(1, "Juan Pérez")
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.estudianteSeleccionado)
        assertEquals("Juan Pérez", viewModel.uiState.value.nombreEstudiante)
        assertEquals(2, viewModel.uiState.value.emailsEstudiante.size)
        assertFalse(viewModel.uiState.value.cargandoDetalle)
    }

    @Test
    fun `seleccionarEstudiante con error setea errorDetalle`() = runTest {
        coEvery { api.getAsistenciasSinCorreo(any(), any()) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = gapsMock))
        coEvery { api.getEmailOutboxLista(estudianteId = 1, pageSize = 50) } returns
            RespuestaApi.error(403)

        viewModel = GapAsistenciaViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.seleccionarEstudiante(1, "Juan Pérez")
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(viewModel.uiState.value.errorDetalle != null)
        assertFalse(viewModel.uiState.value.cargandoDetalle)
    }

    @Test
    fun `volverALista limpia estado de detalle`() = runTest {
        coEvery { api.getAsistenciasSinCorreo(any(), any()) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = gapsMock))
        coEvery { api.getEmailOutboxLista(estudianteId = 1, pageSize = 50) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = emailsMock))

        viewModel = GapAsistenciaViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.seleccionarEstudiante(1, "Juan Pérez")
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.volverALista()

        assertNull(viewModel.uiState.value.estudianteSeleccionado)
        assertEquals("", viewModel.uiState.value.nombreEstudiante)
        assertTrue(viewModel.uiState.value.emailsEstudiante.isEmpty())
    }

    @Test
    fun `init con data null retorna lista vacia`() = runTest {
        coEvery { api.getAsistenciasSinCorreo(any(), any()) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = null))

        viewModel = GapAsistenciaViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(viewModel.uiState.value.gaps.isEmpty())
        assertNull(viewModel.uiState.value.error)
    }

    @Test
    fun `seleccionarEstudiante con excepcion de red setea error de conexion`() = runTest {
        coEvery { api.getAsistenciasSinCorreo(any(), any()) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = gapsMock))
        coEvery { api.getEmailOutboxLista(estudianteId = 1, pageSize = 50) } throws
            java.io.IOException("network error")

        viewModel = GapAsistenciaViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.seleccionarEstudiante(1, "Juan Pérez")
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals("Error de conexión", viewModel.uiState.value.errorDetalle)
    }

    @Test
    fun `cargarGaps usa fecha actual del estado`() = runTest {
        coEvery { api.getAsistenciasSinCorreo(any(), any()) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = emptyList()))

        viewModel = GapAsistenciaViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(DateFormatters.hoyLocal(), viewModel.uiState.value.fecha)
    }
}
