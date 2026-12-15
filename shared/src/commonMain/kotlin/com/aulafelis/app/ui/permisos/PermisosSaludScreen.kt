package com.aulafelis.app.ui.permisos

import com.aulafelis.app.core.util.DateFormatters
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import com.aulafelis.app.core.archivos.ArchivoRef
import com.aulafelis.app.core.archivos.LocalSelectorArchivos
import com.aulafelis.app.ui.common.animateItemEntry
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import com.aulafelis.app.ui.common.AulaFelisSnackbarHost
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import com.aulafelis.app.ui.common.ShimmerCardList
import com.aulafelis.app.ui.common.anclaInformativa
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.aulafelis.app.ui.theme.AulaFelisStatusRed
import com.aulafelis.app.ui.theme.AulaFelisStatusPurple
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.koin.compose.viewmodel.koinViewModel
import com.aulafelis.app.data.network.dto.permisos.JustificacionSaludListaDto
import com.aulafelis.app.data.network.dto.permisos.PermisoSaludSalidaListaDto
import com.aulafelis.app.data.network.dto.permisos.SalonParaSaludDto
import com.aulafelis.app.data.network.dto.permisos.StudentForHealthDto
import com.aulafelis.app.data.network.dto.permisos.SymptomDto

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PermisosSaludScreen(
    onBack: () -> Unit,
    viewModel: PermisosSaludViewModel = koinViewModel()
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
            if (result == SnackbarResult.ActionPerformed) viewModel.recargarResumen()
        }
    }

    val esAdministrativo = viewModel.esAdministrativo
    var tabIndex by remember { mutableIntStateOf(0) }
    var showSalidaDialog by remember { mutableStateOf(false) }
    var showJustifDialog by remember { mutableStateOf(false) }

    Scaffold(
        snackbarHost = { AulaFelisSnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Permisos de Salud")
                        uiState.salonSeleccionado?.let {
                            Text(it.descripcion, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.recargarResumen() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refrescar")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
            )
        },
        floatingActionButton = {
            if (uiState.salonSeleccionado != null) {
                FloatingActionButton(onClick = {
                    if (tabIndex == 0) showSalidaDialog = true else showJustifDialog = true
                }) {
                    Icon(Icons.Default.Add, contentDescription = "Nuevo")
                }
            }
        }
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = initialLoadDone && uiState.isLoading,
            onRefresh = { viewModel.recargarResumen() },
            modifier = Modifier.fillMaxSize().padding(padding)
        ) {
            when {
                uiState.isLoading && !initialLoadDone -> ShimmerCardList(
                    count = 4,
                    modifier = Modifier.padding(top = 16.dp)
                )

                uiState.error != null && !initialLoadDone && uiState.salonSeleccionado == null -> Box(
                    Modifier.fillMaxSize().padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(uiState.error!!, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
                }

                // Admin sin salón seleccionado → selector
                esAdministrativo && uiState.salonSeleccionado == null ->
                    SelectorSalon(
                        salones = uiState.salones,
                        onSeleccionar = { viewModel.seleccionarSalon(it) }
                    )

                else -> Column(Modifier.fillMaxSize()) {
                    if (uiState.errorGuardado != null) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Text(uiState.errorGuardado!!, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    PrimaryTabRow(selectedTabIndex = tabIndex) {
                        Tab(selected = tabIndex == 0, onClick = { tabIndex = 0 }) {
                            Text("Salidas", modifier = Modifier.padding(12.dp).anclaInformativa("permisos_salud.tab_salidas"))
                        }
                        Tab(selected = tabIndex == 1, onClick = { tabIndex = 1 }) {
                            Text("Justificaciones", modifier = Modifier.padding(12.dp).anclaInformativa("permisos_salud.tab_justificaciones"))
                        }
                    }

                    when (tabIndex) {
                        0 -> TabSalidas(
                            salidas = uiState.resumen?.permisosSalida ?: emptyList(),
                            onEliminar = { viewModel.eliminarSalida(it) }
                        )
                        1 -> TabJustificaciones(
                            justificaciones = uiState.resumen?.justificaciones ?: emptyList(),
                            onEliminar = { viewModel.eliminarJustificacion(it) }
                        )
                    }
                }
            }
        }
    }

    // Diálogo nueva salida
    if (showSalidaDialog) {
        DialogNuevaSalida(
            estudiantes = uiState.estudiantes,
            sintomas = uiState.sintomas,
            guardando = uiState.guardando,
            onDismiss = { showSalidaDialog = false; viewModel.limpiarErrorGuardado() },
            onGuardar = { estudianteId, sintomas, detalle, obs ->
                viewModel.crearSalida(estudianteId, sintomas, detalle, obs) { showSalidaDialog = false }
            }
        )
    }

    // Diálogo nueva justificación
    if (showJustifDialog) {
        DialogNuevaJustificacion(
            estudiantes = uiState.estudiantes,
            guardando = uiState.guardando,
            onDismiss = { showJustifDialog = false; viewModel.limpiarErrorGuardado() },
            onGuardar = { estudianteId, fechas, obs, ref ->
                viewModel.crearJustificacion(
                    estudianteId, fechas, obs, ref
                ) { showJustifDialog = false }
            }
        )
    }
}

// ─── Selector de salón (solo admin) ──────────────────────────────────────────

@Composable
private fun SelectorSalon(
    salones: List<SalonParaSaludDto>,
    onSeleccionar: (SalonParaSaludDto) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Text("Selecciona un salón", style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 4.dp))
        }
        items(salones, key = { it.id }) { salon ->
            Card(modifier = Modifier.animateItem().fillMaxWidth(), onClick = { onSeleccionar(salon) }) {
                Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(salon.descripcion, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("${salon.cantidadEstudiantes} est.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        if (salones.isEmpty()) {
            item {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    Text("Sin salones disponibles", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

// ─── Tab Salidas ──────────────────────────────────────────────────────────────

@Composable
private fun TabSalidas(
    salidas: List<PermisoSaludSalidaListaDto>,
    onEliminar: (Int) -> Unit
) {
    if (salidas.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Sin permisos de salida hoy", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }
    LazyColumn(contentPadding = PaddingValues(12.dp, 8.dp, 12.dp, 88.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        itemsIndexed(salidas, key = { _, s -> s.id }) { index, salida ->
            Column(Modifier.animateItemEntry(index).animateItem()) {
                CardSalida(salida = salida, onEliminar = { onEliminar(salida.id) })
            }
        }
    }
}

@Composable
private fun CardSalida(salida: PermisoSaludSalidaListaDto, onEliminar: () -> Unit) {
    var confirmar by remember { mutableStateOf(false) }
    Card(modifier = Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(1.dp)) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(salida.estudianteNombre, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(salida.sintomasDisplay.ifBlank { salida.sintomas.joinToString(", ") },
                    style = MaterialTheme.typography.bodySmall, color = AulaFelisStatusRed)
                salida.sintomaDetalle?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(salida.horaSalida.take(5), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("· ${salida.profesorNombre}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            IconButton(onClick = { confirmar = true }, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Default.Delete, contentDescription = "Eliminar", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
            }
        }
    }
    if (confirmar) {
        AlertDialog(
            onDismissRequest = { confirmar = false },
            title = { Text("Eliminar permiso") },
            text = { Text("¿Eliminar el permiso de salida de ${salida.estudianteNombre}?") },
            confirmButton = {
                Button(onClick = { onEliminar(); confirmar = false },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)) { Text("Eliminar") }
            },
            dismissButton = { TextButton(onClick = { confirmar = false }) { Text("Cancelar") } }
        )
    }
}

// ─── Tab Justificaciones ──────────────────────────────────────────────────────

@Composable
private fun TabJustificaciones(
    justificaciones: List<JustificacionSaludListaDto>,
    onEliminar: (Int) -> Unit
) {
    if (justificaciones.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Sin justificaciones registradas", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }
    LazyColumn(contentPadding = PaddingValues(12.dp, 8.dp, 12.dp, 88.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(justificaciones, key = { it.id }) { justif ->
            Column(Modifier.animateItem()) {
                CardJustificacion(justif = justif, onEliminar = { onEliminar(justif.id) })
            }
        }
    }
}

@Composable
private fun CardJustificacion(justif: JustificacionSaludListaDto, onEliminar: () -> Unit) {
    var confirmar by remember { mutableStateOf(false) }
    Card(modifier = Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(1.dp)) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(justif.estudianteNombre, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text("${justif.dias.size} día(s) justificado(s)", style = MaterialTheme.typography.bodySmall, color = AulaFelisStatusPurple)
                justif.observacion?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                Text(justif.documentoNombre, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("· ${justif.profesorNombre}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = { confirmar = true }, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Default.Delete, contentDescription = "Eliminar", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
            }
        }
    }
    if (confirmar) {
        AlertDialog(
            onDismissRequest = { confirmar = false },
            title = { Text("Eliminar justificación") },
            text = { Text("¿Eliminar la justificación de ${justif.estudianteNombre}?") },
            confirmButton = {
                Button(onClick = { onEliminar(); confirmar = false },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)) { Text("Eliminar") }
            },
            dismissButton = { TextButton(onClick = { confirmar = false }) { Text("Cancelar") } }
        )
    }
}

// ─── Diálogo nueva salida ─────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DialogNuevaSalida(
    estudiantes: List<StudentForHealthDto>,
    sintomas: List<SymptomDto>,
    guardando: Boolean,
    onDismiss: () -> Unit,
    onGuardar: (estudianteId: Int, sintomas: List<String>, detalle: String?, obs: String?) -> Unit
) {
    var estudianteSeleccionado by remember { mutableStateOf<StudentForHealthDto?>(null) }
    var estudianteExpanded by remember { mutableStateOf(false) }
    val sintomasSeleccionados = remember { mutableStateListOf<String>() }
    var detalle by remember { mutableStateOf("") }
    var observacion by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Permiso de salida") },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.heightIn(max = 480.dp)) {
                item {
                    ExposedDropdownMenuBox(expanded = estudianteExpanded, onExpandedChange = { if (estudiantes.isNotEmpty()) estudianteExpanded = it }) {
                        OutlinedTextField(
                            value = estudianteSeleccionado?.nombreCompleto ?: "Seleccionar estudiante",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Estudiante") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = estudianteExpanded) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(expanded = estudianteExpanded, onDismissRequest = { estudianteExpanded = false }) {
                            estudiantes.forEach { est ->
                                DropdownMenuItem(
                                    text = { Text(est.nombreCompleto) },
                                    onClick = { estudianteSeleccionado = est; estudianteExpanded = false }
                                )
                            }
                        }
                    }
                }
                item {
                    Text("Síntomas", style = MaterialTheme.typography.labelMedium)
                }
                items(sintomas, key = { it.codigo }) { sintoma ->
                    Row(modifier = Modifier.animateItem(), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = sintomasSeleccionados.contains(sintoma.codigo),
                            onCheckedChange = { checked ->
                                if (checked) sintomasSeleccionados.add(sintoma.codigo)
                                else sintomasSeleccionados.remove(sintoma.codigo)
                            }
                        )
                        Text(sintoma.nombre, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                item {
                    OutlinedTextField(
                        value = detalle,
                        onValueChange = { detalle = it },
                        label = { Text("Detalle síntoma (opcional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        value = observacion,
                        onValueChange = { observacion = it },
                        label = { Text("Observación (opcional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onGuardar(
                        estudianteSeleccionado!!.id,
                        sintomasSeleccionados.toList(),
                        detalle.takeIf { it.isNotBlank() },
                        observacion.takeIf { it.isNotBlank() }
                    )
                },
                enabled = !guardando && estudianteSeleccionado != null && sintomasSeleccionados.isNotEmpty()
            ) {
                if (guardando) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                else Text("Registrar")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

// ─── Diálogo nueva justificación ──────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DialogNuevaJustificacion(
    estudiantes: List<StudentForHealthDto>,
    guardando: Boolean,
    onDismiss: () -> Unit,
    onGuardar: (estudianteId: Int, fechas: List<String>, obs: String?, ref: ArchivoRef) -> Unit
) {
    val selector = LocalSelectorArchivos.current
    var estudianteSeleccionado by remember { mutableStateOf<StudentForHealthDto?>(null) }
    var estudianteExpanded by remember { mutableStateOf(false) }
    var fechasTexto by remember { mutableStateOf("") }
    var observacion by remember { mutableStateOf("") }
    var documentoRef by remember { mutableStateOf<ArchivoRef?>(null) }
    var documentoNombre by remember { mutableStateOf("") }

    fun tomar(elegido: com.aulafelis.app.core.archivos.ArchivoElegido) {
        documentoRef = elegido.ref
        documentoNombre = elegido.nombre
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nueva justificación") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                ExposedDropdownMenuBox(expanded = estudianteExpanded, onExpandedChange = { if (estudiantes.isNotEmpty()) estudianteExpanded = it }) {
                    OutlinedTextField(
                        value = estudianteSeleccionado?.nombreCompleto ?: "Seleccionar estudiante",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Estudiante") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = estudianteExpanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(expanded = estudianteExpanded, onDismissRequest = { estudianteExpanded = false }) {
                        estudiantes.forEach { est ->
                            DropdownMenuItem(text = { Text(est.nombreCompleto) }, onClick = { estudianteSeleccionado = est; estudianteExpanded = false })
                        }
                    }
                }

                OutlinedTextField(
                    value = fechasTexto,
                    onValueChange = { fechasTexto = it },
                    label = { Text("Fechas (YYYY-MM-DD, separadas por coma)") },
                    placeholder = { Text("2026-05-10, 2026-05-11") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = observacion,
                    onValueChange = { observacion = it },
                    label = { Text("Observación (opcional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Adjuntar documento", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { selector.elegirDocumento("image/*") { tomar(it) } },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.AttachFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Archivo", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { selector.tomarFoto { tomar(it) } },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Cámara", maxLines = 1)
                    }
                }

                if (documentoNombre.isNotBlank()) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                if (documentoNombre.endsWith(".jpg") || documentoNombre.endsWith(".png")) Icons.Default.CameraAlt else Icons.Default.AttachFile,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                documentoNombre,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { documentoRef = null; documentoNombre = "" },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Quitar", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            val fechas = fechasTexto.split(",").map { it.trim() }.filter { it.isNotBlank() }
            Button(
                onClick = {
                    onGuardar(estudianteSeleccionado!!.id, fechas, observacion.takeIf { it.isNotBlank() }, documentoRef!!)
                },
                enabled = !guardando && estudianteSeleccionado != null && fechas.isNotEmpty() && documentoRef != null
            ) {
                if (guardando) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                else Text("Registrar")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}
