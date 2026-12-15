package com.aulafelis.app.data.network.api

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.dto.asistencia.SolicitudJustificacionAsistenciaDto
import com.aulafelis.app.data.network.dto.common.ApiResponse

interface JustificacionAsistenciaApi {

    // Estudiante (autoservicio)

    /**
     * El documento va como `ByteArray` — mismo criterio que [PermisosSaludApi.crearJustificacion]:
     * el llamador ya lo leyó entero a memoria vía [com.aulafelis.app.core.archivos.LectorArchivos].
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
