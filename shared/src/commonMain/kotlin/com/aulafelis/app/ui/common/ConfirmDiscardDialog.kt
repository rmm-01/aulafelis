package com.aulafelis.app.ui.common

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable

@Composable
fun ConfirmDiscardDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("¿Descartar cambios?") },
        text = { Text("Tienes cambios sin guardar. ¿Deseas descartarlos?") },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text("Descartar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Seguir editando") }
        }
    )
}
