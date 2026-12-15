package com.aulafelis.app.ui.auth

import com.aulafelis.app.core.session.SessionManager
import com.aulafelis.app.domain.repository.AuthRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.verify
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
class CambiarContrasenaViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var authRepository: AuthRepository
    private lateinit var sessionManager: SessionManager
    private lateinit var viewModel: CambiarContrasenaViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        authRepository = mockk(relaxed = true)
        sessionManager = mockk(relaxed = true)
    }

    @After
    fun tearDown() { Dispatchers.resetMain() }

    @Test
    fun `contrasena actual vacia setea error sin llamar API`() = runTest {
        viewModel = CambiarContrasenaViewModel(authRepository, sessionManager)

        viewModel.cambiarContrasena("", "nueva123", "nueva123")

        assertNotNull(viewModel.uiState.value.error)
        assertEquals("Ingresa tu contraseña actual", viewModel.uiState.value.error)
        coVerify(exactly = 0) { authRepository.cambiarContrasena(any(), any()) }
    }

    @Test
    fun `nueva contrasena menor a 6 caracteres (INV-S11) setea error`() = runTest {
        viewModel = CambiarContrasenaViewModel(authRepository, sessionManager)

        viewModel.cambiarContrasena("actual", "abcde", "abcde")

        assertEquals("La contraseña debe tener al menos 6 caracteres", viewModel.uiState.value.error)
        coVerify(exactly = 0) { authRepository.cambiarContrasena(any(), any()) }
    }

    @Test
    fun `contrasenas no coinciden setea error`() = runTest {
        viewModel = CambiarContrasenaViewModel(authRepository, sessionManager)

        viewModel.cambiarContrasena("actual", "nueva123", "otra456")

        assertEquals("Las contraseñas no coinciden", viewModel.uiState.value.error)
        coVerify(exactly = 0) { authRepository.cambiarContrasena(any(), any()) }
    }

    @Test
    fun `cambio exitoso setea exito true`() = runTest {
        coEvery { authRepository.cambiarContrasena(any(), any()) } returns
            Result.success("Contraseña actualizada correctamente")

        viewModel = CambiarContrasenaViewModel(authRepository, sessionManager)
        viewModel.cambiarContrasena("actual", "nueva123", "nueva123")
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(viewModel.uiState.value.exito)
        assertNull(viewModel.uiState.value.error)
        assertFalse(viewModel.uiState.value.guardando)
    }

    @Test
    fun `cambio exitoso fuerza logout via sessionManager`() = runTest {
        coEvery { authRepository.cambiarContrasena(any(), any()) } returns
            Result.success("Contraseña actualizada correctamente")

        viewModel = CambiarContrasenaViewModel(authRepository, sessionManager)
        viewModel.cambiarContrasena("actual", "nueva123", "nueva123")
        testDispatcher.scheduler.advanceUntilIdle()

        // Motivo específico: el login muestra "inicia sesión con la nueva contraseña",
        // no el genérico de sesión expirada.
        verify {
            sessionManager.onSessionExpired(
                com.aulafelis.app.core.session.MotivoCierreSesion.CONTRASENA_CAMBIADA
            )
        }
    }

    @Test
    fun `error del servidor setea error en estado`() = runTest {
        coEvery { authRepository.cambiarContrasena(any(), any()) } returns
            Result.failure(Exception("La contraseña actual es incorrecta"))

        viewModel = CambiarContrasenaViewModel(authRepository, sessionManager)
        viewModel.cambiarContrasena("mala", "nueva123", "nueva123")
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals("La contraseña actual es incorrecta", viewModel.uiState.value.error)
        assertFalse(viewModel.uiState.value.exito)
        assertFalse(viewModel.uiState.value.guardando)
    }

    @Test
    fun `guardando es true mientras espera respuesta`() = runTest {
        coEvery { authRepository.cambiarContrasena(any(), any()) } returns
            Result.success("OK")

        viewModel = CambiarContrasenaViewModel(authRepository, sessionManager)
        viewModel.cambiarContrasena("actual", "nueva123", "nueva123")

        assertTrue(viewModel.uiState.value.guardando)

        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.guardando)
    }

    @Test
    fun `clearError limpia el error`() = runTest {
        viewModel = CambiarContrasenaViewModel(authRepository, sessionManager)
        viewModel.cambiarContrasena("", "nueva123", "nueva123")
        assertNotNull(viewModel.uiState.value.error)

        viewModel.clearError()

        assertNull(viewModel.uiState.value.error)
    }

    @Test
    fun `cambio exitoso llama repository con parametros correctos`() = runTest {
        coEvery { authRepository.cambiarContrasena("miActual", "miNueva1") } returns
            Result.success("OK")

        viewModel = CambiarContrasenaViewModel(authRepository, sessionManager)
        viewModel.cambiarContrasena("miActual", "miNueva1", "miNueva1")
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify { authRepository.cambiarContrasena("miActual", "miNueva1") }
    }
}
