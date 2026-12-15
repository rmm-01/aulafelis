package com.aulafelis.app.data.network.api

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.auth.CapabilityAuthDto
import com.aulafelis.app.data.network.dto.usuarios.ViewAsSujetosResultDto
import com.aulafelis.app.data.network.dto.usuarios.ActualizarUsuarioRequest
import com.aulafelis.app.data.network.dto.usuarios.CambiarEstadoRequest
import com.aulafelis.app.data.network.dto.usuarios.CorreoApoderadoRepetidoDto
import com.aulafelis.app.data.network.dto.usuarios.CrearUsuarioRequest
import com.aulafelis.app.data.network.dto.usuarios.CredencialExportDto
import com.aulafelis.app.data.network.dto.usuarios.ImportarEstudiantesRequest
import com.aulafelis.app.data.network.dto.usuarios.ImportarEstudiantesResponseDto
import com.aulafelis.app.data.network.dto.usuarios.SedeSimpleDto
import com.aulafelis.app.data.network.dto.usuarios.UsuarioDetalleDto
import com.aulafelis.app.data.network.dto.usuarios.UsuarioListItemDto
import com.aulafelis.app.data.network.dto.usuarios.UsuariosStatsDto

interface UsuariosApi {

    suspend fun listar(
        buscar: String? = null,
        rol: String? = null,
        estado: Boolean? = null,
        salonId: Int? = null,
        cursoId: Int? = null,
        page: Int? = null,
        pageSize: Int? = null,
        sortField: String? = null,
        sortOrder: String? = null,
    ): RespuestaApi<ApiResponse<List<UsuarioListItemDto>>>

    suspend fun getDetalle(
        rol: String,
        id: Int,
    ): RespuestaApi<ApiResponse<UsuarioDetalleDto>>

    suspend fun toggleEstado(
        rol: String,
        id: Int,
        body: CambiarEstadoRequest,
    ): RespuestaApi<ApiResponse<Unit>>

    suspend fun getEstadisticas(): RespuestaApi<ApiResponse<UsuariosStatsDto>>

    suspend fun crear(
        request: CrearUsuarioRequest,
    ): RespuestaApi<ApiResponse<Unit>>

    suspend fun actualizar(
        rol: String,
        id: Int,
        request: ActualizarUsuarioRequest,
    ): RespuestaApi<ApiResponse<Unit>>

    suspend fun eliminar(
        rol: String,
        id: Int,
    ): RespuestaApi<ApiResponse<Unit>>

    suspend fun verificarDni(
        rol: String,
        dni: String,
        exceptoId: Int? = null,
    ): RespuestaApi<ApiResponse<Boolean>>

    suspend fun exportarCredenciales(
        rol: String,
        anio: Int? = null,
        esVerano: Boolean = false,
    ): RespuestaApi<ApiResponse<List<CredencialExportDto>>>

    suspend fun importarEstudiantes(
        request: ImportarEstudiantesRequest,
    ): RespuestaApi<ApiResponse<ImportarEstudiantesResponseDto>>

    suspend fun getCorreosRepetidos(): RespuestaApi<ApiResponse<List<CorreoApoderadoRepetidoDto>>>

    suspend fun getSedes(): RespuestaApi<ApiResponse<List<SedeSimpleDto>>>

    /** Typeahead de "Ver como". Exige USUARIOS_API_IMPERSONATE, no USUARIOS_API_MANAGE: un rol
     * que puede impersonar sin gestionar usuarios no tendría acceso a [listar]. */
    suspend fun buscarSujetosViewAs(
        rol: String,
        termino: String? = null,
    ): RespuestaApi<ApiResponse<ViewAsSujetosResultDto>>

    /** Capabilities efectivas del sujeto, mismo formato que `GET api/auth/capabilities`. */
    suspend fun getCapabilitiesViewAs(
        rol: String,
        entityId: Int,
    ): RespuestaApi<ApiResponse<List<CapabilityAuthDto>>>
}
