package com.aulafelis.app.core.accesos

import android.content.Context
import android.content.Intent
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.aulafelis.app.MainActivity
import com.aulafelis.app.R
import com.aulafelis.app.core.logging.Log
import com.aulafelis.app.core.push.AulaFelisNotificationService
import com.aulafelis.app.ui.home.MenuItem

/**
 * Dynamic shortcuts del launcher. El intent lleva las mismas extras que una notificación push, así
 * que `MainActivity.extractDeepLink` los abre sin código nuevo (y sin sesión cae en el login).
 */
class AccesosRapidosAndroid(private val context: Context) : AccesosRapidos {

    override fun publicar(items: List<MenuItem>) {
        val accesos = items.map { item ->
            ShortcutInfoCompat.Builder(context, "acceso_${item.ruta}")
                .setShortLabel(item.titulo)
                .setIcon(IconCompat.createWithResource(context, iconoDe(item.ruta)))
                .setIntent(
                    Intent(context, MainActivity::class.java)
                        .setAction(Intent.ACTION_VIEW)
                        .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
                        .putExtra(AulaFelisNotificationService.EXTRA_DEEP_LINK_ROUTE, item.ruta)
                )
                .build()
        }
        try {
            ShortcutManagerCompat.setDynamicShortcuts(context, accesos)
        } catch (e: Exception) {
            // Algunos launchers limitan la cuota (rate limiting): no es motivo para romper el menú
            Log.w("AccesosRapidos", "No se pudieron publicar los accesos rápidos", e)
        }
    }

    override fun limpiar() {
        ShortcutManagerCompat.removeAllDynamicShortcuts(context)
    }

    private fun iconoDe(ruta: String): Int = when (ruta) {
        "horario" -> R.drawable.ic_acceso_horario
        "asistencia", "asistencia_curso", "asistencia_director" -> R.drawable.ic_acceso_asistencia
        "calificaciones" -> R.drawable.ic_acceso_calificaciones
        "mensajeria" -> R.drawable.ic_acceso_mensajeria
        "videoconferencias" -> R.drawable.ic_acceso_videoconferencias
        else -> R.drawable.ic_acceso_notificaciones
    }
}
