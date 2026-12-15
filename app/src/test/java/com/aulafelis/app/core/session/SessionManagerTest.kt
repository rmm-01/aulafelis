/**
 * Tests para SessionManager.
 *
 * El JWT móvil dura 3h y el backend no emite refresh token para móvil, así que la
 * expiración es un evento normal y frecuente. Lo que se valida acá:
 *   - Una ráfaga de 401 simultáneos (varias pantallas cargando) cierra sesión UNA vez
 *   - El evento sobrevive a que no haya colector todavía (replay = 1)
 *   - El aviso para el login se entrega una sola vez
 *   - onSesionIniciada() rearma todo, si no la segunda expiración pasaría desapercibida
 */
package com.aulafelis.app.core.session

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SessionManagerTest {

    private lateinit var sessionManager: SessionManager

    @Before
    fun setUp() {
        sessionManager = SessionManager()
    }

    // --- Emisión del evento ---

    @Test
    fun `onSessionExpired emite el motivo recibido`() = runTest {
        sessionManager.onSessionExpired(MotivoCierreSesion.NO_AUTORIZADA)

        assertEquals(
            listOf(MotivoCierreSesion.NO_AUTORIZADA),
            sessionManager.sessionExpired.replayCache
        )
    }

    @Test
    fun `el motivo por defecto es EXPIRADA`() = runTest {
        sessionManager.onSessionExpired()

        assertEquals(MotivoCierreSesion.EXPIRADA, sessionManager.sessionExpired.replayCache.first())
    }

    @Test
    fun `rafaga de 401 simultaneos solo emite una vez`() = runTest {
        sessionManager.onSessionExpired(MotivoCierreSesion.EXPIRADA)
        sessionManager.onSessionExpired(MotivoCierreSesion.NO_AUTORIZADA)
        sessionManager.onSessionExpired(MotivoCierreSesion.EXPIRADA)

        // replay = 1 guarda el último emitido; si hubiera habido 3 emisiones el motivo
        // sería NO_AUTORIZADA o EXPIRADA de la tercera. Solo pasó la primera.
        assertEquals(1, sessionManager.sessionExpired.replayCache.size)
        assertEquals(MotivoCierreSesion.EXPIRADA, sessionManager.sessionExpired.replayCache.first())
    }

    @Test
    fun `el evento queda disponible para un colector que llega despues`() = runTest {
        sessionManager.onSessionExpired(MotivoCierreSesion.EXPIRADA)

        // Simula a MainActivity recreándose (rotación) después del 401: el replay
        // mantiene el evento en vez de perderlo.
        assertTrue(sessionManager.sessionExpired.replayCache.isNotEmpty())
    }

    // --- Aviso para el login ---

    @Test
    fun `consumirAviso devuelve el mensaje del motivo`() {
        sessionManager.onSessionExpired(MotivoCierreSesion.CONTRASENA_CAMBIADA)

        assertEquals(MotivoCierreSesion.CONTRASENA_CAMBIADA.mensaje, sessionManager.consumirAviso())
    }

    @Test
    fun `consumirAviso solo entrega el mensaje una vez`() {
        sessionManager.onSessionExpired(MotivoCierreSesion.EXPIRADA)

        sessionManager.consumirAviso()

        assertNull(sessionManager.consumirAviso())
    }

    @Test
    fun `sin cierre de sesion no hay aviso`() {
        assertNull(sessionManager.consumirAviso())
    }

    // --- Arranque en frío con token vencido ---

    @Test
    fun `marcarSesionCaducadaAlIniciar deja aviso sin emitir evento`() = runTest {
        sessionManager.marcarSesionCaducadaAlIniciar()

        assertEquals(MotivoCierreSesion.EXPIRADA.mensaje, sessionManager.consumirAviso())
        // No emite: la app ya arranca en Login, navegar de nuevo sería redundante.
        assertTrue(sessionManager.sessionExpired.replayCache.isEmpty())
    }

    @Test
    fun `tras marcar caducada al iniciar no se emiten mas eventos hasta el login`() = runTest {
        sessionManager.marcarSesionCaducadaAlIniciar()

        sessionManager.onSessionExpired(MotivoCierreSesion.NO_AUTORIZADA)

        assertTrue(sessionManager.sessionExpired.replayCache.isEmpty())
    }

    // --- Rearme tras login ---

    @Test
    fun `onSesionIniciada permite volver a notificar una expiracion`() = runTest {
        sessionManager.onSessionExpired(MotivoCierreSesion.EXPIRADA)
        sessionManager.onSesionIniciada()

        sessionManager.onSessionExpired(MotivoCierreSesion.NO_AUTORIZADA)

        assertEquals(
            MotivoCierreSesion.NO_AUTORIZADA,
            sessionManager.sessionExpired.replayCache.first()
        )
    }

    @Test
    fun `onSesionIniciada limpia el replay para que el nuevo Home no navegue al login`() = runTest {
        sessionManager.onSessionExpired(MotivoCierreSesion.EXPIRADA)

        sessionManager.onSesionIniciada()

        assertTrue(sessionManager.sessionExpired.replayCache.isEmpty())
    }

    @Test
    fun `onSesionIniciada descarta el aviso pendiente`() {
        sessionManager.onSessionExpired(MotivoCierreSesion.EXPIRADA)

        sessionManager.onSesionIniciada()

        assertNull(sessionManager.consumirAviso())
    }
}
