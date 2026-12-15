package com.aulafelis.app.ui.salones

import com.aulafelis.app.ui.common.RecargaDeslizando
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.koin.compose.viewmodel.koinViewModel
import com.aulafelis.app.data.network.dto.salones.ProfesorSalonDetalleDto
import com.aulafelis.app.data.network.dto.salones.SalonListDto
import com.aulafelis.app.ui.common.AulaFelisSnackbarHost
import com.aulafelis.app.ui.common.ObservarError
import com.aulafelis.app.ui.common.ObservarMensajeExito
import com.aulafelis.app.ui.common.ShimmerCardList
import com.aulafelis.app.ui.common.anclaInformativa

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfesorSalonScreen(
    onBack: () -> Unit,
    viewModel: ProfesorSalonViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var salonSeleccionado by remember { mutableStateOf<SalonListDto?>(null) }
    var esTutor by remember { mutableStateOf(false) }
    var confirmarEliminar by remember { mutableStateOf<ProfesorSalonDetalleDto?>(null) }

    ObservarMensajeExito(uiState.mensajeExito, snackbarHostState) { viewModel.limpiarMensajeExito() }
    // eliminar se confirma desde un AlertDialog que se cierra al instante —
    // sin esto, un error ahí quedaba silencioso (sin diálogo abierto para mostrarlo inline)
    ObservarError(
        if (!uiState.dialogAbierto) uiState.errorGuardado else null,
        snackbarHostState
    ) { viewModel.limpiarErrorGuardado() }

    Scaffold(
        snackbarHost = { AulaFelisSnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Salones del Profesor") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.abrirDialogAsignar() }) {
                        Icon(Icons.Default.Add, "Asignar salón")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
            )
        }
    ) { padding ->
        RecargaDeslizando(refrescando = uiState.isLoading, onRefrescar = { viewModel.cargar() }, padding = padding) {
            Box(Modifier.fillMaxSize().padding(padding)) {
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
                    uiState.asignaciones.isEmpty() -> {
                        Column(
                            Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(Icons.Default.School, null, Modifier.size(64.dp), tint = MaterialTheme.colorScheme.outline)
                            Spacer(Modifier.height(8.dp))
                            Text("Sin salones asignados", style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                    else -> {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(uiState.asignaciones, key = { it.id }) { asignacion ->
                                AsignacionSalonCard(
                                    asignacion = asignacion,
                                    eliminando = uiState.operandoId == asignacion.id,
                                    onEliminar = { confirmarEliminar = asignacion },
                                    modifier = Modifier.animateItem()
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (uiState.dialogAbierto) {
        AsignarSalonDialog(
            salones = uiState.salonesDisponibles,
            salonSeleccionado = salonSeleccionado,
            esTutor = esTutor,
            guardando = uiState.guardando,
            error = uiState.errorGuardado,
            onSalonChange = { salonSeleccionado = it },
            onTutorChange = { esTutor = it },
            onConfirmar = {
                salonSeleccionado?.let { viewModel.asignar(it.salonId, esTutor) }
            },
            onDismiss = {
                viewModel.cerrarDialog()
                salonSeleccionado = null
                esTutor = false
            }
        )
    }

    confirmarEliminar?.let { asig ->
        AlertDialog(
            onDismissRequest = { confirmarEliminar = null },
            title = { Text("Quitar salón") },
            text = { Text("¿Quitar la asignación del salón ${asig.salonNombre}?") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.eliminar(asig.profesorId)
                    confirmarEliminar = null
                }) { Text("Quitar", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmarEliminar = null }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun AsignacionSalonCard(
    asignacion: ProfesorSalonDetalleDto,
    eliminando: Boolean,
    onEliminar: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    asignacion.salonNombre ?: "Salón ${asignacion.salonId}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                if (asignacion.esTutor) {
                    Text(
                        "Tutor",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.anclaInformativa("profesor_salon.tutor")
                    )
                }
            }
            if (eliminando) {
                CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
            } else {
                IconButton(onClick = onEliminar) {
                    Icon(Icons.Default.Delete, "Quitar", tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AsignarSalonDialog(
    salones: List<SalonListDto>,
    salonSeleccionado: SalonListDto?,
    esTutor: Boolean,
    guardando: Boolean,
    error: String?,
    onSalonChange: (SalonListDto) -> Unit,
    onTutorChange: (Boolean) -> Unit,
    onConfirmar: () -> Unit,
    onDismiss: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Asignar Salón") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
                    OutlinedTextField(
                        value = salonSeleccionado?.nombreSalon ?: "",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Salón") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                        modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        salones.forEach { salon ->
                            DropdownMenuItem(
                                text = { Text(salon.nombreSalon) },
                                onClick = {
                                    onSalonChange(salon)
                                    expanded = false
                                }
                            )
                        }
                        if (salones.isEmpty()) {
                            DropdownMenuItem(
                                text = { Text("No hay salones disponibles", color = MaterialTheme.colorScheme.outline) },
                                onClick = { expanded = false }
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = esTutor, onCheckedChange = onTutorChange)
                    Text("Es tutor del salón")
                }

                error?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirmar,
                enabled = salonSeleccionado != null && !guardando
            ) {
                if (guardando) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                else Text("Asignar")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}
