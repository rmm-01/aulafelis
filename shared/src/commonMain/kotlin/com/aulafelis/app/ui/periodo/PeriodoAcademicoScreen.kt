package com.aulafelis.app.ui.periodo

import com.aulafelis.app.core.util.DateFormatters
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import com.aulafelis.app.ui.common.AnioSelector
import com.aulafelis.app.ui.common.animateItemEntry
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.koin.compose.viewmodel.koinViewModel
import com.aulafelis.app.data.network.dto.configuracion.PeriodoAcademicoDto
import com.aulafelis.app.ui.common.EmptyState
import com.aulafelis.app.ui.common.ConfirmDiscardDialog
import com.aulafelis.app.ui.common.AulaFelisSnackbarHost
import com.aulafelis.app.ui.common.ObservarError
import com.aulafelis.app.ui.common.ObservarMensajeExito
import com.aulafelis.app.ui.common.ShimmerCardList
import com.aulafelis.app.ui.common.anclaInformativa
import com.aulafelis.app.ui.theme.AulaFelisStatusGreen
import com.aulafelis.app.ui.theme.AulaFelisOnSurfaceVariant

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PeriodoAcademicoScreen(
    onBack: () -> Unit,
    viewModel: PeriodoAcademicoViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    var initialLoadDone by remember { mutableStateOf(false) }
    if (!state.isLoading) initialLoadDone = true
    val snackbarHostState = remember { SnackbarHostState() }

    ObservarMensajeExito(state.mensajeExito, snackbarHostState) { viewModel.limpiarMensajeExito() }
    ObservarError(
        if (!state.dialogAbierto) state.errorGuardado else null,
        snackbarHostState
    ) { viewModel.limpiarErrorGuardado() }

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

    state.resultadoCierre?.let { resultado ->
        AlertDialog(
            onDismissRequest = { viewModel.descartarResultadoCierre() },
            title = { Text("Período cerrado") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(resultado.mensaje)
                    if (resultado.salonesCreados > 0) {
                        Text("Salones creados: ${resultado.salonesCreados}")
                    }
                    if (resultado.estudiantesPendientes > 0) {
                        Text("Estudiantes pendientes: ${resultado.estudiantesPendientes}")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { viewModel.descartarResultadoCierre() }) { Text("Aceptar") }
            }
        )
    }

    if (state.dialogAbierto) {
        CrearPeriodoDialog(
            anio = state.anioSeleccionado,
            guardando = state.guardando,
            error = state.errorGuardado,
            onCrear = { nombre, nivel, orden, fechaInicio, fechaFin ->
                viewModel.crearPeriodo(nombre, nivel, orden, fechaInicio, fechaFin)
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
                        Text("Períodos Académicos", style = MaterialTheme.typography.titleMedium)
                        Text("Gestión de bimestres y trimestres", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
            if (viewModel.puedeCrear) {
                FloatingActionButton(onClick = { viewModel.abrirDialogCrear() }) {
                    Icon(Icons.Default.Add, contentDescription = "Nuevo período")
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
                    HorizontalDivider()

                    val porNivel = state.periodos.groupBy { it.nivel }

                    if (state.periodos.isEmpty()) {
                        EmptyState(
                            icon = Icons.Default.DateRange,
                            mensaje = "No hay períodos académicos",
                            accion = "Crear período",
                            onAccion = { viewModel.abrirDialogCrear() }
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            porNivel.forEach { (nivel, periodos) ->
                                item(key = "header_$nivel") {
                                    Text(
                                        text = nivel,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(vertical = 4.dp)
                                    )
                                }
                                itemsIndexed(periodos, key = { _, p -> p.id }) { index, periodo ->
                                    PeriodoCard(
                                        modifier = Modifier.animateItemEntry(index).animateItem(),
                                        periodo = periodo,
                                        puedeCerrar = viewModel.puedeCerrar,
                                        cerrando = state.guardando,
                                        onCerrar = { viewModel.cerrarPeriodo(periodo.id) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ─── Card de período ─────────────────────────────────────────────────────────

@Composable
private fun PeriodoCard(
    modifier: Modifier = Modifier,
    periodo: PeriodoAcademicoDto,
    puedeCerrar: Boolean,
    cerrando: Boolean,
    onCerrar: () -> Unit
) {
    val estaAbierto = periodo.estadoCierre == "ABIERTO"
    var confirmarCierre by remember { mutableStateOf(false) }

    if (confirmarCierre) {
        AlertDialog(
            onDismissRequest = { confirmarCierre = false },
            title = { Text("Cerrar período") },
            text = { Text("¿Cerrar \"${periodo.nombre}\"? Esta acción generará las aprobaciones pendientes.") },
            confirmButton = {
                TextButton(
                    onClick = { confirmarCierre = false; onCerrar() },
                    enabled = !cerrando
                ) {
                    Text("Cerrar", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmarCierre = false }) { Text("Cancelar") }
            }
        )
    }

    Card(
        modifier = modifier,
        elevation = CardDefaults.cardElevation(1.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = periodo.nombre,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Orden: ${periodo.orden}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                AssistChip(
                    onClick = {},
                    label = {
                        Text(
                            if (estaAbierto) "Abierto" else "Cerrado",
                            fontSize = 11.sp
                        )
                    },
                    leadingIcon = {
                        Icon(
                            if (estaAbierto) Icons.Default.LockOpen else Icons.Default.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                    },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = if (estaAbierto)
                            AulaFelisStatusGreen.copy(alpha = 0.1f)
                        else
                            AulaFelisOnSurfaceVariant.copy(alpha = 0.1f)
                    ),
                    modifier = Modifier.anclaInformativa("periodo_academico.estado")
                )
            }

            if (periodo.fechaInicio != null || periodo.fechaFin != null) {
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    periodo.fechaInicio?.let {
                        Text("Inicio: ${DateFormatters.aDisplay(it)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    periodo.fechaFin?.let {
                        Text("Fin: ${DateFormatters.aDisplay(it)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            periodo.fechaCierre?.let { fechaCierre ->
                Spacer(Modifier.height(4.dp))
                Text(
                    "Cerrado: ${DateFormatters.aDisplay(fechaCierre)} por ${periodo.usuarioCierre ?: "—"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (puedeCerrar && estaAbierto) {
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { confirmarCierre = true },
                    enabled = !cerrando,
                    modifier = Modifier.align(Alignment.End)
                ) {
                    if (cerrando) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text("Cerrar período")
                }
            }
        }
    }
}

// ─── Dialog crear período ────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CrearPeriodoDialog(
    anio: Int,
    guardando: Boolean,
    error: String?,
    onCrear: (nombre: String, nivel: String, orden: Int, fechaInicio: String?, fechaFin: String?) -> Unit,
    onDismiss: () -> Unit
) {
    var nombre by remember { mutableStateOf("") }
    var nivel by remember { mutableStateOf("") }
    var orden by remember { mutableStateOf("1") }
    var nivelExpanded by remember { mutableStateOf(false) }
    val niveles = listOf("Inicial", "Primaria", "Secundaria")

    AlertDialog(
        onDismissRequest = { if (!guardando) onDismiss() },
        title = { Text("Nuevo período — $anio") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = nombre,
                    onValueChange = { nombre = it },
                    label = { Text("Nombre") },
                    placeholder = { Text("Ej: Bimestre 1") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !guardando
                )

                ExposedDropdownMenuBox(
                    expanded = nivelExpanded,
                    onExpandedChange = { nivelExpanded = it }
                ) {
                    OutlinedTextField(
                        value = nivel,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Nivel") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = nivelExpanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
                        enabled = !guardando
                    )
                    ExposedDropdownMenu(
                        expanded = nivelExpanded,
                        onDismissRequest = { nivelExpanded = false }
                    ) {
                        niveles.forEach { n ->
                            DropdownMenuItem(
                                text = { Text(n) },
                                onClick = { nivel = n; nivelExpanded = false }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = orden,
                    onValueChange = { if (it.all { c -> c.isDigit() } && it.length <= 2) orden = it },
                    label = { Text("Orden") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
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
                onClick = { onCrear(nombre, nivel, orden.toIntOrNull() ?: 1, null, null) },
                enabled = !guardando
            ) {
                if (guardando) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                    Text("Crear")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !guardando) { Text("Cancelar") }
        }
    )
}

// ─── Helpers ─────────────────────────────────────────────────────────────────

