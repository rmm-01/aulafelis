package com.aulafelis.app.data.network.ktor.api

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.api.AuthApi
import com.aulafelis.app.data.network.dto.auth.CambiarContrasenaRequest
import com.aulafelis.app.data.network.dto.auth.CapabilityAuthDto
import com.aulafelis.app.data.network.dto.auth.LoginRequest
import com.aulafelis.app.data.network.dto.auth.LoginResponseDto
import com.aulafelis.app.data.network.dto.auth.RefreshRequest
import com.aulafelis.app.data.network.dto.auth.RefreshResponseDto
import com.aulafelis.app.data.network.dto.auth.StoredSessionDto
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.ktor.aRespuesta
import com.aulafelis.app.data.network.ktor.cuerpo
import io.ktor.client.HttpClient
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.http.encodeURLPathPart
import kotlinx.serialization.json.JsonElement

/**
 * Implementación Ktor de [AuthApi]. Las rutas están congeladas en
 * `app/src/test/resources/contrato-http.txt` y las verifica `ContratoAuthKtorTest`.
 */
class AuthApiKtor(
    private val cliente: HttpClient,
) : AuthApi {

    override suspend fun login(request: LoginRequest): RespuestaApi<ApiResponse<LoginResponseDto>> =
        cliente.post("api/auth/mobile/login") { cuerpo(request) }.aRespuesta()

    override suspend fun refresh(request: RefreshRequest): RespuestaApi<RefreshResponseDto> =
        cliente.post("api/auth/refresh") { cuerpo(request) }.aRespuesta()

    override suspend fun logout(): RespuestaApi<Unit> =
        cliente.post("api/auth/logout").aRespuesta()

    override suspend fun getPerfil(): RespuestaApi<ApiResponse<JsonElement>> =
        cliente.get("api/auth/perfil").aRespuesta()

    override suspend fun cambiarContrasena(
        request: CambiarContrasenaRequest,
    ): RespuestaApi<ApiResponse<JsonElement>> =
        cliente.put("api/auth/perfil/contrasena") { cuerpo(request) }.aRespuesta()

    override suspend fun getCapabilities(): RespuestaApi<ApiResponse<List<CapabilityAuthDto>>> =
        cliente.get("api/auth/capabilities").aRespuesta()

    override suspend fun getSessions(): RespuestaApi<ApiResponse<List<StoredSessionDto>>> =
        cliente.get("api/auth/sessions").aRespuesta()

    override suspend fun deleteSession(sessionId: String): RespuestaApi<ApiResponse<JsonElement>> =
        cliente.delete("api/auth/sessions/${sessionId.encodeURLPathPart()}").aRespuesta()
}
