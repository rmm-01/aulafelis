package com.aulafelis.app.data.network.api

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.dto.asistencia.AsistenciaCursoFechaDto
import com.aulafelis.app.data.network.dto.asistencia.AsistenciaCursoResumenDto
import com.aulafelis.app.data.network.dto.asistencia.RegistrarAsistenciaCursoRequest
import com.aulafelis.app.data.network.dto.common.ApiResponse
import kotlinx.serialization.json.JsonElement

interface AsistenciaCursoApi {

    suspend fun getAsistenciaPorFecha(
        horarioId: Int,
        fecha: String,
    ): RespuestaApi<ApiResponse<AsistenciaCursoFechaDto>>

    suspend fun registrarAsistencia(
        horarioId: Int,
        body: RegistrarAsistenciaCursoRequest,
    ): RespuestaApi<ApiResponse<JsonElement>>

    suspend fun getResumen(
        horarioId: Int,
        fechaInicio: String,
        fechaFin: String,
    ): RespuestaApi<ApiResponse<AsistenciaCursoResumenDto>>
}
