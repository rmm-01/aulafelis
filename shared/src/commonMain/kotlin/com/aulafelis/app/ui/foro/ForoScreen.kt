package com.aulafelis.app.ui.foro

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.koin.compose.viewmodel.koinViewModel
import com.aulafelis.app.data.network.dto.mensajeria.ConversacionDetalleDto
import com.aulafelis.app.data.network.dto.mensajeria.ConversacionListDto
import com.aulafelis.app.data.network.dto.mensajeria.MensajeDto
import com.aulafelis.app.domain.model.Rol
import com.aulafelis.app.ui.common.EmptyState
import com.aulafelis.app.ui.common.AulaFelisSnackbarHost
import com.aulafelis.app.ui.common.ShimmerCardList
import com.aulafelis.app.ui.common.ObservarError
import com.aulafelis.app.ui.common.anclaInformativa

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ForoScreen(
    onBack: () -> Unit,
    viewModel: ForoViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var showNuevoForo by remember { mutableStateOf(false) }

    val enConversacion = uiState.conversacionActual != null
    val enListaConversaciones = uiState.horarioSeleccionado != null && !enConversacion

    val snackbarHostState = remember { SnackbarHostState() }
    ObservarError(uiState.errorEnvio, snackbarHostState) { viewModel.limpiarErrorEnvio() }

    Scaffold(
        snackbarHost = { AulaFelisSnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        when {
                            enConversacion -> uiState.conversacionActual!!.asunto
                            enListaConversaciones -> uiState.horarioSeleccionado!!.cursoNombre
                            else -> "Foro"
                        }
                    )
                },
                navigationIcon = {
                    IconButton(onClick = {
                        when {
                            enConversacion -> viewModel.cerrarConversacion()
                            enListaConversaciones -> viewModel.volverAHorarios()
                            else -> onBack()
                        }
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
            )
        },
        floatingActionButton = {
            if (enListaConversaciones && viewModel.rol in (Rol.ADMINISTRATIVOS + Rol.PROFESOR)) {
                FloatingActionButton(onClick = { showNuevoForo = true }, modifier = Modifier.anclaInformativa("foro.nuevo_foro")) {
                    Icon(Icons.Default.Add, contentDescription = "Nuevo foro")
                }
            }
        }
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = uiState.isLoading && !uiState.horarios.isNullOrEmpty(),
            onRefresh = { viewModel.recargar() },
            modifier = Modifier.fillMaxSize().padding(padding)
        ) {
        when {
            uiState.isLoading && uiState.horarios.isNullOrEmpty() -> ShimmerCardList()

            uiState.error != null && uiState.horarioSeleccionado == null -> Box(
                Modifier.fillMaxSize().padding(padding).padding(16.dp), contentAlignment = Alignment.Center
            ) {
                Text(uiState.error!!, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
            }

            enConversacion -> ChatForo(
                conversacion = uiState.conversacionActual!!,
                enviando = uiState.enviando,
                alguienEscribiendo = uiState.alguienEscribiendo,
                nombreEscribiendo = uiState.nombreEscribiendo,
                hubReconectando = uiState.hubReconectando,
                hubRecienReconectado = uiState.hubRecienReconectado,
                padding = padding,
                onEnviar = { viewModel.enviarMensaje(it) },
                onTextoChange = { viewModel.notificarEscribiendo() }
            )

            enListaConversaciones -> ListaConversacionesForo(
                conversaciones = uiState.conversaciones,
                cargandoDetalle = uiState.cargandoDetalle,
                padding = padding,
                onAbrir = { viewModel.abrirConversacion(it) }
            )

            else -> ListaHorarios(
                horarios = uiState.horarios,
                padding = padding,
                onSeleccionar = { viewModel.seleccionarHorario(it) }
            )
        }
        }
    }

    if (showNuevoForo) {
        uiState.horarioSeleccionado?.let { horario ->
            DialogNuevoForo(
                cursoNombre = horario.cursoNombre,
                enviando = uiState.enviando,
                onDismiss = { showNuevoForo = false },
                onCrear = { asunto, msg ->
                    viewModel.crearForoConversacion(asunto, msg, horario.id) { showNuevoForo = false }
                }
            )
        }
    }
}

// ─── Lista de horarios ────────────────────────────────────────────────────────

@Composable
private fun ListaHorarios(
    horarios: List<HorarioForoItem>,
    padding: PaddingValues,
    onSeleccionar: (HorarioForoItem) -> Unit
) {
    if (horarios.isEmpty()) {
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Forum, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
                Text("Sin horarios asignados", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Text("Selecciona un curso", style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 4.dp))
        }
        items(horarios, key = { it.id }) { horario ->
            Card(modifier = Modifier.animateItem().fillMaxWidth(), onClick = { onSeleccionar(horario) },
                elevation = CardDefaults.cardElevation(2.dp)) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(
                        modifier = Modifier.size(40.dp).clip(CircleShape)
                            .then(Modifier.wrapContentSize()),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = CircleShape, modifier = Modifier.size(40.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(horario.cursoNombre.firstOrNull()?.toString() ?: "?",
                                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer)
                            }
                        }
                    }
                    Column(Modifier.weight(1f)) {
                        Text(horario.cursoNombre, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        if (horario.grado.isNotBlank()) {
                            Text("${horario.grado} ${horario.seccion}".trim(),
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

// ─── Lista de conversaciones del foro ────────────────────────────────────────

@Composable
private fun ListaConversacionesForo(
    conversaciones: List<ConversacionListDto>,
    cargandoDetalle: Boolean,
    padding: PaddingValues,
    onAbrir: (Int) -> Unit
) {
    if (cargandoDetalle) {
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    if (conversaciones.isEmpty()) {
        EmptyState(icon = Icons.Default.Forum, mensaje = "No hay conversaciones")
        return
    }
    LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(conversaciones, key = { it.id }) { conv ->
            Card(modifier = Modifier.animateItem().fillMaxWidth(), onClick = { onAbrir(conv.id) }, elevation = CardDefaults.cardElevation(1.dp)) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(conv.asunto, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        conv.ultimoMensajePreview?.let {
                            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Text(conv.creadorNombre, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (conv.mensajesNoLeidos > 0) {
                        Badge { Text(conv.mensajesNoLeidos.toString()) }
                    }
                }
            }
        }
    }
}

// ─── Chat del foro ────────────────────────────────────────────────────────────

@Composable
private fun ChatForo(
    conversacion: ConversacionDetalleDto,
    enviando: Boolean,
    alguienEscribiendo: Boolean,
    nombreEscribiendo: String?,
    hubReconectando: Boolean = false,
    hubRecienReconectado: Boolean = false,
    padding: PaddingValues,
    onEnviar: (String) -> Unit,
    onTextoChange: () -> Unit
) {
    var texto by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(conversacion.mensajes.size) {
        if (conversacion.mensajes.isNotEmpty()) listState.animateScrollToItem(conversacion.mensajes.size - 1)
    }

    Column(Modifier.fillMaxSize().padding(padding)) {
        com.aulafelis.app.ui.common.ConnectionStatusBanner(
            reconectando = hubReconectando,
            recienReconectado = hubRecienReconectado
        )
        LazyColumn(state = listState, modifier = Modifier.weight(1f), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(conversacion.mensajes, key = { it.id }) { msg ->
                Column(Modifier.animateItem()) {
                    BurbujaMensaje(msg)
                }
            }
        }
        if (alguienEscribiendo) {
            Text(
                "${nombreEscribiendo ?: "Alguien"} está escribiendo...",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 16.dp, bottom = 2.dp)
            )
        }
        Row(
            Modifier.fillMaxWidth().padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = texto,
                onValueChange = { texto = it; onTextoChange() },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Escribe un mensaje...") },
                maxLines = 3,
                shape = MaterialTheme.shapes.extraLarge
            )
            IconButton(
                onClick = { if (texto.isNotBlank()) { onEnviar(texto); texto = "" } },
                enabled = texto.isNotBlank() && !enviando,
                modifier = Modifier.size(48.dp)
            ) {
                if (enviando) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                else Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Enviar", tint = MaterialTheme.colorScheme.primary)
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
            Text(msg.remitenteNombre, style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 4.dp, bottom = 2.dp))
        }
        Surface(
            color = if (msg.esMio) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(
                topStart = if (msg.esMio) 16.dp else 4.dp, topEnd = if (msg.esMio) 4.dp else 16.dp,
                bottomStart = 16.dp, bottomEnd = 16.dp
            ),
            modifier = Modifier.widthIn(max = 280.dp)
        ) {
            Column(Modifier.padding(10.dp, 8.dp)) {
                Text(msg.contenido, style = MaterialTheme.typography.bodyMedium,
                    color = if (msg.esMio) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant)
                Text(msg.fechaEnvio.take(16).replace("T", " "), style = MaterialTheme.typography.labelSmall,
                    color = if (msg.esMio) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f)
                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.align(Alignment.End))
            }
        }
    }
}

// ─── Diálogo nuevo hilo de foro ───────────────────────────────────────────────

@Composable
private fun DialogNuevoForo(
    cursoNombre: String,
    enviando: Boolean,
    onDismiss: () -> Unit,
    onCrear: (asunto: String, mensajeInicial: String) -> Unit
) {
    var asunto by remember { mutableStateOf("") }
    var mensaje by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nuevo hilo — $cursoNombre") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = asunto,
                    onValueChange = { asunto = it },
                    label = { Text("Asunto") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = mensaje,
                    onValueChange = { mensaje = it },
                    label = { Text("Mensaje inicial (opcional)") },
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onCrear(asunto, mensaje) },
                enabled = !enviando && asunto.isNotBlank()
            ) {
                if (enviando) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                else Text("Crear")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}
