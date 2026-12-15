package com.aulafelis.app.core.di.koin

import com.aulafelis.app.core.accesos.AccesosRapidosAndroid
import com.aulafelis.app.core.accesos.AccesosRapidos
import com.aulafelis.app.BuildConfig
import com.aulafelis.app.core.archivos.AndroidLectorArchivos
import com.aulafelis.app.core.archivos.AndroidVisorArchivos
import com.aulafelis.app.core.archivos.LectorArchivos
import com.aulafelis.app.core.archivos.VisorArchivos
import com.aulafelis.app.core.InfoApp
import com.aulafelis.app.core.mensajeria.CanalChat
import com.aulafelis.app.core.mensajeria.ClienteSignalR
import com.aulafelis.app.core.network.ConnectivityObserver
import com.aulafelis.app.core.portapapeles.Portapapeles
import com.aulafelis.app.core.portapapeles.PortapapelesAndroid
import com.aulafelis.app.core.network.EstadoConexion
import com.aulafelis.app.core.push.LocalTopicManager
import com.aulafelis.app.core.push.SuscripcionPush
import com.aulafelis.app.core.session.OnboardingPreference
import com.aulafelis.app.core.storage.AlmacenSharedPreferences
import com.aulafelis.app.core.storage.crearPreferencias
import com.aulafelis.app.core.session.PermisosStorage
import com.aulafelis.app.core.session.Sesion
import com.aulafelis.app.core.session.SesionEfectiva
import com.aulafelis.app.core.session.SesionEfectivaImpl
import com.aulafelis.app.core.session.SessionManager
import com.aulafelis.app.core.session.TokenStorage
import com.aulafelis.app.core.session.ViewAsSessionHolder
import com.aulafelis.app.data.local.crearBaseDatos
import com.aulafelis.app.data.network.ktor.ManejoSesion
import com.aulafelis.app.data.network.ktor.crearAulaFelisHttpClient
import com.aulafelis.app.data.network.ktor.crearEngineOkHttp
import com.aulafelis.app.demo.DemoCanalChat
import com.aulafelis.app.demo.DemoEstadoConexion
import com.aulafelis.app.demo.crearDemoEngine
import com.aulafelis.app.ui.theme.ThemePreference
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

/**
 * El grafo de dependencias en Koin, espejo de los cuatro `@Module` de Hilt.
 *
 * Es el único grafo: Hilt ya no está en el proyecto. `AulaFelisApp` lo carga entero en `startKoin`, así
 * que el arranque es el momento en que puede reventar — por eso `ModulosKoinTest` lo recorre antes
 * con `verify()` y un fallo aparece en un test, no en el dispositivo.
 *
 * **Por qué hay que declarar cada clase a mano.** Hilt lee `@Inject constructor` y genera el
 * cableado; Koin no tiene procesador de anotaciones, la lambda `{ Clase(get()) }` *es* el
 * cableado. Es más verboso, pero es código Kotlin normal: no necesita KAPT/KSP y por eso funciona
 * en Kotlin/Native, que es justo el motivo del cambio.
 *
 * `single` = `@Singleton`; `factory` = sin scope en Hilt (instancia nueva por inyección).
 */

/**
 * Sesión, almacenamiento y servicios de plataforma. `androidContext()` lo aporta `startKoin`,
 * y es el equivalente de `@ApplicationContext` de Hilt.
 */
val moduloNucleo = module {
    // Los nombres de almacén y las migraciones de nombres viejos se deciden aquí: son detalle de
    // Android, y `TokenStorage`/`PermisosStorage` ya no los conocen.
    single {
        TokenStorage(
            AlmacenSharedPreferences(
                androidContext(),
                nombre = "aulafelis_token_prefs",
                prefsAEliminar = listOf("aulafelis_secure_prefs"),
            )
        )
    }
    // La misma instancia, vista por su cara portable: los ViewModels piden `Sesion` y no
    // `TokenStorage`, que es de Android. No es un segundo `single` — `get<TokenStorage>()` devuelve
    // el que ya existe.
    single<Sesion> { get<TokenStorage>() }
    single { SessionManager() }
    single { ViewAsSessionHolder(crearPreferencias(androidContext(), "view_as")) }
    single<SesionEfectiva> { SesionEfectivaImpl(get(), get()) }
    single {
        PermisosStorage(
            AlmacenSharedPreferences(
                androidContext(),
                nombre = "aulafelis_permisos_prefs_v2",
                prefsAEliminar = listOf("aulafelis_permisos_prefs"),
            )
        )
    }
    single { OnboardingPreference(crearPreferencias(androidContext(), "onboarding")) }
    single { ThemePreference(crearPreferencias(androidContext(), "settings")) }
    single {
        InfoApp(
            version = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
            plataforma = "android",
            urlTienda = "https://play.google.com/store/apps/details?id=com.aulafelis.app",
            colorDinamicoDisponible = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S,
        )
    }
    single<EstadoConexion> {
        if (BuildConfig.DEMO) DemoEstadoConexion else ConnectivityObserver(androidContext())
    }
    single<Portapapeles> { PortapapelesAndroid(androidContext()) }
    single<SuscripcionPush> { LocalTopicManager() }
    single<AccesosRapidos> { AccesosRapidosAndroid(androidContext()) }
    // El hub de mensajeria. `ClienteSignalR` vive en `commonMain` y habla el protocolo sobre el
    // WebSocket de Ktor. Reemplazo a `ChatHubManager` (libreria Java de Microsoft + RxJava3),
    // retirado tras validar esta implementacion en dispositivo contra Azure.
    single<CanalChat> {
        if (BuildConfig.DEMO) {
            DemoCanalChat()
        } else {
            ClienteSignalR(
                cliente = get(),
                baseUrl = BuildConfig.BASE_URL,
                permisos = get(),
                tokenActual = get<TokenStorage>()::getTokenSync,
            )
        }
    }
    single<LectorArchivos> { AndroidLectorArchivos(androidContext()) }
    single<VisorArchivos> { AndroidVisorArchivos(androidContext()) }
}

/**
 * El cliente Ktor de Android, y nada más.
 *
 * Las 38 `Api` que estaban aquí bajaron a [moduloApis], en `commonMain`: ninguna nombra un
 * `Context`, así que estaban en `:app` por herencia de Hilt y no por dependencia real. Lo que
 * queda es lo que de verdad es de esta plataforma — el engine OkHttp con su caché en disco, el
 * `BuildConfig.BASE_URL`. El manejo del 401 ya no está aquí: era `TokenAuthenticator`, un
 * `Authenticator` de OkHttp, y ahora es el plugin `SesionExpirada` de `commonMain` — se cablea
 * pasando [ManejoSesion] al cliente, igual que hará iOS.
 */
val moduloRed = module {
    single {
        crearAulaFelisHttpClient(
            engine = if (BuildConfig.DEMO) {
                crearDemoEngine()
            } else {
                crearEngineOkHttp(
                    cacheDir = androidContext().cacheDir,
                    debug = BuildConfig.DEBUG,
                )
            },
            baseUrl = BuildConfig.BASE_URL,
            // Referencias a método y no las clases: al cliente le basta *leer* el valor, y así
            // `crearAulaFelisHttpClient` no depende de dónde se guarda.
            tokenActual = get<TokenStorage>()::getTokenSync,
            identidadSuplantada = get<ViewAsSessionHolder>()::activaSync,
            manejoSesion = ManejoSesion(get(), get()),
        )
    }
}

/**
 * La base de Room de Android. Los DAO salen de [moduloDaos], en `commonMain`: lo único que cambia
 * entre plataformas es el driver (aquí el SQLite del sistema) y dónde vive el archivo.
 */
val moduloDatos = module {
    single { crearBaseDatos(androidContext()) }
}

/**
 * Raíz del grafo: los módulos de esta plataforma más los cuatro comunes.
 *
 * Se usa `includes()` y no una `List<Module>` porque no es lo mismo para la verificación: los
 * módulos de una lista se comprueban **cada uno por su cuenta**, y como el grafo los cruza
 * (`moduloRed` pide `TokenStorage`, que declara `moduloNucleo`) eso da falsos negativos. Con
 * `includes`, `verify()` recorre los módulos incluidos y ve el grafo entero, que es como lo verá
 * `startKoin`.
 */
val moduloAulaFelis = module {
    includes(
        // De Android
        moduloNucleo, moduloRed, moduloDatos,
        // De `commonMain`, compartidos con iOS
        moduloApis, moduloDaos, moduloRepositorios, moduloViewModels,
    )
}
