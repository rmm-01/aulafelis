package com.aulafelis.app.data.network.ktor.api

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.api.ExplicacionesApi
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.explicaciones.ResolverExplicacionesRequest
import com.aulafelis.app.data.network.ktor.aRespuesta
import com.aulafelis.app.data.network.ktor.cuerpo
import io.ktor.client.HttpClient
import io.ktor.client.request.post

/** Implementación Ktor de [ExplicacionesApi]. Rutas verificadas por `ContratoKtorTest`. */
class ExplicacionesApiKtor(
    private val cliente: HttpClient,
) : ExplicacionesApi {

    override suspend fun resolver(anclas: List<String>): RespuestaApi<ApiResponse<Map<String, String>>> =
        cliente.post("api/explicaciones/resolver") {
            cuerpo(ResolverExplicacionesRequest(anclas))
        }.aRespuesta()
}
