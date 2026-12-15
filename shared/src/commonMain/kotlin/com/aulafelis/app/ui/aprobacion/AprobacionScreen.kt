package com.aulafelis.app.ui.aprobacion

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aulafelis.app.data.network.dto.aprobacion.AprobacionEstudianteListDto
import com.aulafelis.app.data.network.dto.aprobacion.EstadoAprobacion
import com.aulafelis.app.data.network.dto.aprobacion.SalonAprobacionListDto
import com.aulafelis.app.ui.common.AulaFelisSnackbarHost
import com.aulafelis.app.ui.common.ObservarError
import com.aulafelis.app.ui.common.ObservarMensajeExito
import com.aulafelis.app.ui.common.RecargaDeslizando
import com.aulafelis.app.ui.common.ShimmerCardList
import com.aulafelis.app.ui.common.anclaInformativa
import com.aulafelis.app.ui.theme.AulaFelisStatusGreen
import com.aulafelis.app.ui.theme.AulaFelisStatusOrange
import com.aulafelis.app.ui.theme.AulaFelisStatusRed
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AprobacionScreen(
    onBack: () -> Unit,
    /** Accesos del salón a otras pantallas (asistencia, notas); rutas de menú. */
    onNavigate: (String) -> Unit = {},
    viewModel: AprobacionViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val salon = state.salonSeleccionado
    val snackbarHost = remember { SnackbarHostState() }
    ObservarMensajeExito(state.mensajeExito, snackbarHost) { viewModel.limpiarMensajes() }
    ObservarError(state.errorGuardado, snackbarHost) { viewModel.limpiarMensajes() }

    state.confirmarLote?.let { estado ->
        val n = state.seleccionados.size
        AlertDialog(
            onDismissRequest = viewModel::cancelarLote,
            title = { Text(if (estado == EstadoAprobacion.APROBADO) "Aprobar a $n estudiantes" else "Desaprobar a $n estudiantes") },
            text = { Text("Se registrará el estado para los $n estudiantes seleccionados de ${salon?.grado} ${salon?.seccion}.") },
            confirmButton = { Button(onClick = viewModel::confirmarLote) { Text("Confirmar") } },
            dismissButton = { TextButton(onClick = viewModel::cancelarLote) { Text("Cancelar") } }
        )
    }

    Scaffold(
        snackbarHost = { AulaFelisSnackbarHost(snackbarHost) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(if (salon != null) "${salon.grado} ${salon.seccion}" else "Aprobación de fin de año")
                        Text(
                            if (salon != null) nivelPorOrden(salon.gradoOrden) + " · ${state.anio}" else "Año ${state.anio}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { if (salon != null) viewModel.volverASalones() else onBack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                actions = {
                    if (salon == null) {
                        IconButton(onClick = { viewModel.cambiarAnio(state.anio - 1) }) { Icon(Icons.Default.ChevronLeft, "Año anterior") }
                        Text("${state.anio}", style = MaterialTheme.typography.titleSmall)
                        IconButton(onClick = { viewModel.cambiarAnio(state.anio + 1) }) { Icon(Icons.Default.ChevronRight, "Año siguiente") }
                    }
                }
            )
        }
    ) { padding ->
        RecargaDeslizando(refrescando = state.isLoading || state.cargandoEstudiantes, onRefrescar = viewModel::recargar, padding = padding) {
            Box(Modifier.fillMaxSize().padding(padding)) {
                if (salon == null) {
                    ListaSalones(state, onSeleccionar = viewModel::seleccionarSalon, onRecargar = viewModel::recargar)
                } else {
                    DetalleSalon(state, viewModel, onNavigate)
                }
                if (state.guardando) CircularProgressIndicator(Modifier.align(Alignment.Center))
            }
        }
    }
}

// ─── Lista de salones ─────────────────────────────────────────────────────────

@Composable
private fun ListaSalones(state: AprobacionUiState, onSeleccionar: (SalonAprobacionListDto) -> Unit, onRecargar: () -> Unit) {
    val error = state.error
    when {
        state.isLoading && state.salones.isEmpty() -> ShimmerCardList()
        error != null -> Mensaje(error, onRecargar)
        state.salones.isEmpty() -> Mensaje("No tienes salones con estudiantes en ${state.anio}.")
        else -> LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item { ResumenCard(state.resumen) }
            state.salones.groupBy { nivelPorOrden(it.gradoOrden) }.forEach { (nivel, grupo) ->
                item(key = "nivel_$nivel") {
                    val periodo = periodoDe(grupo.first(), state.periodos, state.anio)
                    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(nivel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        EtiquetaPeriodo(periodo != null, periodoCerrado(periodo))
                    }
                }
                items(grupo, key = { it.id }) { salon ->
                    SalonCard(salon, onClick = { onSeleccionar(salon) }, modifier = Modifier.animateItem())
                }
            }
        }
    }
}

@Composable
private fun ResumenCard(r: ResumenAprobacion) {
    ElevatedCard(Modifier.fillMaxWidth().anclaInformativa("aprobacion.resumen_anio")) {
        Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            Dato("Salones", r.salones, MaterialTheme.colorScheme.primary)
            Dato("Estudiantes", r.estudiantes, MaterialTheme.colorScheme.primary)
            Dato("Aprobados", r.aprobados, AulaFelisStatusGreen)
            Dato("Desaprob.", r.desaprobados, AulaFelisStatusRed)
            Dato("Pendientes", r.pendientes, AulaFelisStatusOrange)
        }
    }
}

@Composable
private fun Dato(etiqueta: String, valor: Int, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("$valor", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color)
        Text(etiqueta, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun EtiquetaPeriodo(existe: Boolean, cerrado: Boolean) {
    val (texto, color) = when {
        !existe -> "Sin periodo" to AulaFelisStatusOrange
        cerrado -> "Periodo cerrado" to AulaFelisStatusGreen
        else -> "Periodo abierto" to MaterialTheme.colorScheme.primary
    }
    Surface(shape = MaterialTheme.shapes.small, color = color.copy(alpha = 0.15f)) {
        Text(texto, color = color, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
    }
}

@Composable
private fun SalonCard(salon: SalonAprobacionListDto, onClick: () -> Unit, modifier: Modifier = Modifier) {
    ElevatedCard(modifier.fillMaxWidth().clickable(onClick = onClick)) {
        ListItem(
            headlineContent = { Text("${salon.grado} ${salon.seccion}", fontWeight = FontWeight.Bold) },
            supportingContent = {
                Column {
                    Text(listOfNotNull("${salon.totalEstudiantes} estudiantes", salon.tutorNombre?.let { "Tutor: $it" }).joinToString(" · "))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.anclaInformativa("aprobacion.resumen_estados")) {
                        Text("✓ ${salon.aprobados}", color = AulaFelisStatusGreen, fontWeight = FontWeight.Medium)
                        Text("✗ ${salon.desaprobados}", color = AulaFelisStatusRed, fontWeight = FontWeight.Medium)
                        Text("… ${salon.pendientes} pendientes", color = AulaFelisStatusOrange, fontWeight = FontWeight.Medium)
                    }
                }
            },
            leadingContent = { Icon(Icons.Default.School, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            trailingContent = { Icon(Icons.Default.ChevronRight, contentDescription = null) }
        )
    }
}

// ─── Detalle del salón ────────────────────────────────────────────────────────

@Composable
private fun DetalleSalon(state: AprobacionUiState, viewModel: AprobacionViewModel, onNavigate: (String) -> Unit) {
    val periodo = state.periodoActual
    val cerrado = periodoCerrado(periodo)
    val editable = cerrado && viewModel.puedeAprobar
    val errorEstudiantes = state.errorEstudiantes

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (viewModel.esProfesor) item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AssistChip(onClick = { onNavigate("asistencia_salones_profesor") }, label = { Text("Asistencia") },
                    leadingIcon = { Icon(Icons.Default.EventAvailable, null, Modifier.size(18.dp)) })
                AssistChip(onClick = { onNavigate("calificaciones") }, label = { Text("Notas") },
                    leadingIcon = { Icon(Icons.Default.Grade, null, Modifier.size(18.dp)) })
            }
        }
        item {
            val aviso = when {
                periodo == null -> null
                !cerrado -> "El periodo debe estar cerrado para aprobar o desaprobar estudiantes."
                !viewModel.puedeAprobar -> "Puedes consultar el estado; la aprobación la registra el área académica."
                else -> null
            }
            aviso?.let {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Info, null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                        Spacer(Modifier.width(8.dp))
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
                    }
                }
            }
        }
        if (editable && state.estudiantes.isNotEmpty()) {
            item { BarraLote(state, viewModel) }
        }
        when {
            state.cargandoEstudiantes && state.estudiantes.isEmpty() -> item {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            }
            errorEstudiantes != null -> item { Mensaje(errorEstudiantes, viewModel::recargar) }
            else -> items(state.estudiantes, key = { it.estudianteId }) { est ->
                EstudianteCard(
                    est,
                    editable = editable,
                    seleccionado = est.estudianteId in state.seleccionados,
                    onSeleccionar = { viewModel.alternarSeleccion(est.estudianteId) },
                    onAprobar = { estado -> viewModel.aprobar(est, estado) },
                    modifier = Modifier.animateItem()
                )
            }
        }
    }
}

@Composable
private fun BarraLote(state: AprobacionUiState, viewModel: AprobacionViewModel) {
    val n = state.seleccionados.size
    Card {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (n == 0) "Selecciona estudiantes para el lote" else "$n seleccionado(s)", modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium)
                if (n == 0) TextButton(onClick = viewModel::seleccionarPendientes) { Text("Marcar pendientes") }
                else TextButton(onClick = viewModel::limpiarSeleccion) { Text("Quitar selección") }
            }
            if (n > 0) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { viewModel.pedirConfirmacionLote(EstadoAprobacion.APROBADO) },
                        colors = ButtonDefaults.buttonColors(containerColor = AulaFelisStatusGreen),
                        modifier = Modifier.weight(1f)
                    ) { Text("Aprobar ($n)") }
                    OutlinedButton(
                        onClick = { viewModel.pedirConfirmacionLote(EstadoAprobacion.DESAPROBADO) },
                        modifier = Modifier.weight(1f)
                    ) { Text("Desaprobar ($n)", color = AulaFelisStatusRed) }
                }
            }
        }
    }
}

@Composable
private fun EstudianteCard(
    est: AprobacionEstudianteListDto,
    editable: Boolean,
    seleccionado: Boolean,
    onSeleccionar: () -> Unit,
    onAprobar: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val estado = est.estado.ifBlank { EstadoAprobacion.PENDIENTE }.uppercase()
    val (color, icono, texto) = when (estado) {
        EstadoAprobacion.APROBADO -> Triple(AulaFelisStatusGreen, Icons.Default.CheckCircle, "Aprobado")
        EstadoAprobacion.DESAPROBADO -> Triple(AulaFelisStatusRed, Icons.Default.Cancel, "Desaprobado")
        else -> Triple(AulaFelisStatusOrange, Icons.Default.HourglassEmpty, "Pendiente")
    }
    var menu by remember { mutableStateOf(false) }

    ElevatedCard(modifier.fillMaxWidth().then(if (editable) Modifier.clickable(onClick = onSeleccionar) else Modifier)) {
        ListItem(
            headlineContent = { Text(est.estudianteNombre) },
            supportingContent = {
                Column {
                    Text(listOfNotNull("DNI ${est.estudianteDni}", est.promedioFinal?.let { "Promedio $it" }).joinToString(" · "))
                    Text(texto, color = color, fontWeight = FontWeight.Bold)
                    est.salonDestinoDescripcion?.let { Text("Pasa a $it", style = MaterialTheme.typography.labelSmall) }
                }
            },
            leadingContent = {
                if (editable) Checkbox(checked = seleccionado, onCheckedChange = { onSeleccionar() })
                else Icon(icono, contentDescription = null, tint = color)
            },
            trailingContent = if (editable) {
                {
                    Box {
                        IconButton(onClick = { menu = true }) { Icon(Icons.Default.MoreVert, contentDescription = "Opciones de ${est.estudianteNombre}") }
                        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                            DropdownMenuItem(text = { Text("Aprobar") }, enabled = estado != EstadoAprobacion.APROBADO,
                                onClick = { menu = false; onAprobar(EstadoAprobacion.APROBADO) })
                            DropdownMenuItem(text = { Text("Desaprobar") }, enabled = estado != EstadoAprobacion.DESAPROBADO,
                                onClick = { menu = false; onAprobar(EstadoAprobacion.DESAPROBADO) })
                        }
                    }
                }
            } else null
        )
    }
}

@Composable
private fun Mensaje(texto: String, onReintentar: (() -> Unit)? = null) {
    Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(texto, color = MaterialTheme.colorScheme.onSurfaceVariant)
        onReintentar?.let { Spacer(Modifier.height(8.dp)); Button(onClick = it) { Text("Reintentar") } }
    }
}
