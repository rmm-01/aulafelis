package com.aulafelis.app.data.network.api

import com.aulafelis.app.data.network.RespuestaApi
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
import kotlinx.serialization.json.JsonElement

interface PermisosSaludApi {

    // Solo administrativos
    suspend fun getSalones(): RespuestaApi<ApiResponse<List<SalonParaSaludDto>>>

    suspend fun getEstudiantes(
        salonId: Int,
    ): RespuestaApi<ApiResponse<List<StudentForHealthDto>>>

    suspend fun getSintomas(): RespuestaApi<ApiResponse<List<SymptomDto>>>

    suspend fun getResumen(
        salonId: Int,
    ): RespuestaApi<ApiResponse<HealthPermissionSummaryDto>>

    suspend fun crearSalida(
        body: CrearPermisoSaludSalidaDto,
    ): RespuestaApi<ApiResponse<PermisoSaludSalidaListaDto>>

    suspend fun eliminarSalida(
        id: Int,
    ): RespuestaApi<ApiResponse<JsonElement>>

    /**
     * El documento va como `ByteArray` — no por ruta, como en [BlobStorageApi.uploadFile] — porque
     * el llamador ya lo leía entero a memoria: son certificados médicos, no adjuntos de curso.
     */
    suspend fun crearJustificacion(
        estudianteId: Int,
        salonId: Int,
        observacion: String?,
        fechas: List<String>,
        documento: ByteArray,
        nombreDocumento: String,
        mimeDocumento: String,
    ): RespuestaApi<ApiResponse<JustificacionSaludListaDto>>

    suspend fun eliminarJustificacion(
        id: Int,
    ): RespuestaApi<ApiResponse<JsonElement>>

    suspend fun validarFechas(
        body: ValidarFechasJustificacionDto,
    ): RespuestaApi<ApiResponse<ValidarFechasResultadoDto>>
}
