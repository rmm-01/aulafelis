package com.aulafelis.app.ui.asistencia

import com.aulafelis.app.ui.common.RecargaDeslizando
import com.aulafelis.app.data.network.dto.asistencia.SolicitudJustificacionAsistenciaDto
import com.aulafelis.app.ui.common.AulaFelisSnackbarHost
import com.aulafelis.app.ui.common.ObservarError
import com.aulafelis.app.ui.common.ObservarMensajeExito
import com.aulafelis.app.ui.common.ShimmerCardList
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.koin.compose.viewmodel.koinViewModel

private val ESTADOS_FILTRO = listOf("PENDIENTE" to "Pendiente", "APROBADA" to "Aprobada", "RECHAZADA" to "Rechazada", null to "Todos")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JustificacionAsistenciaBandejaScreen(
    onBack: () -> Unit,
    viewModel: JustificacionAsistenciaBandejaViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var solicitudARechazar by remember { mutableStateOf<SolicitudJustificacionAsistenciaDto?>(null) }
    var motivoRechazo by remember { mutableStateOf("") }

    ObservarMensajeExito(state.mensajeExito, snackbarHostState) { viewModel.limpiarMensajes() }
    ObservarError(state.errorResolucion, snackbarHostState) { viewModel.limpiarMensajes() }

    solicitudARechazar?.let { solicitud ->
        AlertDialog(
            onDismissRequest = { solicitudARechazar = null; motivoRechazo = "" },
            title = { Text("Rechazar solicitud") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Indica el motivo del rechazo para ${solicitud.estudianteNombre}.")
                    OutlinedTextField(
                        value = motivoRechazo,
                        onValueChange = { if (it.length <= 500) motivoRechazo = it },
                        label = { Text("Motivo") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.rechazar(solicitud, motivoRechazo.trim()) {
                            solicitudARechazar = null
                            motivoRechazo = ""
                        }
                    },
                    enabled = motivoRechazo.isNotBlank() && state.resolviendoId != solicitud.id
                ) { Text("Rechazar") }
            },
            dismissButton = {
                TextButton(onClick = { solicitudARechazar = null; motivoRechazo = "" }) { Text("Cancelar") }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Justificación de Inasistencia") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        snackbarHost = { AulaFelisSnackbarHost(snackbarHostState) }
    ) { padding ->
        RecargaDeslizando(refrescando = state.isLoading, onRefrescar = { viewModel.cargarBandeja() }, padding = padding) {
            Column(Modifier.fillMaxSize().padding(padding)) {
                FiltroEstadoRow(state.filtroEstado, viewModel::cambiarFiltro)
    
                val solicitudesFiltradas = state.solicitudes.filter { state.filtroEstado == null || it.estado == state.filtroEstado }
    
                when {
                    state.isLoading -> ShimmerCardList()
                    state.error != null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(state.error ?: "Error al cargar la bandeja", color = MaterialTheme.colorScheme.error)
                            TextButton(onClick = viewModel::cargarBandeja) { Text("Reintentar") }
                        }
                    }
                    solicitudesFiltradas.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("No hay solicitudes en este estado", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    else -> LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(solicitudesFiltradas, key = { it.id }) { solicitud ->
                            SolicitudCard(
                                solicitud = solicitud,
                                resolviendo = state.resolviendoId == solicitud.id,
                                onAprobar = { viewModel.aprobar(solicitud) },
                                onRechazar = { solicitudARechazar = solicitud; motivoRechazo = "" }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FiltroEstadoRow(filtroActual: String?, onFiltroChange: (String?) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ESTADOS_FILTRO.forEach { (valor, etiqueta) ->
            FilterChip(
                selected = filtroActual == valor,
                onClick = { onFiltroChange(valor) },
                label = { Text(etiqueta) }
            )
        }
    }
}

@Composable
private fun SolicitudCard(
    solicitud: SolicitudJustificacionAsistenciaDto,
    resolviendo: Boolean,
    onAprobar: () -> Unit,
    onRechazar: () -> Unit
) {
    val estadoColor = when (solicitud.estado) {
        "APROBADA" -> MaterialTheme.colorScheme.tertiary
        "RECHAZADA" -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.primary
    }
    val estadoTexto = when (solicitud.estado) {
        "APROBADA" -> "Aprobada"
        "RECHAZADA" -> "Rechazada"
        else -> "Pendiente"
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(solicitud.estudianteNombre, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Surface(shape = MaterialTheme.shapes.medium, color = estadoColor.copy(alpha = 0.15f)) {
                    Text(
                        estadoTexto,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = estadoColor
                    )
                }
            }
            Text("${solicitud.cursoNombre} · ${solicitud.salonDescripcion}", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Falta del ${formatearFecha(solicitud.fecha)}", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (!solicitud.comentario.isNullOrBlank()) {
                Text("Comentario: ${solicitud.comentario}", fontSize = 13.sp)
            }
            if (!solicitud.documentoNombre.isNullOrBlank()) {
                Text("Documento: ${solicitud.documentoNombre}", fontSize = 13.sp)
            }
            if (solicitud.estado == "RECHAZADA" && !solicitud.motivoRechazo.isNullOrBlank()) {
                Text("Motivo de rechazo: ${solicitud.motivoRechazo}", fontSize = 13.sp, color = MaterialTheme.colorScheme.error)
            }

            if (solicitud.estado == "PENDIENTE") {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    if (resolviendo) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                    } else {
                        TextButton(onClick = onRechazar) {
                            Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Rechazar")
                        }
                        Button(onClick = onAprobar) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Aprobar")
                        }
                    }
                }
            }
        }
    }
}

private fun formatearFecha(fecha: String): String = try {
    val parts = fecha.take(10).split("-")
    if (parts.size == 3) "${parts[2]}/${parts[1]}/${parts[0]}" else fecha
} catch (_: Exception) { fecha }
