package com.aulafelis.app.domain.model

sealed class AuthResult {
    data class Success(val session: UserSession) : AuthResult()
    data class Error(val mensaje: String = "Error desconocido", val errorCode: String? = null) : AuthResult()
}
