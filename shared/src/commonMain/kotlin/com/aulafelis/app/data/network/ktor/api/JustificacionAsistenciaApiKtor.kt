package com.aulafelis.app.data.network.ktor.api

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.api.JustificacionAsistenciaApi
import com.aulafelis.app.data.network.dto.asistencia.RechazarSolicitudJustificacionRequest
import com.aulafelis.app.data.network.dto.asistencia.SolicitudJustificacionAsistenciaDto
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.ktor.aRespuesta
import com.aulafelis.app.data.network.ktor.cuerpo
import io.ktor.client.HttpClient
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.forms.formData
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders

/** Implementación Ktor de [JustificacionAsistenciaApi]. Rutas verificadas por `ContratoKtorTest`. */
class JustificacionAsistenciaApiKtor(
    private val cliente: HttpClient,
) : JustificacionAsistenciaApi {

    override suspend fun crearSolicitud(
        asistenciaCursoId: Int,
        comentario: String?,
        documento: ByteArray,
        nombreDocumento: String,
        mimeDocumento: String,
    ): RespuestaApi<ApiResponse<SolicitudJustificacionAsistenciaDto>> =
        cliente.post("api/justificacion-asistencia") {
            setBody(
                MultiPartFormDataContent(
                    formData {
                        append("asistenciaCursoId", asistenciaCursoId.toString())
                        comentario?.let { append("comentario", it) }
                        append(
                            "documento",
                            documento,
                            Headers.build {
                                append(HttpHeaders.ContentType, mimeDocumento)
                                append(HttpHeaders.ContentDisposition, "filename=\"$nombreDocumento\"")
                            },
                        )
                    },
                ),
            )
        }.aRespuesta()

    override suspend fun misSolicitudes(): RespuestaApi<ApiResponse<List<SolicitudJustificacionAsistenciaDto>>> =
        cliente.get("api/justificacion-asistencia/mis-solicitudes").aRespuesta()

    override suspend fun bandeja(): RespuestaApi<ApiResponse<List<SolicitudJustificacionAsistenciaDto>>> =
        cliente.get("api/justificacion-asistencia/bandeja").aRespuesta()

    override suspend fun aprobar(
        id: Int,
    ): RespuestaApi<ApiResponse<SolicitudJustificacionAsistenciaDto>> =
        cliente.post("api/justificacion-asistencia/$id/aprobar").aRespuesta()

    override suspend fun rechazar(
        id: Int,
        motivo: String,
    ): RespuestaApi<ApiResponse<SolicitudJustificacionAsistenciaDto>> =
        cliente.post("api/justificacion-asistencia/$id/rechazar") {
            cuerpo(RechazarSolicitudJustificacionRequest(motivo))
        }.aRespuesta()
}
