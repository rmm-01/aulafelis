package com.aulafelis.app.ui.cierre

import kotlinx.datetime.number
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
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
import org.koin.compose.viewmodel.koinViewModel
import com.aulafelis.app.core.util.DateFormatters
import com.aulafelis.app.data.network.dto.asistencia.CierreMensualListaDto
import com.aulafelis.app.ui.common.AnioSelector
import com.aulafelis.app.ui.common.animateItemEntry
import com.aulafelis.app.ui.common.AulaFelisSnackbarHost
import com.aulafelis.app.ui.common.ShimmerCardList
import com.aulafelis.app.ui.common.anclaInformativa
import kotlinx.datetime.LocalDate
import kotlin.time.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

private val MESES = listOf(
    "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
    "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CierreAsistenciaScreen(
    onBack: () -> Unit,
    viewModel: CierreAsistenciaViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    var showCierreDialog by remember { mutableStateOf(false) }
    var showRevertirDialog by remember { mutableStateOf<CierreMensualListaDto?>(null) }
    var showRegistroDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.mensajeExito, state.mensajeRegistro) {
        val msg = state.mensajeExito ?: state.mensajeRegistro
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.limpiarMensajes()
        }
    }

    Scaffold(
        snackbarHost = { AulaFelisSnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Cierre de Asistencia") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver")
                    }
                },
                actions = {
                    IconButton(onClick = { showRegistroDialog = true }, modifier = Modifier.anclaInformativa("cierre.registro_manual")) {
                        Icon(Icons.Default.PersonAdd, "Registro manual")
                    }
                    IconButton(onClick = { showCierreDialog = true }, modifier = Modifier.anclaInformativa("cierre.cerrar_mes")) {
                        Icon(Icons.Default.Lock, "Cerrar mes")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
            )
        }
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = state.isLoading && state.cierres.isNotEmpty(),
            onRefresh = { viewModel.cargarCierres() },
            modifier = Modifier.fillMaxSize().padding(padding)
        ) {
            Column(Modifier.fillMaxSize()) {
                // Selector de año
                AnioSelector(
                    anio = state.anioSeleccionado,
                    onCambiar = { viewModel.cambiarAnio(it) }
                )

                when {
                    state.isLoading && state.cierres.isEmpty() -> ShimmerCardList()
                    state.error != null -> {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.ErrorOutline, null, tint = MaterialTheme.colorScheme.error)
                                Spacer(Modifier.height(8.dp))
                                Text(state.error ?: "", color = MaterialTheme.colorScheme.error)
                                Spacer(Modifier.height(8.dp))
                                TextButton(onClick = { viewModel.cargarCierres() }) { Text("Reintentar") }
                            }
                        }
                    }
                    state.cierres.isEmpty() -> {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("No hay cierres para ${state.anioSeleccionado}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    else -> {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            itemsIndexed(state.cierres, key = { _, c -> c.cierreId }) { index, cierre ->
                                Column(Modifier.animateItemEntry(index).animateItem()) {
                                    CierreCard(
                                        cierre = cierre,
                                        onRevertir = { showRevertirDialog = cierre }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCierreDialog) {
        CrearCierreDialog(
            guardando = state.guardando,
            error = state.errorGuardado,
            mesesCerrados = state.cierres.filter { it.activo }.map { it.mes }.toSet(),
            onConfirmar = { mes, obs -> viewModel.crearCierre(mes, obs) },
            onDismiss = { showCierreDialog = false; viewModel.limpiarMensajes() }
        )
    }

    showRevertirDialog?.let { cierre ->
        RevertirCierreDialog(
            cierre = cierre,
            guardando = state.guardando,
            error = state.errorGuardado,
            onConfirmar = { obs -> viewModel.revertirCierre(cierre.cierreId, obs, cierre.rowVersion) },
            onDismiss = { showRevertirDialog = null; viewModel.limpiarMensajes() }
        )
    }

    if (showRegistroDialog) {
        RegistroManualDialog(
            registrando = state.registrando,
            error = state.errorRegistro,
            onConfirmar = { dni, fecha -> viewModel.registrarManual(dni, fecha) },
            onDismiss = { showRegistroDialog = false; viewModel.limpiarMensajes() }
        )
    }
}

@Composable
private fun CierreCard(cierre: CierreMensualListaDto, onRevertir: () -> Unit) {
    val mesNombre = MESES.getOrElse(cierre.mes - 1) { "Mes ${cierre.mes}" }
    val fechaFormatted = DateFormatters.aDisplay(cierre.fechaCierre)

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (cierre.activo) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        "$mesNombre ${cierre.anio}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        cierre.sede,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                AssistChip(
                    onClick = {},
                    label = { Text(if (cierre.activo) "Cerrado" else "Revertido") },
                    leadingIcon = {
                        Icon(
                            if (cierre.activo) Icons.Default.Lock else Icons.Default.LockOpen,
                            null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier.anclaInformativa("cierre.estado")
                )
            }
            Spacer(Modifier.height(8.dp))
            Text("Cerrado por: ${cierre.usuarioCierre}", style = MaterialTheme.typography.bodySmall)
            Text("Fecha: $fechaFormatted", style = MaterialTheme.typography.bodySmall)
            if (!cierre.observacion.isNullOrBlank()) {
                Text("Obs: ${cierre.observacion}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (cierre.activo) {
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onRevertir,
                    modifier = Modifier.align(Alignment.End).anclaInformativa("cierre.revertir"),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Icon(Icons.Default.Replay, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Revertir")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CrearCierreDialog(
    guardando: Boolean,
    error: String?,
    mesesCerrados: Set<Int>,
    onConfirmar: (Int, String?) -> Unit,
    onDismiss: () -> Unit
) {
    var mesSeleccionado by remember { mutableIntStateOf(DateFormatters.hoyLocal().month.number) }
    var observacion by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = { if (!guardando) onDismiss() },
        title = { Text("Cerrar mes") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Selecciona el mes a cerrar:", style = MaterialTheme.typography.bodyMedium)
                var expanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
                    OutlinedTextField(
                        value = MESES.getOrElse(mesSeleccionado - 1) { "" },
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Mes") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                        modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        MESES.forEachIndexed { i, nombre ->
                            val cerrado = (i + 1) in mesesCerrados
                            DropdownMenuItem(
                                text = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(nombre)
                                        if (cerrado) {
                                            Spacer(Modifier.width(8.dp))
                                            Icon(Icons.Default.Lock, null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.outline)
                                        }
                                    }
                                },
                                onClick = { mesSeleccionado = i + 1; expanded = false },
                                enabled = !cerrado
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = observacion,
                    onValueChange = { observacion = it },
                    label = { Text("Observación (opcional)") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3
                )
                if (error != null) {
                    Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmar(mesSeleccionado, observacion) },
                enabled = !guardando && mesSeleccionado !in mesesCerrados
            ) {
                if (guardando) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                else Text("Cerrar mes")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !guardando) { Text("Cancelar") }
        }
    )
}

@Composable
private fun RevertirCierreDialog(
    cierre: CierreMensualListaDto,
    guardando: Boolean,
    error: String?,
    onConfirmar: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var observacion by remember { mutableStateOf("") }
    val mesNombre = MESES.getOrElse(cierre.mes - 1) { "Mes ${cierre.mes}" }

    AlertDialog(
        onDismissRequest = { if (!guardando) onDismiss() },
        icon = { Icon(Icons.Default.Warning, null, tint = MaterialTheme.colorScheme.error) },
        title = { Text("Revertir cierre") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("¿Revertir el cierre de $mesNombre ${cierre.anio}?")
                Text("Esta acción reabrirá la asistencia del mes para edición.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(
                    value = observacion,
                    onValueChange = { observacion = it },
                    label = { Text("Motivo (mínimo 10 caracteres)") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3,
                    supportingText = { Text("${observacion.length}/500") }
                )
                if (error != null) {
                    Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmar(observacion) },
                enabled = !guardando && observacion.length >= 10,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) {
                if (guardando) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onError)
                else Text("Revertir")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !guardando) { Text("Cancelar") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RegistroManualDialog(
    registrando: Boolean,
    error: String?,
    onConfirmar: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var dni by remember { mutableStateOf("") }
    var fecha by remember { mutableStateOf(DateFormatters.hoy()) }
    var showDatePicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!registrando) onDismiss() },
        title = { Text("Registro manual") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Registrar asistencia manualmente para un estudiante o personal.", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = dni,
                    onValueChange = { if (it.length <= 8 && it.all { c -> c.isDigit() }) dni = it },
                    label = { Text("DNI (8 dígitos)") },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                OutlinedTextField(
                    value = fecha,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Fecha") },
                    modifier = Modifier.fillMaxWidth(),
                    trailingIcon = {
                        IconButton(onClick = { showDatePicker = true }) {
                            Icon(Icons.Default.CalendarMonth, "Seleccionar fecha")
                        }
                    }
                )
                if (error != null) {
                    Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmar(dni.padStart(8, '0'), "${fecha}T${DateFormatters.ahoraDateTime().substringAfter('T')}") },
                enabled = !registrando && dni.length == 8
            ) {
                if (registrando) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                else Text("Registrar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !registrando) { Text("Cancelar") }
        }
    )

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = LocalDate.parse(fecha).toEpochDays() * 86400000L
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        // El DatePicker de Material3 entrega el dia elegido como medianoche UTC,
                        // asi que la conversion tiene que leerse en UTC y no en la zona local.
                        fecha = Instant.fromEpochMilliseconds(millis)
                            .toLocalDateTime(TimeZone.UTC).date.toString()
                    }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancelar") } }
        ) { DatePicker(state = datePickerState) }
    }
}
