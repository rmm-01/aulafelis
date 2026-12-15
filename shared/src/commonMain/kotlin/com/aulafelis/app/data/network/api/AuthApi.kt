package com.aulafelis.app.data.network.api

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.dto.auth.CambiarContrasenaRequest
import com.aulafelis.app.data.network.dto.auth.CapabilityAuthDto
import com.aulafelis.app.data.network.dto.auth.LoginRequest
import com.aulafelis.app.data.network.dto.auth.LoginResponseDto
import com.aulafelis.app.data.network.dto.auth.RefreshRequest
import com.aulafelis.app.data.network.dto.auth.RefreshResponseDto
import com.aulafelis.app.data.network.dto.auth.StoredSessionDto
import com.aulafelis.app.data.network.dto.common.ApiResponse
import kotlinx.serialization.json.JsonElement

/**
 * La interfaz sobrevive a la migración a Ktor: era el punto de mock de los tests y el seam de DI.
 * Lo que cambia es quién la implementa — antes el proxy generado por Retrofit, ahora
 * [com.aulafelis.app.data.network.ktor.api.AuthApiKtor].
 *
 * Los cuerpos que antes se tipaban como `Any` pasan a [JsonElement]: kotlinx no tiene serializer
 * para `Any`, y ninguno de estos endpoints tiene un llamador que lea `data` — solo `message`.
 */
interface AuthApi {

    suspend fun login(request: LoginRequest): RespuestaApi<ApiResponse<LoginResponseDto>>

    /**
     * Sin llamadores: en móvil no hay refresh token. Si algún día lo hubiera, quien lo use es el
     * parámetro `refrescar` de `ManejoSesion`, que necesita un cliente sin el plugin del 401 para
     * no reentrar. Se conserva para no mezclar la limpieza con la migración.
     */
    suspend fun refresh(request: RefreshRequest): RespuestaApi<RefreshResponseDto>

    suspend fun logout(): RespuestaApi<Unit>

    /** Sin llamadores. Ver la nota de [refresh]. */
    suspend fun getPerfil(): RespuestaApi<ApiResponse<JsonElement>>

    suspend fun cambiarContrasena(request: CambiarContrasenaRequest): RespuestaApi<ApiResponse<JsonElement>>

    suspend fun getCapabilities(): RespuestaApi<ApiResponse<List<CapabilityAuthDto>>>

    suspend fun getSessions(): RespuestaApi<ApiResponse<List<StoredSessionDto>>>

    suspend fun deleteSession(sessionId: String): RespuestaApi<ApiResponse<JsonElement>>
}
