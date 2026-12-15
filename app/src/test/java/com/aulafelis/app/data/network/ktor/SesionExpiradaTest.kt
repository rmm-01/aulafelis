/**
 * Tests del plugin `SesionExpirada`, el que decide qué hacer con un 401.
 *
 * Son los 12 tests que tenía `TokenAuthenticator` —el `okhttp3.Authenticator` al que reemplaza—,
 * portados a `MockEngine`, más dos del camino de refresh que antes no se podía ejercitar sin
 * montar un OkHttp de verdad. Al vivir el plugin en `commonMain`, esto cubre ahora las dos
 * plataformas.
 *
 * Contexto: `POST /api/auth/mobile/login` NO devuelve refreshToken (el backend lo documenta), así
 * que `getRefreshTokenSync()` es siempre null y el JWT de 3h simplemente caduca. Antes ese camino
 * devolvía null en silencio y la app quedaba zombie: todas las pantallas en 401 y nunca se
 * navegaba al login.
 */
package com.aulafelis.app.data.network.ktor

import com.aulafelis.app.core.session.MotivoCierreSesion
import com.aulafelis.app.core.session.SessionManager
import com.aulafelis.app.core.session.TokenStorage
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class SesionExpiradaTest {

    private lateinit var tokenStorage: TokenStorage
    private lateinit var sessionManager: SessionManager
    private val peticiones = mutableListOf<HttpRequestData>()

    @Before
    fun setUp() {
        tokenStorage = mockk(relaxed = true)
        sessionManager = mockk(relaxed = true)
        peticiones.clear()
        every { tokenStorage.getTokenSync() } returns TOKEN_VIEJO
    }

    /**
     * Un cliente cuyo engine responde 401 siempre, salvo que [segundaOk] pida que la segunda
     * llamada —el reintento tras refrescar— salga bien.
     */
    private fun cliente(
        cuerpo401: String = "",
        segundaOk: Boolean = false,
        refrescar: suspend (String) -> String? = { null },
    ): HttpClient {
        val engine = MockEngine { peticion ->
            peticiones += peticion
            if (segundaOk && peticiones.size > 1) {
                respond("{}", HttpStatusCode.OK, cabecerasJson)
            } else {
                respond(cuerpo401, HttpStatusCode.Unauthorized, cabecerasJson)
            }
        }
        return crearAulaFelisHttpClient(
            engine = engine,
            baseUrl = "https://api.aulafelis.test/",
            tokenActual = { tokenStorage.getTokenSync() },
            identidadSuplantada = { null },
            manejoSesion = ManejoSesion(tokenStorage, sessionManager, refrescar),
        )
    }

    private fun problemDetails(errorCode: String) = """
        {"type":"https://aulafelis.test/errors/unauthorized","title":"No autorizado","status":401,
         "detail":"No se pudo identificar al usuario","errorCode":"$errorCode"}
    """.trimIndent()

    // --- Sin refresh token: el caso real en móvil ---

    @Test
    fun `sin refreshToken cierra sesion en vez de propagar el 401 en silencio`() = runTest {
        every { tokenStorage.getRefreshTokenSync() } returns null
        every { tokenStorage.tokenExpirado(any()) } returns true

        cliente().get("api/sistema/salones/listar")

        verify { sessionManager.onSessionExpired(MotivoCierreSesion.EXPIRADA) }
    }

    @Test
    fun `token vencido reporta motivo EXPIRADA`() = runTest {
        every { tokenStorage.getRefreshTokenSync() } returns null
        every { tokenStorage.tokenExpirado(any()) } returns true

        cliente().get("api/cursos")

        verify { sessionManager.onSessionExpired(MotivoCierreSesion.EXPIRADA) }
    }

    @Test
    fun `token vigente pero rechazado reporta motivo NO_AUTORIZADA`() = runTest {
        every { tokenStorage.getRefreshTokenSync() } returns null
        every { tokenStorage.tokenExpirado(any()) } returns false

        cliente().get("api/cursos")

        verify { sessionManager.onSessionExpired(MotivoCierreSesion.NO_AUTORIZADA) }
    }

    /** El cuerpo del 401 tiene que seguir llegando entero a quien hizo la llamada. */
    @Test
    fun `leer el errorCode no deja el cuerpo vacio para el llamador`() = runTest {
        every { tokenStorage.getRefreshTokenSync() } returns null
        val cuerpo = problemDetails("AUTH_TOKEN_EXPIRED")

        val respuesta: HttpResponse = cliente(cuerpo401 = cuerpo).get("api/cursos")

        assertEquals(cuerpo, respuesta.bodyAsText())
    }

    // --- Rutas públicas: el 401 es del formulario, no de la sesión ---

    @Test
    fun `401 en login no cierra sesion`() = runTest {
        cliente().get("api/auth/mobile/login")

        verify(exactly = 0) { sessionManager.onSessionExpired(any()) }
    }

    @Test
    fun `401 en recuperar contrasena no cierra sesion`() = runTest {
        cliente().get("api/auth/recuperar/verificar-otp")

        verify(exactly = 0) { sessionManager.onSessionExpired(any()) }
    }

    @Test
    fun `401 en refresh no cierra sesion por si mismo`() = runTest {
        cliente().get("api/auth/refresh")

        verify(exactly = 0) { sessionManager.onSessionExpired(any()) }
    }

    // --- 401 que no son de sesión (el backend usa 401 donde correspondería 403) ---

    @Test
    fun `401 AUTH_USER_NOT_IDENTIFIED no cierra sesion`() = runTest {
        // Caso real: con un Director, GET /api/conversaciones/listar responde 401 mientras el
        // mismo token da 200 en capabilities, perfil y conversaciones/destinatarios.
        cliente(cuerpo401 = problemDetails("AUTH_USER_NOT_IDENTIFIED"))
            .get("api/conversaciones/listar")

        verify(exactly = 0) { sessionManager.onSessionExpired(any()) }
    }

    @Test
    fun `401 AUTH_PROFESOR_NOT_IDENTIFIED no cierra sesion`() = runTest {
        cliente(cuerpo401 = problemDetails("AUTH_PROFESOR_NOT_IDENTIFIED"))
            .get("api/profesor/salones")

        verify(exactly = 0) { sessionManager.onSessionExpired(any()) }
    }

    @Test
    fun `401 AUTH_TOKEN_EXPIRED si cierra sesion`() = runTest {
        every { tokenStorage.getRefreshTokenSync() } returns null
        every { tokenStorage.tokenExpirado(any()) } returns true

        cliente(cuerpo401 = problemDetails("AUTH_TOKEN_EXPIRED")).get("api/cursos")

        verify { sessionManager.onSessionExpired(MotivoCierreSesion.EXPIRADA) }
    }

    @Test
    fun `401 sin cuerpo cierra sesion, que es lo que manda el middleware JWT`() = runTest {
        every { tokenStorage.getRefreshTokenSync() } returns null
        every { tokenStorage.tokenExpirado(any()) } returns false

        cliente().get("api/cursos")

        verify { sessionManager.onSessionExpired(MotivoCierreSesion.NO_AUTORIZADA) }
    }

    @Test
    fun `un cuerpo que no es JSON no impide cerrar sesion`() = runTest {
        every { tokenStorage.getRefreshTokenSync() } returns null
        every { tokenStorage.tokenExpirado(any()) } returns false

        cliente(cuerpo401 = "<html>502</html>").get("api/cursos")

        verify { sessionManager.onSessionExpired(MotivoCierreSesion.NO_AUTORIZADA) }
    }

    // --- Anti-loop ---

    @Test
    fun `request ya reintentada cierra sesion sin volver a refrescar`() = runTest {
        every { tokenStorage.tokenExpirado(any()) } returns true

        cliente().get("api/sistema/salones/listar") {
            header("X-Retry-After-Refresh", "true")
        }

        verify { sessionManager.onSessionExpired(MotivoCierreSesion.EXPIRADA) }
        verify(exactly = 0) { tokenStorage.getRefreshTokenSync() }
    }

    // --- Refresh (hoy inalcanzable en móvil, pero el mecanismo existe) ---

    @Test
    fun `con refreshToken reintenta con el token nuevo y no cierra sesion`() = runTest {
        every { tokenStorage.getRefreshTokenSync() } returns "refresh-123"

        cliente(segundaOk = true, refrescar = { TOKEN_NUEVO }).get("api/cursos")

        assertEquals(2, peticiones.size)
        assertEquals("Bearer $TOKEN_NUEVO", peticiones[1].headers[HttpHeaders.Authorization])
        assertEquals("true", peticiones[1].headers["X-Retry-After-Refresh"])
        verify(exactly = 0) { sessionManager.onSessionExpired(any()) }
    }

    @Test
    fun `si el refresh falla cierra sesion`() = runTest {
        every { tokenStorage.getRefreshTokenSync() } returns "refresh-123"
        every { tokenStorage.tokenExpirado(any()) } returns true

        cliente(refrescar = { null }).get("api/cursos")

        assertEquals(1, peticiones.size)
        verify { sessionManager.onSessionExpired(MotivoCierreSesion.EXPIRADA) }
    }

    private companion object {
        const val TOKEN_VIEJO = "jwt-viejo"
        const val TOKEN_NUEVO = "jwt-nuevo"
        val cabecerasJson =
            headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())
    }
}
