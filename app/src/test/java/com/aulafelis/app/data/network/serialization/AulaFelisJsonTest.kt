package com.aulafelis.app.data.network.serialization

import com.aulafelis.app.data.network.dto.usuarios.UsuarioListItemDto
import com.aulafelis.app.data.network.dto.usuarios.UsuariosStatsDto
import kotlinx.serialization.MissingFieldException
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Fija el comportamiento de [AulaFelisJson] frente a las rarezas reales del backend, y documenta
 * dónde diverge de Gson.
 *
 * Se usan DTOs de producción, no dobles de test: lo que interesa es que estos DTOs concretos
 * sobrevivan al cambio de librería, no que kotlinx funcione en abstracto.
 */
class AulaFelisJsonTest {


    // ── Compatibilidad con lo que Gson ya toleraba ──────────────────────────────────

    @Test
    fun `un campo desconocido del backend no rompe la deserializacion`() {
        val json = """{"id":1,"dNI":"00123456","nombreCompleto":"Ana","correo":null,
            "rol":"Estudiante","estado":true,"campoQueElBackendAgregoAyer":"x"}"""

        val dto = AulaFelisJson.decodeFromString<UsuarioListItemDto>(json)

        assertEquals(1, dto.id)
        assertEquals("Ana", dto.nombreCompleto)
    }

    @Test
    fun `null en una propiedad no nulable con default cae al default`() {
        // El backend manda null en los contadores cuando no hay datos.
        val json = """{"totalUsuarios":null,"totalDirectores":5}"""

        val dto = AulaFelisJson.decodeFromString<UsuariosStatsDto>(json)

        assertEquals(0, dto.total)
        assertEquals(5, dto.directores)
    }

    @Test
    fun `al serializar no se escriben los campos nulos, igual que Gson`() {
        val dto = UsuarioListItemDto(
            id = 1, dni = "00123456", nombreCompleto = "Ana", correo = null,
            rol = "Estudiante", estado = true
        )

        val json = AulaFelisJson.encodeToString(dto)

        assertFalse("no debe escribir 'correo': null", json.contains("\"correo\""))
        assertFalse("no debe escribir 'telefono': null", json.contains("\"telefono\""))
        assertTrue(json.contains("\"nombreCompleto\":\"Ana\""))
    }

    // ── Las tres grafías del DNI (equivalente a `alternate` de Gson) ────────────────

    @Test
    fun `el DNI se lee llegue como dNI, DNI o dni`() {
        val base = """"id":1,"nombreCompleto":"Ana","correo":null,"rol":"Estudiante","estado":true"""

        listOf("dNI", "DNI", "dni").forEach { grafia ->
            val dto = AulaFelisJson.decodeFromString<UsuarioListItemDto>(
                """{$base,"$grafia":"00123456"}"""
            )
            assertEquals("falló con la grafía '$grafia'", "00123456", dto.dni)
        }
    }

    @Test
    fun `el nombre del salon se lee llegue como salonNombre o salon`() {
        val base = """"id":1,"dNI":"1","nombreCompleto":"Ana","correo":null,"rol":"Estudiante","estado":true"""

        listOf("salonNombre", "salon").forEach { grafia ->
            val dto = AulaFelisJson.decodeFromString<UsuarioListItemDto>(
                """{$base,"$grafia":"5A"}"""
            )
            assertEquals("falló con la grafía '$grafia'", "5A", dto.salon)
        }
    }

    @Test
    fun `al serializar el DNI sale con la grafia primaria dNI`() {
        val dto = UsuarioListItemDto(
            id = 1, dni = "00123456", nombreCompleto = "Ana", correo = null,
            rol = "Estudiante", estado = true
        )

        assertTrue(AulaFelisJson.encodeToString(dto).contains("\"dNI\":\"00123456\""))
    }

    // ── Divergencia deliberada con Gson ─────────────────────────────────────────────

    @Test
    fun `si falta una propiedad no nulable sin default, kotlinx lanza donde Gson callaba`() {
        // 'nombreCompleto' es String no nulable y sin default (hay 591 propiedades así).
        val json = """{"id":1,"dNI":"00123456","correo":null,"rol":"Estudiante","estado":true}"""

        // Gson construía el objeto igual, dejando un null dentro de un String no nulable, y el
        // fallo aparecía después y lejos de la causa. Aquí falla en el borde de red, atribuible.
        // (La contraparte con Gson se comprobaba aquí mismo hasta que se retiró la dependencia.)
        assertThrows(MissingFieldException::class.java) {
            AulaFelisJson.decodeFromString<UsuarioListItemDto>(json)
        }
    }

    @Test
    fun `JSON malformado falla en vez de adivinar`() {
        // isLenient = false: aceptar esto escondería errores reales del backend.
        val json = """{id:1, nombreCompleto:Ana}"""

        assertThrows(Exception::class.java) {
            AulaFelisJson.decodeFromString<UsuarioListItemDto>(json)
        }
    }

    @Test
    fun `la configuracion es la esperada`() {
        val config: Json = AulaFelisJson
        assertTrue(config.configuration.ignoreUnknownKeys)
        assertTrue(config.configuration.coerceInputValues)
        assertFalse(config.configuration.explicitNulls)
        assertFalse("isLenient debe quedarse en false", config.configuration.isLenient)
    }
}
