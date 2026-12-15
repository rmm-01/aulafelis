package com.aulafelis.app.data.network.api

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.dto.asistencia.CierreMensualListaDto
import com.aulafelis.app.data.network.dto.asistencia.CrearCierreMensualDto
import com.aulafelis.app.data.network.dto.asistencia.RegistroManualDto
import com.aulafelis.app.data.network.dto.asistencia.RevertirCierreMensualDto
import com.aulafelis.app.data.network.dto.common.ApiResponse
import kotlinx.serialization.json.JsonElement

interface CierreAsistenciaApi {

    suspend fun listarCierres(
        sedeId: Int? = null,
        anio: Int? = null,
    ): RespuestaApi<ApiResponse<List<CierreMensualListaDto>>>

    suspend fun crearCierre(
        body: CrearCierreMensualDto,
    ): RespuestaApi<ApiResponse<CierreMensualListaDto>>

    suspend fun revertirCierre(
        id: Int,
        body: RevertirCierreMensualDto,
    ): RespuestaApi<ApiResponse<CierreMensualListaDto>>

    suspend fun registrarManual(
        body: RegistroManualDto,
    ): RespuestaApi<ApiResponse<JsonElement>>
}
