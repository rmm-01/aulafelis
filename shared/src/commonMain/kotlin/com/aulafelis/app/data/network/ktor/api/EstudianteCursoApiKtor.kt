package com.aulafelis.app.data.network.ktor.api

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.api.EstudianteCursoApi
import com.aulafelis.app.data.network.dto.calificaciones.EstudianteMisNotasDto
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.contenido.GruposResumenDto
import com.aulafelis.app.data.network.ktor.aRespuesta
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.post
import com.aulafelis.app.data.network.dto.inicio.PlazoTareaEstudianteDto
import com.aulafelis.app.data.network.dto.inicio.TareaPendienteEstudianteDto

/** Implementación Ktor de [EstudianteCursoApi]. Rutas verificadas por `ContratoKtorTest`. */
class EstudianteCursoApiKtor(
    private val cliente: HttpClient,
) : EstudianteCursoApi {

    override suspend fun getGrupos(
        horarioId: Int,
    ): RespuestaApi<ApiResponse<GruposResumenDto>> =
        cliente.get("api/estudiantecurso/horario/$horarioId/grupos").aRespuesta()

    override suspend fun getMisNotas(
        contenidoId: Int,
    ): RespuestaApi<ApiResponse<EstudianteMisNotasDto>> =
        cliente.get("api/estudiantecurso/mis-notas/$contenidoId").aRespuesta()

    override suspend fun getMisTareasPendientes(): RespuestaApi<ApiResponse<List<TareaPendienteEstudianteDto>>> =
        cliente.get("api/estudiantecurso/mis-tareas-pendientes").aRespuesta()

    override suspend fun getMisTareasPorVencer(): RespuestaApi<ApiResponse<List<PlazoTareaEstudianteDto>>> =
        cliente.get("api/estudiantecurso/mis-tareas-por-vencer").aRespuesta()

    override suspend fun marcarTareaVista(
        tareaId: Int,
    ): RespuestaApi<ApiResponse<Boolean>> =
        cliente.post("api/estudiantecurso/tarea/$tareaId/vista").aRespuesta()
}
