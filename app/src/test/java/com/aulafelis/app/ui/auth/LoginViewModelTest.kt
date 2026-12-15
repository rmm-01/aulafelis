/**
 * Tests para LoginViewModel.
 *
 * Validaciones de input (sin llamar red):
 *   - DNI o contraseña en blanco → error inmediato, no llama authRepository
 *
 * Flujo de login exitoso:
 *   - authRepository.login() → AuthResult.Success
 *   - permisosRepository.cargarYCachear() se llama post-login (cachea permisos para HomeViewModel)
 *   - isSuccess = true → la UI navega a Home
 *
 * Flujo de login fallido:
 *   - AuthResult.Error → error se muestra en pantalla, isSuccess = false
 *   - clearError() limpia el mensaje sin alterar otros campos
 *
 * ROLES: lista estática en el VM — testear que contiene exactamente los 7 roles del sistema.
 */
package com.aulafelis.app.ui.auth

import com.aulafelis.app.domain.model.AuthResult
import com.aulafelis.app.domain.model.UserSession
import com.aulafelis.app.domain.repository.AuthRepository
import com.aulafelis.app.domain.repository.PermisosRepository
import com.aulafelis.app.core.session.MotivoCierreSesion
import com.aulafelis.app.core.session.SessionManager
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var authRepository: AuthRepository
    private lateinit var permisosRepository: PermisosRepository
    private lateinit var rolRepository: com.aulafelis.app.domain.repository.RolRepository
    private lateinit var sessionManager: SessionManager
    private lateinit var viewModel: LoginViewModel

    private val session = UserSession(
        token = "token-abc",
        rol = "Profesor",
        nombreCompleto = "Juan Pérez",
        entityId = 5,
        sedeId = 1
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        authRepository = mockk()
        permisosRepository = mockk(relaxed = true)
        rolRepository = mockk(relaxed = true)
        sessionManager = mockk(relaxed = true)
        every { sessionManager.consumirAviso() } returns null
        viewModel = LoginViewModel(authRepository, permisosRepository, rolRepository, sessionManager)
    }

    @After
    fun tearDown() { Dispatchers.resetMain() }

    // --- Validación de inputs ---

    @Test
    fun `dni en blanco setea error sin llamar API`() = runTest {
        viewModel.login("", "password123", "Profesor")

        assertEquals("Completa todos los campos", viewModel.uiState.value.error)
        assertFalse(viewModel.uiState.value.isLoading)
        coVerify(exactly = 0) { authRepository.login(any(), any(), any()) }
    }

    @Test
    fun `contrasena en blanco setea error sin llamar API`() = runTest {
        viewModel.login("12345678", "", "Profesor")

        assertEquals("Completa todos los campos", viewModel.uiState.value.error)
        coVerify(exactly = 0) { authRepository.login(any(), any(), any()) }
    }

    @Test
    fun `dni y contrasena en blanco setea error sin llamar API`() = runTest {
        viewModel.login("   ", "   ", "Profesor")

        assertNotNull(viewModel.uiState.value.error)
        coVerify(exactly = 0) { authRepository.login(any(), any(), any()) }
    }

    // --- Login exitoso ---

    @Test
    fun `login exitoso setea isSuccess true`() = runTest {
        coEvery { authRepository.login(any(), any(), any()) } returns AuthResult.Success(session)

        viewModel.login("12345678", "pass123", "Profesor")
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isSuccess)
        assertFalse(viewModel.uiState.value.isLoading)
        assertNull(viewModel.uiState.value.error)
    }

    @Test
    fun `login exitoso carga y cachea permisos`() = runTest {
        coEvery { authRepository.login(any(), any(), any()) } returns AuthResult.Success(session)

        viewModel.login("12345678", "pass123", "Profesor")
        testDispatcher.scheduler.advanceUntilIdle()

        // Permisos se cachean post-login para que HomeViewModel los use al instante
        coVerify { permisosRepository.cargarYCachear() }
    }

    @Test
    fun `login pasa rol correcto al repository`() = runTest {
        coEvery { authRepository.login("12345678", "pass123", "Director") } returns AuthResult.Success(session)

        viewModel.login("12345678", "pass123", "Director")
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify { authRepository.login("12345678", "pass123", "Director") }
    }

    // --- Login fallido ---

    @Test
    fun `login fallido muestra mensaje de error`() = runTest {
        coEvery { authRepository.login(any(), any(), any()) } returns
            AuthResult.Error("Credenciales inválidas")

        viewModel.login("12345678", "wrongpass", "Profesor")
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals("Credenciales inválidas", viewModel.uiState.value.error)
        assertFalse(viewModel.uiState.value.isSuccess)
        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun `login fallido no carga permisos`() = runTest {
        coEvery { authRepository.login(any(), any(), any()) } returns
            AuthResult.Error("Sin acceso para este rol")

        viewModel.login("12345678", "pass", "Estudiante")
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 0) { permisosRepository.cargarYCachear() }
    }

    // --- isLoading ---

    @Test
    fun `login exitoso termina con isLoading false`() = runTest {
        coEvery { authRepository.login(any(), any(), any()) } returns AuthResult.Success(session)

        viewModel.login("12345678", "pass123", "Profesor")
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun `login fallido termina con isLoading false`() = runTest {
        coEvery { authRepository.login(any(), any(), any()) } returns AuthResult.Error("Error")

        viewModel.login("12345678", "pass", "Profesor")
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isLoading)
    }

    // --- clearError ---

    @Test
    fun `clearError limpia el error sin alterar otros campos`() = runTest {
        coEvery { authRepository.login(any(), any(), any()) } returns
            AuthResult.Error("Credenciales inválidas")

        viewModel.login("12345678", "wrongpass", "Profesor")
        testDispatcher.scheduler.advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.error)

        viewModel.clearError()

        assertNull(viewModel.uiState.value.error)
        assertFalse(viewModel.uiState.value.isSuccess) // no cambia
        assertFalse(viewModel.uiState.value.isLoading) // no cambia
    }

    // --- Aviso de sesión cerrada ---

    @Test
    fun `aviso de sesion expirada se toma del SessionManager al construir el VM`() {
        every { sessionManager.consumirAviso() } returns MotivoCierreSesion.EXPIRADA.mensaje

        viewModel = LoginViewModel(authRepository, permisosRepository, rolRepository, sessionManager)

        assertEquals(MotivoCierreSesion.EXPIRADA.mensaje, viewModel.uiState.value.aviso)
    }

    @Test
    fun `sin sesion previa cerrada no hay aviso`() {
        assertNull(viewModel.uiState.value.aviso)
    }

    @Test
    fun `clearAviso limpia el aviso`() {
        every { sessionManager.consumirAviso() } returns MotivoCierreSesion.EXPIRADA.mensaje
        viewModel = LoginViewModel(authRepository, permisosRepository, rolRepository, sessionManager)

        viewModel.clearAviso()

        assertNull(viewModel.uiState.value.aviso)
    }

    @Test
    fun `login exitoso rearma la deteccion de expiracion`() = runTest {
        coEvery { authRepository.login(any(), any(), any()) } returns AuthResult.Success(session)

        viewModel.login("12345678", "pass123", "Profesor")
        testDispatcher.scheduler.advanceUntilIdle()

        verify { sessionManager.onSesionIniciada() }
    }

    @Test
    fun `login fallido no rearma la deteccion de expiracion`() = runTest {
        coEvery { authRepository.login(any(), any(), any()) } returns AuthResult.Error("Credenciales inválidas")

        viewModel.login("12345678", "wrongpass", "Profesor")
        testDispatcher.scheduler.advanceUntilIdle()

        verify(exactly = 0) { sessionManager.onSesionIniciada() }
    }

    // --- ROLES ---

    @Test
    fun `ROLES contiene exactamente los 8 roles del sistema`() {
        val rolesEsperados = setOf(
            "Estudiante", "Apoderado", "Profesor", "Director",
            "Asistente Administrativo", "Promotor", "Coordinador Académico", "Administrador"
        )
        assertEquals(rolesEsperados, ROLES.toSet())
        assertEquals(8, ROLES.size) // sin duplicados
    }
}
