/**
 * Tests del formato de cable de SignalR.
 *
 * Es la parte del hub que se puede probar sin abrir un socket, y donde de verdad viven los bugs:
 * el separador `0x1E`, el reensamblado de mensajes partidos entre frames y la interpretación de
 * los `type` del protocolo. El handshake completo y la reconexión se validan en dispositivo,
 * igual que se validaban con la librería Java.
 */
package com.aulafelis.app.core.mensajeria

import com.aulafelis.app.data.network.serialization.AulaFelisJson
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProtocoloSignalRTest {

    private val sep = SEPARADOR_SIGNALR

    // --- Lo que se envía ---

    @Test
    fun `el handshake declara protocolo json version 1 y termina en el separador`() {
        val handshake = mensajeHandshake()

        assertTrue("debe terminar en 0x1E", handshake.endsWith(sep))
        val objeto = AulaFelisJson.parseToJsonElement(handshake.dropLast(1)).jsonObject
        assertEquals("json", objeto["protocol"]?.jsonPrimitive?.content)
        assertEquals("1", objeto["version"]?.jsonPrimitive?.content)
    }

    @Test
    fun `una invocacion lleva type 1, el metodo y sus argumentos`() {
        val texto = invocacion("JoinConversacion", 42)

        assertTrue(texto.endsWith(sep))
        val objeto = AulaFelisJson.parseToJsonElement(texto.dropLast(1)).jsonObject
        assertEquals("1", objeto["type"]?.jsonPrimitive?.content)
        assertEquals("JoinConversacion", objeto["target"]?.jsonPrimitive?.content)
        assertEquals("[42]", objeto["arguments"].toString())
    }

    @Test
    fun `el ping es type 6 y tambien va separado`() {
        assertTrue(PING_SIGNALR.endsWith(sep))
        val objeto = AulaFelisJson.parseToJsonElement(PING_SIGNALR.dropLast(1)).jsonObject
        assertEquals("6", objeto["type"]?.jsonPrimitive?.content)
    }

    // --- El troceado, que es donde un frame no equivale a un mensaje ---

    @Test
    fun `sin separador no hay ningun mensaje completo y todo queda de resto`() {
        val (completos, resto) = dividirFrames("""{"type":6""")

        assertTrue(completos.isEmpty())
        assertEquals("""{"type":6""", resto)
    }

    @Test
    fun `un mensaje completo no deja resto`() {
        val (completos, resto) = dividirFrames("""{"type":6}$sep""")

        assertEquals(listOf("""{"type":6}"""), completos)
        assertEquals("", resto)
    }

    @Test
    fun `varios mensajes en el mismo frame salen todos`() {
        val (completos, resto) = dividirFrames("""{"type":6}$sep{"type":7}$sep""")

        assertEquals(listOf("""{"type":6}""", """{"type":7}"""), completos)
        assertEquals("", resto)
    }

    @Test
    fun `un mensaje partido deja la mitad como resto`() {
        val (completos, resto) = dividirFrames("""{"type":6}$sep{"type":1,"tar""")

        assertEquals(listOf("""{"type":6}"""), completos)
        assertEquals("""{"type":1,"tar""", resto)
    }

    @Test
    fun `el resto concatenado con el frame siguiente reconstruye el mensaje`() {
        val (_, resto) = dividirFrames("""{"type":1,"tar""")
        val (completos, restoFinal) = dividirFrames(resto + """get":"X","arguments":[]}$sep""")

        assertEquals(listOf("""{"type":1,"target":"X","arguments":[]}"""), completos)
        assertEquals("", restoFinal)
    }

    // --- La interpretación ---

    @Test
    fun `un objeto vacio es el handshake aceptado`() {
        assertEquals(MensajeHub.HandshakeOk, interpretarMensaje("{}", AulaFelisJson))
    }

    @Test
    fun `un objeto con error y sin type es el handshake rechazado`() {
        val mensaje = interpretarMensaje("""{"error":"protocolo no soportado"}""", AulaFelisJson)

        assertEquals(MensajeHub.HandshakeError("protocolo no soportado"), mensaje)
    }

    @Test
    fun `type 1 se lee como invocacion con su metodo y sus argumentos`() {
        val json = """{"type":1,"target":"NuevoMensaje","arguments":[{"id":7}]}"""

        val mensaje = interpretarMensaje(json, AulaFelisJson)

        assertTrue(mensaje is MensajeHub.Invocacion)
        mensaje as MensajeHub.Invocacion
        assertEquals("NuevoMensaje", mensaje.metodo)
        assertEquals(1, mensaje.argumentos.size)
        assertEquals("7", mensaje.argumentos.first().jsonObject["id"]?.jsonPrimitive?.content)
    }

    @Test
    fun `una invocacion sin target se ignora en vez de romper`() {
        assertEquals(
            MensajeHub.Ignorado,
            interpretarMensaje("""{"type":1,"arguments":[]}""", AulaFelisJson),
        )
    }

    @Test
    fun `type 6 es ping`() {
        assertEquals(MensajeHub.Ping, interpretarMensaje("""{"type":6}""", AulaFelisJson))
    }

    @Test
    fun `type 7 sin error es un cierre limpio`() {
        val mensaje = interpretarMensaje("""{"type":7}""", AulaFelisJson)

        assertTrue(mensaje is MensajeHub.Cierre)
        assertNull((mensaje as MensajeHub.Cierre).error)
    }

    @Test
    fun `type 7 con error dice por que`() {
        val mensaje = interpretarMensaje("""{"type":7,"error":"token invalido"}""", AulaFelisJson)

        assertEquals(MensajeHub.Cierre("token invalido"), mensaje)
    }

    @Test
    fun `un type que no se maneja se ignora`() {
        // 3 es completion: llega si alguna vez se usa `invoke` en vez de `send`.
        assertEquals(
            MensajeHub.Ignorado,
            interpretarMensaje("""{"type":3,"invocationId":"1"}""", AulaFelisJson),
        )
    }

    @Test
    fun `un mensaje que no es JSON se ignora sin lanzar`() {
        assertEquals(MensajeHub.Ignorado, interpretarMensaje("<html>502</html>", AulaFelisJson))
    }

    // --- Las URLs de cada transporte ---

    @Test
    fun `la url del websocket pasa de https a wss y lleva el connectionToken`() {
        val url = urlWebSocket("https://api.aulafelis.test/", "chathub", "abc123")

        assertEquals("wss://api.aulafelis.test/chathub?id=abc123", url)
    }

    @Test
    fun `en local, http pasa a ws`() {
        val url = urlWebSocket("http://127.0.0.1:5090", "chathub", "abc123")

        assertEquals("ws://127.0.0.1:5090/chathub?id=abc123", url)
    }

    @Test
    fun `la url de long polling se queda en http`() {
        val url = urlLongPolling("https://api.aulafelis.test/", "chathub", "abc123")

        assertEquals("https://api.aulafelis.test/chathub?id=abc123", url)
    }
}
