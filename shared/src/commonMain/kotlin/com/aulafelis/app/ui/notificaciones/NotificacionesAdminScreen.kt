package com.aulafelis.app.ui.notificaciones

import com.aulafelis.app.ui.common.BuscadorField
import com.aulafelis.app.ui.common.StatsRow
import com.aulafelis.app.ui.common.Stat
import com.aulafelis.app.core.util.DateFormatters
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.koin.compose.viewmodel.koinViewModel
import com.aulafelis.app.data.network.dto.notificaciones.NotificacionListaDto
import com.aulafelis.app.ui.common.AnioSelector
import com.aulafelis.app.ui.common.EmptyState
import com.aulafelis.app.ui.common.ConfirmDiscardDialog
import com.aulafelis.app.ui.common.AulaFelisSnackbarHost
import com.aulafelis.app.ui.common.ObservarError
import com.aulafelis.app.ui.common.ObservarMensajeExito
import com.aulafelis.app.ui.common.ShimmerCardList
import com.aulafelis.app.ui.common.animateItemEntry
import com.aulafelis.app.ui.common.anclaInformativa
import com.aulafelis.app.ui.theme.AulaFelisStatusGreen
import com.aulafelis.app.ui.theme.AulaFelisCategoryOrange
import com.aulafelis.app.ui.theme.AulaFelisOnSurfaceVariant

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificacionesAdminScreen(
    onBack: () -> Unit,
    viewModel: NotificacionesAdminViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    var initialLoadDone by remember { mutableStateOf(false) }
    if (!state.isLoading) initialLoadDone = true
    val snackbarHostState = remember { SnackbarHostState() }

    ObservarMensajeExito(state.mensajeExito, snackbarHostState) { viewModel.limpiarMensajeExito() }
    // toggleEstado/eliminar se disparan desde el menú de la fila, sin diálogo abierto —
    // sin esto, un error ahí quedaba silencioso (errorGuardado seteado pero nunca mostrado)
    ObservarError(
        if (!state.dialogAbierto) state.errorGuardado else null,
        snackbarHostState
    ) { viewModel.limpiarErrorGuardado() }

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

    val lista by viewModel.listaFiltrada.collectAsState()
    val busqueda by viewModel.busqueda.collectAsState()
    val tipoFiltro by viewModel.tipoFiltro.collectAsState()
    val prioridadFiltro by viewModel.prioridadFiltro.collectAsState()
    val estadoFiltro by viewModel.estadoFiltro.collectAsState()

    var notifAEliminar by remember { mutableStateOf<NotificacionListaDto?>(null) }
    var mostrarDescartarDialog by remember { mutableStateOf(false) }

    BackHandler(enabled = state.dialogAbierto) {
        mostrarDescartarDialog = true
    }

    if (mostrarDescartarDialog) {
        ConfirmDiscardDialog(
            onConfirm = { mostrarDescartarDialog = false; viewModel.cerrarDialog() },
            onDismiss = { mostrarDescartarDialog = false }
        )
    }

    notifAEliminar?.let { notif ->
        AlertDialog(
            onDismissRequest = { notifAEliminar = null },
            title = { Text("Eliminar notificación") },
            text = { Text("¿Eliminar \"${notif.titulo}\"? Esta acción no se puede deshacer.") },
            confirmButton = {
                TextButton(onClick = { viewModel.eliminar(notif.id); notifAEliminar = null }) {
                    Text("Eliminar", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { notifAEliminar = null }) { Text("Cancelar") }
            }
        )
    }

    if (state.dialogAbierto) {
        NotificacionFormDialog(
            editando = state.editandoNotificacion,
            anio = state.anioSeleccionado,
            guardando = state.guardando,
            error = state.errorGuardado,
            onGuardar = { titulo, mensaje, tipo, prioridad, icono, fechaInicio, fechaFin,
                          actionUrl, actionText, dismissible, destRol, destGrado, destSeccion ->
                viewModel.guardar(titulo, mensaje, tipo, prioridad, icono, fechaInicio, fechaFin,
                    actionUrl, actionText, dismissible, destRol, destGrado, destSeccion)
            },
            onDismiss = { viewModel.cerrarDialog() }
        )
    }

    Scaffold(
        snackbarHost = { AulaFelisSnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Notificaciones Admin", style = MaterialTheme.typography.titleMedium)
                        Text("Anuncios y avisos del sistema", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.cargar() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refrescar")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
            )
        },
        floatingActionButton = {
            if (viewModel.puedeEditar) {
                FloatingActionButton(onClick = { viewModel.abrirDialogCrear() }) {
                    Icon(Icons.Default.Add, contentDescription = "Nueva notificación")
                }
            }
        }
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = state.isLoading && initialLoadDone,
            onRefresh = { viewModel.cargar() },
            modifier = Modifier.fillMaxSize().padding(padding)
        ) {
            when {
                state.isLoading && !initialLoadDone -> ShimmerCardList(count = 4, modifier = Modifier.padding(top = 16.dp))
                state.error != null && !initialLoadDone -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(state.error!!, color = MaterialTheme.colorScheme.error)
                        Button(onClick = { viewModel.cargar() }) { Text("Reintentar") }
                    }
                }
                else -> Column(Modifier.fillMaxSize()) {
                    AnioSelector(
                        anio = state.anioSeleccionado,
                        onCambiar = { viewModel.cambiarAnio(it) }
                    )

                    state.estadisticas?.let { stats ->
                        StatsRow(listOf(
                            Stat("Total", stats.total, "creadas", MaterialTheme.colorScheme.primary),
                            Stat("Activas", stats.activas, "visibles", AulaFelisStatusGreen),
                            Stat("Inactivas", stats.inactivas, "ocultas", AulaFelisOnSurfaceVariant),
                            Stat("Vigentes", stats.vigentesHoy, "hoy", MaterialTheme.colorScheme.tertiary),
                        ))
                    }

                    HorizontalDivider()
                    FiltrosBar(
                        busqueda = busqueda,
                        onBusquedaChange = { viewModel.busqueda.value = it },
                        tipoFiltro = tipoFiltro,
                        onTipoChange = { viewModel.tipoFiltro.value = it },
                        prioridadFiltro = prioridadFiltro,
                        onPrioridadChange = { viewModel.prioridadFiltro.value = it },
                        estadoFiltro = estadoFiltro,
                        onEstadoChange = { viewModel.estadoFiltro.value = it },
                        onLimpiar = {
                            viewModel.busqueda.value = ""
                            viewModel.tipoFiltro.value = null
                            viewModel.prioridadFiltro.value = null
                            viewModel.estadoFiltro.value = null
                        }
                    )
                    HorizontalDivider()

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "${lista.size} notificación${if (lista.size != 1) "es" else ""}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(lista, key = { _, n -> n.id }) { index, notif ->
                            Box(Modifier.animateItemEntry(index).animateItem()) {
                                NotificacionAdminCard(
                                    notificacion = notif,
                                    operando = state.operandoId == notif.id,
                                    puedeEditar = viewModel.puedeEditar,
                                    onEditar = { viewModel.abrirDialogEditar(notif) },
                                    onToggleEstado = { viewModel.toggleEstado(notif) },
                                    onEliminar = { notifAEliminar = notif }
                                )
                            }
                        }
                        if (lista.isEmpty()) {
                            item {
                                EmptyState(
                                    icon = Icons.Default.Notifications,
                                    mensaje = "No hay notificaciones",
                                    modifier = Modifier.animateItem(),
                                    accion = if (viewModel.puedeEditar) "Crear notificación" else null,
                                    onAccion = if (viewModel.puedeEditar) ({ viewModel.abrirDialogCrear() }) else null
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ─── Stats ───────────────────────────────────────────────────────────────────

// ─── Filtros ─────────────────────────────────────────────────────────────────

@Composable
private fun FiltrosBar(
    busqueda: String,
    onBusquedaChange: (String) -> Unit,
    tipoFiltro: String?,
    onTipoChange: (String?) -> Unit,
    prioridadFiltro: String?,
    onPrioridadChange: (String?) -> Unit,
    estadoFiltro: Boolean?,
    onEstadoChange: (Boolean?) -> Unit,
    onLimpiar: () -> Unit
) {
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        BuscadorField(
            valor = busqueda,
            onValorChange = onBusquedaChange,
            placeholder = "Buscar notificación...",
            modifier = Modifier.fillMaxWidth(),
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            val tipos = listOf("Informativa", "Urgente", "Académica", "Administrativa")
            items(tipos) { tipo ->
                FilterChip(
                    selected = tipoFiltro == tipo,
                    onClick = { onTipoChange(if (tipoFiltro == tipo) null else tipo) },
                    label = { Text(tipo, fontSize = 11.sp) }
                )
            }

            val prioridades = listOf("Alta", "Media", "Baja")
            items(prioridades) { p ->
                FilterChip(
                    selected = prioridadFiltro == p,
                    onClick = { onPrioridadChange(if (prioridadFiltro == p) null else p) },
                    label = {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Default.Circle, contentDescription = null, modifier = Modifier.size(8.dp), tint = colorParaPrioridad(p))
                            Text(p, fontSize = 11.sp)
                        }
                    }
                )
            }

            item {
                FilterChip(
                    selected = estadoFiltro == true,
                    onClick = { onEstadoChange(if (estadoFiltro == true) null else true) },
                    label = { Text("Activas", fontSize = 11.sp) }
                )
            }
            item {
                FilterChip(
                    selected = estadoFiltro == false,
                    onClick = { onEstadoChange(if (estadoFiltro == false) null else false) },
                    label = { Text("Inactivas", fontSize = 11.sp) }
                )
            }

            if (tipoFiltro != null || prioridadFiltro != null || estadoFiltro != null || busqueda.isNotBlank()) {
                item {
                    AssistChip(
                        onClick = onLimpiar,
                        label = { Text("Limpiar", fontSize = 11.sp) },
                        leadingIcon = { Icon(Icons.Default.Clear, contentDescription = null, modifier = Modifier.size(14.dp)) }
                    )
                }
            }
        }
    }
}

// ─── Card de notificación ────────────────────────────────────────────────────

@Composable
private fun NotificacionAdminCard(
    notificacion: NotificacionListaDto,
    operando: Boolean,
    puedeEditar: Boolean,
    onEditar: () -> Unit,
    onToggleEstado: () -> Unit,
    onEliminar: () -> Unit
) {
    Card(
        elevation = CardDefaults.cardElevation(1.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (notificacion.estado)
                MaterialTheme.colorScheme.surface
            else
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        )
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(
                            Icons.Default.Circle,
                            contentDescription = null,
                            modifier = Modifier.size(8.dp),
                            tint = colorParaPrioridad(notificacion.prioridad)
                        )
                        Text(
                            text = notificacion.titulo,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = notificacion.mensaje,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    AssistChip(
                        onClick = {},
                        label = { Text(notificacion.tipo, fontSize = 10.sp) },
                        modifier = Modifier.anclaInformativa("notificaciones_admin.tipo")
                    )
                    if (!notificacion.estado) {
                        Text("Inactiva", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            }

            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        "${DateFormatters.aDisplay(notificacion.fechaInicio)} — ${DateFormatters.aDisplay(notificacion.fechaFin)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    notificacion.prioridad,
                    style = MaterialTheme.typography.labelSmall,
                    color = colorParaPrioridad(notificacion.prioridad),
                    fontWeight = FontWeight.SemiBold
                )
            }

            val destinatario = buildDestinatarioText(notificacion)
            if (destinatario.isNotEmpty()) {
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Default.Groups, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(destinatario, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            if (!notificacion.dismissible) {
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Default.PushPin, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.tertiary)
                    Text("Fija (no descartable)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                }
            }

            if (puedeEditar) {
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (operando) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    } else {
                        IconButton(onClick = onEditar, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Default.Edit, contentDescription = "Editar", modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = onToggleEstado, modifier = Modifier.size(32.dp)) {
                            Icon(
                                if (notificacion.estado) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (notificacion.estado) "Desactivar" else "Activar",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(onClick = onEliminar, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Default.Delete, contentDescription = "Eliminar", modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}

// ─── Formulario ──────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NotificacionFormDialog(
    editando: NotificacionListaDto?,
    anio: Int,
    guardando: Boolean,
    error: String?,
    onGuardar: (titulo: String, mensaje: String, tipo: String, prioridad: String, icono: String,
                fechaInicio: String, fechaFin: String, actionUrl: String?, actionText: String?,
                dismissible: Boolean, destRol: String?, destGrado: String?, destSeccion: String?) -> Unit,
    onDismiss: () -> Unit
) {
    var titulo by remember { mutableStateOf(editando?.titulo ?: "") }
    var mensaje by remember { mutableStateOf(editando?.mensaje ?: "") }
    var tipo by remember { mutableStateOf(editando?.tipo ?: "") }
    var prioridad by remember { mutableStateOf(editando?.prioridad ?: "Media") }
    var fechaInicio by remember { mutableStateOf(editando?.fechaInicio?.substringBefore("T") ?: "") }
    var fechaFin by remember { mutableStateOf(editando?.fechaFin?.substringBefore("T") ?: "") }
    var actionUrl by remember { mutableStateOf(editando?.actionUrl ?: "") }
    var actionText by remember { mutableStateOf(editando?.actionText ?: "") }
    var dismissible by remember { mutableStateOf(editando?.dismissible ?: true) }
    var destRol by remember { mutableStateOf(editando?.destinatarioRol ?: "") }
    var destGrado by remember { mutableStateOf(editando?.destinatarioGrado ?: "") }
    var destSeccion by remember { mutableStateOf(editando?.destinatarioSeccion ?: "") }

    var tipoExpanded by remember { mutableStateOf(false) }
    var prioridadExpanded by remember { mutableStateOf(false) }

    val tipos = listOf("Informativa", "Urgente", "Académica", "Administrativa")
    val prioridades = listOf("Alta", "Media", "Baja")

    AlertDialog(
        onDismissRequest = { if (!guardando) onDismiss() },
        title = { Text(if (editando == null) "Nueva notificación — $anio" else "Editar notificación") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = titulo, onValueChange = { titulo = it },
                    label = { Text("Título *") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth(), enabled = !guardando
                )

                OutlinedTextField(
                    value = mensaje, onValueChange = { mensaje = it },
                    label = { Text("Mensaje *") }, maxLines = 3,
                    modifier = Modifier.fillMaxWidth(), enabled = !guardando
                )

                ExposedDropdownMenuBox(expanded = tipoExpanded, onExpandedChange = { tipoExpanded = it }) {
                    OutlinedTextField(
                        value = tipo, onValueChange = {}, readOnly = true,
                        label = { Text("Tipo *") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = tipoExpanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable), enabled = !guardando
                    )
                    ExposedDropdownMenu(expanded = tipoExpanded, onDismissRequest = { tipoExpanded = false }) {
                        tipos.forEach { t ->
                            DropdownMenuItem(text = { Text(t) }, onClick = { tipo = t; tipoExpanded = false })
                        }
                    }
                }

                ExposedDropdownMenuBox(expanded = prioridadExpanded, onExpandedChange = { prioridadExpanded = it }) {
                    OutlinedTextField(
                        value = prioridad, onValueChange = {}, readOnly = true,
                        label = { Text("Prioridad") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = prioridadExpanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable), enabled = !guardando
                    )
                    ExposedDropdownMenu(expanded = prioridadExpanded, onDismissRequest = { prioridadExpanded = false }) {
                        prioridades.forEach { p ->
                            DropdownMenuItem(
                                text = {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Default.Circle, contentDescription = null, modifier = Modifier.size(8.dp), tint = colorParaPrioridad(p))
                                        Text(p)
                                    }
                                },
                                onClick = { prioridad = p; prioridadExpanded = false }
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = fechaInicio, onValueChange = { fechaInicio = it },
                        label = { Text("Inicio * (YYYY-MM-DD)") }, singleLine = true,
                        modifier = Modifier.weight(1f), enabled = !guardando
                    )
                    OutlinedTextField(
                        value = fechaFin, onValueChange = { fechaFin = it },
                        label = { Text("Fin * (YYYY-MM-DD)") }, singleLine = true,
                        modifier = Modifier.weight(1f), enabled = !guardando
                    )
                }

                HorizontalDivider()
                Text("Destinatarios (opcional)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)

                OutlinedTextField(
                    value = destRol, onValueChange = { destRol = it },
                    label = { Text("Rol (ej: Profesor, Estudiante)") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth(), enabled = !guardando
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = destGrado, onValueChange = { destGrado = it },
                        label = { Text("Grado") }, singleLine = true,
                        modifier = Modifier.weight(1f), enabled = !guardando
                    )
                    OutlinedTextField(
                        value = destSeccion, onValueChange = { destSeccion = it },
                        label = { Text("Sección") }, singleLine = true,
                        modifier = Modifier.weight(1f), enabled = !guardando
                    )
                }

                HorizontalDivider()
                Text("Acción (opcional)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)

                OutlinedTextField(
                    value = actionUrl, onValueChange = { actionUrl = it },
                    label = { Text("URL de acción") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth(), enabled = !guardando
                )
                OutlinedTextField(
                    value = actionText, onValueChange = { actionText = it },
                    label = { Text("Texto del botón") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth(), enabled = !guardando
                )

                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.anclaInformativa("notificaciones_admin.descartable")) {
                    Checkbox(checked = dismissible, onCheckedChange = { dismissible = it }, enabled = !guardando)
                    Text("Descartable por el usuario", style = MaterialTheme.typography.bodyMedium)
                }

                if (error != null) {
                    Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onGuardar(titulo, mensaje, tipo, prioridad, "", fechaInicio, fechaFin,
                        actionUrl, actionText, dismissible, destRol, destGrado, destSeccion)
                },
                enabled = !guardando
            ) {
                if (guardando) CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                else Text(if (editando == null) "Crear" else "Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !guardando) { Text("Cancelar") }
        }
    )
}

// ─── Helpers ─────────────────────────────────────────────────────────────────

@Composable
private fun colorParaPrioridad(prioridad: String): Color = when (prioridad) {
    "Alta" -> MaterialTheme.colorScheme.error
    "Media" -> AulaFelisCategoryOrange
    "Baja" -> AulaFelisStatusGreen
    else -> MaterialTheme.colorScheme.outline
}

private fun buildDestinatarioText(notif: NotificacionListaDto): String {
    val parts = mutableListOf<String>()
    notif.destinatarioRol?.let { parts.add(it) }
    notif.destinatarioGrado?.let { parts.add(it) }
    notif.destinatarioSeccion?.let { parts.add("Sección $it") }
    return if (parts.isEmpty()) "Todos" else parts.joinToString(" · ")
}
