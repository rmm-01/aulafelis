package com.aulafelis.app.ui.cursos

import com.aulafelis.app.ui.common.RecargaDeslizando
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.koin.compose.viewmodel.koinViewModel
import com.aulafelis.app.data.network.dto.profesorcurso.ProfesorCursoListaDto
import com.aulafelis.app.ui.common.AulaFelisSnackbarHost
import com.aulafelis.app.ui.common.ObservarError
import com.aulafelis.app.ui.common.ObservarMensajeExito
import com.aulafelis.app.ui.common.ShimmerCardList
import com.aulafelis.app.ui.common.anclaInformativa

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfesorCursoScreen(
    onBack: () -> Unit,
    viewModel: ProfesorCursoViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var confirmarDesasignar by remember { mutableStateOf<ProfesorCursoListaDto?>(null) }

    ObservarMensajeExito(uiState.mensajeExito, snackbarHostState) { viewModel.limpiarMensajeExito() }
    // desasignar se confirma desde un AlertDialog que se cierra al instante —
    // sin esto, un error ahí quedaba silencioso (sin diálogo abierto para mostrarlo inline)
    ObservarError(
        if (!uiState.dialogAbierto) uiState.errorGuardado else null,
        snackbarHostState
    ) { viewModel.limpiarErrorGuardado() }

    Scaffold(
        snackbarHost = { AulaFelisSnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Cursos del Profesor") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.abrirDialogAsignar() }, modifier = Modifier.anclaInformativa("profesor_curso.asignar")) {
                        Icon(Icons.Default.Add, "Asignar cursos")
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
                            Icon(Icons.AutoMirrored.Filled.MenuBook, null, Modifier.size(64.dp), tint = MaterialTheme.colorScheme.outline)
                            Spacer(Modifier.height(8.dp))
                            Text("Sin cursos asignados", style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                    else -> {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(uiState.asignaciones, key = { it.id }) { asignacion ->
                                AsignacionCursoCard(
                                    asignacion = asignacion,
                                    eliminando = uiState.operandoId == asignacion.id,
                                    onEliminar = { confirmarDesasignar = asignacion },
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
        AsignarCursosDialog(
            cursosDisponibles = uiState.cursosDisponibles,
            seleccionados = uiState.seleccionados,
            guardando = uiState.guardando,
            error = uiState.errorGuardado,
            onToggle = { viewModel.toggleCurso(it) },
            onConfirmar = { viewModel.asignarSeleccionados() },
            onDismiss = { viewModel.cerrarDialog() }
        )
    }

    confirmarDesasignar?.let { asig ->
        AlertDialog(
            onDismissRequest = { confirmarDesasignar = null },
            title = { Text("Quitar curso") },
            text = { Text("¿Quitar ${asig.cursoNombre ?: "este curso"} del profesor?") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.desasignar(asig.id)
                    confirmarDesasignar = null
                }) { Text("Quitar", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmarDesasignar = null }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun AsignacionCursoCard(
    asignacion: ProfesorCursoListaDto,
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
                    asignacion.cursoNombre ?: "Curso ${asignacion.cursoId}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Año ${asignacion.anio}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline
                )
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

@Composable
private fun AsignarCursosDialog(
    cursosDisponibles: List<CursoDisponible>,
    seleccionados: Set<Int>,
    guardando: Boolean,
    error: String?,
    onToggle: (Int) -> Unit,
    onConfirmar: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Asignar Cursos") },
        text = {
            Column {
                if (cursosDisponibles.isEmpty()) {
                    Text("No hay cursos disponibles", color = MaterialTheme.colorScheme.outline)
                } else {
                    Text(
                        "${seleccionados.size} seleccionado(s)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(8.dp))
                    LazyColumn(Modifier.heightIn(max = 300.dp)) {
                        items(cursosDisponibles, key = { it.cursoId }) { curso ->
                            Row(
                                Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = curso.cursoId in seleccionados,
                                    onCheckedChange = { onToggle(curso.cursoId) }
                                )
                                Text(curso.nombre)
                            }
                        }
                    }
                }
                error?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirmar,
                enabled = seleccionados.isNotEmpty() && !guardando
            ) {
                if (guardando) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                else Text("Asignar")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}
