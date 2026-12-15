package com.aulafelis.app.data.network.api

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.dto.asistencia.*
import com.aulafelis.app.data.network.dto.common.ApiResponse
import kotlinx.serialization.json.JsonElement

interface AsistenciaAdminApi {

    suspend fun getAsistenciaDia(
        fecha: String,
        sedeId: Int,
        search: String? = null,
        tipoPersona: String? = null,
    ): RespuestaApi<ApiResponse<List<AsistenciaAdminListaDto>>>

    suspend fun getEstadisticas(
        fecha: String,
        sedeId: Int,
        tipoPersona: String? = null,
    ): RespuestaApi<ApiResponse<AsistenciaAdminEstadisticasDto>>

    suspend fun getPersonas(
        sedeId: Int,
        search: String? = null,
        tipoPersona: String? = null,
    ): RespuestaApi<ApiResponse<List<PersonaParaSeleccionDto>>>

    suspend fun crearEntrada(
        body: CrearEntradaManualRequest,
    ): RespuestaApi<ApiResponse<JsonElement>>

    suspend fun crearSalida(
        body: CrearSalidaManualRequest,
    ): RespuestaApi<ApiResponse<JsonElement>>

    suspend fun crearCompleta(
        body: CrearAsistenciaCompletaRequest,
    ): RespuestaApi<ApiResponse<JsonElement>>

    suspend fun actualizarHoras(
        id: Int,
        body: ActualizarHorasRequest,
    ): RespuestaApi<ApiResponse<JsonElement>>

    suspend fun eliminar(
        id: Int,
    ): RespuestaApi<ApiResponse<JsonElement>>

    suspend fun enviarCorreos(
        body: EnviarCorreosAsistenciaRequest,
    ): RespuestaApi<ApiResponse<EnviarCorreosResultadoDto>>

    suspend fun getEstadosValidos(): RespuestaApi<ApiResponse<List<EstadoAsistenciaDto>>>

    suspend fun sincronizarCrossChex(
        fecha: String,
    ): RespuestaApi<ApiResponse<JsonElement>>

    suspend fun getSyncStatus(
        jobId: String,
    ): RespuestaApi<ApiResponse<CrossChexSyncStatusDto>>

    suspend fun getSyncActivo(): RespuestaApi<ApiResponse<CrossChexSyncStatusDto>>

    suspend fun getTendencia(
        rango: String,
        fecha: String,
        sedeId: Int? = null,
    ): RespuestaApi<ApiResponse<TendenciaAsistenciaDto>>
}
