package com.aulafelis.app.domain.repository

import com.aulafelis.app.domain.model.AuthResult
import com.aulafelis.app.domain.model.UserSession

interface AuthRepository {
    suspend fun login(dni: String, contrasena: String, rol: String): AuthResult
    suspend fun logout(): Result<Unit>
    suspend fun cargarPermisos(): Result<List<String>>
    fun getSession(): UserSession?
    fun isLoggedIn(): Boolean
    suspend fun cambiarContrasena(contrasenaActual: String, nuevaContrasena: String): Result<String>
}
