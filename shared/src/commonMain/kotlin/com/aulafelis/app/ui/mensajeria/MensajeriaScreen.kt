package com.aulafelis.app.ui.mensajeria

import com.aulafelis.app.ui.common.AvisoDatosGuardados
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.filled.Search
import com.aulafelis.app.ui.common.verticalScrollbar
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import com.aulafelis.app.ui.common.animateItemEntry
import com.aulafelis.app.ui.common.AulaFelisSnackbarHost
import com.aulafelis.app.ui.common.EmptyState
import com.aulafelis.app.ui.common.ShimmerCardList
import com.aulafelis.app.ui.common.anclaInformativa
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.koin.compose.viewmodel.koinViewModel
import com.aulafelis.app.data.network.dto.mensajeria.ConversacionDetalleDto
import com.aulafelis.app.data.network.dto.mensajeria.ConversacionListDto
import com.aulafelis.app.data.network.dto.mensajeria.DestinatariosDisponiblesDto
import com.aulafelis.app.data.network.dto.mensajeria.MensajeDto

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MensajeriaScreen(
    onBack: () -> Unit,
    viewModel: MensajeriaViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var initialLoadDone by remember { mutableStateOf(false) }
    if (!uiState.isLoading) initialLoadDone = true
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.error, initialLoadDone) {
        if (uiState.error != null && initialLoadDone) {
            val result = snackbarHostState.showSnackbar(
                message = uiState.error!!,
                actionLabel = "Reintentar",
                duration = SnackbarDuration.Long
            )
            if (result == SnackbarResult.ActionPerformed) viewModel.cargarConversaciones()
        }
    }

    var showNuevaDlg by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (viewModel.profesorPreseleccionado != null) {
            viewModel.cargarDestinatarios()
            showNuevaDlg = true
        }
    }

    // Navegar entre lista y detalle con BackHandler lógico
    if (uiState.conversacionActual != null) {
        ChatScreen(
            conv = uiState.conversacionActual!!,
            enviando = uiState.enviando,
            errorEnvio = uiState.errorEnvio,
            alguienEscribiendo = uiState.alguienEscribiendo,
            nombreEscribiendo = uiState.nombreEscribiendo,
            hubReconectando = uiState.hubReconectando,
            hubRecienReconectado = uiState.hubRecienReconectado,
            guardadoEnMs = uiState.guardadoEnMs,
            onBack = { viewModel.cerrarConversacion() },
            onEnviar = { viewModel.enviarMensaje(it) },
            onTyping = { viewModel.notificarEscribiendo() }
        )
        return
    }

    Scaffold(
        snackbarHost = { AulaFelisSnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Mensajería") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            viewModel.cargarDestinatarios()
                            showNuevaDlg = true
                        },
                        modifier = Modifier.anclaInformativa("mensajeria.nueva_conversacion")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Nueva conversación")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
            )
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
        com.aulafelis.app.ui.common.ConnectionStatusBanner(
            reconectando = uiState.hubReconectando,
            recienReconectado = uiState.hubRecienReconectado
        )
        PullToRefreshBox(
            isRefreshing = uiState.isLoading && initialLoadDone,
            onRefresh = { viewModel.cargarConversaciones() },
            modifier = Modifier.fillMaxSize()
        ) {
        when {
            uiState.isLoading && !initialLoadDone -> ShimmerCardList(
                count = 4,
                modifier = Modifier.padding(top = 16.dp)
            )
            uiState.error != null && !initialLoadDone -> Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(uiState.error!!, color = MaterialTheme.colorScheme.error)
                    Button(onClick = { viewModel.cargarConversaciones() }) { Text("Reintentar") }
                }
            }
            uiState.conversaciones.isEmpty() -> EmptyState(
                icon = Icons.Default.Forum,
                mensaje = "No hay conversaciones",
                accion = "Iniciar una nueva",
                onAccion = { viewModel.cargarDestinatarios(); showNuevaDlg = true }
            )
            else -> ListaConversaciones(
                conversaciones = uiState.conversaciones,
                cargandoDetalle = uiState.cargandoDetalle,
                guardadoEnMs = uiState.guardadoEnMs,
                onTap = { viewModel.abrirConversacion(it.id) }
            )
        }
        }
        }
    }

    if (showNuevaDlg) {
        NuevaConversacionDialog(
            destinatarios = uiState.destinatarios,
            enviando = uiState.enviando,
            nombrePreseleccionado = viewModel.profesorPreseleccionado,
            onDismiss = { showNuevaDlg = false },
            onCreate = { asunto, dnis, mensaje ->
                showNuevaDlg = false
                viewModel.crearConversacion(asunto, dnis, mensaje)
            }
        )
    }
}

// ─── Lista de conversaciones ──────────────────────────────────────────────────

@Composable
private fun ListaConversaciones(
    conversaciones: List<ConversacionListDto>,
    cargandoDetalle: Boolean,
    guardadoEnMs: Long? = null,
    onTap: (ConversacionListDto) -> Unit
) {
    var busquedaInput by remember { mutableStateOf("") }
    var busqueda by remember { mutableStateOf("") }

    LaunchedEffect(busquedaInput) {
        delay(300)
        busqueda = busquedaInput
    }

    val filtradas = remember(conversaciones, busqueda) {
        if (busqueda.isBlank()) conversaciones
        else conversaciones.filter {
            it.asunto.contains(busqueda, ignoreCase = true) ||
            it.creadorNombre.contains(busqueda, ignoreCase = true) ||
            it.ultimoMensajePreview?.contains(busqueda, ignoreCase = true) == true
        }
    }
    val listState = rememberLazyListState()

    Column(Modifier.fillMaxSize()) {
        AvisoDatosGuardados(guardadoEnMs, Modifier.padding(start = 12.dp, end = 12.dp, top = 8.dp))
        OutlinedTextField(
            value = busquedaInput,
            onValueChange = { busquedaInput = it },
            placeholder = { Text("Buscar conversación…", style = MaterialTheme.typography.bodySmall) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            textStyle = MaterialTheme.typography.bodySmall,
            shape = MaterialTheme.shapes.medium
        )
        Box(Modifier.fillMaxSize()) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize().verticalScrollbar(listState),
                contentPadding = PaddingValues(bottom = 12.dp)
            ) {
                itemsIndexed(filtradas, key = { _, conv -> conv.id }) { index, conv ->
                    Column(Modifier.animateItemEntry(index).animateItem()) {
                        ConversacionItem(conv = conv, onClick = { onTap(conv) })
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
                if (filtradas.isEmpty()) {
                    item {
                        Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            Text("Sin resultados", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            if (cargandoDetalle) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        }
    }
}

@Composable
private fun ConversacionItem(conv: ConversacionListDto, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Avatar con inicial
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Text(
                conv.creadorNombre.firstOrNull()?.uppercase() ?: "?",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                fontWeight = FontWeight.Bold
            )
        }

        Column(Modifier.weight(1f)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    conv.asunto,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (conv.mensajesNoLeidos > 0) FontWeight.Bold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                conv.ultimoMensajeFecha?.let { fecha ->
                    Text(
                        formatFecha(fecha),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    conv.ultimoMensajePreview ?: conv.creadorNombre,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (conv.mensajesNoLeidos > 0) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            conv.mensajesNoLeidos.toString(),
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

// ─── Chat (detalle conversación) ──────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChatScreen(
    conv: ConversacionDetalleDto,
    enviando: Boolean,
    errorEnvio: String?,
    alguienEscribiendo: Boolean = false,
    nombreEscribiendo: String? = null,
    hubReconectando: Boolean = false,
    hubRecienReconectado: Boolean = false,
    guardadoEnMs: Long? = null,
    onBack: () -> Unit,
    onEnviar: (String) -> Unit,
    onTyping: () -> Unit = {}
) {
    var texto by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(conv.mensajes.size) {
        if (conv.mensajes.isNotEmpty()) {
            listState.animateScrollToItem(conv.mensajes.size - 1)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(conv.asunto, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            "${conv.participantes.size} participantes",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                }
            )
        },
        bottomBar = {
            Column {
                if (alguienEscribiendo && nombreEscribiendo != null) {
                    Text(
                        "$nombreEscribiendo está escribiendo…",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
                    )
                }
                if (errorEnvio != null) {
                    Text(
                        errorEnvio,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = texto,
                        onValueChange = {
                            if (it.length <= 4000) {
                                texto = it
                                if (it.isNotBlank()) onTyping()
                            }
                        },
                        modifier = Modifier.weight(1f),
                        placeholder = { Text("Escribe un mensaje...") },
                        maxLines = 4,
                        shape = MaterialTheme.shapes.extraLarge
                    )
                    IconButton(
                        onClick = { if (texto.isNotBlank() && !enviando) { onEnviar(texto); texto = "" } },
                        enabled = texto.isNotBlank() && !enviando,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(
                                if (texto.isNotBlank() && !enviando) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                    ) {
                        if (enviando) {
                            CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        } else {
                            Icon(
                                Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Enviar",
                                tint = if (texto.isNotBlank()) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
        com.aulafelis.app.ui.common.ConnectionStatusBanner(
            reconectando = hubReconectando,
            recienReconectado = hubRecienReconectado
        )
        AvisoDatosGuardados(guardadoEnMs, Modifier.padding(start = 12.dp, end = 12.dp, top = 8.dp))
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(conv.mensajes, key = { it.id }) { msg ->
                Column(Modifier.animateItem()) {
                    BurbujaMensaje(msg = msg)
                }
            }
        }
        }
    }
}

@Composable
private fun BurbujaMensaje(msg: MensajeDto) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (msg.esMio) Alignment.End else Alignment.Start
    ) {
        if (!msg.esMio) {
            Text(
                msg.remitenteNombre,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, bottom = 2.dp)
            )
        }
        Box(
            modifier = Modifier
                .widthIn(max = 280.dp)
                .clip(
                    RoundedCornerShape(
                        topStart = 16.dp, topEnd = 16.dp,
                        bottomStart = if (msg.esMio) 16.dp else 4.dp,
                        bottomEnd = if (msg.esMio) 4.dp else 16.dp
                    )
                )
                .background(
                    if (msg.esMio) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.surfaceVariant
                )
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Column {
                Text(
                    msg.contenido,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (msg.esMio) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    formatHora(msg.fechaEnvio),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (msg.esMio) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f)
                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.align(Alignment.End)
                )
            }
        }
    }
}

// ─── Dialog nueva conversación ────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NuevaConversacionDialog(
    destinatarios: DestinatariosDisponiblesDto?,
    enviando: Boolean,
    nombrePreseleccionado: String? = null,
    onDismiss: () -> Unit,
    onCreate: (String, List<String>, String) -> Unit
) {
    var asunto by remember { mutableStateOf("") }
    var mensaje by remember { mutableStateOf("") }
    var dniSeleccionados by remember { mutableStateOf(setOf<String>()) }

    val todosDestinatarios = remember(destinatarios) {
        (destinatarios?.profesores ?: emptyList()) +
        (destinatarios?.estudiantes ?: emptyList()) +
        (destinatarios?.companeros ?: emptyList())
    }

    // La app solo conoce el nombre del profesor (los DTOs de horario/calificaciones del
    // estudiante no exponen su DNI); se hace match por nombre contra los destinatarios
    // recién cargados en cuanto llegan.
    LaunchedEffect(todosDestinatarios) {
        if (nombrePreseleccionado != null && dniSeleccionados.isEmpty()) {
            todosDestinatarios.firstOrNull { it.nombre.equals(nombrePreseleccionado, ignoreCase = true) }
                ?.let { dniSeleccionados = setOf(it.dni) }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nueva conversación") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = asunto,
                    onValueChange = { if (it.length <= 200) asunto = it },
                    label = { Text("Asunto") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.small
                )

                if (todosDestinatarios.isEmpty()) {
                    Text("Cargando destinatarios...", style = MaterialTheme.typography.bodySmall)
                } else {
                    Text("Destinatarios (${dniSeleccionados.size} seleccionados):", style = MaterialTheme.typography.labelMedium)
                    LazyColumn(modifier = Modifier.heightIn(max = 180.dp)) {
                        items(todosDestinatarios, key = { it.dni }) { dest ->
                            Row(
                                modifier = Modifier
                                    .animateItem()
                                    .fillMaxWidth()
                                    .clickable {
                                        dniSeleccionados = if (dest.dni in dniSeleccionados)
                                            dniSeleccionados - dest.dni
                                        else dniSeleccionados + dest.dni
                                    }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = dest.dni in dniSeleccionados,
                                    onCheckedChange = {
                                        dniSeleccionados = if (it) dniSeleccionados + dest.dni
                                        else dniSeleccionados - dest.dni
                                    }
                                )
                                Column {
                                    Text(dest.nombre, style = MaterialTheme.typography.bodySmall)
                                    dest.detalle?.let { detalle ->
                                        Text(detalle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = mensaje,
                    onValueChange = { if (it.length <= 4000) mensaje = it },
                    label = { Text("Mensaje inicial") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.small
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(asunto, dniSeleccionados.toList(), mensaje) },
                enabled = asunto.isNotBlank() && dniSeleccionados.isNotEmpty() && mensaje.isNotBlank() && !enviando
            ) {
                if (enviando) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                else Text("Crear")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

// ─── Helpers de fecha ─────────────────────────────────────────────────────────

private fun formatFecha(iso: String): String {
    return try {
        val t = iso.indexOf('T')
        if (t > 0) iso.substring(0, t).takeLast(5) else iso.take(10)
    } catch (_: Exception) { "" }
}

private fun formatHora(iso: String): String {
    return try {
        val t = iso.indexOf('T')
        if (t >= 0 && t + 6 <= iso.length) iso.substring(t + 1, t + 6) else ""
    } catch (_: Exception) { "" }
}
