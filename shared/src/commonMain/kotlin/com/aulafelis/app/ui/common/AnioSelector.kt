package com.aulafelis.app.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aulafelis.app.core.util.DateFormatters

/**
 * Selector de año con flechas. Reemplaza a cinco copias que solo diferían en
 * detalles accidentales (una usaba `Text("<")` en vez del chevron, otra
 * `titleMedium`, y el tope de año estaba en tres de las cinco).
 *
 * @param anioMaximo tope de navegación hacia el futuro. Por defecto el año que
 *   viene: más allá no hay datos que mostrar en ninguna pantalla.
 */
@Composable
fun AnioSelector(
    anio: Int,
    onCambiar: (Int) -> Unit,
    modifier: Modifier = Modifier,
    anioMinimo: Int = 2020,
    anioMaximo: Int = DateFormatters.hoyLocal().year + 1,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = { onCambiar(anio - 1) },
            enabled = anio > anioMinimo
        ) {
            Icon(Icons.Default.ChevronLeft, contentDescription = "Año anterior")
        }
        Text(
            text = "$anio",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 24.dp)
        )
        IconButton(
            onClick = { onCambiar(anio + 1) },
            enabled = anio < anioMaximo
        ) {
            Icon(Icons.Default.ChevronRight, contentDescription = "Año siguiente")
        }
    }
}
