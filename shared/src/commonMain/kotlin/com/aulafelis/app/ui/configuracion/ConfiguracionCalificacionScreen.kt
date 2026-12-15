package com.aulafelis.app.ui.configuracion

import com.aulafelis.app.ui.common.RecargaDeslizando
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import org.koin.compose.viewmodel.koinViewModel
import com.aulafelis.app.data.network.dto.configuracion.ConfiguracionCalificacionListDto
import com.aulafelis.app.data.network.dto.configuracion.ConfiguracionLiteralDto
import com.aulafelis.app.data.network.dto.configuracion.CrearConfiguracionLiteralRequest
import com.aulafelis.app.ui.common.AnioSelector
import com.aulafelis.app.ui.common.EmptyState
import com.aulafelis.app.ui.common.ConfirmDiscardDialog
import com.aulafelis.app.ui.common.AulaFelisSnackbarHost
import com.aulafelis.app.ui.common.ObservarMensajeExito
import com.aulafelis.app.ui.common.ShimmerCardList
import com.aulafelis.app.ui.common.anclaInformativa

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConfiguracionCalificacionScreen(
    onBack: () -> Unit,
    viewModel: ConfiguracionCalificacionViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val niveles = ConfiguracionCalificacionViewModel.NIVELES
    val nivelIndex = niveles.indexOf(uiState.nivelSeleccionado).coerceAtLeast(0)
    val snackbarHostState = remember { SnackbarHostState() }
    var mostrarDescartarDialog by remember { mutableStateOf(false) }

    BackHandler(enabled = uiState.dialogAbierto) {
        mostrarDescartarDialog = true
    }

    if (mostrarDescartarDialog) {
        ConfirmDiscardDialog(
            onConfirm = { mostrarDescartarDialog = false; viewModel.cerrarDialog() },
            onDismiss = { mostrarDescartarDialog = false }
        )
    }

    ObservarMensajeExito(
        mensajeExito = uiState.mensajeExito,
        snackbarHostState = snackbarHostState,
        onLimpiar = viewModel::limpiarMensajeExito
    )

    Scaffold(
        snackbarHost = { AulaFelisSnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Config. Calificaciones") },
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
        RecargaDeslizando(refrescando = uiState.isLoading, onRefrescar = { viewModel.cargar() }, padding = padding) {
            Column(Modifier.fillMaxSize().padding(padding)) {
                AnioSelector(
                    anio = uiState.anioSeleccionado,
                    onCambiar = { viewModel.cambiarAnio(it) }
                )
    
                SecondaryTabRow(selectedTabIndex = nivelIndex) {
                    niveles.forEachIndexed { index, nivel ->
                        Tab(
                            selected = index == nivelIndex,
                            onClick = { viewModel.cambiarNivel(nivel) },
                            text = { Text(nivel) }
                        )
                    }
                }
    
                when {
                    uiState.isLoading -> ShimmerCardList()
                    uiState.error != null -> {
                        Column(
                            Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(uiState.error!!, color = MaterialTheme.colorScheme.error)
                            Spacer(Modifier.height(8.dp))
                            Button(onClick = { viewModel.cargar() }) { Text("Reintentar") }
                        }
                    }
                    else -> {
                        val config = uiState.configActual
                        if (config != null) {
                            ConfigDetalle(
                                config = config,
                                onEditar = { viewModel.abrirDialogEditar(config) }
                            )
                        } else {
                            EmptyState(
                                icon = Icons.Default.Settings,
                                mensaje = "No hay configuraciones",
                                accion = "Crear configuración",
                                onAccion = { viewModel.abrirDialogCrear() }
                            )
                        }
                    }
                }
            }
        }
    }

    if (uiState.dialogAbierto) {
        ConfigFormDialog(
            editando = uiState.editando,
            nivelInicial = uiState.nivelSeleccionado,
            guardando = uiState.guardando,
            error = uiState.errorGuardado,
            onCrear = { nivel, tipo, nota, literales ->
                viewModel.crear(nivel, tipo, nota, literales)
            },
            onActualizar = { id, tipo, nota, literales ->
                viewModel.actualizar(id, tipo, nota, literales)
            },
            onDismiss = { viewModel.cerrarDialog() }
        )
    }
}

@Composable
private fun ConfigDetalle(
    config: ConfiguracionCalificacionListDto,
    onEditar: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(Modifier.animateItem().fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            config.nivel,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(onClick = onEditar) {
                            Icon(Icons.Default.Edit, "Editar")
                        }
                    }
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                    InfoRow("Tipo", config.tipoCalificacion)
                    if (config.tipoCalificacion == "NUMERICO") {
                        InfoRow(
                            "Nota mín. aprobatoria", config.notaMinAprobatoria?.toString() ?: "—",
                            modifier = Modifier.anclaInformativa("config_calificaciones.nota_min_aprobatoria")
                        )
                    }
                    InfoRow("Año", config.anio.toString())
                }
            }
        }

        if (config.literales.isNotEmpty()) {
            item {
                Text(
                    "Escala de Literales",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 8.dp).anclaInformativa("config_calificaciones.escala_literales")
                )
            }
            itemsIndexed(
                config.literales.sortedBy { it.orden },
                key = { _, l -> l.id }
            ) { _, literal ->
                LiteralCard(literal, modifier = Modifier.animateItem())
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = MaterialTheme.colorScheme.outline)
        Text(value, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun LiteralCard(literal: ConfiguracionLiteralDto, modifier: Modifier = Modifier) {
    Card(
        modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (literal.esAprobatoria)
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
            else MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Row(
            Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                literal.letra,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = if (literal.esAprobatoria) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.width(48.dp)
            )
            Column(Modifier.weight(1f)) {
                Text(literal.descripcion, style = MaterialTheme.typography.bodyMedium)
                if (literal.notaMinima != null && literal.notaMaxima != null) {
                    Text(
                        "Rango: ${literal.notaMinima} – ${literal.notaMaxima}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            }
            if (literal.esAprobatoria) {
                AssistChip(
                    onClick = {},
                    label = { Text("Aprobatoria", style = MaterialTheme.typography.labelSmall) }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ConfigFormDialog(
    editando: ConfiguracionCalificacionListDto?,
    nivelInicial: String,
    guardando: Boolean,
    error: String?,
    onCrear: (String, String, Double?, List<CrearConfiguracionLiteralRequest>) -> Unit,
    onActualizar: (Int, String, Double?, List<CrearConfiguracionLiteralRequest>) -> Unit,
    onDismiss: () -> Unit
) {
    val esEdicion = editando != null
    var nivel by remember { mutableStateOf(editando?.nivel ?: nivelInicial) }
    var tipoCalificacion by remember { mutableStateOf(editando?.tipoCalificacion ?: "NUMERICO") }
    var notaMinAprobatoria by remember {
        mutableStateOf(editando?.notaMinAprobatoria?.toString() ?: "11")
    }
    var literales by remember {
        mutableStateOf(
            editando?.literales?.map { lit ->
                LiteralForm(lit.letra, lit.descripcion, lit.notaMinima?.toString() ?: "", lit.notaMaxima?.toString() ?: "", lit.orden, lit.esAprobatoria)
            } ?: defaultLiterales()
        )
    }

    var expandedNivel by remember { mutableStateOf(false) }
    var expandedTipo by remember { mutableStateOf(false) }

    val rangoError = remember(tipoCalificacion, literales) {
        ConfiguracionCalificacionViewModel.errorRangoLiterales(
            tipoCalificacion,
            literales.map {
                CrearConfiguracionLiteralRequest(
                    letra = it.letra,
                    descripcion = it.descripcion,
                    notaMinima = it.notaMinima.toDoubleOrNull(),
                    notaMaxima = it.notaMaxima.toDoubleOrNull(),
                    orden = it.orden,
                    esAprobatoria = it.esAprobatoria
                )
            }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (esEdicion) "Editar Configuración" else "Crear Configuración") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!esEdicion) {
                    ExposedDropdownMenuBox(expanded = expandedNivel, onExpandedChange = { expandedNivel = it }) {
                        OutlinedTextField(
                            value = nivel,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Nivel") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expandedNivel) },
                            modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = expandedNivel, onDismissRequest = { expandedNivel = false }) {
                            ConfiguracionCalificacionViewModel.NIVELES.forEach { n ->
                                DropdownMenuItem(
                                    text = { Text(n) },
                                    onClick = { nivel = n; expandedNivel = false }
                                )
                            }
                        }
                    }
                }

                ExposedDropdownMenuBox(expanded = expandedTipo, onExpandedChange = { expandedTipo = it }) {
                    OutlinedTextField(
                        value = if (tipoCalificacion == "NUMERICO") "Numérico" else "Literal",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Tipo de Calificación") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expandedTipo) },
                        modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = expandedTipo, onDismissRequest = { expandedTipo = false }) {
                        ConfiguracionCalificacionViewModel.TIPOS_CALIFICACION.forEach { tipo ->
                            DropdownMenuItem(
                                text = { Text(if (tipo == "NUMERICO") "Numérico" else "Literal") },
                                onClick = { tipoCalificacion = tipo; expandedTipo = false }
                            )
                        }
                    }
                }

                if (tipoCalificacion == "NUMERICO") {
                    OutlinedTextField(
                        value = notaMinAprobatoria,
                        onValueChange = { notaMinAprobatoria = it },
                        label = { Text("Nota mín. aprobatoria") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (tipoCalificacion == "LITERAL") {
                    Text("Escala de Literales", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)

                    literales.forEachIndexed { index, lit ->
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Literal ${index + 1}", fontWeight = FontWeight.Bold)
                                    if (literales.size > 1) {
                                        IconButton(onClick = {
                                            literales = literales.toMutableList().also { it.removeAt(index) }
                                        }) {
                                            Icon(Icons.Default.Delete, "Quitar", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = lit.letra,
                                        onValueChange = { v -> literales = literales.toMutableList().also { it[index] = it[index].copy(letra = v) } },
                                        label = { Text("Letra") },
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = lit.descripcion,
                                        onValueChange = { v -> literales = literales.toMutableList().also { it[index] = it[index].copy(descripcion = v) } },
                                        label = { Text("Descripción") },
                                        modifier = Modifier.weight(2f)
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = lit.notaMinima,
                                        onValueChange = { v -> literales = literales.toMutableList().also { it[index] = it[index].copy(notaMinima = v) } },
                                        label = { Text("Mín") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = lit.notaMaxima,
                                        onValueChange = { v -> literales = literales.toMutableList().also { it[index] = it[index].copy(notaMaxima = v) } },
                                        label = { Text("Máx") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(
                                        checked = lit.esAprobatoria,
                                        onCheckedChange = { v -> literales = literales.toMutableList().also { it[index] = it[index].copy(esAprobatoria = v) } }
                                    )
                                    Text("Es aprobatoria")
                                }
                            }
                        }
                    }

                    TextButton(onClick = {
                        literales = literales + LiteralForm("", "", "", "", literales.size + 1, false)
                    }) {
                        Icon(Icons.Default.Add, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Agregar literal")
                    }

                    rangoError?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }

                error?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val nota = notaMinAprobatoria.toDoubleOrNull()
                    val lits = if (tipoCalificacion == "LITERAL") {
                        literales.mapIndexed { i, l ->
                            CrearConfiguracionLiteralRequest(
                                letra = l.letra,
                                descripcion = l.descripcion,
                                notaMinima = l.notaMinima.toDoubleOrNull(),
                                notaMaxima = l.notaMaxima.toDoubleOrNull(),
                                orden = i + 1,
                                esAprobatoria = l.esAprobatoria
                            )
                        }
                    } else emptyList()

                    if (esEdicion) {
                        onActualizar(editando!!.id, tipoCalificacion, nota, lits)
                    } else {
                        onCrear(nivel, tipoCalificacion, nota, lits)
                    }
                },
                enabled = !guardando && rangoError == null
            ) {
                if (guardando) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                else Text(if (esEdicion) "Guardar" else "Crear")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

private data class LiteralForm(
    val letra: String,
    val descripcion: String,
    val notaMinima: String,
    val notaMaxima: String,
    val orden: Int,
    val esAprobatoria: Boolean
)

private fun defaultLiterales() = listOf(
    LiteralForm("AD", "Logro Destacado", "18", "20", 1, true),
    LiteralForm("A", "Logrado", "14", "17", 2, true),
    LiteralForm("B", "En Proceso", "11", "13", 3, false),
    LiteralForm("C", "En Inicio", "0", "10", 4, false)
)
