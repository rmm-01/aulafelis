package com.aulafelis.app.ui.ayuda

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aulafelis.app.data.network.dto.ayuda.FaqWizardDto

/**
 * V1 sin imágenes: los pasos del wizard traen `imagenUrl`, pero renderizarlas
 * requeriría agregar Coil (única dependencia nueva del plan) — pendiente de
 * confirmación con el usuario, así que por ahora solo se muestra el texto.
 */
@Composable
fun FaqWizardDialog(wizard: FaqWizardDto, onDismiss: () -> Unit) {
    val pasos = remember(wizard) { wizard.pasos.sortedBy { it.orden } }
    var pasoActual by remember { mutableIntStateOf(0) }

    if (pasos.isEmpty()) {
        onDismiss()
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(wizard.titulo ?: "Guía paso a paso")
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Cerrar")
                }
            }
        },
        text = {
            Column {
                Text(
                    "Paso ${pasoActual + 1} de ${pasos.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(8.dp))
                Text(pasos[pasoActual].texto, style = MaterialTheme.typography.bodyMedium)
            }
        },
        confirmButton = {
            if (pasoActual < pasos.lastIndex) {
                TextButton(onClick = { pasoActual++ }) { Text("Siguiente") }
            } else {
                TextButton(onClick = onDismiss) { Text("Finalizar") }
            }
        },
        dismissButton = {
            if (pasoActual > 0) {
                TextButton(onClick = { pasoActual-- }) { Text("Anterior") }
            }
        }
    )
}
