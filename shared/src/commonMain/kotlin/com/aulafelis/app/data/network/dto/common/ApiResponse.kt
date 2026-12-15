package com.aulafelis.app.data.network.dto.common

import kotlinx.serialization.Serializable

@Serializable
data class ApiResponse<T>(
    val success: Boolean = false,
    val data: T? = null,
    val message: String? = null,
    val errors: List<String>? = null,
    val errorCode: String? = null,
    val traceId: String? = null
)
