package com.aulafelis.app.data.network.ktor.api

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.api.UsuariosApi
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
import com.aulafelis.app.data.network.ktor.aRespuesta
import com.aulafelis.app.data.network.ktor.cuerpo
import io.ktor.client.HttpClient
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.http.encodeURLPathPart

/** Implementación Ktor de [UsuariosApi]. Rutas verificadas por `ContratoKtorTest`. */
class UsuariosApiKtor(
    private val cliente: HttpClient,
) : UsuariosApi {

    override suspend fun listar(
        buscar: String?,
        rol: String?,
        estado: Boolean?,
        salonId: Int?,
        cursoId: Int?,
        page: Int?,
        pageSize: Int?,
        sortField: String?,
        sortOrder: String?,
    ): RespuestaApi<ApiResponse<List<UsuarioListItemDto>>> =
        cliente.get("api/sistema/usuarios/listar") {
            // El backend espera "search", no "buscar" (`UsuariosController.ListarUsuarios`,
            // `[FromQuery] string? search`) — nombre distinto al del parámetro Kotlin, que se deja
            // así porque es el que usan sus llamadores.
            parameter("search", buscar)
            parameter("rol", rol)
            parameter("estado", estado)
            parameter("salonId", salonId)
            parameter("cursoId", cursoId)
            parameter("page", page)
            parameter("pageSize", pageSize)
            parameter("sortField", sortField)
            parameter("sortOrder", sortOrder)
        }.aRespuesta()

    override suspend fun getDetalle(
        rol: String,
        id: Int,
    ): RespuestaApi<ApiResponse<UsuarioDetalleDto>> =
        cliente.get("api/sistema/usuarios/${rol.encodeURLPathPart()}/$id").aRespuesta()

    override suspend fun toggleEstado(
        rol: String,
        id: Int,
        body: CambiarEstadoRequest,
    ): RespuestaApi<ApiResponse<Unit>> =
        cliente.patch("api/sistema/usuarios/${rol.encodeURLPathPart()}/$id/estado") {
            cuerpo(body)
        }.aRespuesta()

    override suspend fun getEstadisticas(): RespuestaApi<ApiResponse<UsuariosStatsDto>> =
        cliente.get("api/sistema/usuarios/estadisticas").aRespuesta()

    override suspend fun crear(
        request: CrearUsuarioRequest,
    ): RespuestaApi<ApiResponse<Unit>> =
        cliente.post("api/sistema/usuarios/crear") {
            cuerpo(request)
        }.aRespuesta()

    override suspend fun actualizar(
        rol: String,
        id: Int,
        request: ActualizarUsuarioRequest,
    ): RespuestaApi<ApiResponse<Unit>> =
        cliente.put("api/sistema/usuarios/${rol.encodeURLPathPart()}/$id") {
            cuerpo(request)
        }.aRespuesta()

    override suspend fun eliminar(
        rol: String,
        id: Int,
    ): RespuestaApi<ApiResponse<Unit>> =
        cliente.delete("api/sistema/usuarios/${rol.encodeURLPathPart()}/$id").aRespuesta()

    override suspend fun verificarDni(
        rol: String,
        dni: String,
        exceptoId: Int?,
    ): RespuestaApi<ApiResponse<Boolean>> =
        cliente.get("api/sistema/usuarios/verificar-dni/${rol.encodeURLPathPart()}/${dni.encodeURLPathPart()}") {
            parameter("exceptoId", exceptoId)
        }.aRespuesta()

    override suspend fun exportarCredenciales(
        rol: String,
        anio: Int?,
        esVerano: Boolean,
    ): RespuestaApi<ApiResponse<List<CredencialExportDto>>> =
        cliente.get("api/sistema/usuarios/exportar-credenciales/${rol.encodeURLPathPart()}") {
            parameter("anio", anio)
            parameter("esVerano", esVerano)
        }.aRespuesta()

    override suspend fun importarEstudiantes(
        request: ImportarEstudiantesRequest,
    ): RespuestaApi<ApiResponse<ImportarEstudiantesResponseDto>> =
        cliente.post("api/sistema/usuarios/importar") {
            cuerpo(request)
        }.aRespuesta()

    override suspend fun getCorreosRepetidos(): RespuestaApi<ApiResponse<List<CorreoApoderadoRepetidoDto>>> =
        cliente.get("api/administracion/estudiantes/correos-repetidos").aRespuesta()

    override suspend fun getSedes(): RespuestaApi<ApiResponse<List<SedeSimpleDto>>> =
        cliente.get("api/sistema/sedes").aRespuesta()

    override suspend fun buscarSujetosViewAs(
        rol: String,
        termino: String?,
    ): RespuestaApi<ApiResponse<ViewAsSujetosResultDto>> =
        cliente.get("api/view-as/sujetos") {
            parameter("rol", rol)
            parameter("termino", termino)
        }.aRespuesta()

    override suspend fun getCapabilitiesViewAs(
        rol: String,
        entityId: Int,
    ): RespuestaApi<ApiResponse<List<CapabilityAuthDto>>> =
        cliente.get("api/view-as/sujetos/${rol.encodeURLPathPart()}/$entityId/capabilities").aRespuesta()
}
