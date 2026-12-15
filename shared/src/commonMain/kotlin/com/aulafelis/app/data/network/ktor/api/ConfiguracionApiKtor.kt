package com.aulafelis.app.data.network.ktor.api

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.api.ConfiguracionApi
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.configuracion.VersionMovilDto
import com.aulafelis.app.data.network.ktor.aRespuesta
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.parameter

/** Implementación Ktor de [ConfiguracionApi]. Rutas verificadas por `ContratoKtorTest`. */
class ConfiguracionApiKtor(
    private val cliente: HttpClient,
) : ConfiguracionApi {

    override suspend fun getVersionMovil(
        plataforma: String,
    ): RespuestaApi<ApiResponse<VersionMovilDto>> =
        cliente.get("api/configuracion/version-movil") {
            parameter("plataforma", plataforma)
        }.aRespuesta()
}
