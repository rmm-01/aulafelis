package com.aulafelis.app.core.session

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Cubre la decodificación del payload del JWT, que al pasar a `commonMain` cambió de
 * `android.util.Base64` + `org.json` a `kotlin.io.encoding.Base64` + kotlinx.serialization.
 *
 * Merece tests propios porque **su fallo sería mudo**: `duracionMs` devolviendo null no rompe nada
 * visible, solo apaga la detección proactiva de sesión expirada. La app seguiría funcionando hasta
 * que el backend empezara a responder 401 en todas las pantallas, que es justo lo que este código
 * existe para evitar.
 *
 * Antes no podía testearse en JVM: `android.util.Base64` es una API del framework y con
 * `isReturnDefaultValues` habría devuelto null sin ejecutar nada.
 */
class JwtUtilsTest {

    /** Firma y cabecera son irrelevantes: `payload()` solo parte por puntos y coge el segmento 1. */
    private fun jwt(payloadB64: String) = "cabecera.$payloadB64.firma"

    @Test
    fun `duracion es exp menos iat en milisegundos`() {
        // {"exp":1700003600,"iat":1700000000} → una hora
        val token = jwt("eyJleHAiOjE3MDAwMDM2MDAsImlhdCI6MTcwMDAwMDAwMH0")
        assertEquals(3_600_000L, JwtUtils.duracionMs(token))
    }

    @Test
    fun `payload con strings, arrays y objetos anidados no impide leer exp e iat`() {
        // {"sub":"12345678","exp":...,"iat":...,"roles":["Profesor"],"meta":{"a":1}} → tres horas,
        // que es la duración real del token móvil.
        val token = jwt(
            "eyJzdWIiOiIxMjM0NTY3OCIsImV4cCI6MTcwMDAxMDgwMCwiaWF0IjoxNzAwMDAwMDAwLCJyb2xlcyI6" +
                "WyJQcm9mZXNvciJdLCJtZXRhIjp7ImEiOjF9fQ"
        )
        assertEquals(10_800_000L, JwtUtils.duracionMs(token))
    }

    @Test
    fun `acepta el segmento con padding aunque el estandar no lo lleve`() {
        val token = jwt("eyJleHAiOjE3MDAwMDM2MDAsImlhdCI6MTcwMDAwMDAwMH0=")
        assertEquals(3_600_000L, JwtUtils.duracionMs(token))
    }

    @Test
    fun `exp anterior a iat devuelve null`() {
        val token = jwt("eyJleHAiOjE3MDAwMDAwMDAsImlhdCI6MTcwMDAwMzYwMH0")
        assertNull(JwtUtils.duracionMs(token))
    }

    @Test
    fun `payload sin exp devuelve null`() {
        val token = jwt("eyJpYXQiOjE3MDAwMDAwMDB9")
        assertNull(JwtUtils.duracionMs(token))
    }

    @Test
    fun `token sin los tres segmentos devuelve null`() {
        assertNull(JwtUtils.duracionMs("solo-un-segmento"))
    }

    @Test
    fun `token con payload que no es base64 valido devuelve null`() {
        assertNull(JwtUtils.duracionMs(jwt("no-es-base64-!!!")))
    }

    @Test
    fun `token vacio devuelve null`() {
        assertNull(JwtUtils.duracionMs(""))
    }
}
