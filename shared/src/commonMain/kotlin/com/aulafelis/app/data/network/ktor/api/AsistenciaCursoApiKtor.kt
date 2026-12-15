package com.aulafelis.app.data.network.ktor.api

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.api.AsistenciaCursoApi
import com.aulafelis.app.data.network.dto.asistencia.AsistenciaCursoFechaDto
import com.aulafelis.app.data.network.dto.asistencia.AsistenciaCursoResumenDto
import com.aulafelis.app.data.network.dto.asistencia.RegistrarAsistenciaCursoRequest
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.ktor.aRespuesta
import com.aulafelis.app.data.network.ktor.cuerpo
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import kotlinx.serialization.json.JsonElement

/** Implementación Ktor de [AsistenciaCursoApi]. Rutas verificadas por `ContratoKtorTest`. */
class AsistenciaCursoApiKtor(
    private val cliente: HttpClient,
) : AsistenciaCursoApi {

    override suspend fun getAsistenciaPorFecha(
        horarioId: Int,
        fecha: String,
    ): RespuestaApi<ApiResponse<AsistenciaCursoFechaDto>> =
        cliente.get("api/AsistenciaCurso/horario/$horarioId/fecha") {
            parameter("fecha", fecha)
        }.aRespuesta()

    override suspend fun registrarAsistencia(
        horarioId: Int,
        body: RegistrarAsistenciaCursoRequest,
    ): RespuestaApi<ApiResponse<JsonElement>> =
        cliente.post("api/AsistenciaCurso/horario/$horarioId/registrar") {
            cuerpo(body)
        }.aRespuesta()

    override suspend fun getResumen(
        horarioId: Int,
        fechaInicio: String,
        fechaFin: String,
    ): RespuestaApi<ApiResponse<AsistenciaCursoResumenDto>> =
        cliente.get("api/AsistenciaCurso/horario/$horarioId/resumen") {
            parameter("fechaInicio", fechaInicio)
            parameter("fechaFin", fechaFin)
        }.aRespuesta()
}
