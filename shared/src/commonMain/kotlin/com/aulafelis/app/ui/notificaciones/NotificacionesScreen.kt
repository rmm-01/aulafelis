package com.aulafelis.app.ui.notificaciones

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import com.aulafelis.app.core.util.siTieneTexto
import com.aulafelis.app.ui.common.animateItemEntry
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import com.aulafelis.app.ui.common.AulaFelisSnackbarHost
import com.aulafelis.app.ui.common.EmptyState
import com.aulafelis.app.ui.common.ShimmerCardList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.aulafelis.app.ui.theme.AulaFelisStatusGray
import com.aulafelis.app.ui.theme.AulaFelisStatusGreen
import com.aulafelis.app.ui.theme.AulaFelisStatusOrange
import com.aulafelis.app.ui.theme.AulaFelisStatusRed
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.koin.compose.viewmodel.koinViewModel
import com.aulafelis.app.data.network.dto.notificaciones.NotificacionActivaDto

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificacionesScreen(
    onBack: () -> Unit,
    viewModel: NotificacionesViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    var initialLoadDone by remember { mutableStateOf(false) }
    if (!state.isLoading) initialLoadDone = true
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.error, initialLoadDone) {
        if (state.error != null && initialLoadDone) {
            val result = snackbarHostState.showSnackbar(
                message = state.error!!,
                actionLabel = "Reintentar",
                duration = SnackbarDuration.Long
            )
            if (result == SnackbarResult.ActionPerformed) viewModel.cargar()
        }
    }

    Scaffold(
        snackbarHost = { AulaFelisSnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Notificaciones")
                        if (state.visibles.isNotEmpty()) {
                            Badge { Text("${state.visibles.size}") }
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.cargar() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Recargar")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
            )
        }
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = state.isLoading && initialLoadDone,
            onRefresh = { viewModel.cargar() },
            modifier = Modifier.fillMaxSize().padding(padding)
        ) {
            when {
                state.isLoading && !initialLoadDone -> ShimmerCardList(
                    count = 4,
                    modifier = Modifier.padding(top = 16.dp)
                )

                state.error != null && !initialLoadDone -> Box(
                    Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(state.error!!, color = MaterialTheme.colorScheme.error)
                        Button(onClick = { viewModel.cargar() }) { Text("Reintentar") }
                    }
                }

                state.visibles.isEmpty() -> EmptyState(
                    icon = Icons.Default.Notifications,
                    mensaje = "No hay avisos activos"
                )

                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(state.visibles, key = { _, notif -> notif.id }) { index, notif ->
                        NotificacionCard(
                            notif = notif,
                            onDescartar = { viewModel.descartar(notif.id) },
                            modifier = Modifier.animateItemEntry(index).animateItem()
                        )
                    }
                }
            }
        }
    }
}

private fun prioridadColor(prioridad: String): Color = when (prioridad.lowercase()) {
    "alta" -> AulaFelisStatusRed
    "media" -> AulaFelisStatusOrange
    "baja" -> AulaFelisStatusGreen
    else -> AulaFelisStatusGray
}

private fun iconoNotificacion(icono: String): ImageVector = when (icono.lowercase()) {
    "warning" -> Icons.Default.Warning
    "info" -> Icons.Default.Info
    "event" -> Icons.Default.Event
    "school" -> Icons.Default.School
    "announcement" -> Icons.Default.Campaign
    "update" -> Icons.Default.Update
    else -> Icons.Default.Notifications
}

@Composable
private fun NotificacionCard(
    notif: NotificacionActivaDto,
    onDescartar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val prioColor = prioridadColor(notif.prioridad)

    Card(
        modifier = modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(prioColor)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        iconoNotificacion(notif.icono),
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = prioColor
                    )
                    Text(
                        notif.titulo,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        color = prioColor.copy(alpha = 0.12f),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Text(
                            notif.prioridad.replaceFirstChar { it.uppercase() },
                            style = MaterialTheme.typography.labelSmall,
                            color = prioColor,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }

                Text(
                    notif.mensaje,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    notif.actionText.siTieneTexto()?.let { texto ->
                        FilledTonalButton(
                            onClick = { },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Text(texto, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    if (notif.dismissible) {
                        TextButton(
                            onClick = onDescartar,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text("Descartar", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}
