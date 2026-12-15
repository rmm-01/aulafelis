package com.aulanova.app

import androidx.compose.ui.window.ComposeUIViewController
import com.aulanova.app.core.di.moduloAulaNovaIos
import com.aulanova.app.core.logging.IosLogWriter
import com.aulanova.app.core.logging.Log
import com.aulanova.app.core.navigation.NavRoutes
import com.aulanova.app.core.session.OnboardingPreference
import com.aulanova.app.core.session.TokenStorage
import com.aulanova.app.core.session.ViewAsSessionHolder
import com.aulanova.app.ui.App
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.koin.core.context.startKoin
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask
import platform.UIKit.UIViewController

/**
 * El punto de entrada de iOS: el gemelo de `AulaNovaApp` + `MainActivity`, en 30 líneas.
 *
 * Desde Swift se usa así, dentro de un `UIViewControllerRepresentable`:
 *
 * ```swift
 * MainViewControllerKt.arrancar(baseUrl: "https://api.aulanova.test/", version: "2.22.0")
 * let vc = MainViewControllerKt.MainViewController()
 * ```
 *
 * [arrancar] y [MainViewController] están separados a propósito: SwiftUI puede reconstruir el
 * `UIViewControllerRepresentable` varias veces, y `startKoin` una segunda vez lanza
 * `KoinAppAlreadyStartedException`. Arrancar el contenedor va en el `init` del `App` de Swift, no
 * aquí.
 *
 * ---
 *
 * El grafo que arranca es el completo (`moduloAulaNovaIos`): APIs, DAO, repositorios y ViewModels
 * salen de `commonMain`, y de iOS solo la sesión, la base de Room, el cliente HTTP y los servicios
 * nativos. Lo que falta no son piezas del grafo sino implementaciones de verdad detrás de cuatro
 * de esos servicios — ver `moduloPlataformaIos`.
 */
private var koinIniciado = false

fun arrancar(baseUrl: String, version: String) {
    if (koinIniciado) return
    koinIniciado = true

    // La fachada de logging no escribe nada hasta que se le instala un writer, igual que en
    // `AulaNovaApp`. Sin esta línea los `Log.w` de los ViewModels se pierden en silencio.
    Log.writer = IosLogWriter

    startKoin {
        modules(
            moduloAulaNovaIos(
                directorioDocumentos = directorioDocumentos(),
                baseUrl = baseUrl,
                version = version,
            )
        )
    }
}

/**
 * El `UIViewController` que contiene la app entera. Todo lo que decide aquí es lo mismo que decide
 * `MainActivity.onCreate`, y por los mismos motivos (ver [App]).
 *
 * Falta, respecto a Android: la tipografía (hay que empaquetar los `.ttf` en `composeResources` —
 * las *downloadable fonts* de Play Services no existen en iOS) y los deep links, que llegarán por
 * `UNUserNotificationCenterDelegate` en vez de por `Intent`.
 */
fun MainViewController(): UIViewController = ComposeUIViewController {
    App(startDestination = calcularStartDestination())
}

/**
 * Las tres lecturas bloqueantes del arranque. En Android están en `onCreate`, antes de componer,
 * porque el destino inicial no puede decidirse a mitad de composición sin que se vea un parpadeo.
 *
 * `runBlocking` aquí es deliberado y del mismo tipo que el de `MainActivity`: son lecturas de disco
 * de unos pocos milisegundos, contra el hilo que de todos modos está esperando a que aparezca la
 * primera pantalla.
 */
private fun calcularStartDestination(): String {
    val koin = org.koin.core.context.GlobalContext.get()
    val tokenStorage = koin.get<TokenStorage>()
    val onboardingPreference = koin.get<OnboardingPreference>()
    val viewAsSessionHolder = koin.get<ViewAsSessionHolder>()

    val isLoggedIn = tokenStorage.isLoggedIn()

    // Token presente pero vencido: se limpia antes de arrancar, o la app quedaría con sesión a
    // medias. Ver la nota de expiración sin refresh token en `ui/auth/auth.md`.
    if (!isLoggedIn && tokenStorage.getTokenSync() != null) {
        runBlocking { tokenStorage.clear() }
        runBlocking { viewAsSessionHolder.salir() }
    }

    val onboardingHecho = runBlocking { onboardingPreference.completado.first() }
    if (isLoggedIn) runBlocking { viewAsSessionHolder.restaurar() }

    return when {
        !onboardingHecho -> NavRoutes.ONBOARDING
        isLoggedIn -> NavRoutes.HOME
        else -> NavRoutes.LOGIN
    }
}

/**
 * El directorio de documentos de la app, donde van la base de Room y los `DataStore`.
 *
 * `NSDocumentDirectory` y no `NSCachesDirectory` por lo que explica `crearBaseDatos`: iOS puede
 * vaciar `Caches` bajo presión de espacio, y una base a medio borrar no abre.
 */
private fun directorioDocumentos(): String =
    NSFileManager.defaultManager.URLForDirectory(
        directory = NSDocumentDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = false,
        error = null,
    )!!.path!!
