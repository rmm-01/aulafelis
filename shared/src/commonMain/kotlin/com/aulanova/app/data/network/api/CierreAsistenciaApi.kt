package com.aulanova.app.data.network.api

import com.aulanova.app.data.network.RespuestaApi
import com.aulanova.app.data.network.dto.asistencia.CierreMensualListaDto
import com.aulanova.app.data.network.dto.asistencia.CrearCierreMensualDto
import com.aulanova.app.data.network.dto.asistencia.RegistroManualDto
import com.aulanova.app.data.network.dto.asistencia.RevertirCierreMensualDto
import com.aulanova.app.data.network.dto.common.ApiResponse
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
