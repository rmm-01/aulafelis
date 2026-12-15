package com.aulafelis.app.data.network.api

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.profesorcurso.AsignarProfesorCursoBatchRequest
import com.aulafelis.app.data.network.dto.profesorcurso.ProfesorCursoListaDto

interface ProfesorCursoApi {

    suspend fun getCursosPorProfesor(
        profesorId: Int,
        anio: Int? = null,
    ): RespuestaApi<ApiResponse<List<ProfesorCursoListaDto>>>

    suspend fun getProfesoresPorCurso(
        cursoId: Int,
        anio: Int? = null,
    ): RespuestaApi<ApiResponse<List<ProfesorCursoListaDto>>>

    suspend fun asignarBatch(
        request: AsignarProfesorCursoBatchRequest,
    ): RespuestaApi<ApiResponse<List<ProfesorCursoListaDto>>>

    suspend fun desasignar(
        id: Int,
    ): RespuestaApi<ApiResponse<Unit>>
}
