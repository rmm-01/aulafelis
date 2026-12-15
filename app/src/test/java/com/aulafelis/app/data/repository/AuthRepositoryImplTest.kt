/**
 * Tests para AuthRepositoryImpl.
 *
 * Cubre el ciclo completo de autenticación:
 *   - login: éxito guarda token + refreshToken + suscribe FCM topic
 *   - login: errores HTTP 401/403 retornan mensajes específicos (no genéricos)
 *   - login: exception de red retorna AuthResult.Error sin crashear
 *   - logout: SIEMPRE limpia storage aunque la API falle (INV-AUTH08)
 *   - cargarPermisos: retorna lista de vistas permitidas para filtrar menú
 *   - getSession: construye UserSession desde TokenStorage
 *
 * INV-AUTH08: logout local es obligatorio incluso si el servidor no responde.
 * El token revocado en servidor es "nice to have", no bloqueante.
 */
package com.aulafelis.app.data.repository

import com.aulafelis.app.core.push.SuscripcionPush
import com.aulafelis.app.core.session.TokenStorage
import com.aulafelis.app.data.network.api.AuthApi
import com.aulafelis.app.data.network.dto.auth.CapabilityAuthDto
import com.aulafelis.app.data.network.dto.auth.LoginResponseDto
import com.aulafelis.app.data.network.dto.common.ApiResponse
import kotlinx.serialization.json.JsonElement
import com.aulafelis.app.domain.model.AuthResult
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import com.aulafelis.app.data.network.RespuestaApi

class AuthRepositoryImplTest {

    private lateinit var authApi: AuthApi
    private lateinit var tokenStorage: TokenStorage
    private lateinit var fcmTopicManager: SuscripcionPush
    private lateinit var chatHubManager: com.aulafelis.app.core.mensajeria.CanalChat
    private lateinit var datosLocales: com.aulafelis.app.data.repository.DatosLocales
    private lateinit var repo: AuthRepositoryImpl

    private val loginData = LoginResponseDto(
        success = true,
        token = "token-abc",
        refreshToken = "refresh-xyz",
        rol = "Profesor",
        nombreCompleto = "Juan Pérez",
        entityId = 5,
        sedeId = 1
    )

    @Before
    fun setUp() {
        authApi = mockk()
        tokenStorage = mockk(relaxed = true)
        fcmTopicManager = mockk(relaxed = true)
        chatHubManager = mockk(relaxed = true)
        datosLocales = mockk(relaxed = true)
        repo = AuthRepositoryImpl(authApi, tokenStorage, fcmTopicManager, chatHubManager, datosLocales)
    }

    // --- login ---

    @Test
    fun `login exitoso guarda token y retorna Success`() = runTest {
        coEvery { authApi.login(any()) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = loginData))

        val result = repo.login("12345678", "pass123", "Profesor")

        assertTrue(result is AuthResult.Success)
        val session = (result as AuthResult.Success).session
        assertEquals("token-abc", session.token)
        assertEquals("Profesor", session.rol)
        assertEquals("Juan Pérez", session.nombreCompleto)
        coVerify { tokenStorage.saveToken("token-abc") }
        coVerify { tokenStorage.saveRefreshToken("refresh-xyz") }
    }

    @Test
    fun `login exitoso suscribe a topic FCM`() = runTest {
        coEvery { authApi.login(any()) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = loginData))

        repo.login("12345678", "pass123", "Profesor")

        coVerify { fcmTopicManager.suscribir("Profesor", "12345678") }
    }

    @Test
    fun `login 401 retorna Error con mensaje credenciales invalidas`() = runTest {
        coEvery { authApi.login(any()) } returns
            RespuestaApi.error(401)

        val result = repo.login("00000000", "wrong", "Profesor")

        assertTrue(result is AuthResult.Error)
        assertEquals("Credenciales inválidas", (result as AuthResult.Error).mensaje)
    }

    @Test
    fun `login 401 con detail del backend muestra ese mensaje`() = runTest {
        coEvery { authApi.login(any()) } returns
            RespuestaApi.error(401, """{"title":"Unauthorized","detail":"Usuario inactivo. Contacte al administrador."}""")

        val result = repo.login("00000000", "x", "Profesor")

        assertEquals("Usuario inactivo. Contacte al administrador.", (result as AuthResult.Error).mensaje)
    }

    @Test
    fun `login 403 retorna Error sin acceso para este rol`() = runTest {
        coEvery { authApi.login(any()) } returns
            RespuestaApi.error(403)

        val result = repo.login("12345678", "pass", "Director")

        assertTrue(result is AuthResult.Error)
        assertEquals("Sin acceso para este rol", (result as AuthResult.Error).mensaje)
    }

    @Test
    fun `login exception de red retorna Error sin conexion`() = runTest {
        coEvery { authApi.login(any()) } throws Exception("timeout")

        val result = repo.login("12345678", "pass", "Profesor")

        assertTrue(result is AuthResult.Error)
        assertTrue((result as AuthResult.Error).mensaje.startsWith("Sin conexión"))
    }

    @Test
    fun `login success false retorna Error`() = runTest {
        val failData = loginData.copy(success = false)
        coEvery { authApi.login(any()) } returns
            RespuestaApi.exito(ApiResponse(success = false, data = failData, message = "Usuario no encontrado"))

        val result = repo.login("12345678", "pass", "Profesor")

        assertTrue(result is AuthResult.Error)
    }

    // --- logout ---

    @Test
    fun `logout llama API, desuscribe FCM y limpia storage`() = runTest {
        every { tokenStorage.getRol() } returns "Profesor"
        every { tokenStorage.getDni() } returns "12345678"
        coEvery { authApi.logout() } returns RespuestaApi.exito(Unit)

        val result = repo.logout()

        assertTrue(result.isSuccess)
        coVerify { authApi.logout() }
        coVerify { fcmTopicManager.desuscribir("Profesor", "12345678") }
        coVerify { tokenStorage.clear() }
    }

    @Test
    fun `logout con API error igual limpia storage y retorna success`() = runTest {
        every { tokenStorage.getRol() } returns "Profesor"
        every { tokenStorage.getDni() } returns "12345678"
        coEvery { authApi.logout() } throws Exception("network error")

        val result = repo.logout()

        assertTrue(result.isSuccess)
        coVerify { tokenStorage.clear() }
    }

    // --- cargarPermisos ---

    @Test
    fun `cargarPermisos retorna lista de capabilities`() = runTest {
        val capabilities = listOf(
            CapabilityAuthDto(codigo = "PROFESOR_CURSOS"),
            CapabilityAuthDto(codigo = "PROFESOR_ASISTENCIA")
        )
        coEvery { authApi.getCapabilities() } returns
            RespuestaApi.exito(ApiResponse(success = true, data = capabilities))

        val result = repo.cargarPermisos()

        assertTrue(result.isSuccess)
        assertEquals(2, result.getOrNull()?.size)
        assertTrue(result.getOrNull()!!.contains("PROFESOR_CURSOS"))
    }

    @Test
    fun `cargarPermisos error API retorna failure`() = runTest {
        coEvery { authApi.getCapabilities() } returns
            RespuestaApi.error(500)

        val result = repo.cargarPermisos()

        assertTrue(result.isFailure)
    }

    // --- cambiarContrasena ---

    @Test
    fun `cambiarContrasena exitoso retorna mensaje del backend`() = runTest {
        coEvery { authApi.cambiarContrasena(any()) } returns
            RespuestaApi.exito(ApiResponse<JsonElement>(success = true, message = "Contraseña actualizada correctamente"))

        val result = repo.cambiarContrasena("actual", "nueva123")

        assertTrue(result.isSuccess)
        assertEquals("Contraseña actualizada correctamente", result.getOrNull())
    }

    @Test
    fun `cambiarContrasena 401 parsea campo mensaje del error body`() = runTest {
        coEvery { authApi.cambiarContrasena(any()) } returns
            RespuestaApi.error(401, """{"mensaje":"Usuario no identificado"}""")

        val result = repo.cambiarContrasena("actual", "nueva123")

        assertTrue(result.isFailure)
        assertEquals("Usuario no identificado", result.exceptionOrNull()?.message)
    }

    @Test
    fun `cambiarContrasena 400 parsea campo detail del error body como fallback`() = runTest {
        coEvery { authApi.cambiarContrasena(any()) } returns
            RespuestaApi.error(400, """{"detail":"La contraseña actual es incorrecta"}""")

        val result = repo.cambiarContrasena("mala", "nueva123")

        assertTrue(result.isFailure)
        assertEquals("La contraseña actual es incorrecta", result.exceptionOrNull()?.message)
    }

    @Test
    fun `cambiarContrasena error sin body retorna mensaje generico`() = runTest {
        coEvery { authApi.cambiarContrasena(any()) } returns
            RespuestaApi.error(500)

        val result = repo.cambiarContrasena("actual", "nueva123")

        assertTrue(result.isFailure)
        assertEquals("Error al cambiar contraseña", result.exceptionOrNull()?.message)
    }

    // --- getSession / isLoggedIn ---

    @Test
    fun `getSession retorna null si no hay sesion activa`() {
        every { tokenStorage.isLoggedIn() } returns false

        assertNull(repo.getSession())
    }

    @Test
    fun `getSession retorna UserSession con datos del storage`() {
        every { tokenStorage.isLoggedIn() } returns true
        every { tokenStorage.getTokenSync() } returns "token-abc"
        every { tokenStorage.getRol() } returns "Director"
        every { tokenStorage.getNombre() } returns "Maria Otilia"
        every { tokenStorage.getEntityId() } returns 1
        every { tokenStorage.getSedeId() } returns 1

        val session = repo.getSession()

        assertNotNull(session)
        assertEquals("Director", session?.rol)
        assertEquals("Maria Otilia", session?.nombreCompleto)
    }

    @Test
    fun `isLoggedIn delega a tokenStorage`() {
        every { tokenStorage.isLoggedIn() } returns true
        assertTrue(repo.isLoggedIn())

        every { tokenStorage.isLoggedIn() } returns false
        assertTrue(!repo.isLoggedIn())
    }

    @Test
    fun `logout borra los datos guardados en el telefono`() = runTest {
        repo.logout()
        io.mockk.coVerify { datosLocales.borrarTodo() }
    }
}
