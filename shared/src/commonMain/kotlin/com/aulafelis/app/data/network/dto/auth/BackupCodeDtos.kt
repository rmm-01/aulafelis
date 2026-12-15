package com.aulafelis.app.data.network.dto.auth

import kotlinx.serialization.Serializable

@Serializable
data class UsarBackupCodeRequest(
    val dni: String,
    val rol: String,
    val code: String
)

@Serializable
data class BackupCodesResponseDto(
    val codes: List<String> = emptyList(),
    val mensaje: String? = null
)
