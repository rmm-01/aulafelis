package com.aulafelis.app.ui.administracion

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aulafelis.app.data.network.dto.ayuda.*
import com.aulafelis.app.ui.common.ShimmerCardList

/** Tab admin del panel de Ayuda: sub-tabs FAQ / Tickets / Tipos, gatillado por AYUDA_MANAGE / AYUDA_TICKET_MANAGE. */
@Composable
fun AyudaAdminTab(viewModel: AyudaAdminViewModel) {
    val state by viewModel.uiState.collectAsState()
    var subTab by remember { mutableIntStateOf(0) }
    var confirmarEliminarFaq by remember { mutableStateOf<FaqAdminDto?>(null) }

    Column(Modifier.fillMaxSize()) {
        SecondaryTabRow(selectedTabIndex = subTab) {
            listOf("FAQ", "Tickets", "Tipos").forEachIndexed { index, title ->
                Tab(selected = index == subTab, onClick = { subTab = index }, text = { Text(title) })
            }
        }

        when {
            state.isLoading -> ShimmerCardList()
            state.error != null -> {
                Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Text(state.error!!, color = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = { viewModel.cargar() }) { Text("Reintentar") }
                }
            }
            else -> when (subTab) {
                0 -> FaqAdminList(
                    faqs = state.faqs,
                    operandoId = state.operandoId,
                    onEditar = { viewModel.abrirDialogEditarFaq(it) },
                    onEliminar = { confirmarEliminarFaq = it },
                    onCrear = { viewModel.abrirDialogCrearFaq() }
                )
                1 -> TicketsAdminList(
                    tickets = state.tickets,
                    filtroEstado = state.filtroEstadoTicket,
                    operandoId = state.operandoId,
                    onFiltrar = { viewModel.filtrarTicketsPorEstado(it) },
                    onCambiarEstado = { ticket, estado -> viewModel.actualizarEstadoTicket(ticket.id, estado, ticket.rowVersion) }
                )
                else -> TiposAdminList(
                    tipos = state.tipos,
                    operandoId = state.operandoId,
                    onEditar = { viewModel.abrirDialogEditarTipo(it) },
                    onToggleEstado = { viewModel.toggleEstadoTipo(it) },
                    onCrear = { viewModel.abrirDialogCrearTipo() }
                )
            }
        }
    }

    if (state.dialogFaqAbierto) {
        FaqFormDialog(
            editando = state.faqEditando,
            guardando = state.guardando,
            error = state.errorGuardado,
            onCrear = { viewModel.crearFaq(it) },
            onActualizar = { id, dto -> viewModel.actualizarFaq(id, dto) },
            onDismiss = { viewModel.cerrarDialogFaq() }
        )
    }

    if (state.dialogTipoAbierto) {
        TipoFormDialog(
            editando = state.tipoEditando,
            guardando = state.guardando,
            error = state.errorGuardado,
            onCrear = { viewModel.crearTipo(it) },
            onActualizar = { id, nombre, rowVersion -> viewModel.actualizarTipo(id, nombre, rowVersion) },
            onDismiss = { viewModel.cerrarDialogTipo() }
        )
    }

    confirmarEliminarFaq?.let { faq ->
        AlertDialog(
            onDismissRequest = { confirmarEliminarFaq = null },
            title = { Text("Eliminar FAQ") },
            text = { Text("¿Eliminar \"${faq.pregunta}\"?") },
            confirmButton = {
                TextButton(onClick = { viewModel.eliminarFaq(faq.id); confirmarEliminarFaq = null }) {
                    Text("Eliminar", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmarEliminarFaq = null }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun FaqAdminList(
    faqs: List<FaqAdminDto>,
    operandoId: Int?,
    onEditar: (FaqAdminDto) -> Unit,
    onEliminar: (FaqAdminDto) -> Unit,
    onCrear: () -> Unit
) {
    Box(Modifier.fillMaxSize()) {
        if (faqs.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Sin FAQ registradas") }
        } else {
            LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(faqs, key = { it.id }) { faq ->
                    Card {
                        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(faq.pregunta, fontWeight = FontWeight.Bold)
                                Text(
                                    faq.categoria ?: "Sin categoría",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.outline
                                )
                            }
                            if (operandoId == faq.id) {
                                CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
                            } else {
                                IconButton(onClick = { onEditar(faq) }) { Icon(Icons.Default.Edit, "Editar") }
                                IconButton(onClick = { onEliminar(faq) }) { Icon(Icons.Default.Delete, "Eliminar", tint = MaterialTheme.colorScheme.error) }
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(72.dp)) }
            }
        }
        FloatingActionButton(onClick = onCrear, modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)) {
            Icon(Icons.Default.Add, "Nueva FAQ")
        }
    }
}

@Composable
private fun TicketsAdminList(
    tickets: List<TicketAdminDto>,
    filtroEstado: String?,
    operandoId: Int?,
    onFiltrar: (String?) -> Unit,
    onCambiarEstado: (TicketAdminDto, String) -> Unit
) {
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            FilterChip(selected = filtroEstado == null, onClick = { onFiltrar(null) }, label = { Text("Todos") })
            TicketEstados.TODOS.forEach { estado ->
                FilterChip(selected = filtroEstado == estado, onClick = { onFiltrar(estado) }, label = { Text(estado.replace("_", " ")) })
            }
        }
        if (tickets.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Sin tickets") }
        } else {
            LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(tickets, key = { it.id }) { ticket ->
                    Card {
                        Column(Modifier.fillMaxWidth().padding(12.dp)) {
                            Text(ticket.tipoNombre, fontWeight = FontWeight.Bold)
                            Text(
                                "De: ${ticket.usuarioNombre}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.outline
                            )
                            Text(ticket.descripcion, style = MaterialTheme.typography.bodyMedium)
                            Spacer(Modifier.height(8.dp))
                            if (operandoId == ticket.id) {
                                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                            } else {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    TicketEstados.TODOS.forEach { estado ->
                                        FilterChip(
                                            selected = ticket.estado == estado,
                                            onClick = { onCambiarEstado(ticket, estado) },
                                            label = { Text(estado.replace("_", " "), style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TiposAdminList(
    tipos: List<TicketTipoAdminDto>,
    operandoId: Int?,
    onEditar: (TicketTipoAdminDto) -> Unit,
    onToggleEstado: (TicketTipoAdminDto) -> Unit,
    onCrear: () -> Unit
) {
    Box(Modifier.fillMaxSize()) {
        if (tipos.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Sin tipos registrados") }
        } else {
            LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(tipos, key = { it.id }) { tipo ->
                    Card {
                        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(tipo.nombre, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            if (operandoId == tipo.id) {
                                CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
                            } else {
                                AssistChip(
                                    onClick = { onToggleEstado(tipo) },
                                    label = { Text(if (tipo.estado) "Activo" else "Inactivo", style = MaterialTheme.typography.labelSmall) },
                                    colors = AssistChipDefaults.assistChipColors(
                                        containerColor = if (tipo.estado) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                                    )
                                )
                                Spacer(Modifier.width(4.dp))
                                IconButton(onClick = { onEditar(tipo) }) { Icon(Icons.Default.Edit, "Editar") }
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(72.dp)) }
            }
        }
        FloatingActionButton(onClick = onCrear, modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)) {
            Icon(Icons.Default.Add, "Nuevo tipo")
        }
    }
}

@Composable
private fun FaqFormDialog(
    editando: FaqAdminDto?,
    guardando: Boolean,
    error: String?,
    onCrear: (CrearFaqDto) -> Unit,
    onActualizar: (Int, ActualizarFaqDto) -> Unit,
    onDismiss: () -> Unit
) {
    var pregunta by remember { mutableStateOf(editando?.pregunta ?: "") }
    var respuesta by remember { mutableStateOf(editando?.respuesta ?: "") }
    var categoria by remember { mutableStateOf(editando?.categoria ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (editando == null) "Nueva FAQ" else "Editar FAQ") },
        text = {
            Column {
                OutlinedTextField(value = pregunta, onValueChange = { pregunta = it }, label = { Text("Pregunta") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = respuesta, onValueChange = { respuesta = it }, label = { Text("Respuesta") },
                    minLines = 3, maxLines = 6, modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = categoria, onValueChange = { categoria = it }, label = { Text("Categoría (opcional)") }, modifier = Modifier.fillMaxWidth())
                if (error != null) {
                    Spacer(Modifier.height(4.dp))
                    Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !guardando && pregunta.isNotBlank() && respuesta.isNotBlank(),
                onClick = {
                    val categoriaFinal = categoria.takeIf { it.isNotBlank() }
                    if (editando == null) {
                        onCrear(CrearFaqDto(pregunta, respuesta, categoriaFinal, null, null))
                    } else {
                        onActualizar(editando.id, ActualizarFaqDto(pregunta, respuesta, categoriaFinal, editando.capabilityId, editando.wizard?.let {
                            WizardInputDto(it.titulo, it.pasos.map { paso -> WizardPasoInputDto(paso.orden, paso.texto, paso.imagenUrl) })
                        }, editando.rowVersion))
                    }
                }
            ) {
                if (guardando) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp) else Text("Guardar")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !guardando) { Text("Cancelar") } }
    )
}

@Composable
private fun TipoFormDialog(
    editando: TicketTipoAdminDto?,
    guardando: Boolean,
    error: String?,
    onCrear: (String) -> Unit,
    onActualizar: (Int, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var nombre by remember { mutableStateOf(editando?.nombre ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (editando == null) "Nuevo tipo" else "Editar tipo") },
        text = {
            Column {
                OutlinedTextField(value = nombre, onValueChange = { nombre = it }, label = { Text("Nombre") }, modifier = Modifier.fillMaxWidth())
                if (error != null) {
                    Spacer(Modifier.height(4.dp))
                    Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !guardando && nombre.isNotBlank(),
                onClick = {
                    if (editando == null) onCrear(nombre) else onActualizar(editando.id, nombre, editando.rowVersion)
                }
            ) {
                if (guardando) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp) else Text("Guardar")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !guardando) { Text("Cancelar") } }
    )
}
