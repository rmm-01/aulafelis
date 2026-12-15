package com.aulafelis.app.ui.cursos

import com.aulafelis.app.core.util.siTieneTexto
import com.aulafelis.app.ui.common.DetalleRow
import com.aulafelis.app.ui.common.TablaHeader
import com.aulafelis.app.ui.common.ColumnaTabla
import com.aulafelis.app.ui.common.BuscadorField
import com.aulafelis.app.ui.common.StatsRow
import com.aulafelis.app.ui.common.Stat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import com.aulafelis.app.ui.common.animateItemEntry
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import com.aulafelis.app.ui.common.EmptyState
import com.aulafelis.app.ui.common.AulaFelisSnackbarHost
import com.aulafelis.app.ui.common.ObservarError
import com.aulafelis.app.ui.common.ObservarMensajeExito
import com.aulafelis.app.ui.common.ShimmerCardList
import com.aulafelis.app.ui.common.anclaInformativa
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.aulafelis.app.ui.theme.AulaFelisStatusGreen
import com.aulafelis.app.ui.theme.AulaFelisStatusOrange
import com.aulafelis.app.ui.theme.AulaFelisStatusRed
import com.aulafelis.app.ui.theme.AulaFelisOnSurfaceVariant
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import org.koin.compose.viewmodel.koinViewModel
import com.aulafelis.app.data.network.dto.cursos.CursoCompletitudDto
import com.aulafelis.app.data.network.dto.cursos.CursoListaDto

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CursosScreen(
    onBack: () -> Unit,
    viewModel: CursosViewModel = koinViewModel()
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

    ObservarMensajeExito(state.mensajeExito, snackbarHostState) { viewModel.limpiarMensajeExito() }
    // toggleEstado/eliminar se disparan desde el menú de la fila, sin diálogo abierto —
    // sin esto, un error ahí quedaba silencioso (errorGuardado seteado pero nunca mostrado)
    ObservarError(
        if (!state.dialogAbierto) state.errorGuardado else null,
        snackbarHostState
    ) { viewModel.limpiarErrorGuardado() }

    val lista by viewModel.listaFiltrada.collectAsState()
    val busqueda by viewModel.busqueda.collectAsState()
    val estadoFiltro by viewModel.estadoFiltro.collectAsState()
    val completitudFiltro by viewModel.completitudFiltro.collectAsState()

    var cursoAEliminar by remember { mutableStateOf<CursoListaDto?>(null) }

    cursoAEliminar?.let { curso ->
        AlertDialog(
            onDismissRequest = { cursoAEliminar = null },
            title = { Text("Eliminar curso") },
            text = { Text("¿Eliminar \"${curso.nombre}\"? Esta acción no se puede deshacer.") },
            confirmButton = {
                TextButton(onClick = { viewModel.eliminar(curso.id); cursoAEliminar = null }) {
                    Text("Eliminar", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { cursoAEliminar = null }) { Text("Cancelar") }
            }
        )
    }

    if (state.dialogAbierto) {
        CursoFormDialog(
            editando = state.editandoCurso,
            guardando = state.guardando,
            error = state.errorGuardado,
            onGuardar = { nombre -> viewModel.guardarCurso(nombre) },
            onDismiss = { viewModel.cerrarDialog() }
        )
    }

    state.detalle?.let { detalle ->
        CursoDetalleDialog(detalle = detalle, onDismiss = { viewModel.cerrarDetalle() })
    }
    if (state.cargandoDetalle) {
        Dialog(onDismissRequest = { viewModel.cerrarDetalle() }) {
            Card { Box(Modifier.padding(32.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() } }
        }
    }

    Scaffold(
        snackbarHost = { AulaFelisSnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Administración de Cursos", style = MaterialTheme.typography.titleMedium)
                        Text("Gestiona los cursos del sistema", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                state.error != null && !initialLoadDone -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(state.error!!, color = MaterialTheme.colorScheme.error)
                        Button(onClick = { viewModel.cargar() }) { Text("Reintentar") }
                    }
                }
                else -> Column(Modifier.fillMaxSize()) {
                StatsRow(listOf(
                    Stat("Total Cursos", state.totalCursos, "registrados", MaterialTheme.colorScheme.primary),
                    Stat("Cursos Activos", state.cursosActivos, "disponibles", AulaFelisStatusGreen),
                    Stat("Cursos Inactivos", state.cursosInactivos, "deshabilitados", AulaFelisOnSurfaceVariant),
                ))
                HorizontalDivider()
                FiltrosBar(
                    busqueda = busqueda,
                    onBusquedaChange = { viewModel.busqueda.value = it },
                    estadoFiltro = estadoFiltro,
                    onEstadoChange = { viewModel.estadoFiltro.value = it },
                    completitudFiltro = completitudFiltro,
                    onCompletitudChange = { viewModel.completitudFiltro.value = it },
                    onLimpiar = {
                        viewModel.busqueda.value = ""
                        viewModel.estadoFiltro.value = null
                        viewModel.completitudFiltro.value = null
                    },
                    onNuevo = { viewModel.abrirDialogCrear() }
                )
                HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "${lista.size} curso${if (lista.size != 1) "s" else ""}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TablaHeader(COLUMNAS_CURSOS)
                HorizontalDivider()
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    itemsIndexed(lista, key = { _, curso -> curso.id }) { index, curso ->
                        Column(Modifier.animateItemEntry(index).animateItem()) {
                            FilaCurso(
                                curso = curso,
                                completitud = state.completitud[curso.id],
                                operando = state.operandoId == curso.id,
                                puedeEditar = viewModel.puedeEditar,
                                onVer = { viewModel.cargarDetalle(curso.id) },
                                onEditar = { viewModel.abrirDialogEditar(curso) },
                                onToggleEstado = { viewModel.toggleEstado(curso) },
                                onEliminar = { cursoAEliminar = curso }
                            )
                        }
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    }
                    if (lista.isEmpty()) {
                        item {
                            EmptyState(icon = Icons.Default.School, mensaje = "No se encontraron cursos")
                        }
                    }
                }
            }
        }
        }
    }
}

// ─── Stats ────────────────────────────────────────────────────────────────────

// ─── Filtros ──────────────────────────────────────────────────────────────────

@Composable
private fun FiltrosBar(
    busqueda: String,
    onBusquedaChange: (String) -> Unit,
    estadoFiltro: Boolean?,
    onEstadoChange: (Boolean?) -> Unit,
    completitudFiltro: CompletitudFiltro?,
    onCompletitudChange: (CompletitudFiltro?) -> Unit,
    onLimpiar: () -> Unit,
    onNuevo: () -> Unit
) {
    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            BuscadorField(
                valor = busqueda,
                onValorChange = onBusquedaChange,
                placeholder = "Buscar por nombre…",
                modifier = Modifier.weight(1f),
            )
            Button(
                onClick = onNuevo,
                colors = ButtonDefaults.buttonColors(containerColor = AulaFelisStatusGreen)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Nuevo Curso", style = MaterialTheme.typography.labelMedium)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DropdownFiltro(
                label = when (estadoFiltro) { true -> "Activo"; false -> "Inactivo"; else -> "Todos" },
                modifier = Modifier.weight(1f)
            ) {
                listOf(null to "Todos", true to "Activo", false to "Inactivo").forEach { (valor, etiqueta) ->
                    DropdownMenuItem(
                        text = { Text(etiqueta) },
                        onClick = { onEstadoChange(valor) },
                        leadingIcon = if (estadoFiltro == valor) ({ Icon(Icons.Default.Check, null, modifier = Modifier.size(16.dp)) }) else null
                    )
                }
            }
            DropdownFiltro(
                label = completitudFiltro.etiqueta(),
                modifier = Modifier.weight(1f)
            ) {
                (listOf<CompletitudFiltro?>(null) + CompletitudFiltro.entries).forEach { valor ->
                    DropdownMenuItem(
                        text = { Text(valor.etiqueta()) },
                        onClick = { onCompletitudChange(valor) },
                        leadingIcon = if (completitudFiltro == valor) ({ Icon(Icons.Default.Check, null, modifier = Modifier.size(16.dp)) }) else null
                    )
                }
            }
            OutlinedButton(
                onClick = onLimpiar,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                shape = MaterialTheme.shapes.small
            ) {
                Icon(Icons.Default.FilterAltOff, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Limpiar", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

private fun CompletitudFiltro?.etiqueta(): String = when (this) {
    null -> "Completitud"
    CompletitudFiltro.COMPLETO -> "Completo"
    CompletitudFiltro.INCOMPLETO -> "Incompleto"
    CompletitudFiltro.SIN_HORARIO -> "Sin horario"
    CompletitudFiltro.SIN_PROFESOR -> "Sin profesor"
    CompletitudFiltro.CON_CONFLICTOS -> "Con conflictos"
}

@Composable
private fun DropdownFiltro(
    label: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        OutlinedButton(
            onClick = { expanded = true },
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            shape = MaterialTheme.shapes.small
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Icon(Icons.Default.ArrowDropDown, contentDescription = null, modifier = Modifier.size(16.dp))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            content()
        }
    }
}

// ─── Tabla ────────────────────────────────────────────────────────────────────

@Composable
private fun FilaCurso(
    curso: CursoListaDto,
    completitud: CursoCompletitudDto?,
    operando: Boolean,
    puedeEditar: Boolean,
    onVer: () -> Unit,
    onEditar: () -> Unit,
    onToggleEstado: () -> Unit,
    onEliminar: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            "${curso.id}",
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.width(36.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                curso.nombre,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (completitud != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(top = 2.dp)) {
                    if (completitud.tieneHorario && completitud.tieneProfesorAsignado && completitud.cantidadConflictos == 0) {
                        CompletitudBadge("Completo", AulaFelisStatusGreen, Icons.Default.CheckCircle)
                    } else {
                        if (!completitud.tieneHorario) CompletitudBadge("Sin horario", AulaFelisStatusOrange, Icons.Default.Schedule)
                        if (completitud.tieneHorario && !completitud.tieneProfesorAsignado) CompletitudBadge("Sin profesor", AulaFelisStatusOrange, Icons.Default.PersonOff)
                        if (completitud.cantidadConflictos > 0) CompletitudBadge("${completitud.cantidadConflictos} conflicto${if (completitud.cantidadConflictos != 1) "s" else ""}", AulaFelisStatusRed, Icons.Default.Warning)
                    }
                }
            }
        }
        // Grados chip
        Box(modifier = Modifier.width(90.dp)) {
            val cnt = curso.grados.size
            if (cnt > 0) {
                OutlinedButton(
                    onClick = onVer,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.height(28.dp).anclaInformativa("cursos.grados_asignados"),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(12.dp))
                    Spacer(Modifier.width(3.dp))
                    Text("$cnt grado${if (cnt != 1) "s" else ""}", style = MaterialTheme.typography.labelSmall)
                }
            } else {
                Text("—", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        // Estado dot
        Box(modifier = Modifier.width(32.dp), contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .background(
                        color = if (curso.estado) AulaFelisStatusGreen else AulaFelisOnSurfaceVariant,
                        shape = CircleShape
                    )
            )
        }
        // Menú opciones
        Box(modifier = Modifier.width(48.dp), contentAlignment = Alignment.Center) {
            if (operando) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
            } else if (puedeEditar) {
                IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Default.MoreVert, contentDescription = "Opciones", modifier = Modifier.size(18.dp))
                }
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    DropdownMenuItem(
                        text = { Text("Editar") },
                        leadingIcon = { Icon(Icons.Default.Edit, null, modifier = Modifier.size(16.dp)) },
                        onClick = { menuExpanded = false; onEditar() }
                    )
                    DropdownMenuItem(
                        text = { Text(if (curso.estado) "Desactivar" else "Activar") },
                        leadingIcon = {
                            Icon(
                                if (curso.estado) Icons.Default.Block else Icons.Default.CheckCircle,
                                null,
                                modifier = Modifier.size(16.dp),
                                tint = if (curso.estado) MaterialTheme.colorScheme.error else AulaFelisStatusGreen
                            )
                        },
                        onClick = { menuExpanded = false; onToggleEstado() }
                    )
                    DropdownMenuItem(
                        text = { Text("Eliminar", color = MaterialTheme.colorScheme.error) },
                        leadingIcon = { Icon(Icons.Default.Delete, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error) },
                        onClick = { menuExpanded = false; onEliminar() }
                    )
                }
            }
        }
    }
}

// ─── Dialog Detalle ───────────────────────────────────────────────────────────

@Composable
private fun CursoDetalleDialog(detalle: CursoListaDto, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Card(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .background(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.shapes.medium),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Book, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(detalle.nombre, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    Box(
                        modifier = Modifier
                            .background(
                                if (detalle.estado) AulaFelisStatusGreen.copy(alpha = 0.15f) else AulaFelisOnSurfaceVariant.copy(alpha = 0.15f),
                                MaterialTheme.shapes.extraSmall
                            )
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            if (detalle.estado) "Activo" else "Inactivo",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (detalle.estado) AulaFelisStatusGreen else AulaFelisOnSurfaceVariant,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                HorizontalDivider()
                DetalleRow("ID", "${detalle.id}")
                if (detalle.grados.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Grados asignados:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            items(detalle.grados, key = { it.id }) { grado ->
                                SuggestionChip(onClick = {}, label = { Text(grado.nombre, style = MaterialTheme.typography.labelSmall) })
                            }
                        }
                    }
                }
                detalle.fechaReg.siTieneTexto()?.let { DetalleRow("Registrado", it.take(10)) }
                detalle.usuarioReg.siTieneTexto()?.let { DetalleRow("Por", it) }
                Spacer(Modifier.height(4.dp))
                Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) { Text("Cerrar") }
            }
        }
    }
}

@Composable
private fun CompletitudBadge(texto: String, color: Color, icon: androidx.compose.ui.graphics.vector.ImageVector? = null) {
    Row(
        modifier = Modifier
            .background(color.copy(alpha = 0.15f), MaterialTheme.shapes.extraSmall)
            .padding(horizontal = 5.dp, vertical = 1.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(10.dp))
        }
        Text(texto, style = MaterialTheme.typography.labelSmall, color = color, fontSize = 9.sp, fontWeight = FontWeight.Bold)
    }
}

// ─── Dialog Crear/Editar ──────────────────────────────────────────────────────

@Composable
private fun CursoFormDialog(
    editando: CursoListaDto?,
    guardando: Boolean,
    error: String?,
    onGuardar: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var nombre by remember(editando) { mutableStateOf(editando?.nombre ?: "") }

    Dialog(onDismissRequest = { if (!guardando) onDismiss() }) {
        Card(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    if (editando == null) "Nuevo Curso" else "Editar Curso",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                HorizontalDivider()
                OutlinedTextField(
                    value = nombre,
                    onValueChange = { nombre = it },
                    label = { Text("Nombre *") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    isError = error != null && nombre.isBlank()
                )
                if (error != null) {
                    Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f), enabled = !guardando) { Text("Cancelar") }
                    Button(
                        onClick = { onGuardar(nombre) },
                        modifier = Modifier.weight(1f),
                        enabled = !guardando
                    ) {
                        if (guardando) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        } else {
                            Text("Guardar")
                        }
                    }
                }
            }
        }
    }
}

private val COLUMNAS_CURSOS = listOf(
    ColumnaTabla("ID", ancho = 36.dp),
    ColumnaTabla("NOMBRE", peso = 1f),
    ColumnaTabla("GRADOS", ancho = 90.dp),
    ColumnaTabla("EST.", ancho = 32.dp),
)
