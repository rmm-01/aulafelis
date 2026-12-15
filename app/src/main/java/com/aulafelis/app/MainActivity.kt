package com.aulafelis.app

import kotlinx.coroutines.launch
import com.aulafelis.app.widget.MiDiaWidget
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.lifecycleScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import android.Manifest
import android.util.Log
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.compose.runtime.mutableStateOf
import com.aulafelis.app.core.archivos.ProveedorSelectorArchivos
import com.aulafelis.app.core.navigation.DeepLink
import com.aulafelis.app.core.navigation.NavRoutes
import com.aulafelis.app.core.push.AulaFelisNotificationService
import com.aulafelis.app.core.session.OnboardingPreference
import com.aulafelis.app.core.session.SessionManager
import com.aulafelis.app.core.session.TokenStorage
import com.aulafelis.app.core.session.ViewAsSessionHolder
import com.aulafelis.app.domain.repository.PermisosRepository
import com.aulafelis.app.domain.repository.RolRepository
import com.aulafelis.app.ui.App
import com.aulafelis.app.ui.theme.AulaFelisFontFamily
import org.koin.android.ext.android.inject
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

/**
 * La carcasa Android. Desde la fase 5.5 no contiene UI: todo lo que se dibuja vive en el
 * composable [App], en `commonMain`. Aqui queda solo lo que **es** una Activity — el splash, el
 * edge-to-edge, el permiso de notificaciones y la lectura del `Intent` — mas las tres lecturas
 * bloqueantes que deciden por donde arranca la navegacion.
 *
 * El equivalente en iOS sera un `UIViewController` que llame a [App] con su propio
 * `startDestination`.
 */
class MainActivity : ComponentActivity() {

    // `by inject()` sustituye a `@Inject lateinit var`. Además de quitar Hilt, resuelve perezoso:
    // la instancia se pide en el primer uso, no al crear la Activity.
    private val tokenStorage: TokenStorage by inject()
    private val sessionManager: SessionManager by inject()
    private val onboardingPreference: OnboardingPreference by inject()
    private val permisosRepository: PermisosRepository by inject()
    private val rolRepository: RolRepository by inject()
    private val viewAsSessionHolder: ViewAsSessionHolder by inject()

    private val pendingDeepLink = mutableStateOf<DeepLink?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 0)
        }

        val isLoggedIn = tokenStorage.isLoggedIn()
        // Token guardado pero vencido: arrancar limpio en Login con el aviso listo,
        // en vez de entrar a Home y que todas las pantallas fallen con 401.
        if (!isLoggedIn && tokenStorage.getTokenSync() != null) {
            Log.w("MainActivity", "Token vencido al abrir la app, limpiando sesión")
            runBlocking { tokenStorage.clear() }
            permisosRepository.limpiar()
            rolRepository.limpiar()
            runBlocking { viewAsSessionHolder.salir() }
            sessionManager.marcarSesionCaducadaAlIniciar()
        }
        val onboardingDone = runBlocking { onboardingPreference.completado.first() }
        if (isLoggedIn) runBlocking { viewAsSessionHolder.restaurar() }
        val startDestination = when {
            !onboardingDone -> NavRoutes.ONBOARDING
            isLoggedIn -> NavRoutes.HOME
            else -> NavRoutes.LOGIN
        }
        if (isLoggedIn) {
            pendingDeepLink.value = extractDeepLink(intent)
        }

        setContent {
            App(
                startDestination = startDestination,
                deepLinkPendiente = pendingDeepLink.value,
                onDeepLinkConsumido = { pendingDeepLink.value = null },
                fuente = AulaFelisFontFamily,
                esquemaDinamico = { oscuro ->
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        val contexto = LocalContext.current
                        if (oscuro) dynamicDarkColorScheme(contexto) else dynamicLightColorScheme(contexto)
                    } else null
                },
                // Registra los `ActivityResultLauncher` del selector de archivos y la cámara,
                // que PermisosSalud y ContenidoCurso consumen ya desde `commonMain`.
                contenedorPlataforma = { contenido -> ProveedorSelectorArchivos(contenido) }
            )
        }
    }

    /**
     * Al salir de la app el widget "Hoy en AulaFelis" se refresca: es cuando puede haber cambiado algo
     * (login, logout, otro usuario). Entre tanto, Android lo actualiza cada 30 minutos.
     */
    override fun onStop() {
        super.onStop()
        lifecycleScope.launch {
            runCatching { MiDiaWidget().updateAll(this@MainActivity) }
                .onFailure { Log.w("MainActivity", "No se pudo refrescar el widget", it) }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (tokenStorage.isLoggedIn()) {
            pendingDeepLink.value = extractDeepLink(intent)
        }
    }

    private fun extractDeepLink(intent: Intent?): DeepLink? {
        val route = intent?.getStringExtra(AulaFelisNotificationService.EXTRA_DEEP_LINK_ROUTE)
            ?: return null
        val targetId = intent.getStringExtra(AulaFelisNotificationService.EXTRA_DEEP_LINK_TARGET_ID)
        return DeepLink(route, targetId)
    }
}
