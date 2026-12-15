package com.aulafelis.app.data.network.api

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.cursos.ActualizarCursoRequest
import com.aulafelis.app.data.network.dto.cursos.CrearCursoRequest
import com.aulafelis.app.data.network.dto.cursos.CursoCompletitudDto
import com.aulafelis.app.data.network.dto.cursos.CursoListaDto
import com.aulafelis.app.data.network.dto.cursos.CursoToggleResultDto
import com.aulafelis.app.data.network.dto.cursos.CursosEstadisticasDto
import kotlinx.serialization.json.JsonElement

interface CursosApi {

    suspend fun listar(
        search: String? = null,
        estado: Boolean? = null,
        nivel: String? = null,
        page: Int? = null,
        pageSize: Int? = null,
    ): RespuestaApi<ApiResponse<List<CursoListaDto>>>

    suspend fun getEstadisticas(): RespuestaApi<ApiResponse<CursosEstadisticasDto>>

    suspend fun getDetalle(
        id: Int,
    ): RespuestaApi<ApiResponse<CursoListaDto>>

    suspend fun crear(
        request: CrearCursoRequest,
    ): RespuestaApi<ApiResponse<JsonElement>>

    suspend fun actualizar(
        id: Int,
        request: ActualizarCursoRequest,
    ): RespuestaApi<ApiResponse<JsonElement>>

    suspend fun toggleEstado(
        id: Int,
    ): RespuestaApi<ApiResponse<CursoToggleResultDto>>

    suspend fun eliminar(
        id: Int,
    ): RespuestaApi<ApiResponse<Unit>>

    suspend fun getCompletitud(): RespuestaApi<ApiResponse<List<CursoCompletitudDto>>>
}
