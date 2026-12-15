package com.aulafelis.app.data.network.api

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.dto.asistencia.AsistenciaSinCorreoDto
import com.aulafelis.app.data.network.dto.asistencia.EmailOutboxListaDto
import com.aulafelis.app.data.network.dto.common.ApiResponse

interface EmailOutboxApi {

    suspend fun getAsistenciasSinCorreo(
        fecha: String? = null,
        estudianteId: Int? = null,
    ): RespuestaApi<ApiResponse<List<AsistenciaSinCorreoDto>>>

    suspend fun getEmailOutboxLista(
        estudianteId: Int? = null,
        page: Int = 1,
        pageSize: Int = 20,
        tipo: String? = null,
        estado: String? = null,
        desde: String? = null,
        hasta: String? = null,
        search: String? = null,
    ): RespuestaApi<ApiResponse<List<EmailOutboxListaDto>>>
}
