package com.aulafelis.app.core.di

import com.aulafelis.app.core.accesos.AccesosRapidosNoOp
import com.aulafelis.app.core.accesos.AccesosRapidos
import com.aulafelis.app.core.InfoApp
import com.aulafelis.app.core.archivos.LectorArchivos
import com.aulafelis.app.core.archivos.LectorArchivosIos
import com.aulafelis.app.core.archivos.VisorArchivos
import com.aulafelis.app.core.archivos.VisorArchivosIos
import com.aulafelis.app.core.mensajeria.CanalChat
import com.aulafelis.app.core.mensajeria.ClienteSignalR
import com.aulafelis.app.core.network.EstadoConexion
import com.aulafelis.app.core.network.EstadoConexionSiempreEnLinea
import com.aulafelis.app.core.portapapeles.Portapapeles
import com.aulafelis.app.core.portapapeles.PortapapelesIos
import com.aulafelis.app.core.push.SuscripcionPush
import com.aulafelis.app.core.push.SuscripcionPushNoOp
import com.aulafelis.app.core.session.OnboardingPreference
import com.aulafelis.app.core.session.PermisosStorage
import com.aulafelis.app.core.session.Sesion
import com.aulafelis.app.core.session.SesionEfectiva
import com.aulafelis.app.core.session.SesionEfectivaImpl
import com.aulafelis.app.core.session.SessionManager
import com.aulafelis.app.core.session.TokenStorage
import com.aulafelis.app.core.session.ViewAsSessionHolder
import com.aulafelis.app.core.di.koin.moduloApis
import com.aulafelis.app.core.di.koin.moduloDaos
import com.aulafelis.app.core.di.koin.moduloRepositorios
import com.aulafelis.app.core.di.koin.moduloViewModels
import com.aulafelis.app.core.storage.AlmacenEnMemoriaProvisional
import com.aulafelis.app.core.storage.crearPreferencias
import com.aulafelis.app.data.local.crearBaseDatos
import com.aulafelis.app.data.network.ktor.ManejoSesion
import com.aulafelis.app.data.network.ktor.crearAulaFelisHttpClient
import com.aulafelis.app.ui.theme.ThemePreference
import io.ktor.client.engine.darwin.Darwin
import org.koin.core.module.Module
import org.koin.dsl.module

/**
 * El módulo de plataforma de iOS: el gemelo de `moduloNucleo` + `moduloDatos` + la parte del
 * cliente HTTP de `moduloRed`, que en Android viven en `:app/core/di/koin/ModulosKoin.kt`.
 *
 * **Andamiaje de la fase 6.** Compila y arranca, pero las implementaciones que inyecta son las
 * provisionales de `iosMain`: sesión en memoria, sin push, sin tiempo real y sin archivos. Sirve
 * para levantar la app en el simulador y ver la pantalla de login contra el backend real; a
 * medida que se escriban las implementaciones de verdad, se sustituyen aquí y nada más cambia.
 *
 * Recibe por parámetro lo que en Android salía de `androidContext()` y de `BuildConfig`:
 * [directorioDocumentos], [baseUrl] y [version] (que en iOS sale del `Info.plist`).
 *
 * ---
 *
 * El resto del grafo —las 38 `Api`, los DAO, los repositorios y los 45 ViewModels— ya vive en
 * `commonMain` y entra por [moduloAulaFelisIos]. Aquí solo está lo que de verdad decide la plataforma.
 *
 * ---
 *
 * El manejo del 401 —cerrar sesión de forma ordenada cuando el JWT de 3h caduca— entra por
 * `ManejoSesion`, que es el plugin `SesionExpirada` de `commonMain`. Era un `Authenticator` de
 * OkHttp y no tenía equivalente en Darwin; ahora iOS lo hereda con las mismas reglas y los mismos
 * tests que Android.
 */
fun moduloPlataformaIos(
    directorioDocumentos: String,
    baseUrl: String,
    version: String,
): Module = module {

    // --- Sesión y preferencias -------------------------------------------------------------
    single { TokenStorage(AlmacenEnMemoriaProvisional()) }
    single<Sesion> { get<TokenStorage>() }
    single { SessionManager() }
    single { PermisosStorage(AlmacenEnMemoriaProvisional()) }
    single { OnboardingPreference(crearPreferencias(directorioDocumentos, "onboarding")) }
    single { ThemePreference(crearPreferencias(directorioDocumentos, "settings")) }
    single { ViewAsSessionHolder(crearPreferencias(directorioDocumentos, "view_as")) }
    single<SesionEfectiva> { SesionEfectivaImpl(get(), get()) }
    single {
        InfoApp(
            version = version,
            plataforma = "ios",
            // Nulo hasta que la app tenga ficha en el App Store: con un ID inventado, el boton
            // "Actualizar" abriria una pagina de error. El backend puede mandar la URL buena en
            // `urlTienda` y entonces esto no se usa.
            urlTienda = null,
        )
    }

    // --- Servicios de plataforma -----------------------------------------------------------
    single<EstadoConexion> { EstadoConexionSiempreEnLinea() }
    single<Portapapeles> { PortapapelesIos() }
    single<SuscripcionPush> { SuscripcionPushNoOp() }
    single<AccesosRapidos> { AccesosRapidosNoOp() }
    // Ya no es un no-op: `ClienteSignalR` esta en `commonMain` y habla el protocolo del hub sobre
    // el WebSocket de Ktor, asi que iOS tiene mensajeria en vivo sin escribir una linea de Swift.
    single<CanalChat> {
        ClienteSignalR(
            cliente = get(),
            baseUrl = baseUrl,
            permisos = get(),
            tokenActual = get<TokenStorage>()::getTokenSync,
        )
    }
    single<LectorArchivos> { LectorArchivosIos() }
    single<VisorArchivos> { VisorArchivosIos() }

    // --- Base de datos ---------------------------------------------------------------------
    // Solo la base: los cuatro DAO salen de `moduloDaos`, que es comun.
    single { crearBaseDatos(directorioDocumentos) }

    // --- Cliente HTTP ----------------------------------------------------------------------
    // El engine es lo único que cambia respecto a Android; los plugins (auth, idempotencia,
    // trazabilidad, logging) están en `crearAulaFelisHttpClient`, que es común.
    single {
        crearAulaFelisHttpClient(
            engine = Darwin.create(),
            baseUrl = baseUrl,
            tokenActual = get<TokenStorage>()::getTokenSync,
            identidadSuplantada = get<ViewAsSessionHolder>()::activaSync,
            manejoSesion = ManejoSesion(get(), get()),
        )
    }
}

/**
 * La raíz del grafo de iOS, gemela de `moduloAulaFelis` en `:app`: lo de esta plataforma más los
 * cuatro módulos comunes.
 *
 * Se usa `includes()` por lo mismo que en Android — `verify()` mira los módulos de una `List` cada
 * uno por su cuenta, y este grafo los cruza.
 */
fun moduloAulaFelisIos(
    directorioDocumentos: String,
    baseUrl: String,
    version: String,
): Module = module {
    includes(
        moduloPlataformaIos(directorioDocumentos, baseUrl, version),
        moduloApis,
        moduloDaos,
        moduloRepositorios,
        moduloViewModels,
    )
}
