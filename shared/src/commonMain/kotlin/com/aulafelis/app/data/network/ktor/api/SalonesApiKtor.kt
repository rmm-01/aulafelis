package com.aulafelis.app.data.network.ktor.api

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.api.SalonesApi
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.salones.AccionEstudianteSalonResponse
import com.aulafelis.app.data.network.dto.salones.ActualizarSalonRequest
import com.aulafelis.app.data.network.dto.salones.CrearSalonRequest
import com.aulafelis.app.data.network.dto.salones.EstudianteDisponibleDto
import com.aulafelis.app.data.network.dto.salones.GradoConSeccionesDto
import com.aulafelis.app.data.network.dto.salones.RetirarEstudianteRequest
import com.aulafelis.app.data.network.dto.salones.SalonEstudianteListDto
import com.aulafelis.app.data.network.dto.salones.SalonListDto
import com.aulafelis.app.data.network.dto.salones.TransferirEstudianteRequest
import com.aulafelis.app.data.network.ktor.aRespuesta
import com.aulafelis.app.data.network.ktor.cuerpo
import io.ktor.client.HttpClient
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.put
import kotlinx.serialization.json.JsonElement

/** Implementación Ktor de [SalonesApi]. Rutas verificadas por `ContratoKtorTest`. */
class SalonesApiKtor(
    private val cliente: HttpClient,
) : SalonesApi {

    override suspend fun listar(): RespuestaApi<ApiResponse<List<SalonListDto>>> =
        cliente.get("api/sistema/salones/listar").aRespuesta()

    override suspend fun getDetalle(
        id: Int,
    ): RespuestaApi<ApiResponse<SalonListDto>> =
        cliente.get("api/sistema/salones/$id").aRespuesta()

    override suspend fun getGrados(): RespuestaApi<ApiResponse<List<GradoConSeccionesDto>>> =
        cliente.get("api/sistema/grados").aRespuesta()

    override suspend fun crear(
        body: CrearSalonRequest,
    ): RespuestaApi<ApiResponse<JsonElement>> =
        cliente.post("api/sistema/salones/crear") {
            cuerpo(body)
        }.aRespuesta()

    override suspend fun actualizar(
        id: Int,
        body: ActualizarSalonRequest,
    ): RespuestaApi<ApiResponse<JsonElement>> =
        cliente.put("api/sistema/salones/$id/actualizar") {
            cuerpo(body)
        }.aRespuesta()

    override suspend fun eliminar(
        id: Int,
    ): RespuestaApi<ApiResponse<JsonElement>> =
        cliente.delete("api/sistema/salones/$id/eliminar").aRespuesta()

    override suspend fun listarEstudiantes(
        salonId: Int,
    ): RespuestaApi<ApiResponse<List<SalonEstudianteListDto>>> =
        cliente.get("api/sistema/salones/$salonId/estudiantes").aRespuesta()

    override suspend fun buscarEstudiantesSinSalon(
        query: String,
    ): RespuestaApi<ApiResponse<List<EstudianteDisponibleDto>>> =
        cliente.get("api/sistema/salones/estudiantes/sin-salon") {
            parameter("query", query)
        }.aRespuesta()

    override suspend fun agregarEstudiante(
        salonId: Int,
        estudianteId: Int,
    ): RespuestaApi<ApiResponse<JsonElement>> =
        cliente.post("api/sistema/salones/$salonId/estudiantes/$estudianteId").aRespuesta()

    override suspend fun transferirEstudiante(
        salonId: Int,
        estudianteId: Int,
        body: TransferirEstudianteRequest,
    ): RespuestaApi<ApiResponse<AccionEstudianteSalonResponse>> =
        cliente.post("api/sistema/salones/$salonId/estudiantes/$estudianteId/transferir") {
            cuerpo(body)
        }.aRespuesta()

    override suspend fun retirarEstudiante(
        salonId: Int,
        estudianteId: Int,
        body: RetirarEstudianteRequest,
    ): RespuestaApi<ApiResponse<AccionEstudianteSalonResponse>> =
        cliente.post("api/sistema/salones/$salonId/estudiantes/$estudianteId/retirar") {
            cuerpo(body)
        }.aRespuesta()
}
