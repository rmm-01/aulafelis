package com.aulanova.app.data.network.api

import com.aulanova.app.data.network.RespuestaApi
import com.aulanova.app.data.network.dto.common.ApiResponse
import com.aulanova.app.data.network.dto.explicaciones.ActualizarExplicacionRequest
import com.aulanova.app.data.network.dto.explicaciones.CrearExplicacionRequest
import com.aulanova.app.data.network.dto.explicaciones.ExplicacionAdminDto

/** Administración del contenido del modo informativo. Protegido por `EXPLICACIONES_MANAGE`. */
interface ExplicacionAdminApi {

    suspend fun listar(): RespuestaApi<ApiResponse<List<ExplicacionAdminDto>>>

    suspend fun getPorId(id: Int): RespuestaApi<ApiResponse<ExplicacionAdminDto>>

    suspend fun crear(request: CrearExplicacionRequest): RespuestaApi<ApiResponse<ExplicacionAdminDto>>

    suspend fun actualizar(
        id: Int,
        request: ActualizarExplicacionRequest,
    ): RespuestaApi<ApiResponse<ExplicacionAdminDto>>

    suspend fun eliminar(id: Int): RespuestaApi<ApiResponse<Unit>>
}
