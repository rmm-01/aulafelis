package com.aulafelis.app.data.network.ktor

import com.aulafelis.app.domain.model.ViewAsIdentity
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.request.HttpRequestData
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.http.headersOf
import io.ktor.http.HttpHeaders
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.Serializable
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Verifica la request que **sale** del cliente, no la respuesta que entra.
 *
 * Es el hueco que dejaban los 722 tests previos: todos mockean las interfaces `Api`, así que un
 * header perdido o una key de idempotencia no determinista pasaban en verde. `MockEngine` deja
 * inspeccionar la `HttpRequestData` final, después de todos los plugins.
 */
class AulaFelisHttpClientTest {

    @Serializable
    private data class CuerpoDePrueba(val id: Int, val nombre: String)

    private val enviadas = mutableListOf<HttpRequestData>()

    private fun cliente(
        token: String? = "jwt-de-prueba",
        viewAs: ViewAsIdentity? = null,
    ) = run {
        val engine = MockEngine { peticion ->
            enviadas += peticion
            respond(
                content = "{}",
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())
            )
        }
        crearAulaFelisHttpClient(engine, "https://api.aulafelis.test/", { token }, { viewAs })
    }

    private val ultima get() = enviadas.last()

    // ── Autenticación ───────────────────────────────────────────────────────────────

    @Test
    fun `cada request lleva el Bearer token`() = runTest {
        cliente().get("api/sistema/salones/listar")

        assertEquals("Bearer jwt-de-prueba", ultima.headers["Authorization"])
    }

    @Test
    fun `sin token no se manda Authorization en vez de mandar Bearer null`() = runTest {
        cliente(token = null).get("api/sistema/salones/listar")

        assertNull(ultima.headers["Authorization"])
    }

    @Test
    fun `el path relativo se resuelve contra la baseUrl`() = runTest {
        cliente().get("api/sistema/salones/listar")

        assertEquals(
            "https://api.aulafelis.test/api/sistema/salones/listar",
            ultima.url.toString()
        )
    }

    // ── Ver como ────────────────────────────────────────────────────────────────────

    @Test
    fun `sin identidad ver-como no se mandan los headers X-View-As`() = runTest {
        cliente().get("api/sistema/salones/listar")

        assertNull(ultima.headers["X-View-As-Entity-Id"])
        assertNull(ultima.headers["X-View-As-Rol"])
    }

    @Test
    fun `con identidad ver-como activa se mandan entityId y rol`() = runTest {
        cliente(viewAs = ViewAsIdentity(entityId = 42, rol = "Profesor", nombreCompleto = "Ana Ruiz"))
            .get("api/sistema/salones/listar")

        assertEquals("42", ultima.headers["X-View-As-Entity-Id"])
        assertEquals("Profesor", ultima.headers["X-View-As-Rol"])
    }

    // ── Idempotencia ────────────────────────────────────────────────────────────────

    @Test
    fun `un GET no lleva key de idempotencia`() = runTest {
        cliente().get("api/sistema/salones/listar")

        assertNull(ultima.headers["X-Idempotency-Key"])
        assertNull(ultima.headers["X-Request-Id"])
    }

    @Test
    fun `un POST lleva key de idempotencia y request id`() = runTest {
        val c = cliente()
        c.post("api/sistema/salones/crear") {
            contentType(ContentType.Application.Json)
            setBody(CuerpoDePrueba(1, "5A"))
        }

        assertTrue(ultima.headers["X-Idempotency-Key"]!!.matches(Regex("[0-9a-f]{64}")))
        assertTrue(ultima.headers["X-Request-Id"]!!.isNotBlank())
    }

    @Test
    fun `el login queda excluido para no reutilizar la respuesta de una sesion anterior`() = runTest {
        cliente().post("api/auth/mobile/login") {
            contentType(ContentType.Application.Json)
            setBody(CuerpoDePrueba(1, "x"))
        }

        assertNull(ultima.headers["X-Idempotency-Key"])
    }

    @Test
    fun `dos POST identicos producen la misma key, para que un reintento no duplique`() = runTest {
        val c = cliente()
        repeat(2) {
            c.post("api/sistema/salones/crear") {
                contentType(ContentType.Application.Json)
                setBody(CuerpoDePrueba(1, "5A"))
            }
        }

        assertEquals(enviadas[0].headers["X-Idempotency-Key"], enviadas[1].headers["X-Idempotency-Key"])
    }

    @Test
    fun `un cambio en el body cambia la key`() = runTest {
        val c = cliente()
        c.post("api/sistema/salones/crear") {
            contentType(ContentType.Application.Json); setBody(CuerpoDePrueba(1, "5A"))
        }
        c.post("api/sistema/salones/crear") {
            contentType(ContentType.Application.Json); setBody(CuerpoDePrueba(1, "5B"))
        }

        assertNotEquals(enviadas[0].headers["X-Idempotency-Key"], enviadas[1].headers["X-Idempotency-Key"])
    }

    @Test
    fun `un cambio en la URL cambia la key aunque el body sea igual`() = runTest {
        val c = cliente()
        c.post("api/sistema/salones/crear") {
            contentType(ContentType.Application.Json); setBody(CuerpoDePrueba(1, "5A"))
        }
        c.post("api/sistema/cursos/crear") {
            contentType(ContentType.Application.Json); setBody(CuerpoDePrueba(1, "5A"))
        }

        assertNotEquals(enviadas[0].headers["X-Idempotency-Key"], enviadas[1].headers["X-Idempotency-Key"])
    }

    @Test
    fun `el request id es distinto en cada intento aunque la key se repita`() = runTest {
        val c = cliente()
        repeat(2) {
            c.delete("api/sistema/salones/5")
        }

        assertEquals(enviadas[0].headers["X-Idempotency-Key"], enviadas[1].headers["X-Idempotency-Key"])
        assertNotEquals(enviadas[0].headers["X-Request-Id"], enviadas[1].headers["X-Request-Id"])
    }

    // ── Estado HTTP ─────────────────────────────────────────────────────────────────

    @Test
    fun `un 403 no lanza, porque el codigo es parte del contrato`() = runTest {
        val engine = MockEngine { respond("", HttpStatusCode.Forbidden) }
        val c = crearAulaFelisHttpClient(engine, "https://x/", { "jwt" }, { null })

        assertEquals(HttpStatusCode.Forbidden, c.get("api/lo-que-sea").status)
    }
}
