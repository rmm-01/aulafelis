package com.aulafelis.app.ui.asistenciaadmin

import com.aulafelis.app.core.util.aDecimales
import com.aulafelis.app.core.util.aDecimalesConSigno
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import com.aulafelis.app.ui.common.EmptyState
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.koin.compose.viewmodel.koinViewModel
import com.aulafelis.app.core.util.DateFormatters
import com.aulafelis.app.data.network.dto.asistencia.*
import com.aulafelis.app.ui.common.ConfirmDeleteDialog
import com.aulafelis.app.ui.common.AulaFelisSnackbarHost
import com.aulafelis.app.ui.common.ObservarError
import com.aulafelis.app.ui.common.ObservarMensajeExito
import com.aulafelis.app.ui.common.ShimmerCardList
import com.aulafelis.app.ui.common.animateItemEntry
import com.aulafelis.app.ui.common.anclaInformativa

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AsistenciaAdminScreen(
    onBack: () -> Unit,
    viewModel: AsistenciaAdminViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val busqueda by viewModel.busqueda.collectAsState()
    val tipoPersonas = listOf("Todos" to null, "Estudiantes" to "E", "Profesores" to "P", "Admin" to "A")
    val snackbarHostState = remember { SnackbarHostState() }
    var confirmarEliminar by remember { mutableStateOf<AsistenciaAdminListaDto?>(null) }

    ObservarMensajeExito(state.mensajeExito, snackbarHostState) { viewModel.limpiarMensajeExito() }
    // enviarCorreos/sincronizarCrossChex se disparan desde la topBar, sin diálogo abierto —
    // sin esto, un error ahí quedaba silencioso (errorGuardado seteado pero nunca mostrado)
    ObservarError(
        if (!state.dialogAbierto) state.errorGuardado else null,
        snackbarHostState
    ) { viewModel.limpiarErrorGuardado() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Asistencia Admin") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver")
                    }
                },
                actions = {
                    if (state.sincronizando) {
                        CircularProgressIndicator(Modifier.size(24.dp).padding(end = 8.dp), strokeWidth = 2.dp)
                    } else {
                        IconButton(onClick = { viewModel.sincronizarCrossChex() }) {
                            Icon(Icons.Default.Sync, "Sincronizar CrossChex")
                        }
                    }
                    IconButton(onClick = viewModel::abrirReporte) {
                        Icon(Icons.Default.Assessment, "Reporte por persona")
                    }
                    IconButton(onClick = {
                        val ids = state.filtrados.map { it.asistenciaId }
                        if (ids.isNotEmpty()) viewModel.enviarCorreos(ids)
                    }) {
                        Icon(Icons.Default.Email, "Enviar correos")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { viewModel.abrirDialogCrear() }) {
                Icon(Icons.Default.Add, "Crear")
            }
        },
        snackbarHost = { AulaFelisSnackbarHost(snackbarHostState) }
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = state.isLoading && state.filtrados.isNotEmpty(),
            onRefresh = { viewModel.cargar() },
            modifier = Modifier.fillMaxSize().padding(padding)
        ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Fecha selector
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.CalendarMonth, null)
                Spacer(Modifier.width(8.dp))
                Text(state.fecha, style = MaterialTheme.typography.titleSmall)
            }

            // Tipo persona chips
            Row(modifier = Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                tipoPersonas.forEach { (label, tipo) ->
                    FilterChip(
                        selected = state.tipoPersona == tipo,
                        onClick = { viewModel.cambiarTipoPersona(tipo) },
                        label = { Text(label) }
                    )
                }
            }

            // Dashboard KPIs
            DashboardPanel(
                rango = state.rango,
                kpi = state.kpi,
                breakdown = state.breakdown,
                cargando = state.cargandoDashboard,
                onRangoChange = { viewModel.cambiarRango(it) }
            )

            // Búsqueda
            OutlinedTextField(
                value = busqueda,
                onValueChange = { viewModel.buscar(it) },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                placeholder = { Text("Buscar por nombre o DNI...") },
                leadingIcon = { Icon(Icons.Default.Search, null) },
                singleLine = true
            )

            if (state.isLoading) {
                ShimmerCardList()
            } else if (state.error != null) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(state.error!!, color = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.height(8.dp))
                        TextButton(onClick = { viewModel.cargar() }) { Text("Reintentar") }
                    }
                }
            } else if (state.filtrados.isEmpty()) {
                EmptyState(icon = Icons.Default.Fingerprint, mensaje = "Sin registros de asistencia para esta fecha")
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(state.filtrados, key = { _, r -> r.asistenciaId }) { index, registro ->
                        AsistenciaAdminCard(
                            modifier = Modifier.animateItemEntry(index).animateItem(),
                            registro = registro,
                            eliminando = state.operandoId == registro.asistenciaId,
                            onEditar = { viewModel.abrirDialogEditar(registro) },
                            onCrearSalida = { hora ->
                                viewModel.crearSalida(CrearSalidaManualRequest(
                                    asistenciaId = registro.asistenciaId,
                                    horaSalida = hora,
                                    tipoPersona = registro.tipoPersona
                                ))
                            },
                            onEliminar = { confirmarEliminar = registro }
                        )
                    }
                }
            }
        }
        }
    }

    // Dialog crear/editar
    if (state.reporteAbierto) {
        ReportePersonaDialog(
            personas = state.personas,
            buscando = state.buscandoPersonas,
            seleccionada = state.reportePersona,
            descargando = state.descargandoReporte,
            onBuscar = { viewModel.buscarPersonas(it) },
            onSeleccionar = viewModel::seleccionarPersonaReporte,
            onDescargar = viewModel::descargarReportePersona,
            onCerrar = viewModel::cerrarReporte
        )
    }

    if (state.dialogAbierto) {
        if (state.editando != null) {
            EditarHorasDialog(
                registro = state.editando!!,
                guardando = state.guardando,
                errorGuardado = state.errorGuardado,
                onDismiss = { viewModel.cerrarDialog() },
                onGuardar = { request -> viewModel.actualizarHoras(state.editando!!.asistenciaId, request) }
            )
        } else {
            CrearAsistenciaDialog(
                guardando = state.guardando,
                errorGuardado = state.errorGuardado,
                personas = state.personas,
                buscandoPersonas = state.buscandoPersonas,
                sedeId = viewModel.sedeId,
                onBuscarPersonas = { viewModel.buscarPersonas(it) },
                onDismiss = { viewModel.cerrarDialog() },
                onCrearEntrada = { viewModel.crearEntrada(it) },
                onCrearCompleta = { viewModel.crearCompleta(it) }
            )
        }
    }

    confirmarEliminar?.let { registro ->
        ConfirmDeleteDialog(
            nombre = registro.nombreCompleto,
            onConfirm = {
                viewModel.eliminar(registro.asistenciaId)
                confirmarEliminar = null
            },
            onDismiss = { confirmarEliminar = null }
        )
    }
}

// ─── Dashboard Panel ─────────────────────────────────────────────────────────

@Composable
private fun DashboardPanel(
    rango: RangoDashboard,
    kpi: KpiData,
    breakdown: List<BreakdownTipo>,
    cargando: Boolean,
    onRangoChange: (RangoDashboard) -> Unit
) {
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            RangoDashboard.entries.forEach { r ->
                FilterChip(
                    selected = rango == r,
                    onClick = { onRangoChange(r) },
                    label = { Text(r.label) }
                )
            }
            if (cargando) {
                Spacer(Modifier.width(4.dp))
                CircularProgressIndicator(Modifier.size(18.dp).align(Alignment.CenterVertically), strokeWidth = 2.dp)
            }
        }

        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            KpiTile(
                label = "Asistencia",
                value = "${kpi.porcentajeAsistencia.aDecimales(1)}%",
                delta = kpi.deltaPorcentaje?.let { "${it.aDecimalesConSigno(1)}%" },
                deltaPositivo = kpi.deltaPorcentaje?.let { it >= 0 },
                modifier = Modifier.weight(1f)
            )
            KpiTile(
                label = "Ausencias",
                value = kpi.ausencias?.toString() ?: "—",
                delta = kpi.deltaAusencias?.let { if (kpi.comparacionDisponible) "${if (it > 0) "+" else ""}$it" else null },
                deltaPositivo = kpi.deltaAusencias?.let { it <= 0 },
                modifier = Modifier.weight(1f)
            )
            KpiTile(
                label = "Tardanzas",
                value = kpi.tardanzas?.toString() ?: "—",
                delta = kpi.deltaTardanzas?.let { if (kpi.comparacionDisponible) "${if (it > 0) "+" else ""}$it" else null },
                deltaPositivo = kpi.deltaTardanzas?.let { it <= 0 },
                modifier = Modifier.weight(1f)
            )
        }

        if (breakdown.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(Modifier.padding(12.dp)) {
                    Text("Por tipo de persona", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    breakdown.forEach { item ->
                        BreakdownRow(item)
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiTile(
    label: String,
    value: String,
    delta: String?,
    deltaPositivo: Boolean?,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (delta != null) {
                Spacer(Modifier.height(2.dp))
                val color = when (deltaPositivo) {
                    true -> Color(0xFF2F80ED)
                    false -> Color(0xFFC62828)
                    null -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                Text(delta, style = MaterialTheme.typography.labelSmall, color = color, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
private fun BreakdownRow(item: BreakdownTipo) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(item.label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
        LinearProgressIndicator(
            progress = { (item.porcentaje / 100.0).toFloat().coerceIn(0f, 1f) },
            modifier = Modifier.weight(1.5f).height(8.dp),
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
        )
        Spacer(Modifier.width(8.dp))
        Text(
            "${item.porcentaje.aDecimales(1)}%",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.End,
            modifier = Modifier.width(48.dp)
        )
    }
}

@Composable
private fun AsistenciaAdminCard(
    modifier: Modifier = Modifier,
    registro: AsistenciaAdminListaDto,
    eliminando: Boolean,
    onEditar: () -> Unit,
    onCrearSalida: (String) -> Unit,
    onEliminar: () -> Unit
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(registro.nombreCompleto, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("DNI: ${registro.dni} · ${registro.contextoPersona ?: registro.tipoPersona}", style = MaterialTheme.typography.bodySmall)
                }
                if (registro.origenManual) {
                    AssistChip(
                        onClick = {}, label = { Text("Manual") },
                        leadingIcon = { Icon(Icons.Default.Edit, null, Modifier.size(16.dp)) },
                        modifier = Modifier.anclaInformativa("asistencia_admin.origen_manual")
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("Entrada: ${formatearHora(registro.horaEntrada)}", style = MaterialTheme.typography.bodyMedium)
                Text("Salida: ${formatearHora(registro.horaSalida)}", style = MaterialTheme.typography.bodyMedium)
            }
            Text("Estado: ${registro.estado}", style = MaterialTheme.typography.bodySmall,
                color = if (registro.estadoCodigo == "C") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
            registro.observacion?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                if (registro.horaSalida == null) {
                    TextButton(onClick = {
                        onCrearSalida(DateFormatters.ahoraDateTime())
                    }) { Text("Registrar Salida") }
                }
                IconButton(onClick = onEditar) { Icon(Icons.Default.Edit, "Editar") }
                if (eliminando) {
                    CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
                } else {
                    IconButton(onClick = onEliminar) { Icon(Icons.Default.Delete, "Eliminar") }
                }
            }
        }
    }
}

private fun formatearHora(iso: String?): String {
    if (iso == null) return "—"
    return try {
        val idx = iso.indexOf("T")
        if (idx >= 0) iso.substring(idx + 1).take(5) else iso.take(5)
    } catch (_: Exception) { iso }
}

@Composable
private fun EditarHorasDialog(
    registro: AsistenciaAdminListaDto,
    guardando: Boolean,
    errorGuardado: String?,
    onDismiss: () -> Unit,
    onGuardar: (ActualizarHorasRequest) -> Unit
) {
    var horaEntrada by remember { mutableStateOf(registro.horaEntrada ?: "") }
    var horaSalida by remember { mutableStateOf(registro.horaSalida ?: "") }
    var observacion by remember { mutableStateOf(registro.observacion ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Editar horas — ${registro.nombreCompleto}") },
        text = {
            Column {
                OutlinedTextField(value = horaEntrada, onValueChange = { horaEntrada = it }, label = { Text("Hora entrada (ISO)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = horaSalida, onValueChange = { horaSalida = it }, label = { Text("Hora salida (ISO)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = observacion, onValueChange = { observacion = it }, label = { Text("Observación") }, modifier = Modifier.fillMaxWidth())
                if (errorGuardado != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(errorGuardado, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onGuardar(ActualizarHorasRequest(
                        horaEntrada = horaEntrada.ifBlank { null },
                        horaSalida = horaSalida.ifBlank { null },
                        observacion = observacion.ifBlank { null },
                        rowVersion = registro.rowVersion ?: "",
                        tipoPersona = registro.tipoPersona
                    ))
                },
                enabled = !guardando
            ) {
                if (guardando) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                else Text("Guardar")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
private fun CrearAsistenciaDialog(
    guardando: Boolean,
    errorGuardado: String?,
    personas: List<PersonaParaSeleccionDto>,
    buscandoPersonas: Boolean,
    sedeId: Int,
    onBuscarPersonas: (String) -> Unit,
    onDismiss: () -> Unit,
    onCrearEntrada: (CrearEntradaManualRequest) -> Unit,
    onCrearCompleta: (CrearAsistenciaCompletaRequest) -> Unit
) {
    var terminoBusqueda by remember { mutableStateOf("") }
    var personaSeleccionada by remember { mutableStateOf<PersonaParaSeleccionDto?>(null) }
    var soloEntrada by remember { mutableStateOf(true) }
    var horaEntrada by remember { mutableStateOf("") }
    var horaSalida by remember { mutableStateOf("") }
    var observacion by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Registrar asistencia manual") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = terminoBusqueda,
                    onValueChange = {
                        terminoBusqueda = it
                        if (it.length >= 2) onBuscarPersonas(it)
                    },
                    label = { Text("Buscar persona") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    trailingIcon = { if (buscandoPersonas) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp) }
                )

                if (personas.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    personas.take(5).forEach { persona ->
                        val selected = personaSeleccionada?.estudianteId == persona.estudianteId
                        Surface(
                            onClick = { personaSeleccionada = persona },
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Person, null, Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text(persona.nombreCompleto, style = MaterialTheme.typography.bodyMedium)
                                    Text("${persona.dni} · ${persona.contextoPersona ?: persona.tipoPersona}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Tipo: ")
                    FilterChip(selected = soloEntrada, onClick = { soloEntrada = true }, label = { Text("Solo entrada") })
                    Spacer(Modifier.width(8.dp))
                    FilterChip(selected = !soloEntrada, onClick = { soloEntrada = false }, label = { Text("Completa") })
                }

                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = horaEntrada, onValueChange = { horaEntrada = it }, label = { Text("Hora entrada (HH:mm)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)

                if (!soloEntrada) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = horaSalida, onValueChange = { horaSalida = it }, label = { Text("Hora salida (HH:mm)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                }

                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = observacion, onValueChange = { observacion = it }, label = { Text("Observación") }, modifier = Modifier.fillMaxWidth())

                if (errorGuardado != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(errorGuardado, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            val persona = personaSeleccionada
            TextButton(
                onClick = {
                    if (persona == null) return@TextButton
                    val fechaHoy = DateFormatters.hoy()
                    if (soloEntrada) {
                        onCrearEntrada(CrearEntradaManualRequest(
                            estudianteId = persona.estudianteId,
                            sedeId = sedeId,
                            horaEntrada = "${fechaHoy}T${horaEntrada}:00",
                            observacion = observacion.ifBlank { null },
                            tipoPersona = persona.tipoPersona
                        ))
                    } else {
                        onCrearCompleta(CrearAsistenciaCompletaRequest(
                            estudianteId = persona.estudianteId,
                            sedeId = sedeId,
                            horaEntrada = "${fechaHoy}T${horaEntrada}:00",
                            horaSalida = "${fechaHoy}T${horaSalida}:00",
                            observacion = observacion.ifBlank { null },
                            tipoPersona = persona.tipoPersona
                        ))
                    }
                },
                enabled = !guardando && persona != null && horaEntrada.isNotBlank()
            ) {
                if (guardando) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                else Text("Registrar")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

/** Reporte de asistencia de una persona en un rango, en PDF o Excel. */
@Composable
private fun ReportePersonaDialog(
    personas: List<PersonaParaSeleccionDto>,
    buscando: Boolean,
    seleccionada: PersonaParaSeleccionDto?,
    descargando: Boolean,
    onBuscar: (String) -> Unit,
    onSeleccionar: (PersonaParaSeleccionDto?) -> Unit,
    onDescargar: (RangoReportePersona, Boolean) -> Unit,
    onCerrar: () -> Unit
) {
    var busqueda by remember { mutableStateOf("") }
    var rango by remember { mutableStateOf(RangoReportePersona.MES_ACTUAL) }
    AlertDialog(
        onDismissRequest = { if (!descargando) onCerrar() },
        title = { Text("Reporte por persona") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (seleccionada == null) {
                    OutlinedTextField(
                        value = busqueda,
                        onValueChange = { busqueda = it; onBuscar(it) },
                        label = { Text("Buscar por nombre o DNI") },
                        singleLine = true,
                        trailingIcon = { if (buscando) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    personas.take(8).forEach { p ->
                        TextButton(onClick = { onSeleccionar(p) }, modifier = Modifier.fillMaxWidth()) {
                            Text(
                                "${p.nombreCompleto} · ${if (p.tipoPersona == "E") "Estudiante" else "Personal"}",
                                modifier = Modifier.fillMaxWidth(),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(seleccionada.nombreCompleto, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        TextButton(onClick = { onSeleccionar(null) }, enabled = !descargando) { Text("Cambiar") }
                    }
                    Text("Periodo", style = MaterialTheme.typography.labelLarge)
                    RangoReportePersona.entries.forEach { r ->
                        FilterChip(selected = rango == r, onClick = { rango = r }, label = { Text(r.etiqueta) })
                    }
                }
            }
        },
        confirmButton = {
            if (seleccionada != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (descargando) CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
                    TextButton(onClick = { onDescargar(rango, false) }, enabled = !descargando) { Text("PDF") }
                    TextButton(onClick = { onDescargar(rango, true) }, enabled = !descargando) { Text("Excel") }
                }
            }
        },
        dismissButton = { TextButton(onClick = onCerrar, enabled = !descargando) { Text("Cerrar") } }
    )
}
