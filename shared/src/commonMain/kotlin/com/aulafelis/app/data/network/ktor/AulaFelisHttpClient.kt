package com.aulafelis.app.data.network.ktor

import com.aulafelis.app.core.logging.Log
import com.aulafelis.app.data.network.serialization.AulaFelisJson
import com.aulafelis.app.domain.model.ViewAsIdentity
import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.plugins.websocket.WebSockets
import io.ktor.client.request.header
import io.ktor.serialization.kotlinx.json.json

/**
 * Construye el [HttpClient] que reemplaza a Retrofit.
 *
 * Los tres interceptors de OkHttp que escribían headers se portan aquí porque son código que
 * tiene que viajar a `commonMain`: `AuthInterceptor` y `ViewAsInterceptor` caben en
 * [defaultRequest], `IdempotencyInterceptor` es el plugin [Idempotencia].
 *
 * El cuarto, `TokenAuthenticator`, era un `okhttp3.Authenticator` y tardó más en bajar: ahora es
 * el plugin [SesionExpirada] y entra por [manejoSesion]. Del engine OkHttp solo queda lo que de
 * verdad es suyo — la caché de disco, el trust-all de debug y el logging redactado.
 *
 * @param engine se inyecta para poder sustituirlo por `MockEngine` en los tests y verificar la
 *   request que sale, que es justo lo que los 722 tests actuales no cubren.
 * @param tokenActual y [identidadSuplantada] son funciones, no `TokenStorage`/`ViewAsSessionHolder`.
 *   Esas dos clases guardan en EncryptedSharedPreferences y DataStore, o sea que son de Android; el
 *   cliente solo necesita *leer* el valor. Pasando la lectura, esta función entera se queda en
 *   `commonMain` y el cableado (`tokenStorage::getTokenSync`) vive en el módulo de Koin.
 */
fun crearAulaFelisHttpClient(
    engine: HttpClientEngine,
    baseUrl: String,
    tokenActual: () -> String?,
    identidadSuplantada: () -> ViewAsIdentity?,
    manejoSesion: ManejoSesion? = null,
): HttpClient = HttpClient(engine) {
    // Un 4xx/5xx no debe lanzar: el código de estado es parte del contrato (400 = regla de
    // negocio, 403 = sin permiso) y `ResponseExt` ya lo traduce a mensaje de usuario.
    expectSuccess = false

    install(ContentNegotiation) {
        json(AulaFelisJson)
    }

    install(HttpTimeout) {
        requestTimeoutMillis = 60_000
        connectTimeoutMillis = 30_000
        socketTimeoutMillis = 60_000
    }

    // El transporte del hub de mensajería (`ClienteSignalR`). Va en este mismo cliente y no en uno
    // aparte para que el `negotiate` y el handshake del socket lleven el `Authorization` de
    // `defaultRequest`, y para compartir el engine.
    install(WebSockets)

    install(Idempotencia)

    // Va después de `Idempotencia` a propósito: el reintento tras un refresh reenvía la misma
    // request, y la key ya calculada viaja con ella — que es justo lo que el backend espera para
    // no ejecutar dos veces la misma mutación.
    install(SesionExpirada) {
        manejo = manejoSesion
    }

    defaultRequest {
        url(baseUrl)

        tokenActual()?.let { token ->
            header("Authorization", "Bearer $token")
        } ?: Log.w("AulaFelisHttpClient", "Token NULL para request: ${url.rutaCodificada()}")

        // El backend (`BaseApiController.ResolveViewAsIdentity`) valida capability + rol
        // coincidente; cualquier fallo es 403, sin caer de vuelta a la identidad real.
        identidadSuplantada()?.let { activa ->
            header("X-View-As-Entity-Id", activa.entityId.toString())
            header("X-View-As-Rol", activa.rol)
        }
    }
}
