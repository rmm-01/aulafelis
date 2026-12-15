package com.aulafelis.app.ui.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.aulafelis.app.core.portapapeles.Portapapeles
import org.koin.compose.koinInject
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.koin.compose.viewmodel.koinViewModel
import com.aulafelis.app.data.network.dto.auth.StoredSessionDto
import com.aulafelis.app.ui.common.animateItemEntry
import com.aulafelis.app.ui.common.AulaFelisSnackbarHost
import com.aulafelis.app.ui.common.EmptyState
import com.aulafelis.app.ui.common.ShimmerCardList
import com.aulafelis.app.ui.common.anclaInformativa

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SesionesScreen(
    onBack: () -> Unit,
    viewModel: SesionesViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    var showDeleteDialog by remember { mutableStateOf<StoredSessionDto?>(null) }
    var showBackupCodesDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.mensajeExito, state.errorEliminando) {
        val msg = state.mensajeExito ?: state.errorEliminando
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.limpiarMensajes()
        }
    }

    Scaffold(
        snackbarHost = { AulaFelisSnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Seguridad") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Sección: Sesiones activas
            item {
                Text(
                    "Sesiones activas",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            when {
                state.isLoading && state.sesiones.isEmpty() -> item { ShimmerCardList(count = 2) }
                state.error != null -> item {
                    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                        Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(state.error ?: "", color = MaterialTheme.colorScheme.error)
                            TextButton(onClick = { viewModel.cargarSesiones() }) { Text("Reintentar") }
                        }
                    }
                }
                state.sesiones.isEmpty() -> item {
                    EmptyState(icon = Icons.Default.Devices, mensaje = "No hay sesiones activas")
                }
                else -> itemsIndexed(state.sesiones, key = { _, s -> s.sessionId }) { index, sesion ->
                    SesionCard(sesion = sesion, eliminando = state.eliminando, onEliminar = { showDeleteDialog = sesion }, modifier = Modifier.animateItemEntry(index).animateItem())
                }
            }

            // Sección: Códigos de respaldo
            item {
                Spacer(Modifier.height(8.dp))
                Text(
                    "Códigos de respaldo",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            item {
                Card(Modifier.fillMaxWidth().anclaInformativa("sesiones.codigos_respaldo")) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Key, null, modifier = Modifier.size(24.dp), tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text("Códigos de respaldo", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                                Text(
                                    when (state.tieneBackupCodes) {
                                        true -> "Tienes códigos generados"
                                        false -> "No tienes códigos de respaldo"
                                        null -> "Verificando..."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Los códigos de respaldo te permiten recuperar tu cuenta si pierdes acceso a tu correo. Guárdalos en un lugar seguro.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = { showBackupCodesDialog = true; viewModel.generarBackupCodes() },
                            enabled = !state.generandoCodes,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (state.generandoCodes) {
                                CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Default.Refresh, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(if (state.tieneBackupCodes == true) "Regenerar códigos" else "Generar códigos")
                            }
                        }
                        if (state.errorCodes != null) {
                            Spacer(Modifier.height(4.dp))
                            Text(state.errorCodes ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }

    showDeleteDialog?.let { sesion ->
        AlertDialog(
            onDismissRequest = { if (!state.eliminando) showDeleteDialog = null },
            icon = { Icon(Icons.Default.Warning, null, tint = MaterialTheme.colorScheme.error) },
            title = { Text("Cerrar sesión remota") },
            text = { Text("¿Cerrar la sesión de ${sesion.nombreCompleto} (${sesion.rol})?") },
            confirmButton = {
                Button(
                    onClick = { viewModel.eliminarSesion(sesion.sessionId); showDeleteDialog = null },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Cerrar sesión") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = null }) { Text("Cancelar") }
            }
        )
    }

    if (showBackupCodesDialog && state.backupCodes != null) {
        BackupCodesDialog(
            codes = state.backupCodes ?: emptyList(),
            onDismiss = { showBackupCodesDialog = false; viewModel.ocultarBackupCodes() }
        )
    }
}

@Composable
private fun SesionCard(sesion: StoredSessionDto, eliminando: Boolean, onEliminar: () -> Unit, modifier: Modifier = Modifier) {
    Card(modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.Devices,
                null,
                modifier = Modifier.size(32.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(sesion.nombreCompleto, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                Text(sesion.rol, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onEliminar, enabled = !eliminando) {
                Icon(Icons.Default.Close, "Cerrar sesión", tint = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
private fun BackupCodesDialog(codes: List<String>, onDismiss: () -> Unit) {
    val portapapeles = koinInject<Portapapeles>()

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.Key, null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text("Códigos de respaldo") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Guarda estos códigos en un lugar seguro. Cada código solo puede usarse una vez.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        codes.forEach { code ->
                            Text(code, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                portapapeles.copiar(codes.joinToString("\n"))
            }) {
                Icon(Icons.Default.ContentCopy, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Copiar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar") }
        }
    )
}
