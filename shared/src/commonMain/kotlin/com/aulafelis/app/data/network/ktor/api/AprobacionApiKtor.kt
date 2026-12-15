package com.aulafelis.app.data.network.ktor.api

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.api.AprobacionApi
import com.aulafelis.app.data.network.dto.aprobacion.AprobacionEstudianteListDto
import com.aulafelis.app.data.network.dto.aprobacion.AprobacionMasivaRequest
import com.aulafelis.app.data.network.dto.aprobacion.BatchCommandResultDto
import io.ktor.client.request.parameter
import com.aulafelis.app.data.network.dto.aprobacion.AprobarEstudianteRequest
import com.aulafelis.app.data.network.dto.aprobacion.SalonAprobacionListDto
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.ktor.aRespuesta
import com.aulafelis.app.data.network.ktor.cuerpo
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.post

/** Implementación Ktor de [AprobacionApi]. Rutas verificadas por `ContratoKtorTest`. */
class AprobacionApiKtor(
    private val cliente: HttpClient,
) : AprobacionApi {

    override suspend fun getSalonesProfesor(anio: Int): RespuestaApi<ApiResponse<List<SalonAprobacionListDto>>> =
        cliente.get("api/aprobacionestudiante/salones-profesor") { parameter("anio", anio) }.aRespuesta()

    override suspend fun getSalonesAdmin(anio: Int): RespuestaApi<ApiResponse<List<SalonAprobacionListDto>>> =
        cliente.get("api/aprobacionestudiante/salones-admin") { parameter("anio", anio) }.aRespuesta()

    override suspend fun getEstudiantesSalon(
        salonId: Int,
        periodoId: Int,
    ): RespuestaApi<ApiResponse<List<AprobacionEstudianteListDto>>> =
        cliente.get("api/aprobacionestudiante/salon/$salonId/estudiantes") {
            parameter("periodoId", periodoId)
        }.aRespuesta()

    override suspend fun aprobarEstudiante(
        request: AprobarEstudianteRequest,
    ): RespuestaApi<ApiResponse<Unit>> =
        cliente.post("api/aprobacionestudiante") {
            cuerpo(request)
        }.aRespuesta()

    override suspend fun aprobarMasivo(
        body: AprobacionMasivaRequest,
    ): RespuestaApi<ApiResponse<BatchCommandResultDto>> =
        cliente.post("api/aprobacionestudiante/masivo") {
            cuerpo(body)
        }.aRespuesta()
}
