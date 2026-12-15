package com.aulafelis.app.data.network.api

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.dto.asistencia.MiAsistenciaCursoResumenDto
import com.aulafelis.app.data.network.dto.asistencia.MiAsistenciaResolucionDto
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.horario.*
import kotlinx.serialization.json.JsonElement

interface HorarioApi {

    suspend fun getHorarios(
        profesorId: Int? = null,
        grado: String? = null,
        seccion: String? = null,
        anio: Int? = null,
    ): RespuestaApi<ApiResponse<List<HorarioItemDto>>>

    suspend fun getHorario(
        id: Int,
    ): RespuestaApi<ApiResponse<HorarioItemDto>>

    suspend fun getMisHorarios(): RespuestaApi<ApiResponse<List<EstudianteHorarioItemDto>>>

    suspend fun getMiAsistenciaCurso(
        horarioId: Int,
    ): RespuestaApi<ApiResponse<MiAsistenciaCursoResumenDto>>

    suspend fun getMiAsistenciaActiva(): RespuestaApi<ApiResponse<MiAsistenciaResolucionDto>>

    suspend fun crear(
        body: HorarioCreateRequest,
    ): RespuestaApi<ApiResponse<JsonElement>>

    suspend fun actualizar(
        id: Int,
        body: HorarioUpdateRequest,
    ): RespuestaApi<ApiResponse<JsonElement>>

    suspend fun eliminar(
        id: Int,
    ): RespuestaApi<ApiResponse<JsonElement>>

    suspend fun toggleEstado(
        id: Int,
    ): RespuestaApi<ApiResponse<JsonElement>>

    suspend fun getMiHorarioHoy(): RespuestaApi<ApiResponse<List<HorarioHoyItemDto>>>

    suspend fun asignarProfesor(
        body: AsignarProfesorRequest,
    ): RespuestaApi<ApiResponse<JsonElement>>

    suspend fun asignarEstudiantes(
        body: AsignarEstudiantesRequest,
    ): RespuestaApi<ApiResponse<JsonElement>>

    suspend fun asignarTodosEstudiantes(
        id: Int,
        usuarioReg: String = "admin",
    ): RespuestaApi<ApiResponse<JsonElement>>

    suspend fun desasignarProfesor(
        id: Int,
        usuarioMod: String = "admin",
    ): RespuestaApi<ApiResponse<JsonElement>>

    suspend fun desasignarEstudiante(
        horarioId: Int,
        estudianteId: Int,
    ): RespuestaApi<ApiResponse<JsonElement>>

    suspend fun getProfesoresCandidatos(
        id: Int,
    ): RespuestaApi<ApiResponse<List<ProfesorCandidatoDto>>>

    suspend fun getEstudiantesDisponibles(
        id: Int,
    ): RespuestaApi<ApiResponse<List<EstudianteDisponibleDto>>>
}
