package com.aulafelis.app.ui.settings

import com.aulafelis.app.data.network.api.AuthApi
import com.aulafelis.app.data.network.api.PasswordRecoveryApi
import com.aulafelis.app.data.network.dto.auth.BackupCodesResponseDto
import com.aulafelis.app.data.network.dto.auth.StoredSessionDto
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
import com.aulafelis.app.data.network.RespuestaApi

@OptIn(ExperimentalCoroutinesApi::class)
class SesionesViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var authApi: AuthApi
    private lateinit var passwordRecoveryApi: PasswordRecoveryApi
    private lateinit var viewModel: SesionesViewModel

    private val sesionesMock = listOf(
        StoredSessionDto(sessionId = "s1", nombreCompleto = "Juan Pérez", rol = "Director", entityId = 1, sedeId = 1),
        StoredSessionDto(sessionId = "s2", nombreCompleto = "María López", rol = "Profesor", entityId = 2, sedeId = 1)
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        authApi = mockk()
        passwordRecoveryApi = mockk()
    }

    @After
    fun tearDown() { Dispatchers.resetMain() }

    private fun setupDefault() {
        coEvery { authApi.getSessions() } returns
            RespuestaApi.exito(ApiResponse(success = true, data = sesionesMock))
        coEvery { passwordRecoveryApi.tieneBackupCodes() } returns
            RespuestaApi.exito(ApiResponse(success = true, data = true))
    }

    @Test
    fun `init carga sesiones exitosamente`() = runTest {
        setupDefault()
        viewModel = SesionesViewModel(authApi, passwordRecoveryApi)
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isLoading)
        assertEquals(2, viewModel.uiState.value.sesiones.size)
        assertNull(viewModel.uiState.value.error)
    }

    @Test
    fun `init verifica backup codes`() = runTest {
        setupDefault()
        viewModel = SesionesViewModel(authApi, passwordRecoveryApi)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(true, viewModel.uiState.value.tieneBackupCodes)
    }

    @Test
    fun `init con error HTTP setea error`() = runTest {
        coEvery { authApi.getSessions() } returns
            RespuestaApi.error(500)
        coEvery { passwordRecoveryApi.tieneBackupCodes() } returns
            RespuestaApi.exito(ApiResponse(success = true, data = false))

        viewModel = SesionesViewModel(authApi, passwordRecoveryApi)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.error)
    }

    @Test
    fun `init con error de conexion setea error`() = runTest {
        coEvery { authApi.getSessions() } throws java.io.IOException("timeout")
        coEvery { passwordRecoveryApi.tieneBackupCodes() } returns
            RespuestaApi.exito(ApiResponse(success = true, data = false))

        viewModel = SesionesViewModel(authApi, passwordRecoveryApi)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals("Error de conexión", viewModel.uiState.value.error)
    }

    @Test
    fun `eliminarSesion exitoso remueve sesion de la lista`() = runTest {
        setupDefault()
        coEvery { authApi.deleteSession("s1") } returns
            RespuestaApi.exito(ApiResponse(success = true, message = "Sesión eliminada"))

        viewModel = SesionesViewModel(authApi, passwordRecoveryApi)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.eliminarSesion("s1")
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.sesiones.size)
        assertEquals("s2", viewModel.uiState.value.sesiones[0].sessionId)
        assertEquals("Sesión eliminada", viewModel.uiState.value.mensajeExito)
    }

    @Test
    fun `eliminarSesion con error setea errorEliminando`() = runTest {
        setupDefault()
        coEvery { authApi.deleteSession("s1") } returns
            RespuestaApi.error(403)

        viewModel = SesionesViewModel(authApi, passwordRecoveryApi)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.eliminarSesion("s1")
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.errorEliminando)
        assertEquals(2, viewModel.uiState.value.sesiones.size)
    }

    @Test
    fun `eliminarSesion con error de conexion`() = runTest {
        setupDefault()
        coEvery { authApi.deleteSession("s1") } throws java.io.IOException("network")

        viewModel = SesionesViewModel(authApi, passwordRecoveryApi)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.eliminarSesion("s1")
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals("Error de conexión", viewModel.uiState.value.errorEliminando)
    }

    @Test
    fun `generarBackupCodes exitoso setea codes`() = runTest {
        setupDefault()
        coEvery { passwordRecoveryApi.generarBackupCodes() } returns
            RespuestaApi.exito(ApiResponse(success = true, data = BackupCodesResponseDto(codes = listOf("ABC123", "DEF456"), mensaje = "Generados")))

        viewModel = SesionesViewModel(authApi, passwordRecoveryApi)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.generarBackupCodes()
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.generandoCodes)
        assertEquals(2, viewModel.uiState.value.backupCodes?.size)
        assertEquals(true, viewModel.uiState.value.tieneBackupCodes)
    }

    @Test
    fun `generarBackupCodes con error setea errorCodes`() = runTest {
        setupDefault()
        coEvery { passwordRecoveryApi.generarBackupCodes() } returns
            RespuestaApi.error(500)

        viewModel = SesionesViewModel(authApi, passwordRecoveryApi)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.generarBackupCodes()
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.errorCodes)
    }

    @Test
    fun `limpiarMensajes limpia todos los mensajes`() = runTest {
        setupDefault()
        coEvery { authApi.deleteSession("s1") } returns
            RespuestaApi.exito(ApiResponse(success = true, message = "Sesión eliminada"))

        viewModel = SesionesViewModel(authApi, passwordRecoveryApi)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.eliminarSesion("s1")
        testDispatcher.scheduler.advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.mensajeExito)

        viewModel.limpiarMensajes()
        assertNull(viewModel.uiState.value.mensajeExito)
        assertNull(viewModel.uiState.value.errorEliminando)
        assertNull(viewModel.uiState.value.errorCodes)
    }

    @Test
    fun `ocultarBackupCodes limpia la lista`() = runTest {
        setupDefault()
        coEvery { passwordRecoveryApi.generarBackupCodes() } returns
            RespuestaApi.exito(ApiResponse(success = true, data = BackupCodesResponseDto(codes = listOf("ABC123"), mensaje = "OK")))

        viewModel = SesionesViewModel(authApi, passwordRecoveryApi)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.generarBackupCodes()
        testDispatcher.scheduler.advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.backupCodes)

        viewModel.ocultarBackupCodes()
        assertNull(viewModel.uiState.value.backupCodes)
    }

    @Test
    fun `init con sesiones null retorna lista vacia`() = runTest {
        coEvery { authApi.getSessions() } returns
            RespuestaApi.exito(ApiResponse(success = true, data = null))
        coEvery { passwordRecoveryApi.tieneBackupCodes() } returns
            RespuestaApi.exito(ApiResponse(success = true, data = false))

        viewModel = SesionesViewModel(authApi, passwordRecoveryApi)
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(viewModel.uiState.value.sesiones.isEmpty())
        assertNull(viewModel.uiState.value.error)
    }
}
