package com.aulanova.app.data.network.ktor.api

import com.aulanova.app.data.network.RespuestaApi
import com.aulanova.app.data.network.api.PasswordRecoveryApi
import com.aulanova.app.data.network.dto.auth.BackupCodesResponseDto
import com.aulanova.app.data.network.dto.auth.ResetearContrasenaRequest
import com.aulanova.app.data.network.dto.auth.ResetearContrasenaResponse
import com.aulanova.app.data.network.dto.auth.SolicitarOtpRequest
import com.aulanova.app.data.network.dto.auth.SolicitarOtpResponse
import com.aulanova.app.data.network.dto.auth.UsarBackupCodeRequest
import com.aulanova.app.data.network.dto.auth.VerificarOtpRequest
import com.aulanova.app.data.network.dto.auth.VerificarOtpResponse
import com.aulanova.app.data.network.dto.common.ApiResponse
import com.aulanova.app.data.network.ktor.aRespuesta
import com.aulanova.app.data.network.ktor.cuerpo
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.post

/** Implementación Ktor de [PasswordRecoveryApi]. Rutas verificadas por `ContratoAuthKtorTest`. */
class PasswordRecoveryApiKtor(
    private val cliente: HttpClient,
) : PasswordRecoveryApi {

    override suspend fun solicitarOtp(request: SolicitarOtpRequest): RespuestaApi<ApiResponse<SolicitarOtpResponse>> =
        cliente.post("api/auth/recuperar/solicitar-otp") { cuerpo(request) }.aRespuesta()

    override suspend fun verificarOtp(request: VerificarOtpRequest): RespuestaApi<ApiResponse<VerificarOtpResponse>> =
        cliente.post("api/auth/recuperar/verificar-otp") { cuerpo(request) }.aRespuesta()

    override suspend fun resetearContrasena(
        request: ResetearContrasenaRequest,
    ): RespuestaApi<ApiResponse<ResetearContrasenaResponse>> =
        cliente.post("api/auth/recuperar/resetear") { cuerpo(request) }.aRespuesta()

    override suspend fun usarBackupCode(
        request: UsarBackupCodeRequest,
    ): RespuestaApi<ApiResponse<VerificarOtpResponse>> =
        cliente.post("api/auth/recuperar/backup-code") { cuerpo(request) }.aRespuesta()

    override suspend fun generarBackupCodes(): RespuestaApi<ApiResponse<BackupCodesResponseDto>> =
        cliente.post("api/auth/recuperar/generar-backup").aRespuesta()

    override suspend fun tieneBackupCodes(): RespuestaApi<ApiResponse<Boolean>> =
        cliente.get("api/auth/recuperar/tiene-backup").aRespuesta()
}
