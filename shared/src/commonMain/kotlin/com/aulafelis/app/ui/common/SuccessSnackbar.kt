package com.aulafelis.app.ui.common

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aulafelis.app.ui.theme.AulaFelisStatusGreen
import com.aulafelis.app.ui.theme.AulaFelisStatusRed

@Composable
fun ObservarMensajeExito(
    mensajeExito: String?,
    snackbarHostState: SnackbarHostState,
    onLimpiar: () -> Unit
) {
    LaunchedEffect(mensajeExito) {
        if (mensajeExito != null) {
            snackbarHostState.showSnackbar(
                message = mensajeExito,
                duration = SnackbarDuration.Short
            )
            onLimpiar()
        }
    }
}

@Composable
fun ObservarError(
    error: String?,
    snackbarHostState: SnackbarHostState,
    onLimpiar: () -> Unit
) {
    LaunchedEffect(error) {
        if (error != null) {
            snackbarHostState.showSnackbar(
                message = error,
                duration = SnackbarDuration.Long,
                withDismissAction = true
            )
            onLimpiar()
        }
    }
}

@Composable
fun AulaFelisSnackbarHost(snackbarHostState: SnackbarHostState) {
    SnackbarHost(snackbarHostState) { data ->
        val isError = data.visuals.duration == SnackbarDuration.Long
        Snackbar(
            snackbarData = data,
            containerColor = if (isError) AulaFelisStatusRed else AulaFelisStatusGreen,
            contentColor = androidx.compose.ui.graphics.Color.White,
            dismissActionContentColor = androidx.compose.ui.graphics.Color.White,
            actionColor = androidx.compose.ui.graphics.Color.White,
            modifier = Modifier.padding(8.dp)
        )
    }
}
