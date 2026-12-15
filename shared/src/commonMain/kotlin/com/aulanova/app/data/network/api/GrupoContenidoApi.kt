package com.aulanova.app.data.network.api

import com.aulanova.app.data.network.RespuestaApi
import com.aulanova.app.data.network.dto.common.ApiResponse
import com.aulanova.app.data.network.dto.contenido.ActualizarGrupoRequest
import com.aulanova.app.data.network.dto.contenido.AsignarEstudiantesGrupoRequest
import com.aulanova.app.data.network.dto.contenido.CalificarGruposLoteRequest
import com.aulanova.app.data.network.dto.contenido.ConfigurarMaxEstudiantesRequest
import com.aulanova.app.data.network.dto.contenido.CrearGrupoRequest
import com.aulanova.app.data.network.dto.contenido.GrupoContenidoDto
import com.aulanova.app.data.network.dto.contenido.GruposResumenDto
import kotlinx.serialization.json.JsonElement

interface GrupoContenidoApi {

    suspend fun getGrupos(
        contenidoId: Int,
    ): RespuestaApi<ApiResponse<GruposResumenDto>>

    suspend fun crearGrupo(
        request: CrearGrupoRequest,
    ): RespuestaApi<ApiResponse<GrupoContenidoDto>>

    suspend fun actualizarGrupo(
        grupoId: Int,
        request: ActualizarGrupoRequest,
    ): RespuestaApi<ApiResponse<JsonElement>>

    suspend fun eliminarGrupo(
        grupoId: Int,
    ): RespuestaApi<ApiResponse<Unit>>

    suspend fun asignarEstudiantes(
        grupoId: Int,
        request: AsignarEstudiantesGrupoRequest,
    ): RespuestaApi<ApiResponse<Unit>>

    suspend fun removerEstudiante(
        grupoId: Int,
        estudianteId: Int,
    ): RespuestaApi<ApiResponse<Unit>>

    suspend fun configurarMax(
        contenidoId: Int,
        request: ConfigurarMaxEstudiantesRequest,
    ): RespuestaApi<ApiResponse<Unit>>

    suspend fun calificarGruposLote(
        calificacionId: Int,
        request: CalificarGruposLoteRequest,
    ): RespuestaApi<ApiResponse<Unit>>
}
