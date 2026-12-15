package com.aulafelis.app.ui.asistencia

import kotlinx.datetime.number
import com.aulafelis.app.ui.theme.AulaFelisStatusAmber
import com.aulafelis.app.ui.theme.AulaFelisStatusGreen
import com.aulafelis.app.ui.theme.AulaFelisStatusRed
import com.aulafelis.app.ui.theme.AulaFelisOnStatus
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.aulafelis.app.data.network.dto.horario.HorarioItemDto
import kotlinx.datetime.LocalDate

private val ColorPresente = AulaFelisStatusGreen
private val ColorTarde = AulaFelisStatusAmber
private val ColorFalta = AulaFelisStatusRed

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AsistenciaCursoScreen(
    onBack: () -> Unit,
    viewModel: AsistenciaCursoViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.mensajeExito) {
        state.mensajeExito?.let {
            snackbarHostState.showSnackbar(it, duration = SnackbarDuration.Short)
            viewModel.limpiarMensajeExito()
        }
    }

    LaunchedEffect(state.error) {
        state.error?.let {
            snackbarHostState.showSnackbar(it, duration = SnackbarDuration.Short)
            viewModel.limpiarError()
        }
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
            // Selector de horario/curso
            HorarioSelector(
                horarios = state.horarios,
                seleccionado = state.horarioSeleccionado,
                onSeleccionar = viewModel::seleccionarHorario
            )

            if (state.horarioSeleccionado == null) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Selecciona un curso para tomar asistencia", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                var tabIndex by remember { mutableIntStateOf(0) }
                SecondaryTabRow(selectedTabIndex = tabIndex) {
                    Tab(selected = tabIndex == 0, onClick = { tabIndex = 0 }, text = { Text("Registrar") })
                    Tab(selected = tabIndex == 1, onClick = { tabIndex = 1 }, text = { Text("Resumen") })
                }

                when (tabIndex) {
                    0 -> TabRegistrar(state, viewModel)
                    1 -> TabResumen(state, viewModel)
                }
            }
        }
    }
}

// ─── Selector de horario ─────────────────────────────────────────────────────

@Composable
private fun HorarioSelector(
    horarios: List<HorarioItemDto>,
    seleccionado: HorarioItemDto?,
    onSeleccionar: (HorarioItemDto) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val label = seleccionado?.let { "${it.cursoNombre} - ${it.grado ?: ""} ${it.seccion ?: ""}" } ?: "Seleccionar curso"

    Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        OutlinedCard(
            modifier = Modifier.fillMaxWidth().clickable { expanded = true }
        ) {
            Text(
                text = label,
                modifier = Modifier.padding(16.dp),
                style = MaterialTheme.typography.bodyLarge
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            horarios.forEach { horario ->
                DropdownMenuItem(
                    text = { Text("${horario.cursoNombre} - ${horario.grado ?: ""} ${horario.seccion ?: ""}") },
                    onClick = {
                        onSeleccionar(horario)
                        expanded = false
                    }
                )
            }
            if (horarios.isEmpty()) {
                DropdownMenuItem(
                    text = { Text("No hay cursos asignados", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                    onClick = { expanded = false }
                )
            }
        }
    }
}

// ─── Tab Registrar ───────────────────────────────────────────────────────────

@Composable
private fun TabRegistrar(state: AsistenciaCursoUiState, viewModel: AsistenciaCursoViewModel) {
    Column(Modifier.fillMaxSize()) {
        // Selector de fecha
        FechaSelector(
            fecha = state.fecha,
            onCambiar = viewModel::cambiarFecha
        )

        // Local: `state` viene de :shared y Kotlin no hace smart cast sobre propiedades de otro módulo.
        val warningFecha = state.warningFecha
        var mostrarConfirmarExcepcion by remember { mutableStateOf(false) }
        if (mostrarConfirmarExcepcion) {
            ConfirmarRecuperacionDialog(
                onConfirm = { motivo -> if (viewModel.confirmarRecuperacion(motivo)) mostrarConfirmarExcepcion = false },
                onDismiss = { mostrarConfirmarExcepcion = false }
            )
        }
        if (warningFecha != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .background(MaterialTheme.colorScheme.errorContainer, MaterialTheme.shapes.small)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .anclaInformativa("asistencia_curso.fecha_atipica")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                    Text(warningFecha, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.weight(1f))
                }
                Text(
                    if (state.fechaAtipicaConfirmada) "Se guardará como clase de recuperación. Motivo: ${state.motivoRecuperacion}"
                    else "Solo puede guardarse como clase de recuperación, indicando el motivo.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
                TextButton(onClick = { mostrarConfirmarExcepcion = true }) {
                    Text(if (state.fechaAtipicaConfirmada) "Cambiar motivo" else "Registrar como recuperación")
                }
            }
        }

        // Estadísticas en tiempo real
        if (state.estudiantes.isNotEmpty()) {
            StatsBar(state.estudiantes, state.tieneRegistros)
        }

        // Lista de estudiantes
        when {
            state.isLoading -> ShimmerCardList()
            state.estudiantes.isEmpty() -> Box(Modifier.fillMaxSize().weight(1f), contentAlignment = Alignment.Center) {
                Text("No hay estudiantes para esta fecha", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            else -> {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(state.estudiantes, key = { _, e -> e.estudianteId }) { index, estudiante ->
                        Column(Modifier.animateItem()) {
                            EstudianteCard(
                                index = index + 1,
                                estudiante = estudiante,
                                onCambiarEstado = { viewModel.cambiarEstado(estudiante.estudianteId, it) },
                                onCambiarJustificacion = { viewModel.cambiarJustificacion(estudiante.estudianteId, it) }
                            )
                        }
                    }
                }

                // Botón guardar
                Button(
                    onClick = viewModel::guardarAsistencia,
                    enabled = !state.guardando && state.puedeGuardar,
                    modifier = Modifier.fillMaxWidth().padding(16.dp)
                ) {
                    if (state.guardando) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        Spacer(Modifier.width(8.dp))
                    } else {
                        Icon(Icons.Default.Save, null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                    }
                    Text("Guardar Asistencia")
                }
            }
        }
    }
}

@Composable
private fun ConfirmarRecuperacionDialog(onConfirm: (String) -> Unit, onDismiss: () -> Unit) {
    var motivo by remember { mutableStateOf("") }
    val faltan = MIN_MOTIVO_RECUPERACION - motivo.trim().length
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Clase de recuperación") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("La fecha elegida no corresponde al día de horario del curso. Indica por qué se recupera la clase.")
                OutlinedTextField(
                    value = motivo,
                    onValueChange = { if (it.length <= 500) motivo = it },
                    label = { Text("Motivo") },
                    supportingText = {
                        Text(if (faltan > 0) "Mínimo $MIN_MOTIVO_RECUPERACION caracteres (faltan $faltan)" else "${motivo.length}/500")
                    },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(motivo) }, enabled = faltan <= 0) { Text("Confirmar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

/** `dd/MM/yyyy`. Reemplaza a `"%02d/…".format(...)`, que es `String.format` de la JVM. */
private fun LocalDate.aDdMmAaaa(): String =
    "${day.toString().padStart(2, '0')}/${month.number.toString().padStart(2, '0')}/$year"

/**
 * El selector de fecha de Material3, en vez de `android.app.DatePickerDialog`.
 *
 * `DirectorAsistenciaScreen` ya usaba este mismo patrón; aquí solo se unifica. De paso deja de
 * hacer falta `LocalContext`, que era lo único de Android en esta pantalla.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DialogoFecha(fecha: LocalDate, onConfirm: (LocalDate) -> Unit, onDismiss: () -> Unit) {
    val estado = rememberDatePickerState(initialSelectedDateMillis = fecha.toEpochDays() * 86_400_000L)
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                estado.selectedDateMillis?.let { onConfirm(LocalDate.fromEpochDays((it / 86_400_000L).toInt())) }
                onDismiss()
            }) { Text("Confirmar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    ) {
        DatePicker(state = estado)
    }
}

@Composable
private fun FechaSelector(fecha: LocalDate, onCambiar: (LocalDate) -> Unit) {
    var mostrarPicker by remember { mutableStateOf(false) }
    if (mostrarPicker) DialogoFecha(fecha, onCambiar) { mostrarPicker = false }

    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedCard(
            modifier = Modifier.weight(1f).clickable { mostrarPicker = true }
        ) {
            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.CalendarMonth, null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = fecha.aDdMmAaaa(),
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        }
    }
}

@Composable
private fun StatsBar(estudiantes: List<EstudianteAsistencia>, tieneRegistros: Boolean) {
    val presentes = estudiantes.count { it.estado == "P" }
    val tardes = estudiantes.count { it.estado == "T" }
    val faltas = estudiantes.count { it.estado == "F" }

    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        StatChip("P: $presentes", ColorPresente)
        StatChip("T: $tardes", ColorTarde)
        StatChip("F: $faltas", ColorFalta)
        StatChip("Total: ${estudiantes.size}", MaterialTheme.colorScheme.outline)
        if (!tieneRegistros) {
            StatChip("Sin guardar", ColorTarde)
        }
    }
}

@Composable
private fun StatChip(text: String, color: Color) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = color.copy(alpha = 0.15f),
        modifier = Modifier.padding(2.dp)
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            color = color,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp
        )
    }
}

@Composable
private fun EstudianteCard(
    index: Int,
    estudiante: EstudianteAsistencia,
    onCambiarEstado: (String) -> Unit,
    onCambiarJustificacion: (String) -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Número circular
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Text("$index", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(estudiante.nombreCompleto, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(estudiante.dni, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Spacer(Modifier.height(8.dp))

            // Botones P / T / F
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                EstadoButton("P", "Presente", ColorPresente, estudiante.estado == "P") { onCambiarEstado("P") }
                EstadoButton("T", "Tarde", ColorTarde, estudiante.estado == "T") { onCambiarEstado("T") }
                EstadoButton("F", "Faltó", ColorFalta, estudiante.estado == "F") { onCambiarEstado("F") }
            }

            // Justificación si T o F
            if (estudiante.estado == "T" || estudiante.estado == "F") {
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = estudiante.justificacion ?: "",
                    onValueChange = onCambiarJustificacion,
                    label = { Text("Justificación (opcional)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
private fun RowScope.EstadoButton(
    codigo: String,
    label: String,
    color: Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    val bgColor = if (selected) color else Color.Transparent
    val textColor = if (selected) AulaFelisOnStatus else color
    val borderColor = color

    Surface(
        modifier = Modifier
            .weight(1f)
            .clickable(onClick = onClick)
            .border(1.5.dp, borderColor, MaterialTheme.shapes.small),
        shape = MaterialTheme.shapes.small,
        color = bgColor
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(codigo, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = textColor)
            Text(label, fontSize = 10.sp, color = textColor.copy(alpha = 0.8f))
        }
    }
}

// ─── Tab Resumen ─────────────────────────────────────────────────────────────

@Composable
private fun TabResumen(state: AsistenciaCursoUiState, viewModel: AsistenciaCursoViewModel) {
    var pickerInicio by remember { mutableStateOf(false) }
    var pickerFin by remember { mutableStateOf(false) }
    if (pickerInicio) DialogoFecha(state.fechaInicio, viewModel::cambiarFechaInicio) { pickerInicio = false }
    if (pickerFin) DialogoFecha(state.fechaFin, viewModel::cambiarFechaFin) { pickerFin = false }

    Column(Modifier.fillMaxSize()) {
        // Rango de fechas
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedCard(
                modifier = Modifier.weight(1f).clickable { pickerInicio = true }
            ) {
                Text(
                    state.fechaInicio.aDdMmAaaa(),
                    modifier = Modifier.padding(12.dp),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            Text("—")
            OutlinedCard(
                modifier = Modifier.weight(1f).clickable { pickerFin = true }
            ) {
                Text(
                    state.fechaFin.aDdMmAaaa(),
                    modifier = Modifier.padding(12.dp),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            FilledIconButton(onClick = viewModel::cargarResumen) {
                Icon(Icons.Default.Search, "Buscar")
            }
        }

        // Local: `state` viene de :shared y Kotlin no hace smart cast sobre propiedades de otro módulo.
        val resumen = state.resumen
        when {
            state.resumenLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            resumen == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Selecciona un rango y presiona buscar", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            resumen.estudiantes.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Sin registros en este período", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            else -> {
                Text(
                    "Total clases: ${resumen.totalClases}",
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )

                // Header
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).background(
                        MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp)
                    ).padding(vertical = 8.dp, horizontal = 8.dp)
                ) {
                    Text("Estudiante", Modifier.weight(2f), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Text("P", Modifier.weight(0.5f), fontWeight = FontWeight.Bold, fontSize = 12.sp, textAlign = TextAlign.Center, color = ColorPresente)
                    Text("T", Modifier.weight(0.5f), fontWeight = FontWeight.Bold, fontSize = 12.sp, textAlign = TextAlign.Center, color = ColorTarde)
                    Text("F", Modifier.weight(0.5f), fontWeight = FontWeight.Bold, fontSize = 12.sp, textAlign = TextAlign.Center, color = ColorFalta)
                    Text("%", Modifier.weight(0.6f), fontWeight = FontWeight.Bold, fontSize = 12.sp, textAlign = TextAlign.Center)
                }

                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp)
                ) {
                    items(resumen.estudiantes, key = { it.estudianteId }) { est ->
                        Column(Modifier.animateItem()) {
                        val porcentaje = porcentajeAsistencia(est.totalPresente, est.totalTarde, est.totalClases)
                        val porcentajeColor = when {
                            porcentaje == null -> MaterialTheme.colorScheme.onSurfaceVariant
                            porcentaje >= 80 -> ColorPresente
                            porcentaje >= 60 -> ColorTarde
                            else -> ColorFalta
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth()
                                .padding(vertical = 4.dp, horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(2f)) {
                                Text(est.nombreCompleto, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(est.dni, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text("${est.totalPresente}", Modifier.weight(0.5f), fontSize = 13.sp, textAlign = TextAlign.Center)
                            Text("${est.totalTarde}", Modifier.weight(0.5f), fontSize = 13.sp, textAlign = TextAlign.Center)
                            Text("${est.totalFalto}", Modifier.weight(0.5f), fontSize = 13.sp, textAlign = TextAlign.Center)
                            Text(
                                porcentaje?.let { "$it%" } ?: "—",
                                Modifier.weight(0.6f),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                color = porcentajeColor
                            )
                        }
                        HorizontalDivider()
                        }
                    }
                }
            }
        }
    }
}
