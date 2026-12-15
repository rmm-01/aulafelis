package com.aulafelis.app.data.network.ktor

import io.ktor.client.plugins.api.createClientPlugin
import io.ktor.client.plugins.HttpSend
import io.ktor.client.plugins.plugin
import io.ktor.http.HttpMethod
import io.ktor.http.URLBuilder
import io.ktor.http.content.ByteArrayContent
import io.ktor.http.content.OutgoingContent
import io.ktor.http.content.TextContent
import com.aulafelis.app.core.util.sha256
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/** Métodos que el backend cachea por `X-Idempotency-Key` durante 24h. */
private val METODOS_MUTANTES = setOf(
    HttpMethod.Post, HttpMethod.Put, HttpMethod.Delete, HttpMethod.Patch
)

/**
 * Rutas excluidas: la sesión no debe reutilizar la respuesta cacheada de un login o un logout
 * anterior. Coinciden exactamente con las del `IdempotencyInterceptor` de OkHttp.
 */
private val RUTAS_EXCLUIDAS = setOf(
    "/api/auth/mobile/login", "/api/auth/refresh", "/api/auth/logout"
)

private const val HEADER_IDEMPOTENCIA = "X-Idempotency-Key"
private const val HEADER_REQUEST_ID = "X-Request-Id"

/**
 * Ruta con barra inicial, como la daba `HttpUrl.encodedPath` de OkHttp.
 *
 * Ktor 3 quitó `URLBuilder.encodedPath` y solo expone los segmentos, que además incluyen un ""
 * inicial (y otro final si la URL termina en `/`). Reconstruirla aquí evita que la lista de rutas
 * excluidas dependa de ese detalle.
 */
internal fun URLBuilder.rutaCodificada(): String =
    pathSegments.filter { it.isNotEmpty() }.joinToString(prefix = "/", separator = "/")

/**
 * Equivalente en Ktor de `IdempotencyInterceptor`.
 *
 * La key es **determinista** (SHA-256 de `método:URL:hash del body`) para que un reintento —por
 * timeout o tras renovar el token— mande la misma key y el backend devuelva la respuesta cacheada
 * en vez de duplicar la mutación. El `X-Request-Id`, en cambio, es aleatorio por intento: sirve
 * para trazar, no para deduplicar.
 *
 * ### Por qué se engancha en [HttpSend] y no en `onRequest`
 *
 * `onRequest` corre **antes** de que ContentNegotiation serialice el body: ahí `body` todavía es
 * el DTO de Kotlin, y hashear su `toString()` daría una key que depende de la implementación de
 * `equals`/`hashCode` de data classes anidadas. En [HttpSend] el body ya es un [OutgoingContent]
 * con los bytes finales — los mismos que viajan por el cable, que es lo que el backend compara.
 */
@OptIn(ExperimentalUuidApi::class)
val Idempotencia = createClientPlugin("Idempotencia") {
    client.plugin(HttpSend).intercept { request ->
        val ruta = request.url.rutaCodificada()
        if (request.method in METODOS_MUTANTES && ruta !in RUTAS_EXCLUIDAS) {
            if (!request.headers.contains(HEADER_IDEMPOTENCIA)) {
                request.headers[HEADER_IDEMPOTENCIA] = keyDeterminista(request.method, request.url.buildString(), request.body)
            }
            request.headers[HEADER_REQUEST_ID] = Uuid.random().toString()
        }
        execute(request)
    }
}

private fun keyDeterminista(metodo: HttpMethod, url: String, body: Any?): String =
    "${metodo.value}:$url:${hashDelBody(body)}".sha256Hex()

/**
 * Los cuerpos JSON llegan como [TextContent] y los binarios como [ByteArrayContent]; ambos se
 * hashean. Un multipart o un stream se dejan sin hashear a propósito: leerlos aquí consumiría el
 * origen (o cargaría un archivo entero en memoria) y su boundary ya es aleatorio, así que el hash
 * no sería estable de todas formas. Esos endpoints quedan con la key sobre `método:URL`, igual que
 * con OkHttp, donde `writeTo` sobre un multipart caía en el `catch`.
 */
private fun hashDelBody(body: Any?): String = when (body) {
    is TextContent -> body.text.sha256Hex()
    is ByteArrayContent -> body.bytes().sha256Hex()
    else -> ""
}

/**
 * `"%02x".format(it)` era JVM-only —`String.format` no existe en `commonMain`—, así que el hex lo
 * hace `toHexString()` de la stdlib, que sí es multiplataforma y por defecto ya emite minúsculas.
 */
@OptIn(ExperimentalStdlibApi::class)
private fun ByteArray.sha256Hex(): String = sha256(this).toHexString()

/** `encodeToByteArray()` y no `toByteArray()`: el segundo lleva un `Charset` y es de la JVM. */
private fun String.sha256Hex(): String = encodeToByteArray().sha256Hex()
