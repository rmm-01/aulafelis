package com.aulafelis.app.data.network.ktor.api

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.api.PermisosSaludApi
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.permisos.CrearPermisoSaludSalidaDto
import com.aulafelis.app.data.network.dto.permisos.HealthPermissionSummaryDto
import com.aulafelis.app.data.network.dto.permisos.JustificacionSaludListaDto
import com.aulafelis.app.data.network.dto.permisos.PermisoSaludSalidaListaDto
import com.aulafelis.app.data.network.dto.permisos.SalonParaSaludDto
import com.aulafelis.app.data.network.dto.permisos.StudentForHealthDto
import com.aulafelis.app.data.network.dto.permisos.SymptomDto
import com.aulafelis.app.data.network.dto.permisos.ValidarFechasJustificacionDto
import com.aulafelis.app.data.network.dto.permisos.ValidarFechasResultadoDto
import com.aulafelis.app.data.network.ktor.aRespuesta
import com.aulafelis.app.data.network.ktor.cuerpo
import io.ktor.client.HttpClient
import io.ktor.client.request.delete
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.forms.formData
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import kotlinx.serialization.json.JsonElement

/** Implementación Ktor de [PermisosSaludApi]. Rutas verificadas por `ContratoKtorTest`. */
class PermisosSaludApiKtor(
    private val cliente: HttpClient,
) : PermisosSaludApi {

    override suspend fun getSalones(): RespuestaApi<ApiResponse<List<SalonParaSaludDto>>> =
        cliente.get("api/permisos-salud/salones").aRespuesta()

    override suspend fun getEstudiantes(
        salonId: Int,
    ): RespuestaApi<ApiResponse<List<StudentForHealthDto>>> =
        cliente.get("api/permisos-salud/estudiantes") {
            parameter("salonId", salonId)
        }.aRespuesta()

    override suspend fun getSintomas(): RespuestaApi<ApiResponse<List<SymptomDto>>> =
        cliente.get("api/permisos-salud/sintomas").aRespuesta()

    override suspend fun getResumen(
        salonId: Int,
    ): RespuestaApi<ApiResponse<HealthPermissionSummaryDto>> =
        cliente.get("api/permisos-salud/resumen") {
            parameter("salonId", salonId)
        }.aRespuesta()

    override suspend fun crearSalida(
        body: CrearPermisoSaludSalidaDto,
    ): RespuestaApi<ApiResponse<PermisoSaludSalidaListaDto>> =
        cliente.post("api/permisos-salud/salida") {
            cuerpo(body)
        }.aRespuesta()

    override suspend fun eliminarSalida(
        id: Int,
    ): RespuestaApi<ApiResponse<JsonElement>> =
        cliente.delete("api/permisos-salud/salida/$id").aRespuesta()

    override suspend fun crearJustificacion(
        estudianteId: Int,
        salonId: Int,
        observacion: String?,
        fechas: List<String>,
        documento: ByteArray,
        nombreDocumento: String,
        mimeDocumento: String,
    ): RespuestaApi<ApiResponse<JustificacionSaludListaDto>> =
        cliente.post("api/permisos-salud/justificacion") {
            setBody(
                MultiPartFormDataContent(
                    formData {
                        append("estudianteId", estudianteId.toString())
                        append("salonId", salonId.toString())
                        // Retrofit omitía el @Part null; el backend distingue ausente de vacío.
                        observacion?.let { append("observacion", it) }
                        // Los índices del nombre de campo son los que espera el model binder de
                        // ASP.NET para una colección: `fechas[0]`, `fechas[1]`, ...
                        fechas.forEachIndexed { i, fecha -> append("fechas[$i]", fecha) }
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

    override suspend fun eliminarJustificacion(
        id: Int,
    ): RespuestaApi<ApiResponse<JsonElement>> =
        cliente.delete("api/permisos-salud/justificacion/$id").aRespuesta()

    override suspend fun validarFechas(
        body: ValidarFechasJustificacionDto,
    ): RespuestaApi<ApiResponse<ValidarFechasResultadoDto>> =
        cliente.post("api/permisos-salud/validar-fechas") {
            cuerpo(body)
        }.aRespuesta()
}
