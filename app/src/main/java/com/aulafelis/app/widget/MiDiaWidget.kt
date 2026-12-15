package com.aulafelis.app.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.aulafelis.app.MainActivity
import com.aulafelis.app.core.logging.Log
import com.aulafelis.app.core.push.AulaFelisNotificationService
import com.aulafelis.app.core.session.TokenStorage
import com.aulafelis.app.data.network.api.HorarioApi
import com.aulafelis.app.data.network.dto.horario.HorarioHoyItemDto
import com.aulafelis.app.domain.model.Rol
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import java.time.LocalTime

/** Lo que el widget puede mostrar. */
sealed interface EstadoMiDia {
    data object SinSesion : EstadoMiDia
    data object NoAplica : EstadoMiDia
    data object SinConexion : EstadoMiDia
    /** [siguiente] es el índice de la clase en curso o la próxima; `null` si ya terminaron todas. */
    data class Clases(val clases: List<HorarioHoyItemDto>, val siguiente: Int?) : EstadoMiDia
}

/** `mi-horario-hoy` resuelve Profesor y Estudiante desde el token; para el resto no hay horario propio. */
private val ROLES_CON_HORARIO = setOf(Rol.PROFESOR, Rol.ESTUDIANTE)

/**
 * Decide qué mostrar. Antes de llamar al backend mira si hay sesión vigente: con el token vencido
 * un 401 dispararía el cierre de sesión de la app desde el widget, sin que el usuario la tenga abierta.
 */
suspend fun cargarEstadoMiDia(
    sesionVigente: Boolean,
    rol: String?,
    ahora: LocalTime,
    pedirHorario: suspend () -> List<HorarioHoyItemDto>?
): EstadoMiDia {
    if (!sesionVigente) return EstadoMiDia.SinSesion
    if (rol !in ROLES_CON_HORARIO) return EstadoMiDia.NoAplica
    val clases = try {
        pedirHorario() ?: return EstadoMiDia.SinConexion
    } catch (e: Exception) {
        Log.w("MiDiaWidget", "No se pudo leer el horario de hoy", e)
        return EstadoMiDia.SinConexion
    }.sortedBy { it.horaInicio }
    val siguiente = clases.indexOfFirst { horaDe(it.horaFin)?.isAfter(ahora) ?: false }.takeIf { it >= 0 }
    return EstadoMiDia.Clases(clases, siguiente)
}

/** El backend manda `HH:mm` o `HH:mm:ss`. */
internal fun horaDe(texto: String): LocalTime? = runCatching { LocalTime.parse(texto.take(5)) }.getOrNull()

class MiDiaWidget : GlanceAppWidget(), KoinComponent {

    private val tokenStorage: TokenStorage by inject()
    private val horarioApi: HorarioApi by inject()

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val estado = cargarEstadoMiDia(
            sesionVigente = tokenStorage.isLoggedIn(),
            rol = tokenStorage.getRol(),
            ahora = LocalTime.now()
        ) {
            val resp = horarioApi.getMiHorarioHoy()
            if (resp.isSuccessful) resp.body()?.data.orEmpty() else null
        }
        // Tocar el widget abre la app en el horario, con el mismo mecanismo que una notificación push
        val abrir = Intent(context, MainActivity::class.java)
            .setAction(Intent.ACTION_VIEW)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
            .putExtra(AulaFelisNotificationService.EXTRA_DEEP_LINK_ROUTE, "horario")

        provideContent {
            GlanceTheme {
                Column(
                    modifier = GlanceModifier.fillMaxSize()
                        .background(GlanceTheme.colors.widgetBackground)
                        .cornerRadius(16.dp)
                        .padding(12.dp)
                        .clickable(actionStartActivity(abrir))
                ) {
                    Text(
                        "Hoy en AulaFelis",
                        style = TextStyle(fontWeight = FontWeight.Bold, fontSize = 15.sp, color = GlanceTheme.colors.onSurface)
                    )
                    Spacer(GlanceModifier.height(6.dp))
                    Cuerpo(estado)
                }
            }
        }
    }

    @Composable
    private fun Cuerpo(estado: EstadoMiDia) {
        when (estado) {
            EstadoMiDia.SinSesion -> Mensaje("Inicia sesión en la app para ver tus clases de hoy.")
            EstadoMiDia.NoAplica -> Mensaje("El horario del día está disponible para profesores y estudiantes.")
            EstadoMiDia.SinConexion -> Mensaje("No se pudo cargar el horario. Toca para abrir la app.")
            is EstadoMiDia.Clases -> if (estado.clases.isEmpty()) {
                Mensaje("No tienes clases hoy.")
            } else {
                LazyColumn {
                    items(estado.clases.size) { i ->
                        FilaClase(estado.clases[i], destacada = i == estado.siguiente)
                    }
                }
            }
        }
    }

    @Composable
    private fun FilaClase(clase: HorarioHoyItemDto, destacada: Boolean) {
        val color = if (destacada) GlanceTheme.colors.primary else GlanceTheme.colors.onSurface
        Row(
            modifier = GlanceModifier.fillMaxWidth().padding(vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                clase.horaInicio.take(5),
                style = TextStyle(fontWeight = FontWeight.Bold, fontSize = 13.sp, color = color)
            )
            Spacer(GlanceModifier.width(8.dp))
            Text(
                listOfNotNull(clase.cursoNombre, clase.salonDescripcion.ifBlank { null }).joinToString(" · "),
                maxLines = 1,
                style = TextStyle(
                    fontSize = 13.sp,
                    color = color,
                    fontWeight = if (destacada) FontWeight.Medium else FontWeight.Normal
                )
            )
        }
    }

    @Composable
    private fun Mensaje(texto: String) {
        Text(texto, style = TextStyle(fontSize = 13.sp, color = GlanceTheme.colors.onSurfaceVariant))
    }
}

class MiDiaWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = MiDiaWidget()
}
