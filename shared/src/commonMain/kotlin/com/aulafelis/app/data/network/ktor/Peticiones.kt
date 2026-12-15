package com.aulafelis.app.data.network.ktor

import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType

/**
 * Equivalente de `@Body` de Retrofit: cuerpo JSON con su `Content-Type`.
 *
 * Retrofit ponía la cabecera sola porque el converter la conocía; con Ktor, ContentNegotiation
 * solo serializa si la request declara el tipo. Olvidarla manda el `toString()` del DTO como
 * texto plano, y el backend responde 415 — de ahí que exista este atajo en vez de repetir las
 * dos líneas en 262 sitios.
 */
fun HttpRequestBuilder.cuerpo(valor: Any) {
    contentType(ContentType.Application.Json)
    setBody(valor)
}
