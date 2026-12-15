package com.aulafelis.app.data.repository

import com.aulafelis.app.data.network.extensions.errorMessage
import com.aulafelis.app.core.logging.Log
import com.aulafelis.app.core.mensajeria.CanalChat
import com.aulafelis.app.core.push.SuscripcionPush
import com.aulafelis.app.core.session.TokenStorage
import com.aulafelis.app.data.network.api.AuthApi
import com.aulafelis.app.data.network.dto.auth.CambiarContrasenaRequest
import com.aulafelis.app.data.network.dto.auth.LoginRequest
import com.aulafelis.app.data.network.serialization.AulaFelisJson
import com.aulafelis.app.domain.model.AuthResult
import com.aulafelis.app.domain.model.UserSession
import com.aulafelis.app.domain.repository.AuthRepository
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class AuthRepositoryImpl(
    private val authApi: AuthApi,
    private val tokenStorage: TokenStorage,
    private val fcmTopicManager: SuscripcionPush,
    private val chatHubManager: CanalChat,
    private val datosLocales: DatosLocales
) : AuthRepository {

    override suspend fun login(dni: String, contrasena: String, rol: String): AuthResult {
        return try {
            val response = authApi.login(LoginRequest(dni = dni, contrasena = contrasena, rol = rol))
            if (response.isSuccessful) {
                val body = response.body()
                val data = body?.data
                if (body?.success == true && data != null && data.success) {
                    tokenStorage.saveToken(data.token)
                    data.refreshToken?.let { tokenStorage.saveRefreshToken(it) }
                    Log.d("AuthRepo", "Login OK — token[${data.token.take(20)}...] refreshToken=${data.refreshToken != null}")
                    tokenStorage.saveUserInfo(
                        rol = data.rol,
                        nombreCompleto = data.nombreCompleto,
                        entityId = data.entityId,
                        sedeId = data.sedeId,
                        dni = dni
                    )
                    runCatching { fcmTopicManager.suscribir(data.rol, dni) }
                datosLocales.prepararPara("${data.rol}:$dni")
                    AuthResult.Success(
                        UserSession(
                            token = data.token,
                            rol = data.rol,
                            nombreCompleto = data.nombreCompleto,
                            entityId = data.entityId,
                            sedeId = data.sedeId
                        )
                    )
                } else {
                    AuthResult.Error(body?.message?.takeIf { it.isNotBlank() } ?: data?.mensaje?.takeIf { it.isNotBlank() } ?: "Error al iniciar sesión")
                }
            } else {
                // El backend explica el 401 en `detail` (cuenta bloqueada, rol incorrecto…);
                // los textos fijos quedan solo para cuando no manda nada.
                AuthResult.Error(response.errorMessage(when (response.code()) {
                    401 -> "Credenciales inválidas"
                    403 -> "Sin acceso para este rol"
                    else -> "Error del servidor (${response.code()})"
                }))
            }
        } catch (e: Exception) {
            AuthResult.Error("Sin conexión: ${e.message}")
        }
    }

    override suspend fun logout(): Result<Unit> {
        return try {
            val rol = tokenStorage.getRol()
            val dni = tokenStorage.getDni()
            authApi.logout()
            if (rol != null && dni != null) runCatching { fcmTopicManager.desuscribir(rol, dni) }
            chatHubManager.desconectar()
            tokenStorage.clear()
            datosLocales.borrarTodo()
            Result.success(Unit)
        } catch (e: Exception) {
            tokenStorage.clear()
            datosLocales.borrarTodo()
            Result.success(Unit)
        }
    }

    override suspend fun cargarPermisos(): Result<List<String>> {
        return try {
            val response = authApi.getCapabilities()
            if (response.isSuccessful) {
                val capabilities = response.body()?.data?.map { it.codigo } ?: emptyList()
                Result.success(capabilities)
            } else {
                Result.failure(Exception("Error al cargar permisos: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override fun getSession(): UserSession? {
        if (!tokenStorage.isLoggedIn()) return null
        return UserSession(
            token = tokenStorage.getTokenSync() ?: return null,
            rol = tokenStorage.getRol() ?: return null,
            nombreCompleto = tokenStorage.getNombre() ?: "",
            entityId = tokenStorage.getEntityId(),
            sedeId = tokenStorage.getSedeId()
        )
    }

    override fun isLoggedIn(): Boolean = tokenStorage.isLoggedIn()

    override suspend fun cambiarContrasena(contrasenaActual: String, nuevaContrasena: String): Result<String> {
        return try {
            val response = authApi.cambiarContrasena(
                CambiarContrasenaRequest(contrasenaActual, nuevaContrasena)
            )
            if (response.isSuccessful) {
                Result.success(response.body()?.message ?: "Contraseña actualizada correctamente")
            } else {
                val errorBody = response.errorBody
                val mensaje = try {
                    val obj = AulaFelisJson.parseToJsonElement(errorBody.orEmpty()).jsonObject
                    (obj["mensaje"] ?: obj["detail"])?.jsonPrimitive?.contentOrNull
                } catch (_: Exception) { null }
                Result.failure(Exception(mensaje ?: "Error al cambiar contraseña"))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Error de conexión: ${e.message}"))
        }
    }
}
