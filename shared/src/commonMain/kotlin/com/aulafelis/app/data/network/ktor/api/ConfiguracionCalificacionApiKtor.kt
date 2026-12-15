package com.aulafelis.app.data.network.ktor.api

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.api.ConfiguracionCalificacionApi
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.configuracion.ActualizarConfiguracionCalificacionRequest
import com.aulafelis.app.data.network.dto.configuracion.ConfiguracionCalificacionListDto
import com.aulafelis.app.data.network.dto.configuracion.CrearConfiguracionCalificacionRequest
import com.aulafelis.app.data.network.ktor.aRespuesta
import com.aulafelis.app.data.network.ktor.cuerpo
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.http.encodeURLPathPart
import kotlinx.serialization.json.JsonElement

/** Implementación Ktor de [ConfiguracionCalificacionApi]. Rutas verificadas por `ContratoKtorTest`. */
class ConfiguracionCalificacionApiKtor(
    private val cliente: HttpClient,
) : ConfiguracionCalificacionApi {

    override suspend fun getPorNivel(
        nivel: String,
        anio: Int,
    ): RespuestaApi<ApiResponse<ConfiguracionCalificacionListDto>> =
        cliente.get("api/ConfiguracionCalificacion/nivel/${nivel.encodeURLPathPart()}") {
            parameter("anio", anio)
        }.aRespuesta()

    override suspend fun listarPorAnio(
        anio: Int,
    ): RespuestaApi<ApiResponse<List<ConfiguracionCalificacionListDto>>> =
        cliente.get("api/ConfiguracionCalificacion/anio/$anio").aRespuesta()

    override suspend fun crear(
        request: CrearConfiguracionCalificacionRequest,
    ): RespuestaApi<ApiResponse<JsonElement>> =
        cliente.post("api/ConfiguracionCalificacion") {
            cuerpo(request)
        }.aRespuesta()

    override suspend fun actualizar(
        id: Int,
        request: ActualizarConfiguracionCalificacionRequest,
    ): RespuestaApi<ApiResponse<JsonElement>> =
        cliente.put("api/ConfiguracionCalificacion/$id") {
            cuerpo(request)
        }.aRespuesta()
}
