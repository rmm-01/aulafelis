package com.aulafelis.app.data.network.api

import com.aulafelis.app.data.network.dto.auth.BackupCodesResponseDto
import com.aulafelis.app.data.network.dto.auth.UsarBackupCodeRequest
import com.aulafelis.app.data.network.dto.auth.ResetearContrasenaRequest
import com.aulafelis.app.data.network.dto.auth.ResetearContrasenaResponse
import com.aulafelis.app.data.network.dto.auth.SolicitarOtpRequest
import com.aulafelis.app.data.network.dto.auth.SolicitarOtpResponse
import com.aulafelis.app.data.network.dto.auth.VerificarOtpRequest
import com.aulafelis.app.data.network.dto.auth.VerificarOtpResponse
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.RespuestaApi

interface PasswordRecoveryApi {

    suspend fun solicitarOtp(request: SolicitarOtpRequest): RespuestaApi<ApiResponse<SolicitarOtpResponse>>

    suspend fun verificarOtp(request: VerificarOtpRequest): RespuestaApi<ApiResponse<VerificarOtpResponse>>

    suspend fun resetearContrasena(request: ResetearContrasenaRequest): RespuestaApi<ApiResponse<ResetearContrasenaResponse>>

    suspend fun usarBackupCode(request: UsarBackupCodeRequest): RespuestaApi<ApiResponse<VerificarOtpResponse>>

    suspend fun generarBackupCodes(): RespuestaApi<ApiResponse<BackupCodesResponseDto>>

    suspend fun tieneBackupCodes(): RespuestaApi<ApiResponse<Boolean>>
}
