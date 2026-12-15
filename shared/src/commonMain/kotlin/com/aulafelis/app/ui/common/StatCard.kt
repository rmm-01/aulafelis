package com.aulafelis.app.ui.common

import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aulafelis.app.ui.theme.AulaFelisOnStatus
import com.aulafelis.app.ui.theme.EstadoAsistencia

/** Una barra del desglose de [TarjetaStats]. */
data class BarraStat(val label: String, val valor: Int, val color: Color)

/**
 * Tarjeta de resumen: título, cifra destacada sobre un total y desglose en barras.
 *
 * Reemplaza a tres composables que eran el mismo layout con distinto texto
 * (estudiantes del día, profesores del día y asistencia mensual propia).
 *
 * @param porcentaje si es null se calcula como [destacado] / [total]. Se pasa explícito
 *   cuando el backend ya lo entrega calculado y no coincide con esa división.
 */
@Composable
fun TarjetaStats(
    titulo: String,
    destacado: Int,
    total: Int,
    sufijo: String,
    barras: List<BarraStat>,
    modifier: Modifier = Modifier,
    porcentaje: Float? = null,
) {
    val pct = porcentaje ?: if (total > 0) destacado * 100f / total else 0f

    Card(
        modifier = modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(2.dp),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    titulo,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                PorcentajeBadge(pct)
            }
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    "$destacado",
                    style = MaterialTheme.typography.displaySmall.copy(fontSize = 32.sp),
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "/$total $sufijo",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }
            barras.forEach { BarraProgreso(it.label, it.valor, total, it.color) }
        }
    }
}

/** Una métrica de [StatsRow]. */
data class Stat(val titulo: String, val valor: Int, val subtitulo: String, val color: Color)

/**
 * Tarjeta de métrica con título, cifra y subtítulo.
 *
 * Unifica el `StatCard` de Cursos / Eventos / NotificacionesAdmin y el `StatChip`
 * de Usuarios, que eran el mismo layout. NotificacionesAdmin usaba `titleLarge`
 * y 9.sp; se estandariza en la variante de los otros tres.
 */
@Composable
fun StatCard(
    titulo: String,
    valor: Int,
    subtitulo: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        elevation = CardDefaults.cardElevation(1.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                titulo,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                "$valor",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = color
            )
            Text(
                subtitulo,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Fila de métricas que reparten el ancho en partes iguales. */
@Composable
fun StatsRow(stats: List<Stat>, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        stats.forEach {
            StatCard(it.titulo, it.valor, it.subtitulo, it.color, Modifier.weight(1f))
        }
    }
}

/** Variante scrolleable, para cuando la cantidad de métricas es variable. */
@Composable
fun StatsRowScroll(stats: List<Stat>, modifier: Modifier = Modifier) {
    LazyRow(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(stats) {
            StatCard(it.titulo, it.valor, it.subtitulo, it.color, Modifier.width(140.dp))
        }
    }
}

/** Métrica suelta sin desglose — usada en filas de 3 en el dashboard del profesor. */
@Composable
fun StatMiniCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Badge de porcentaje con semáforo: verde ≥85, ámbar ≥70, rojo por debajo. */
@Composable
fun PorcentajeBadge(pct: Float) {
    val color = when {
        pct >= 85f -> EstadoAsistencia.presente
        pct >= 70f -> EstadoAsistencia.tardanza
        else -> EstadoAsistencia.falta
    }
    Box(
        modifier = Modifier
            .background(color, MaterialTheme.shapes.small)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            "${pct.toInt()}%",
            style = MaterialTheme.typography.labelMedium,
            color = AulaFelisOnStatus,
            fontWeight = FontWeight.Bold
        )
    }
}

/** Barra horizontal etiquetada, con la fracción animada al entrar. */
@Composable
fun BarraProgreso(label: String, valor: Int, total: Int, color: Color) {
    val fraccion = if (total > 0) (valor.toFloat() / total).coerceIn(0f, 1f) else 0f
    val animatedFraction by animateFloatAsState(
        targetValue = fraccion,
        animationSpec = tween(600, easing = EaseOutCubic),
        label = "progress"
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.width(90.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(8.dp)
                .clip(MaterialTheme.shapes.extraSmall)
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(animatedFraction)
                    .clip(MaterialTheme.shapes.extraSmall)
                    .background(color)
            )
        }
        Text(
            "$valor",
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.width(28.dp),
            textAlign = TextAlign.End,
            fontWeight = FontWeight.Medium
        )
    }
}
