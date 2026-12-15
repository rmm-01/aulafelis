package com.aulafelis.app.ui.profesor

import com.aulafelis.app.ui.common.RecargaDeslizando
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.koin.compose.viewmodel.koinViewModel
import com.aulafelis.app.ui.common.ShimmerCardList
import com.aulafelis.app.data.network.dto.profesor.ProfesorEstudianteDetalleDto
import com.aulafelis.app.data.network.dto.profesor.ProfesorEstudianteSalonDto
import com.aulafelis.app.data.network.dto.profesor.ProfesorSalonConEstudiantesDto

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MisEstudiantesScreen(
    onBack: () -> Unit,
    viewModel: MisEstudiantesViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Mis Estudiantes") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    ) { padding ->
        RecargaDeslizando(refrescando = state.isLoading, onRefrescar = { viewModel.recargar() }, padding = padding) {
            Box(Modifier.fillMaxSize().padding(padding)) {
                when {
                    state.isLoading -> ShimmerCardList()
                    state.error != null -> Column(
                        Modifier.align(Alignment.Center).padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(state.error!!, color = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = { viewModel.recargar() }) { Text("Reintentar") }
                    }
                    else -> {
                        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            item {
                                Text("${state.totalEstudiantes} estudiantes en ${state.salones.size} salones",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            items(state.salones, key = { it.salonId }) { salon ->
                                SalonEstudiantesCard(salon, onVerDetalle = { viewModel.verDetalle(it) }, modifier = Modifier.animateItem())
                            }
                        }
                    }
                }
            }
        }
    }

    state.estudianteDetalle?.let { detalle ->
        DialogEstudianteDetalle(
            detalle = detalle,
            cargando = state.cargandoDetalle,
            onDismiss = { viewModel.cerrarDetalle() }
        )
    }
}

@Composable
private fun SalonEstudiantesCard(
    salon: ProfesorSalonConEstudiantesDto,
    onVerDetalle: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    ElevatedCard(modifier.fillMaxWidth()) {
        Column {
            ListItem(
                headlineContent = {
                    Text(salon.nombreSalon.ifBlank { "${salon.grado} ${salon.seccion}" }, fontWeight = FontWeight.Bold)
                },
                supportingContent = {
                    Text("${salon.cantidadEstudiantes} estudiantes" + if (salon.esTutor) " • Tutor" else "")
                },
                leadingContent = {
                    Icon(Icons.Default.School, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                },
                trailingContent = {
                    IconButton(onClick = { expanded = !expanded }) {
                        Icon(
                            if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = null
                        )
                    }
                },
                modifier = Modifier.clickable { expanded = !expanded }
            )

            AnimatedVisibility(visible = expanded) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    if (salon.estudiantes.isEmpty()) {
                        Text("Sin estudiantes asignados",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        salon.estudiantes.forEach { est ->
                            EstudianteItem(est, onVerDetalle = { onVerDetalle(est.estudianteId) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EstudianteItem(
    estudiante: ProfesorEstudianteSalonDto,
    onVerDetalle: () -> Unit
) {
    ListItem(
        headlineContent = { Text(estudiante.nombreCompleto) },
        supportingContent = { Text("DNI: ${estudiante.dni}") },
        leadingContent = { Icon(Icons.Default.Person, contentDescription = null) },
        trailingContent = {
            IconButton(onClick = onVerDetalle) {
                Icon(Icons.Default.Info, contentDescription = "Ver detalle")
            }
        }
    )
}

@Composable
private fun DialogEstudianteDetalle(
    detalle: ProfesorEstudianteDetalleDto,
    cargando: Boolean,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar") }
        },
        title = { Text(detalle.nombreCompleto) },
        text = {
            if (cargando) {
                CircularProgressIndicator()
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    DetalleRow("DNI", detalle.dni)
                    DetalleRow("Nombres", detalle.nombres)
                    DetalleRow("Apellidos", detalle.apellidos)
                    detalle.grado?.let { DetalleRow("Grado", it) }
                    detalle.seccion?.let { DetalleRow("Sección", it) }
                    detalle.sedeNombre?.let { DetalleRow("Sede", it) }
                    detalle.fechaNacimiento?.let { DetalleRow("Nacimiento", it.take(10)) }

                    detalle.nombreApoderado?.let { nombreApoderado ->
                        HorizontalDivider(Modifier.padding(vertical = 8.dp))
                        Text("Apoderado", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        DetalleRow("Nombre", nombreApoderado)
                        detalle.telefonoApoderado?.let { DetalleRow("Teléfono", it) }
                        detalle.correoApoderado?.let { DetalleRow("Correo", it) }
                    }
                }
            }
        }
    )
}

@Composable
private fun DetalleRow(label: String, value: String) {
    Row {
        Text("$label: ", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}
