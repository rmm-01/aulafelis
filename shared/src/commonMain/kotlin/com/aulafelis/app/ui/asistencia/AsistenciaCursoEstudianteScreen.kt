package com.aulafelis.app.ui.asistencia

import com.aulafelis.app.core.archivos.ArchivoElegido
import com.aulafelis.app.core.archivos.ArchivoRef
import com.aulafelis.app.core.archivos.LocalSelectorArchivos
import com.aulafelis.app.ui.theme.AulaFelisStatusAmber
import com.aulafelis.app.ui.theme.AulaFelisStatusGreen
import com.aulafelis.app.ui.theme.AulaFelisStatusRed
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.koin.compose.viewmodel.koinViewModel
import com.aulafelis.app.ui.common.AulaFelisSnackbarHost
import com.aulafelis.app.ui.common.ShimmerCardList
import com.aulafelis.app.ui.common.anclaInformativa
import com.aulafelis.app.data.network.dto.asistencia.MiAsistenciaCursoItemDto
import com.aulafelis.app.data.network.dto.asistencia.MiAsistenciaCursoResumenDto
import com.aulafelis.app.data.network.dto.asistencia.SolicitudJustificacionAsistenciaDto
import com.aulafelis.app.data.network.dto.horario.EstudianteHorarioItemDto

private val ColorPresente = AulaFelisStatusGreen
private val ColorTarde = AulaFelisStatusAmber
private val ColorFalta = AulaFelisStatusRed

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AsistenciaCursoEstudianteScreen(
    onBack: () -> Unit,
    viewModel: AsistenciaCursoEstudianteViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var justificarContext by remember { mutableStateOf<MiAsistenciaCursoItemDto?>(null) }

    LaunchedEffect(state.error) {
        state.error?.let {
            snackbarHostState.showSnackbar(it, duration = SnackbarDuration.Short)
            viewModel.limpiarError()
        }
    }

    LaunchedEffect(state.errorJustificacion) {
        state.errorJustificacion?.let {
            snackbarHostState.showSnackbar(it, duration = SnackbarDuration.Long)
            viewModel.limpiarErrorJustificacion()
        }
    }

    val solicitudesPorAsistencia = remember(state.solicitudes) {
        val mapa = mutableMapOf<Int, SolicitudJustificacionAsistenciaDto>()
        for (s in state.solicitudes) {
            val vigente = mapa[s.asistenciaCursoId]
            if (vigente == null || s.fechaSolicitud > vigente.fechaSolicitud) mapa[s.asistenciaCursoId] = s
        }
        mapa
    }

    justificarContext?.let { item ->
        JustificarInasistenciaDialog(
            item = item,
            solicitud = solicitudesPorAsistencia[item.asistenciaCursoId],
            guardando = state.guardandoJustificacion,
            onDismiss = { justificarContext = null },
            onEnviar = { comentario, documento ->
                viewModel.justificar(item.asistenciaCursoId, comentario, documento) {
                    justificarContext = null
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Asistencia por Curso") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
            )
        },
        snackbarHost = { AulaFelisSnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            // Selector de curso
            CursoSelector(
                horarios = state.horarios,
                seleccionado = state.horarioSeleccionado,
                onSeleccionar = viewModel::seleccionarHorario
            )

            when {
                state.isLoading -> ShimmerCardList()
                state.horarioSeleccionado == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Selecciona un curso para ver tu asistencia", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                state.resumenLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                state.resumen != null -> ResumenView(
                    resumen = state.resumen!!,
                    solicitudesPorAsistencia = solicitudesPorAsistencia,
                    onJustificar = { justificarContext = it }
                )
                else -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Sin datos de asistencia", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun CursoSelector(
    horarios: List<EstudianteHorarioItemDto>,
    seleccionado: EstudianteHorarioItemDto?,
    onSeleccionar: (EstudianteHorarioItemDto) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val label = seleccionado?.let { "${it.cursoNombre} - ${it.salonDescripcion}" } ?: "Seleccionar curso"

    Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        OutlinedCard(
            modifier = Modifier.fillMaxWidth().clickable { expanded = true }
        ) {
            Text(
                text = label,
                modifier = Modifier.padding(16.dp),
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            horarios.forEach { horario ->
                DropdownMenuItem(
                    text = { Text("${horario.cursoNombre} - ${horario.salonDescripcion}") },
                    onClick = {
                        onSeleccionar(horario)
                        expanded = false
                    }
                )
            }
            if (horarios.isEmpty()) {
                DropdownMenuItem(
                    text = { Text("No hay cursos inscritos", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                    onClick = { expanded = false }
                )
            }
        }
    }
}

@Composable
private fun ResumenView(
    resumen: MiAsistenciaCursoResumenDto,
    solicitudesPorAsistencia: Map<Int, SolicitudJustificacionAsistenciaDto>,
    onJustificar: (MiAsistenciaCursoItemDto) -> Unit
) {
    val porcentaje = porcentajeAsistencia(resumen.totalPresente, resumen.totalTarde, resumen.totalClases)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Stats cards
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatCard("Presente", resumen.totalPresente, ColorPresente, Modifier.weight(1f))
                StatCard("Tarde", resumen.totalTarde, ColorTarde, Modifier.weight(1f))
                StatCard("Faltó", resumen.totalFalto, ColorFalta, Modifier.weight(1f))
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val porcentajeColor = when {
                    porcentaje == null -> MaterialTheme.colorScheme.onSurfaceVariant
                    porcentaje >= 80 -> ColorPresente
                    porcentaje >= 60 -> ColorTarde
                    else -> ColorFalta
                }
                StatCard("Total", resumen.totalClases, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                StatCard("Asistencia", null, porcentajeColor, Modifier.weight(1f).anclaInformativa("asistencia_curso_est.porcentaje"), porcentaje?.let { "$it%" } ?: "Sin registros")
            }
        }

        if (porcentaje != null) {
            item {
                Text(
                    "Las tardanzas cuentan como asistencia.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth().background(
                    MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp)
                ).padding(vertical = 8.dp, horizontal = 12.dp)
            ) {
                Text("Fecha", Modifier.weight(0.9f), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text("Estado", Modifier.weight(0.6f), fontWeight = FontWeight.Bold, fontSize = 13.sp, textAlign = TextAlign.Center)
                Text("Justificación", Modifier.weight(1.5f), fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }

        // Detail rows
        items(resumen.detalle, key = { it.asistenciaCursoId }) { item ->
            Column(Modifier.animateItem()) {
                DetalleRow(
                    item = item,
                    solicitud = solicitudesPorAsistencia[item.asistenciaCursoId],
                    onJustificar = { onJustificar(item) }
                )
            }
        }

        if (resumen.detalle.isEmpty()) {
            item {
                Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text("Sin registros de asistencia", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun StatCard(label: String, value: Int?, color: Color, modifier: Modifier, textOverride: String? = null) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.1f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                textOverride ?: "$value",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = color
            )
            Text(label, fontSize = 11.sp, color = color.copy(alpha = 0.8f))
        }
    }
}

@Composable
private fun DetalleRow(
    item: MiAsistenciaCursoItemDto,
    solicitud: SolicitudJustificacionAsistenciaDto?,
    onJustificar: () -> Unit
) {
    val estadoColor = when (item.estado) {
        "P" -> ColorPresente
        "T" -> ColorTarde
        "F" -> ColorFalta
        else -> MaterialTheme.colorScheme.outline
    }
    val estadoTexto = when (item.estado) {
        "P" -> "Presente"
        "T" -> "Tarde"
        "F" -> "Faltó"
        else -> item.estado
    }

    val fechaFormateada = try {
        val parts = item.fecha.take(10).split("-")
        if (parts.size == 3) "${parts[2]}/${parts[1]}/${parts[0]}" else item.fecha
    } catch (_: Exception) { item.fecha }

    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp, horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(fechaFormateada, Modifier.weight(0.9f), fontSize = 13.sp)
        Surface(
            modifier = Modifier.weight(0.6f),
            shape = MaterialTheme.shapes.medium,
            color = estadoColor.copy(alpha = 0.15f)
        ) {
            Text(
                estadoTexto,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = estadoColor,
                textAlign = TextAlign.Center
            )
        }
        Box(Modifier.weight(1.5f).padding(start = 8.dp)) {
            when {
                item.justificacion != null -> Text(
                    item.justificacion,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                item.estado != "F" -> Text("—", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                solicitud?.estado == "PENDIENTE" -> Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = ColorTarde.copy(alpha = 0.15f)
                ) {
                    Text(
                        "Pendiente",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = ColorTarde
                    )
                }
                solicitud?.estado == "APROBADA" -> Text("—", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                else -> TextButton(onClick = onJustificar, contentPadding = PaddingValues(horizontal = 4.dp)) {
                    Text(
                        if (solicitud?.estado == "RECHAZADA") "Rechazada · reintentar" else "Justificar",
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
}

@Composable
private fun JustificarInasistenciaDialog(
    item: MiAsistenciaCursoItemDto,
    solicitud: SolicitudJustificacionAsistenciaDto?,
    guardando: Boolean,
    onDismiss: () -> Unit,
    onEnviar: (comentario: String?, documento: ArchivoRef) -> Unit
) {
    val selector = LocalSelectorArchivos.current
    var documentoRef by remember { mutableStateOf<ArchivoRef?>(null) }
    var documentoNombre by remember { mutableStateOf("") }
    var comentario by remember { mutableStateOf("") }

    fun tomar(elegido: ArchivoElegido) {
        documentoRef = elegido.ref
        documentoNombre = elegido.nombre
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Justificar inasistencia") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (solicitud?.estado == "RECHAZADA" && solicitud.motivoRechazo != null) {
                    Text(
                        "Solicitud anterior rechazada: ${solicitud.motivoRechazo}",
                        color = ColorFalta,
                        fontSize = 12.sp
                    )
                }

                Text("Documento de respaldo (PDF o imagen)", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { selector.elegirDocumento("*/*") { tomar(it) } }) {
                        Icon(Icons.Default.AttachFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Archivo")
                    }
                    OutlinedButton(onClick = { selector.tomarFoto { tomar(it) } }) {
                        Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Cámara")
                    }
                }
                if (documentoNombre.isNotBlank()) {
                    Card {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(documentoNombre, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 13.sp)
                            IconButton(onClick = { documentoRef = null; documentoNombre = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Quitar")
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = comentario,
                    onValueChange = { if (it.length <= 500) comentario = it },
                    label = { Text("Comentario (opcional)") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    maxLines = 3
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { documentoRef?.let { onEnviar(comentario, it) } },
                enabled = documentoRef != null && !guardando
            ) {
                if (guardando) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Text("Enviar solicitud")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !guardando) { Text("Cancelar") }
        }
    )
}
