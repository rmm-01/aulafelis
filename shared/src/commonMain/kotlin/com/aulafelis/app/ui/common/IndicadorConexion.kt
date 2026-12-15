package com.aulafelis.app.ui.common

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.aulafelis.app.core.network.EstadoConexion
import com.aulafelis.app.ui.theme.AulaFelisStatusGreen
import com.aulafelis.app.ui.theme.AulaFelisStatusRed
import kotlinx.coroutines.delay
import kotlin.time.Clock

/** Cuánto queda visible "Conectado" después de recuperar la conexión. */
private const val AVISO_RECONEXION_MS = 2_500L

/**
 * Píldora pequeña arriba al centro, por encima del contenido: "Sin conexión" con un punto rojo que
 * late mientras dure el corte, y "Conectado" en verde un momento al volver. Al abrir la app con
 * conexión no muestra nada: el verde solo aparece después de un corte.
 *
 * Reemplaza al `OfflineBanner`, que empujaba toda la pantalla hacia abajo.
 */
@Composable
fun IndicadorConexion(estadoConexion: EstadoConexion, modifier: Modifier = Modifier) {
    val enLinea by estadoConexion.enLinea.collectAsState(initial = true)
    var huboCorte by remember { mutableStateOf(false) }
    var mostrarReconectado by remember { mutableStateOf(false) }

    LaunchedEffect(enLinea) {
        if (!enLinea) {
            huboCorte = true
            mostrarReconectado = false
        } else if (huboCorte) {
            mostrarReconectado = true
            delay(AVISO_RECONEXION_MS)
            mostrarReconectado = false
            huboCorte = false
        }
    }

    AnimatedVisibility(
        visible = !enLinea || mostrarReconectado,
        modifier = modifier.statusBarsPadding().padding(top = 4.dp),
        enter = slideInVertically { -it } + fadeIn(),
        exit = slideOutVertically { -it } + fadeOut()
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.inverseSurface,
            shadowElevation = 4.dp,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
        ) {
            Row(
                Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PuntoLatiendo(if (enLinea) AulaFelisStatusGreen else AulaFelisStatusRed)
                Spacer(Modifier.width(8.dp))
                Text(
                    if (enLinea) "Conectado" else "Sin conexión",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.inverseOnSurface
                )
            }
        }
    }
}

/** Punto con un halo que crece y se desvanece en bucle. */
@Composable
private fun PuntoLatiendo(color: Color) {
    val transicion = rememberInfiniteTransition(label = "pulso")
    val progreso by transicion.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1_200, easing = LinearEasing), RepeatMode.Restart),
        label = "pulso"
    )
    Box(Modifier.size(14.dp), contentAlignment = Alignment.Center) {
        Box(
            Modifier.size(8.dp)
                .scale(1f + progreso * 0.8f)
                .alpha(1f - progreso)
                .background(color, CircleShape)
        )
        Box(Modifier.size(8.dp).background(color, CircleShape))
    }
}

/** Franja discreta para pantallas que muestran lo guardado en el teléfono. */
@Composable
fun AvisoDatosGuardados(guardadoEnMs: Long?, modifier: Modifier = Modifier) {
    if (guardadoEnMs == null) return
    Row(
        modifier
            .background(MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.shapes.small)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Default.CloudOff,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = MaterialTheme.colorScheme.onSecondaryContainer
        )
        Spacer(Modifier.width(8.dp))
        Text(
            "Sin conexión · datos guardados ${haceCuanto(guardadoEnMs, Clock.System.now().toEpochMilliseconds())}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSecondaryContainer
        )
    }
}

/** "hace un momento", "hace 5 min", "hace 3 h", "hace 2 días". */
fun haceCuanto(desdeMs: Long, ahoraMs: Long): String {
    val minutos = ((ahoraMs - desdeMs).coerceAtLeast(0)) / 60_000
    return when {
        minutos < 1 -> "hace un momento"
        minutos < 60 -> "hace $minutos min"
        minutos < 60 * 24 -> "hace ${minutos / 60} h"
        minutos < 60 * 48 -> "ayer"
        else -> "hace ${minutos / (60 * 24)} días"
    }
}
