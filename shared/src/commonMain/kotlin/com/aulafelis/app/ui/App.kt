package com.aulafelis.app.ui

import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Box
import com.aulafelis.app.ui.common.IndicadorConexion
import com.aulafelis.app.ui.navegacion.NoLeidosMensajes
import androidx.compose.material3.Scaffold
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.WindowInsets
import com.aulafelis.app.ui.navegacion.pestanasPara
import com.aulafelis.app.ui.navegacion.pestanaActiva
import com.aulafelis.app.ui.navegacion.irAPestana
import com.aulafelis.app.ui.navegacion.RUTAS_SIN_BARRA
import com.aulafelis.app.ui.navegacion.BarraInferior
import com.aulafelis.app.ui.home.MenuDelUsuario
import androidx.compose.material3.ColorScheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.compose.rememberNavController
import com.aulafelis.app.core.InfoApp
import com.aulafelis.app.core.compararVersiones
import com.aulafelis.app.core.archivos.VisorArchivos
import com.aulafelis.app.core.informativo.ModoInformativoController
import com.aulafelis.app.core.logging.Log
import com.aulafelis.app.core.navigation.DeepLink
import com.aulafelis.app.core.navigation.NavGraph
import com.aulafelis.app.core.navigation.NavRoutes
import com.aulafelis.app.core.network.EstadoConexion
import com.aulafelis.app.core.session.MotivoCierreSesion
import com.aulafelis.app.core.session.OnboardingPreference
import com.aulafelis.app.core.session.SessionManager
import com.aulafelis.app.core.session.TokenStorage
import com.aulafelis.app.core.session.ViewAsSessionHolder
import com.aulafelis.app.data.network.api.ConfiguracionApi
import com.aulafelis.app.data.network.dto.configuracion.VersionMovilDto
import com.aulafelis.app.domain.repository.PermisosRepository
import com.aulafelis.app.domain.repository.RolRepository
import com.aulafelis.app.ui.common.ExplicacionCalloutHost
import com.aulafelis.app.ui.theme.AulaFelisTheme
import com.aulafelis.app.ui.theme.ThemePreference
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

/**
 * La app entera, sin nada de Android.
 *
 * Todo lo que antes vivia dentro del `setContent` de `MainActivity` esta aqui: el tema, el
 * `NavHost`, el vigilante de expiracion del JWT, el consumo de deep links y el aviso de version
 * minima. A `MainActivity` solo le queda lo que **es** una Activity — splash, edge-to-edge,
 * permiso de notificaciones y leer el `Intent` — y en iOS el equivalente sera un
 * `UIViewController` que llame a esta misma funcion.
 *
 * Las dependencias entran por `koinInject` y no por parametro a proposito: son once, y pasarlas
 * en la firma obligaria a cada plataforma a resolverlas y reenviarlas una por una. Lo que **si**
 * va por parametro es lo que cada plataforma decide de verdad.
 *
 * @param startDestination lo calcula quien arranca, porque depende de lecturas bloqueantes
 *   (token, onboarding) que en Android se hacen en `onCreate` antes de componer.
 * @param deepLinkPendiente el destino que trajo una notificacion, o `null`.
 * @param onDeepLinkConsumido avisa a la plataforma para que no lo vuelva a entregar.
 * @param fuente la tipografia: en Android son *downloadable fonts* de Play Services; en iOS
 *   habra que empaquetar los `.ttf`. Ver [com.aulafelis.app.ui.theme.aulafelisTypography].
 * @param esquemaDinamico paleta Material You para el modo pedido, o `null` si la plataforma no la
 *   tiene. Solo se consulta si el usuario la activó en Settings.
 * @param contenedorPlataforma envoltorio para lo que solo existe en una plataforma. En Android
 *   mete `ProveedorSelectorArchivos`, que registra los `ActivityResultLauncher` de la camara y
 *   el selector de archivos — y esos hay que registrarlos **durante la composicion**.
 */
@OptIn(kotlinx.coroutines.FlowPreview::class)
@Composable
fun App(
    startDestination: String,
    deepLinkPendiente: DeepLink? = null,
    onDeepLinkConsumido: () -> Unit = {},
    fuente: FontFamily = FontFamily.Default,
    esquemaDinamico: @Composable (oscuro: Boolean) -> ColorScheme? = { null },
    contenedorPlataforma: @Composable (@Composable () -> Unit) -> Unit = { it() }
) {
    val themePreference: ThemePreference = koinInject()
    val onboardingPreference: OnboardingPreference = koinInject()
    val tokenStorage: TokenStorage = koinInject()
    val sessionManager: SessionManager = koinInject()
    val configuracionApi: ConfiguracionApi = koinInject()
    val estadoConexion: EstadoConexion = koinInject()
    val permisosRepository: PermisosRepository = koinInject()
    val rolRepository: RolRepository = koinInject()
    val viewAsSessionHolder: ViewAsSessionHolder = koinInject()
    val visorArchivos: VisorArchivos = koinInject()
    val infoApp: InfoApp = koinInject()
    val modoInformativo: ModoInformativoController = koinInject()
    val menuDelUsuario: MenuDelUsuario = koinInject()
    val noLeidosMensajes: NoLeidosMensajes = koinInject()

    val isDarkMode by themePreference.isDarkMode.collectAsState(initial = true)

    val colorDinamico by themePreference.colorDinamico.collectAsState(initial = false)

    AulaFelisTheme(
        darkTheme = isDarkMode,
        fuente = fuente,
        esquemaDinamico = if (colorDinamico) esquemaDinamico(isDarkMode) else null
    ) {
        contenedorPlataforma {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
              Box(Modifier.fillMaxSize()) {
                Column(modifier = Modifier.fillMaxSize()) {

                    val navController = rememberNavController()
                    val scope = rememberCoroutineScope()

                    // Borra lo que quedo cacheado de la sesion anterior. El logout manual ya lo
                    // hace en `HomeViewModel.logout()`; sin esto, un cierre por expiracion dejaba
                    // las capabilities del usuario saliente y el siguiente en entrar veia un menu
                    // filtrado con permisos ajenos.
                    val limpiarCachesDeSesion: () -> Unit = {
                        permisosRepository.limpiar()
                        rolRepository.limpiar()
                        scope.launch { viewAsSessionHolder.salir() }
                    }

                    LaunchedEffect(Unit) {
                        sessionManager.sessionExpired.collect { motivo ->
                            Log.w("App", "Sesion cerrada ($motivo), forzando logout")
                            tokenStorage.clear()
                            limpiarCachesDeSesion()
                            navController.navigate(NavRoutes.LOGIN) {
                                popUpTo(0) { inclusive = true }
                            }
                        }
                    }

                    // Vigila el vencimiento del JWT (3h, sin refresh en movil) mientras la app
                    // esta en primer plano. `repeatOnLifecycle` reevalua al volver de background,
                    // que es justo cuando el token suele haber caducado.
                    //
                    // `Lifecycle` y `repeatOnLifecycle` son multiplataforma desde lifecycle 2.9:
                    // en iOS el owner lo provee Compose Multiplatform y sigue los eventos de
                    // `UIApplication`, asi que el vigilante tambien se detiene en background alli.
                    val lifecycleOwner = LocalLifecycleOwner.current
                    LaunchedEffect(lifecycleOwner) {
                        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                            while (true) {
                                if (tokenStorage.getTokenSync() != null && tokenStorage.tokenExpirado()) {
                                    sessionManager.onSessionExpired(MotivoCierreSesion.EXPIRADA)
                                }
                                val restante = tokenStorage.msRestantesSesion()
                                delay(restante?.coerceIn(1_000L, CHEQUEO_SESION_MS) ?: CHEQUEO_SESION_MS)
                            }
                        }
                    }

                    // Modo informativo (plan xrepo-96): re-resuelve el contenido cuando el modo se
                    // prende y cada vez que cambian las anclas registradas (navegar a otra
                    // pantalla cambia qué está en composición). `debounce` porque una pantalla
                    // que compone varias anclas de golpe dispararía un pedido por cada una —
                    // mismo motivo que el `MutationObserver` debounced de aulafelis-web.
                    LaunchedEffect(Unit) {
                        combine(
                            modoInformativo.activo,
                            modoInformativo.anclasRegistradas.map { it.keys }.distinctUntilChanged()
                        ) { activo, anclas -> activo to anclas }
                            .debounce(150)
                            .collect { (activo, _) ->
                                if (activo) modoInformativo.refrescarContenido()
                            }
                    }

                    LaunchedEffect(deepLinkPendiente) {
                        if (deepLinkPendiente != null) {
                            onDeepLinkConsumido()
                            val navRoute = deepLinkPendiente.resolveNavRoute() ?: return@LaunchedEffect
                            navController.navigate(navRoute) { launchSingleTop = true }
                        }
                    }

                    // Barra inferior (Inicio · pestañas del rol · Más). La pila se observa entera para
                    // marcar la pestaña de la raíz aunque se esté varias pantallas adentro.
                    val pila by navController.currentBackStack.collectAsState()
                    val rutaActual = pila.lastOrNull()?.destination?.route
                    val mostrarBarra = rutaActual != null && rutaActual !in RUTAS_SIN_BARRA
                    val menu by menuDelUsuario.items.collectAsState()
                    LaunchedEffect(rutaActual) { if (mostrarBarra) menuDelUsuario.refrescar() }
                    val pestanas = remember(menu) { pestanasPara(tokenStorage.getRol() ?: "", menu) }
                    val activa = pestanaActiva(pestanas, pila.map { it.destination.route })

                    // Insignia de Mensajes: se consulta al navegar (con un mínimo entre consultas) y
                    // siempre al salir de Mensajería, que es cuando se leyó algo.
                    val conMensajes = pestanas.any { it.patron == NavRoutes.MENSAJERIA }
                    var rutaAnterior by remember { mutableStateOf<String?>(null) }
                    LaunchedEffect(rutaActual, conMensajes) {
                        when {
                            !mostrarBarra -> noLeidosMensajes.limpiar()
                            conMensajes && rutaActual != NavRoutes.MENSAJERIA ->
                                noLeidosMensajes.refrescar(forzar = rutaAnterior == NavRoutes.MENSAJERIA)
                        }
                        rutaAnterior = rutaActual
                    }
                    val noLeidos by noLeidosMensajes.total.collectAsState()

                    Scaffold(
                        modifier = Modifier.weight(1f),
                        // Las pantallas traen su propio Scaffold y sus insets: este solo pone la barra
                        contentWindowInsets = WindowInsets(0, 0, 0, 0),
                        bottomBar = {
                            if (mostrarBarra) {
                                BarraInferior(pestanas, activa, mapOf(NavRoutes.MENSAJERIA to noLeidos)) {
                                    navController.irAPestana(it, activa)
                                }
                            }
                        }
                    ) { relleno ->
                        NavGraph(
                            navController = navController,
                            startDestination = startDestination,
                            onOnboardingComplete = {
                                scope.launch { onboardingPreference.marcarCompletado() }
                            },
                            // La barra ya cubre la de navegación del sistema: sin consumirla, cada
                            // pantalla volvería a dejar ese hueco abajo.
                            modifier = Modifier.fillMaxSize().padding(relleno)
                                .then(if (mostrarBarra) Modifier.consumeWindowInsets(WindowInsets.navigationBars) else Modifier)
                        )
                    }

                    // El chequeo de version solo tiene sentido con sesion abierta: antes de
                    // entrar no hay token y el endpoint responde 401.
                    var versionCheck by remember { mutableStateOf<VersionCheckState>(VersionCheckState.None) }
                    LaunchedEffect(startDestination) {
                        if (startDestination != NavRoutes.HOME) return@LaunchedEffect
                        try {
                            val info = configuracionApi.getVersionMovil(infoApp.plataforma)
                                .body()?.data
                                ?: return@LaunchedEffect
                            if (compararVersiones(infoApp.version, info.versionMinima) < 0) {
                                versionCheck = VersionCheckState.UpdateAvailable(info, info.forzarActualizacion)
                            }
                        } catch (e: Exception) {
                            Log.w("App", "Version check failed", e)
                        }
                    }

                    val state = versionCheck
                    if (state is VersionCheckState.UpdateAvailable) {
                        var dismissed by remember { mutableStateOf(false) }
                        if (!dismissed) {
                            UpdateDialog(
                                info = state.info,
                                forzar = state.forzar,
                                onUpdate = {
                                    val destino = state.info.urlTienda ?: infoApp.urlTienda
                                    if (destino != null) visorArchivos.abrirUrl(destino)
                                },
                                onDismiss = { dismissed = true }
                            )
                        }
                    }

                    ExplicacionCalloutHost()
                }
                // Encima de todo y sin empujar el contenido: es un aviso, no parte de la pantalla
                IndicadorConexion(estadoConexion, Modifier.align(Alignment.TopCenter))
              }
            }
        }
    }
}

/** Techo del intervalo del watchdog de sesion: si falta menos, despierta justo a tiempo. */
private const val CHEQUEO_SESION_MS = 60_000L

private sealed class VersionCheckState {
    data object None : VersionCheckState()
    data class UpdateAvailable(val info: VersionMovilDto, val forzar: Boolean) : VersionCheckState()
}

@Composable
private fun UpdateDialog(
    info: VersionMovilDto,
    forzar: Boolean,
    onUpdate: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { if (!forzar) onDismiss() },
        title = { Text("Actualización disponible") },
        text = { Text(info.mensaje ?: "Hay una nueva versión de la aplicación disponible.") },
        confirmButton = {
            TextButton(onClick = onUpdate) { Text("Actualizar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (forzar) "Continuar de todos modos" else "Más tarde")
            }
        }
    )
}
