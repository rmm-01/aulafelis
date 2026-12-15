package com.aulanova.app.data.network.api

import com.aulanova.app.data.network.RespuestaApi
import com.aulanova.app.data.network.dto.asistencia.SolicitudJustificacionAsistenciaDto
import com.aulanova.app.data.network.dto.common.ApiResponse

interface JustificacionAsistenciaApi {

    // Estudiante (autoservicio)

    /**
     * El documento va como `ByteArray` — mismo criterio que [PermisosSaludApi.crearJustificacion]:
     * el llamador ya lo leyó entero a memoria vía [com.aulanova.app.core.archivos.LectorArchivos].
     */
    suspend fun crearSolicitud(
        asistenciaCursoId: Int,
        comentario: String?,
        documento: ByteArray,
        nombreDocumento: String,
        mimeDocumento: String,
    ): RespuestaApi<ApiResponse<SolicitudJustificacionAsistenciaDto>>

    suspend fun misSolicitudes(): RespuestaApi<ApiResponse<List<SolicitudJustificacionAsistenciaDto>>>

    // Bandeja (profesor / administrativo)

    suspend fun bandeja(): RespuestaApi<ApiResponse<List<SolicitudJustificacionAsistenciaDto>>>

    suspend fun aprobar(
        id: Int,
    ): RespuestaApi<ApiResponse<SolicitudJustificacionAsistenciaDto>>

    suspend fun rechazar(
        id: Int,
        motivo: String,
    ): RespuestaApi<ApiResponse<SolicitudJustificacionAsistenciaDto>>
}
