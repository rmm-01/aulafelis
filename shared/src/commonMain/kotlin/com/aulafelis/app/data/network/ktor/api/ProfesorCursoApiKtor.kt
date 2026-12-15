package com.aulafelis.app.data.network.ktor.api

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.api.ProfesorCursoApi
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.profesorcurso.AsignarProfesorCursoBatchRequest
import com.aulafelis.app.data.network.dto.profesorcurso.ProfesorCursoListaDto
import com.aulafelis.app.data.network.ktor.aRespuesta
import com.aulafelis.app.data.network.ktor.cuerpo
import io.ktor.client.HttpClient
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post

/** Implementación Ktor de [ProfesorCursoApi]. Rutas verificadas por `ContratoKtorTest`. */
class ProfesorCursoApiKtor(
    private val cliente: HttpClient,
) : ProfesorCursoApi {

    override suspend fun getCursosPorProfesor(
        profesorId: Int,
        anio: Int?,
    ): RespuestaApi<ApiResponse<List<ProfesorCursoListaDto>>> =
        cliente.get("api/profesorcurso/profesor/$profesorId") {
            parameter("anio", anio)
        }.aRespuesta()

    override suspend fun getProfesoresPorCurso(
        cursoId: Int,
        anio: Int?,
    ): RespuestaApi<ApiResponse<List<ProfesorCursoListaDto>>> =
        cliente.get("api/profesorcurso/curso/$cursoId") {
            parameter("anio", anio)
        }.aRespuesta()

    override suspend fun asignarBatch(
        request: AsignarProfesorCursoBatchRequest,
    ): RespuestaApi<ApiResponse<List<ProfesorCursoListaDto>>> =
        cliente.post("api/profesorcurso/asignar") {
            cuerpo(request)
        }.aRespuesta()

    override suspend fun desasignar(
        id: Int,
    ): RespuestaApi<ApiResponse<Unit>> =
        cliente.delete("api/profesorcurso/$id").aRespuesta()
}
