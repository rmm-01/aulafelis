package com.aulafelis.app.ui.ayuda

import com.aulafelis.app.ui.common.RecargaDeslizando
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.koin.compose.viewmodel.koinViewModel
import com.aulafelis.app.data.network.dto.ayuda.*
import com.aulafelis.app.ui.common.AulaFelisSnackbarHost
import com.aulafelis.app.ui.common.ObservarError
import com.aulafelis.app.ui.common.ObservarMensajeExito
import com.aulafelis.app.ui.common.ShimmerCardList
import com.aulafelis.app.ui.common.anclaInformativa
import com.aulafelis.app.ui.theme.AulaFelisStatusGreen
import com.aulafelis.app.ui.theme.AulaFelisStatusRed

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AyudaScreen(
    onBack: () -> Unit,
    viewModel: AyudaViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    var tabIndex by remember { mutableIntStateOf(0) }
    var mostrarNuevoTicket by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    ObservarMensajeExito(state.mensajeExito, snackbarHostState) { viewModel.limpiarMensajeExito() }
    ObservarError(state.error, snackbarHostState) { }

    if (mostrarNuevoTicket) {
        NuevoTicketDialog(
            tipos = state.ticketTipos,
            enviando = state.enviandoTicket,
            error = state.errorEnvioTicket,
            onLimpiarError = { viewModel.limpiarErrorEnvioTicket() },
            onEnviar = { tipoId, descripcion, propuesta -> viewModel.crearTicket(tipoId, descripcion, propuesta) },
            onDismiss = { mostrarNuevoTicket = false }
        )
    }

    LaunchedEffect(state.enviandoTicket, state.errorEnvioTicket) {
        if (!state.enviandoTicket && state.errorEnvioTicket == null && mostrarNuevoTicket && state.mensajeExito != null) {
            mostrarNuevoTicket = false
        }
    }

    Scaffold(
        snackbarHost = { AulaFelisSnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Ayuda") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { padding ->
        RecargaDeslizando(refrescando = state.isLoading, onRefrescar = { viewModel.cargar() }, padding = padding) {
            Column(Modifier.fillMaxSize().padding(padding)) {
                SecondaryTabRow(selectedTabIndex = tabIndex) {
                    listOf("FAQ", "Mis Tickets", "Salud de Sede").forEachIndexed { index, title ->
                        Tab(selected = index == tabIndex, onClick = { tabIndex = index }, text = { Text(title) })
                    }
                }
    
                when {
                    state.isLoading -> ShimmerCardList()
                    else -> when (tabIndex) {
                        0 -> FaqTab(state.faqs)
                        1 -> MisTicketsTab(state.misTickets, onNuevoTicket = { mostrarNuevoTicket = true })
                        else -> SaludSedeTab(
                            estado = state.estadoSaludSede,
                            enviando = state.enviandoReporte,
                            error = state.errorEnvioReporte,
                            onLimpiarError = { viewModel.limpiarErrorEnvioReporte() },
                            onEnviar = { dimension, rating -> viewModel.crearReporteSalud(dimension, rating) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FaqTab(faqs: List<FaqDto>) {
    var wizardAbierto by remember { mutableStateOf<FaqWizardDto?>(null) }
    var expandidoId by remember { mutableStateOf<Int?>(null) }

    wizardAbierto?.let { wizard ->
        FaqWizardDialog(wizard = wizard, onDismiss = { wizardAbierto = null })
    }

    if (faqs.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.Center) {
            Text("Aún no hay preguntas frecuentes", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }

    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(faqs, key = { it.id }) { faq ->
            Card {
                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                    ) {
                        Text(faq.pregunta, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        IconButton(onClick = { expandidoId = if (expandidoId == faq.id) null else faq.id }) {
                            Icon(if (expandidoId == faq.id) Icons.Default.ExpandLess else Icons.Default.ExpandMore, contentDescription = null)
                        }
                    }
                    if (expandidoId == faq.id) {
                        Spacer(Modifier.height(8.dp))
                        Text(faq.respuesta, style = MaterialTheme.typography.bodyMedium)
                        if (faq.wizard != null) {
                            Spacer(Modifier.height(8.dp))
                            TextButton(onClick = { wizardAbierto = faq.wizard }) { Text("Ver guía paso a paso") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MisTicketsTab(tickets: List<TicketDto>, onNuevoTicket: () -> Unit) {
    Box(Modifier.fillMaxSize()) {
        if (tickets.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.Center) {
                Text("Aún no has creado tickets", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(tickets, key = { it.id }) { ticket ->
                    Card {
                        Column(Modifier.fillMaxWidth().padding(16.dp)) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                            ) {
                                Text(ticket.tipoNombre, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                EstadoTicketChip(ticket.estado)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(ticket.descripcion, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                item { Spacer(Modifier.height(72.dp)) }
            }
        }
        FloatingActionButton(
            onClick = onNuevoTicket,
            modifier = Modifier.align(androidx.compose.ui.Alignment.BottomEnd).padding(16.dp).anclaInformativa("ayuda.nuevo_ticket")
        ) {
            Icon(Icons.Default.Add, contentDescription = "Nuevo ticket")
        }
    }
}

@Composable
private fun EstadoTicketChip(estado: String) {
    val (texto, color) = when (estado) {
        TicketEstados.PENDIENTE -> "Pendiente" to MaterialTheme.colorScheme.tertiary
        TicketEstados.EN_REVISION -> "En revisión" to MaterialTheme.colorScheme.primary
        TicketEstados.RESUELTO -> "Resuelto" to AulaFelisStatusGreen
        else -> estado to MaterialTheme.colorScheme.onSurfaceVariant
    }
    AssistChip(
        onClick = {}, enabled = false, label = { Text(texto) },
        colors = AssistChipDefaults.assistChipColors(disabledLabelColor = color),
        modifier = Modifier.anclaInformativa("ayuda.estado_ticket")
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NuevoTicketDialog(
    tipos: List<TicketTipoDto>,
    enviando: Boolean,
    error: String?,
    onLimpiarError: () -> Unit,
    onEnviar: (Int, String, String?) -> Unit,
    onDismiss: () -> Unit
) {
    var tipoSeleccionado by remember { mutableStateOf(tipos.firstOrNull()) }
    var descripcion by remember { mutableStateOf("") }
    var propuesta by remember { mutableStateOf("") }
    var expandido by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nuevo ticket") },
        text = {
            Column {
                ExposedDropdownMenuBox(expanded = expandido, onExpandedChange = { expandido = it }) {
                    OutlinedTextField(
                        value = tipoSeleccionado?.nombre ?: "",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Tipo de problema") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandido) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = expandido, onDismissRequest = { expandido = false }) {
                        tipos.forEach { tipo ->
                            DropdownMenuItem(text = { Text(tipo.nombre) }, onClick = {
                                tipoSeleccionado = tipo
                                expandido = false
                            })
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = descripcion,
                    onValueChange = { descripcion = it; if (error != null) onLimpiarError() },
                    label = { Text("Descripción (20-2000 caracteres)") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth(),
                    isError = error != null
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = propuesta,
                    onValueChange = { propuesta = it },
                    label = { Text("Propuesta (opcional)") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) {
                    Spacer(Modifier.height(4.dp))
                    Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !enviando && tipoSeleccionado != null,
                onClick = { tipoSeleccionado?.let { onEnviar(it.id, descripcion, propuesta) } }
            ) {
                if (enviando) CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                else Text("Enviar")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !enviando) { Text("Cancelar") } }
    )
}

@Composable
private fun SaludSedeTab(
    estado: List<EstadoSaludSedeDto>,
    enviando: Boolean,
    error: String?,
    onLimpiarError: () -> Unit,
    onEnviar: (String, String) -> Unit
) {
    var dimensionSeleccionada by remember { mutableStateOf(SaludSedeDimension.TODAS.first()) }
    var ratingSeleccionado by remember { mutableStateOf<String?>(null) }

    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text(
                "Estado actual de la sede",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.anclaInformativa("ayuda.salud_sede")
            )
        }
        items(SaludSedeDimension.TODAS) { dimension ->
            val estadoDimension = estado.firstOrNull { it.dimension == dimension }
            Card {
                Row(
                    Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                ) {
                    Text(nombreDimension(dimension))
                    if (estadoDimension != null) RatingChip(estadoDimension.rating) else Text("Sin datos", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        item {
            Spacer(Modifier.height(8.dp))
            Text("Reportar un problema", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        item {
            Column {
                Text("Dimensión", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    SaludSedeDimension.TODAS.forEach { dimension ->
                        FilterChip(
                            selected = dimensionSeleccionada == dimension,
                            onClick = { dimensionSeleccionada = dimension },
                            label = { Text(nombreDimension(dimension)) }
                        )
                    }
                }
            }
        }
        item {
            Column {
                Text("Severidad", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    SaludSedeRating.TODOS.forEach { rating ->
                        FilterChip(
                            selected = ratingSeleccionado == rating,
                            onClick = { ratingSeleccionado = rating; if (error != null) onLimpiarError() },
                            label = { Text(nombreRating(rating)) }
                        )
                    }
                }
            }
        }
        if (error != null) {
            item { Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
        }
        item {
            Button(
                onClick = { ratingSeleccionado?.let { onEnviar(dimensionSeleccionada, it) } },
                enabled = !enviando && ratingSeleccionado != null,
                modifier = Modifier.fillMaxWidth().anclaInformativa("ayuda.reportar_problema")
            ) {
                if (enviando) CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                else {
                    Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Enviar reporte")
                }
            }
        }
    }
}

@Composable
private fun RatingChip(rating: String) {
    val (texto, color) = when (rating) {
        SaludSedeRating.BIEN -> "Bien" to AulaFelisStatusGreen
        SaludSedeRating.ADVERTENCIA -> "Advertencia" to MaterialTheme.colorScheme.tertiary
        SaludSedeRating.CRITICO -> "Crítico" to AulaFelisStatusRed
        else -> rating to MaterialTheme.colorScheme.onSurfaceVariant
    }
    AssistChip(onClick = {}, enabled = false, label = { Text(texto) }, colors = AssistChipDefaults.assistChipColors(disabledLabelColor = color))
}

private fun nombreDimension(dimension: String) = when (dimension) {
    SaludSedeDimension.INFRAESTRUCTURA -> "Infraestructura"
    SaludSedeDimension.PROFESORADO -> "Profesorado"
    SaludSedeDimension.SITUACION_GENERAL -> "Situación general"
    else -> dimension
}

private fun nombreRating(rating: String) = when (rating) {
    SaludSedeRating.BIEN -> "Bien"
    SaludSedeRating.ADVERTENCIA -> "Advertencia"
    SaludSedeRating.CRITICO -> "Crítico"
    else -> rating
}
