package com.aulafelis.app.data.network.ktor.api

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.api.HorarioApi
import com.aulafelis.app.data.network.dto.asistencia.MiAsistenciaCursoResumenDto
import com.aulafelis.app.data.network.dto.asistencia.MiAsistenciaResolucionDto
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.horario.*
import com.aulafelis.app.data.network.ktor.aRespuesta
import com.aulafelis.app.data.network.ktor.cuerpo
import io.ktor.client.HttpClient
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.put
import kotlinx.serialization.json.JsonElement

/** Implementación Ktor de [HorarioApi]. Rutas verificadas por `ContratoKtorTest`. */
class HorarioApiKtor(
    private val cliente: HttpClient,
) : HorarioApi {

    override suspend fun getHorarios(
        profesorId: Int?,
        grado: String?,
        seccion: String?,
        anio: Int?,
    ): RespuestaApi<ApiResponse<List<HorarioItemDto>>> =
        cliente.get("api/horario") {
            parameter("profesorId", profesorId)
            parameter("grado", grado)
            parameter("seccion", seccion)
            parameter("anio", anio)
        }.aRespuesta()

    override suspend fun getHorario(
        id: Int,
    ): RespuestaApi<ApiResponse<HorarioItemDto>> =
        cliente.get("api/horario/$id").aRespuesta()

    override suspend fun getMisHorarios(): RespuestaApi<ApiResponse<List<EstudianteHorarioItemDto>>> =
        cliente.get("api/estudiantecurso/mis-horarios").aRespuesta()

    override suspend fun getMiAsistenciaCurso(
        horarioId: Int,
    ): RespuestaApi<ApiResponse<MiAsistenciaCursoResumenDto>> =
        cliente.get("api/EstudianteCurso/horario/$horarioId/mi-asistencia").aRespuesta()

    override suspend fun getMiAsistenciaActiva(): RespuestaApi<ApiResponse<MiAsistenciaResolucionDto>> =
        cliente.get("api/EstudianteCurso/mi-asistencia").aRespuesta()

    override suspend fun crear(
        body: HorarioCreateRequest,
    ): RespuestaApi<ApiResponse<JsonElement>> =
        cliente.post("api/horario") {
            cuerpo(body)
        }.aRespuesta()

    override suspend fun actualizar(
        id: Int,
        body: HorarioUpdateRequest,
    ): RespuestaApi<ApiResponse<JsonElement>> =
        cliente.put("api/horario/$id") {
            cuerpo(body)
        }.aRespuesta()

    override suspend fun eliminar(
        id: Int,
    ): RespuestaApi<ApiResponse<JsonElement>> =
        cliente.delete("api/horario/$id").aRespuesta()

    override suspend fun toggleEstado(
        id: Int,
    ): RespuestaApi<ApiResponse<JsonElement>> =
        cliente.put("api/horario/$id/toggle-estado").aRespuesta()

    override suspend fun getMiHorarioHoy(): RespuestaApi<ApiResponse<List<HorarioHoyItemDto>>> =
        cliente.get("api/horario/mi-horario-hoy").aRespuesta()

    override suspend fun asignarProfesor(
        body: AsignarProfesorRequest,
    ): RespuestaApi<ApiResponse<JsonElement>> =
        cliente.post("api/horario/asignar-profesor") {
            cuerpo(body)
        }.aRespuesta()

    override suspend fun asignarEstudiantes(
        body: AsignarEstudiantesRequest,
    ): RespuestaApi<ApiResponse<JsonElement>> =
        cliente.post("api/horario/asignar-estudiantes") {
            cuerpo(body)
        }.aRespuesta()

    override suspend fun asignarTodosEstudiantes(
        id: Int,
        usuarioReg: String,
    ): RespuestaApi<ApiResponse<JsonElement>> =
        cliente.post("api/horario/$id/asignar-todos-estudiantes") {
            parameter("usuarioReg", usuarioReg)
        }.aRespuesta()

    override suspend fun desasignarProfesor(
        id: Int,
        usuarioMod: String,
    ): RespuestaApi<ApiResponse<JsonElement>> =
        cliente.put("api/horario/$id/desasignar-profesor") {
            parameter("usuarioMod", usuarioMod)
        }.aRespuesta()

    override suspend fun desasignarEstudiante(
        horarioId: Int,
        estudianteId: Int,
    ): RespuestaApi<ApiResponse<JsonElement>> =
        cliente.delete("api/horario/$horarioId/estudiante/$estudianteId").aRespuesta()

    override suspend fun getProfesoresCandidatos(
        id: Int,
    ): RespuestaApi<ApiResponse<List<ProfesorCandidatoDto>>> =
        cliente.get("api/horario/$id/profesores-candidatos").aRespuesta()

    override suspend fun getEstudiantesDisponibles(
        id: Int,
    ): RespuestaApi<ApiResponse<List<EstudianteDisponibleDto>>> =
        cliente.get("api/horario/$id/estudiantes-disponibles").aRespuesta()
}
