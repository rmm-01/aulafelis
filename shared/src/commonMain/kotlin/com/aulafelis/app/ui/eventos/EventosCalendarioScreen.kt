package com.aulafelis.app.ui.eventos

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
import com.aulafelis.app.data.network.dto.sistema.EventoCalendarioListaDto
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
fun EventosCalendarioScreen(
    onBack: () -> Unit,
    viewModel: EventosCalendarioViewModel = koinViewModel()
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

    val lista by viewModel.listaFiltrada.collectAsState()
    val busqueda by viewModel.busqueda.collectAsState()
    val tipoFiltro by viewModel.tipoFiltro.collectAsState()
    val estadoFiltro by viewModel.estadoFiltro.collectAsState()

    ObservarMensajeExito(state.mensajeExito, snackbarHostState) { viewModel.limpiarMensajeExito() }
    // toggleEstado/eliminar se disparan desde el menú de la fila, sin diálogo abierto —
    // sin esto, un error ahí quedaba silencioso (errorGuardado seteado pero nunca mostrado)
    ObservarError(
        if (!state.dialogAbierto) state.errorGuardado else null,
        snackbarHostState
    ) { viewModel.limpiarErrorGuardado() }

    var eventoAEliminar by remember { mutableStateOf<EventoCalendarioListaDto?>(null) }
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

    eventoAEliminar?.let { evento ->
        AlertDialog(
            onDismissRequest = { eventoAEliminar = null },
            title = { Text("Eliminar evento") },
            text = { Text("¿Eliminar \"${evento.titulo}\"? Esta acción no se puede deshacer.") },
            confirmButton = {
                TextButton(onClick = { viewModel.eliminar(evento.id); eventoAEliminar = null }) {
                    Text("Eliminar", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { eventoAEliminar = null }) { Text("Cancelar") }
            }
        )
    }

    if (state.dialogAbierto) {
        EventoFormDialog(
            editando = state.editandoEvento,
            anio = state.anioSeleccionado,
            guardando = state.guardando,
            error = state.errorGuardado,
            onGuardar = { titulo, descripcion, tipo, icono, fechaInicio, fechaFin, hora, ubicacion ->
                viewModel.guardar(titulo, descripcion, tipo, icono, fechaInicio, fechaFin, hora, ubicacion)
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
                        Text("Eventos del Calendario", style = MaterialTheme.typography.titleMedium)
                        Text("Gestión de eventos académicos", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                    Icon(Icons.Default.Add, contentDescription = "Nuevo evento")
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
                            Stat("Total", stats.total, "eventos", MaterialTheme.colorScheme.primary),
                            Stat("Activos", stats.activos, "visibles", AulaFelisStatusGreen),
                            Stat("Inactivos", stats.inactivos, "ocultos", AulaFelisOnSurfaceVariant),
                            Stat("Próximos", stats.proximosMes, "este mes", MaterialTheme.colorScheme.tertiary),
                        ))
                    }

                    HorizontalDivider()
                    FiltrosBar(
                        busqueda = busqueda,
                        onBusquedaChange = { viewModel.busqueda.value = it },
                        tipoFiltro = tipoFiltro,
                        onTipoChange = { viewModel.tipoFiltro.value = it },
                        estadoFiltro = estadoFiltro,
                        onEstadoChange = { viewModel.estadoFiltro.value = it },
                        onLimpiar = {
                            viewModel.busqueda.value = ""
                            viewModel.tipoFiltro.value = null
                            viewModel.estadoFiltro.value = null
                        }
                    )
                    HorizontalDivider()

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "${lista.size} evento${if (lista.size != 1) "s" else ""}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(lista, key = { _, e -> e.id }) { index, evento ->
                            EventoCard(
                                modifier = Modifier.animateItemEntry(index).animateItem(),
                                evento = evento,
                                operando = state.operandoId == evento.id,
                                puedeEditar = viewModel.puedeEditar,
                                onEditar = { viewModel.abrirDialogEditar(evento) },
                                onToggleEstado = { viewModel.toggleEstado(evento) },
                                onEliminar = { eventoAEliminar = evento }
                            )
                        }
                        if (lista.isEmpty()) {
                            item {
                                EmptyState(
                                    icon = Icons.Default.Event,
                                    mensaje = "No hay eventos",
                                    modifier = Modifier.animateItem(),
                                    accion = if (viewModel.puedeEditar) "Crear evento" else null,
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
    estadoFiltro: Boolean?,
    onEstadoChange: (Boolean?) -> Unit,
    onLimpiar: () -> Unit
) {
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        BuscadorField(
            valor = busqueda,
            onValorChange = onBusquedaChange,
            placeholder = "Buscar evento...",
            modifier = Modifier.fillMaxWidth(),
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            val tipos = listOf("Feriado", "Académico", "Institucional", "Deportivo", "Cultural")
            items(tipos) { tipo ->
                FilterChip(
                    selected = tipoFiltro == tipo,
                    onClick = { onTipoChange(if (tipoFiltro == tipo) null else tipo) },
                    label = { Text(tipo, fontSize = 12.sp) }
                )
            }
            item {
                FilterChip(
                    selected = estadoFiltro == true,
                    onClick = { onEstadoChange(if (estadoFiltro == true) null else true) },
                    label = { Text("Activos", fontSize = 12.sp) }
                )
            }
            item {
                FilterChip(
                    selected = estadoFiltro == false,
                    onClick = { onEstadoChange(if (estadoFiltro == false) null else false) },
                    label = { Text("Inactivos", fontSize = 12.sp) }
                )
            }
            if (tipoFiltro != null || estadoFiltro != null || busqueda.isNotBlank()) {
                item {
                    AssistChip(
                        onClick = onLimpiar,
                        label = { Text("Limpiar", fontSize = 12.sp) },
                        leadingIcon = { Icon(Icons.Default.Clear, contentDescription = null, modifier = Modifier.size(14.dp)) }
                    )
                }
            }
        }
    }
}

// ─── Card de evento ──────────────────────────────────────────────────────────

@Composable
private fun EventoCard(
    modifier: Modifier = Modifier,
    evento: EventoCalendarioListaDto,
    operando: Boolean,
    puedeEditar: Boolean,
    onEditar: () -> Unit,
    onToggleEstado: () -> Unit,
    onEliminar: () -> Unit
) {
    Card(
        modifier = modifier,
        elevation = CardDefaults.cardElevation(1.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (evento.estado)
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
                    Text(
                        text = evento.titulo,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = evento.descripcion,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    AssistChip(
                        onClick = {},
                        label = { Text(evento.tipo, fontSize = 10.sp) },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = colorParaTipo(evento.tipo).copy(alpha = 0.1f)
                        )
                    )
                    if (!evento.estado) {
                        Text("Inactivo", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(DateFormatters.aDisplay(evento.fechaInicio), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    evento.fechaFin?.let {
                        Text("— ${DateFormatters.aDisplay(it)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                evento.hora?.let {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            evento.ubicacion?.let {
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                        IconButton(onClick = onToggleEstado, modifier = Modifier.size(32.dp).anclaInformativa("eventos_calendario.toggle_estado")) {
                            Icon(
                                if (evento.estado) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (evento.estado) "Desactivar" else "Activar",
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

// ─── Formulario crear/editar ─────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EventoFormDialog(
    editando: EventoCalendarioListaDto?,
    anio: Int,
    guardando: Boolean,
    error: String?,
    onGuardar: (titulo: String, descripcion: String, tipo: String, icono: String, fechaInicio: String, fechaFin: String?, hora: String?, ubicacion: String?) -> Unit,
    onDismiss: () -> Unit
) {
    var titulo by remember { mutableStateOf(editando?.titulo ?: "") }
    var descripcion by remember { mutableStateOf(editando?.descripcion ?: "") }
    var tipo by remember { mutableStateOf(editando?.tipo ?: "") }
    var fechaInicio by remember { mutableStateOf(editando?.fechaInicio?.substringBefore("T") ?: "") }
    var fechaFin by remember { mutableStateOf(editando?.fechaFin?.substringBefore("T") ?: "") }
    var hora by remember { mutableStateOf(editando?.hora ?: "") }
    var ubicacion by remember { mutableStateOf(editando?.ubicacion ?: "") }
    var tipoExpanded by remember { mutableStateOf(false) }
    val tipos = listOf("Feriado", "Académico", "Institucional", "Deportivo", "Cultural")

    AlertDialog(
        onDismissRequest = { if (!guardando) onDismiss() },
        title = { Text(if (editando == null) "Nuevo evento — $anio" else "Editar evento") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = titulo,
                    onValueChange = { titulo = it },
                    label = { Text("Título *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !guardando
                )

                OutlinedTextField(
                    value = descripcion,
                    onValueChange = { descripcion = it },
                    label = { Text("Descripción *") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !guardando
                )

                ExposedDropdownMenuBox(
                    expanded = tipoExpanded,
                    onExpandedChange = { tipoExpanded = it }
                ) {
                    OutlinedTextField(
                        value = tipo,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Tipo *") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = tipoExpanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
                        enabled = !guardando
                    )
                    ExposedDropdownMenu(
                        expanded = tipoExpanded,
                        onDismissRequest = { tipoExpanded = false }
                    ) {
                        tipos.forEach { t ->
                            DropdownMenuItem(
                                text = { Text(t) },
                                onClick = { tipo = t; tipoExpanded = false }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = fechaInicio,
                    onValueChange = { fechaInicio = it },
                    label = { Text("Fecha inicio * (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !guardando
                )

                OutlinedTextField(
                    value = fechaFin,
                    onValueChange = { fechaFin = it },
                    label = { Text("Fecha fin (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !guardando
                )

                OutlinedTextField(
                    value = hora,
                    onValueChange = { hora = it },
                    label = { Text("Hora (ej: 08:00 AM)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !guardando
                )

                OutlinedTextField(
                    value = ubicacion,
                    onValueChange = { ubicacion = it },
                    label = { Text("Ubicación") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !guardando
                )

                if (error != null) {
                    Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onGuardar(titulo, descripcion, tipo, "", fechaInicio, fechaFin, hora, ubicacion) },
                enabled = !guardando
            ) {
                if (guardando) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                    Text(if (editando == null) "Crear" else "Guardar")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !guardando) { Text("Cancelar") }
        }
    )
}

// ─── Helpers ─────────────────────────────────────────────────────────────────

@Composable
private fun colorParaTipo(tipo: String): Color = when (tipo) {
    "Feriado" -> MaterialTheme.colorScheme.error
    "Académico" -> MaterialTheme.colorScheme.primary
    "Institucional" -> MaterialTheme.colorScheme.tertiary
    "Deportivo" -> AulaFelisStatusGreen
    "Cultural" -> AulaFelisCategoryOrange
    else -> MaterialTheme.colorScheme.outline
}
