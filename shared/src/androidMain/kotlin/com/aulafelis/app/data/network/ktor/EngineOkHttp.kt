package com.aulafelis.app.data.network.ktor

import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp
import okhttp3.Cache
import okhttp3.CacheControl
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import java.io.File
import java.security.SecureRandom
import java.security.cert.X509Certificate
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager

/**
 * El engine de Ktor para Android, y **el único sitio del proyecto donde se nombra OkHttp** para
 * hablar de HTTP de aplicación.
 *
 * La frontera importa de cara a la fase 3: [crearAulaFelisHttpClient] no sabe qué engine recibe, así
 * que puede viajar a `commonMain` tal cual. Todo lo que es específico de la plataforma —caché de
 * disco y sobre todo el `SSLContext` de `javax.net.ssl`, que no existe en Kotlin/Native— queda
 * encerrado en este archivo. En iOS el equivalente es Darwin, con su propio manejo de confianza.
 *
 * El `Authenticator` que recibía ya no está: el manejo del 401 es ahora el plugin
 * `SesionExpirada`, en `commonMain`, y por eso iOS lo hereda sin escribir nada.
 *
 * @param debug se pasa explícito en vez de leer `BuildConfig` aquí: `BuildConfig` es código
 *   generado por AGP y no existe fuera del módulo de app.
 */
fun crearEngineOkHttp(
    cacheDir: File,
    debug: Boolean,
): HttpClientEngine = OkHttp.create {
    config {
        cache(Cache(File(cacheDir, "http_cache_ktor"), CACHE_MAX_BYTES))

        // El backend no manda Cache-Control en los GET; sin esta reescritura la caché de disco
        // existe pero nunca acierta.
        addNetworkInterceptor { chain ->
            val respuesta = chain.proceed(chain.request())
            if (chain.request().method == "GET") {
                respuesta.newBuilder()
                    .header(
                        "Cache-Control",
                        CacheControl.Builder().maxAge(REVALIDAR_GET_SEGUNDOS, TimeUnit.SECONDS)
                            .build().toString()
                    )
                    .removeHeader("Pragma")
                    .build()
            } else respuesta
        }

        if (debug) {
            confiarEnCualquierCertificado()
            addInterceptor(crearLoggingRedactado())
        }
    }
}

private const val CACHE_MAX_BYTES = 50L * 1024 * 1024
private const val REVALIDAR_GET_SEGUNDOS = 60

internal fun crearLoggingRedactado(): HttpLoggingInterceptor = HttpLoggingInterceptor().apply {
    level = HttpLoggingInterceptor.Level.BODY
    redactHeader("Authorization")
    redactHeader("Cookie")
    redactHeader("Set-Cookie")
}

/**
 * Acepta cualquier certificado: el backend local (`https://127.0.0.1:5090`) usa uno
 * autofirmado y el emulador no tiene forma de confiar en él.
 *
 * **Solo se llama con `BuildConfig.DEBUG`.** En release nunca entra a este camino, y R8 elimina la
 * función entera del APK porque `debug` es una constante que se propaga.
 */
internal fun OkHttpClient.Builder.confiarEnCualquierCertificado(): OkHttpClient.Builder {
    val confiarEnTodo = arrayOf<TrustManager>(object : X509TrustManager {
        override fun checkClientTrusted(chain: Array<X509Certificate>, authType: String) {}
        override fun checkServerTrusted(chain: Array<X509Certificate>, authType: String) {}
        override fun getAcceptedIssuers(): Array<X509Certificate> = arrayOf()
    })
    val sslContext = SSLContext.getInstance("TLS").apply {
        init(null, confiarEnTodo, SecureRandom())
    }
    return sslSocketFactory(sslContext.socketFactory, confiarEnTodo[0] as X509TrustManager)
        .hostnameVerifier { _, _ -> true }
}
