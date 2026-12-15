package com.aulanova.app.data.network.api

import com.aulanova.app.data.network.dto.auth.BackupCodesResponseDto
import com.aulanova.app.data.network.dto.auth.UsarBackupCodeRequest
import com.aulanova.app.data.network.dto.auth.ResetearContrasenaRequest
import com.aulanova.app.data.network.dto.auth.ResetearContrasenaResponse
import com.aulanova.app.data.network.dto.auth.SolicitarOtpRequest
import com.aulanova.app.data.network.dto.auth.SolicitarOtpResponse
import com.aulanova.app.data.network.dto.auth.VerificarOtpRequest
import com.aulanova.app.data.network.dto.auth.VerificarOtpResponse
import com.aulanova.app.data.network.dto.common.ApiResponse
import com.aulanova.app.data.network.RespuestaApi

interface PasswordRecoveryApi {

    suspend fun solicitarOtp(request: SolicitarOtpRequest): RespuestaApi<ApiResponse<SolicitarOtpResponse>>

    suspend fun verificarOtp(request: VerificarOtpRequest): RespuestaApi<ApiResponse<VerificarOtpResponse>>

    suspend fun resetearContrasena(request: ResetearContrasenaRequest): RespuestaApi<ApiResponse<ResetearContrasenaResponse>>

    suspend fun usarBackupCode(request: UsarBackupCodeRequest): RespuestaApi<ApiResponse<VerificarOtpResponse>>

    suspend fun generarBackupCodes(): RespuestaApi<ApiResponse<BackupCodesResponseDto>>

    suspend fun tieneBackupCodes(): RespuestaApi<ApiResponse<Boolean>>
}
