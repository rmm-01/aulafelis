package com.aulanova.app.data.network.api

import com.aulanova.app.data.network.RespuestaApi
import com.aulanova.app.data.network.dto.common.ApiResponse
import com.aulanova.app.data.network.dto.salones.ActualizarProfesorSalonRequest
import com.aulanova.app.data.network.dto.salones.AsignarProfesorSalonRequest
import com.aulanova.app.data.network.dto.salones.ProfesorSalonDetalleDto
import kotlinx.serialization.json.JsonElement

interface ProfesorSalonApi {

    suspend fun getAsignaciones(
        profesorId: Int,
    ): RespuestaApi<ApiResponse<List<ProfesorSalonDetalleDto>>>

    suspend fun asignar(
        request: AsignarProfesorSalonRequest,
    ): RespuestaApi<ApiResponse<JsonElement>>

    suspend fun actualizar(
        profesorId: Int,
        request: ActualizarProfesorSalonRequest,
    ): RespuestaApi<ApiResponse<JsonElement>>

    suspend fun eliminar(
        profesorId: Int,
    ): RespuestaApi<ApiResponse<Unit>>
}
