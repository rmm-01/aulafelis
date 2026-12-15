package com.aulafelis.app.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Una columna del encabezado de tabla.
 *
 * Se especifica [ancho] (columna fija) **o** [peso] (reparte el sobrante); si se
 * dan los dos gana [peso].
 */
data class ColumnaTabla(
    val titulo: String,
    val ancho: Dp? = null,
    val peso: Float? = null,
    val alineacion: TextAlign? = null,
)

/**
 * Encabezado de tabla con fondo y tipografía uniformes.
 *
 * Los tres encabezados que había (Cursos, Usuarios y las tablas de asistencia
 * del Director) repetían el mismo `Text(..., labelSmall, Bold)` una vez por
 * columna; solo cambiaban los títulos y los anchos.
 *
 * @param espacioFinal hueco reservado a la derecha para el menú de cada fila.
 */
@Composable
fun TablaHeader(
    columnas: List<ColumnaTabla>,
    modifier: Modifier = Modifier,
    paddingHorizontal: Dp = 12.dp,
    espacioFinal: Dp = 48.dp,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = paddingHorizontal, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        columnas.forEach { col ->
            Text(
                col.titulo,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                textAlign = col.alineacion,
                modifier = when {
                    col.peso != null -> Modifier.weight(col.peso)
                    col.ancho != null -> Modifier.width(col.ancho)
                    else -> Modifier
                }
            )
        }
        if (espacioFinal > 0.dp) Spacer(Modifier.width(espacioFinal))
    }
}

/**
 * Fila «etiqueta — valor» de los diálogos de detalle, con ícono opcional.
 *
 * Unifica las versiones de Cursos y Usuarios, que solo diferían en 8dp de ancho
 * de etiqueta.
 */
@Composable
fun DetalleRow(
    label: String,
    valor: String,
    modifier: Modifier = Modifier,
    icono: ImageVector? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (icono != null) {
            Icon(
                icono,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(80.dp)
        )
        Text(valor, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
    }
}
