package com.aulafelis.app.data.network.api

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.dto.calificaciones.EstudianteMisNotasDto
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.contenido.GruposResumenDto
import com.aulafelis.app.data.network.dto.inicio.PlazoTareaEstudianteDto
import com.aulafelis.app.data.network.dto.inicio.TareaPendienteEstudianteDto

interface EstudianteCursoApi {

    suspend fun getGrupos(
        horarioId: Int,
    ): RespuestaApi<ApiResponse<GruposResumenDto>>

    suspend fun getMisNotas(
        contenidoId: Int,
    ): RespuestaApi<ApiResponse<EstudianteMisNotasDto>>

    suspend fun getMisTareasPendientes(): RespuestaApi<ApiResponse<List<TareaPendienteEstudianteDto>>>

    suspend fun getMisTareasPorVencer(): RespuestaApi<ApiResponse<List<PlazoTareaEstudianteDto>>>

    /** Quita la etiqueta "Nueva" de la tarea para este estudiante. */
    suspend fun marcarTareaVista(
        tareaId: Int,
    ): RespuestaApi<ApiResponse<Boolean>>
}
