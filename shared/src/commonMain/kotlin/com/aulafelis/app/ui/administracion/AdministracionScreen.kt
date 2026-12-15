package com.aulafelis.app.ui.administracion

import com.aulafelis.app.domain.model.PoliticaContrasena
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import com.aulafelis.app.ui.common.animateItemEntry
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import org.koin.compose.viewmodel.koinViewModel
import com.aulafelis.app.data.network.dto.administracion.*
import com.aulafelis.app.data.network.extensions.DuplicateNameMatchDto
import com.aulafelis.app.ui.common.ConfirmDiscardDialog
import com.aulafelis.app.ui.common.AulaFelisSnackbarHost
import com.aulafelis.app.ui.common.ObservarError
import com.aulafelis.app.ui.common.ObservarMensajeExito
import com.aulafelis.app.ui.common.ShimmerCardList
import com.aulafelis.app.ui.common.anclaInformativa

// ── Pantalla principal con 4 tabs ──

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdministracionScreen(
    onBack: () -> Unit,
    onAsignarSalones: (profesorId: Int) -> Unit = {},
    onAsignarCursos: (profesorId: Int) -> Unit = {},
    estudiantesVm: EstudiantesAdminViewModel = koinViewModel(),
    apoderadosVm: ApoderadosAdminViewModel = koinViewModel(),
    profesoresVm: ProfesoresAdminViewModel = koinViewModel(),
    directoresVm: DirectoresAdminViewModel = koinViewModel(),
    ayudaVm: AyudaAdminViewModel = koinViewModel()
) {
    var tabIndex by remember { mutableIntStateOf(0) }
    val tabs = listOf("Estudiantes", "Apoderados", "Profesores", "Directores", "Ayuda")
    val snackbarHostState = remember { SnackbarHostState() }

    val estState by estudiantesVm.uiState.collectAsState()
    val apoState by apoderadosVm.uiState.collectAsState()
    val profState by profesoresVm.uiState.collectAsState()
    val dirState by directoresVm.uiState.collectAsState()
    val ayudaState by ayudaVm.uiState.collectAsState()

    val anyDialogAbierto = estState.dialogAbierto || apoState.dialogAbierto || profState.dialogAbierto || dirState.dialogAbierto ||
        ayudaState.dialogFaqAbierto || ayudaState.dialogTipoAbierto
    var mostrarDescartarDialog by remember { mutableStateOf(false) }

    BackHandler(enabled = anyDialogAbierto) {
        mostrarDescartarDialog = true
    }

    if (mostrarDescartarDialog) {
        ConfirmDiscardDialog(
            onConfirm = {
                mostrarDescartarDialog = false
                when {
                    estState.dialogAbierto -> estudiantesVm.cerrarDialog()
                    apoState.dialogAbierto -> apoderadosVm.cerrarDialog()
                    profState.dialogAbierto -> profesoresVm.cerrarDialog()
                    dirState.dialogAbierto -> directoresVm.cerrarDialog()
                    ayudaState.dialogFaqAbierto -> ayudaVm.cerrarDialogFaq()
                    ayudaState.dialogTipoAbierto -> ayudaVm.cerrarDialogTipo()
                }
            },
            onDismiss = { mostrarDescartarDialog = false }
        )
    }

    ObservarMensajeExito(estState.mensajeExito, snackbarHostState) { estudiantesVm.limpiarMensajeExito() }
    ObservarMensajeExito(apoState.mensajeExito, snackbarHostState) { apoderadosVm.limpiarMensajeExito() }
    ObservarMensajeExito(profState.mensajeExito, snackbarHostState) { profesoresVm.limpiarMensajeExito() }
    ObservarMensajeExito(dirState.mensajeExito, snackbarHostState) { directoresVm.limpiarMensajeExito() }
    ObservarMensajeExito(ayudaState.mensajeExito, snackbarHostState) { ayudaVm.limpiarMensajeExito() }

    // eliminar se confirma desde un AlertDialog que se cierra al instante —
    // sin esto, un error ahí quedaba silencioso (sin diálogo abierto para mostrarlo inline)
    ObservarError(if (!estState.dialogAbierto) estState.errorGuardado else null, snackbarHostState) { estudiantesVm.limpiarErrorGuardado() }
    ObservarError(if (!apoState.dialogAbierto) apoState.errorGuardado else null, snackbarHostState) { apoderadosVm.limpiarErrorGuardado() }
    ObservarError(if (!profState.dialogAbierto) profState.errorGuardado else null, snackbarHostState) { profesoresVm.limpiarErrorGuardado() }
    ObservarError(if (!dirState.dialogAbierto) dirState.errorGuardado else null, snackbarHostState) { directoresVm.limpiarErrorGuardado() }
    ObservarError(if (!ayudaState.dialogFaqAbierto && !ayudaState.dialogTipoAbierto) ayudaState.errorGuardado else null, snackbarHostState) { ayudaVm.limpiarErrorGuardado() }

    Scaffold(
        snackbarHost = { AulaFelisSnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Administración") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver")
                    }
                },
                actions = {
                    if (tabIndex != 4) {
                        IconButton(onClick = {
                            when (tabIndex) {
                                0 -> estudiantesVm.abrirDialogCrear()
                                1 -> apoderadosVm.abrirDialogCrear()
                                2 -> profesoresVm.abrirDialogCrear()
                                3 -> directoresVm.abrirDialogCrear()
                            }
                        }) {
                            Icon(Icons.Default.Add, "Crear")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
            )
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            SecondaryScrollableTabRow(selectedTabIndex = tabIndex) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = index == tabIndex,
                        onClick = { tabIndex = index },
                        text = { Text(title) }
                    )
                }
            }

            when (tabIndex) {
                0 -> EstudiantesTab(estudiantesVm, estudiantesVm.sedeId)
                1 -> ApoderadosTab(apoderadosVm, apoderadosVm.sedeId)
                2 -> ProfesoresTab(profesoresVm, profesoresVm.sedeId, onAsignarSalones, onAsignarCursos)
                3 -> DirectoresTab(directoresVm, directoresVm.sedeId)
                4 -> AyudaAdminTab(ayudaVm)
            }
        }
    }
}

// ── Estudiantes Tab ──

@Composable
private fun EstudiantesTab(viewModel: EstudiantesAdminViewModel, sedeId: Int) {
    val uiState by viewModel.uiState.collectAsState()
    val busqueda by viewModel.busqueda.collectAsState()
    var confirmarEliminar by remember { mutableStateOf<EstudianteListaDto?>(null) }

    Column(Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = busqueda,
            onValueChange = { viewModel.buscar(it) },
            placeholder = { Text("Buscar por nombre o DNI...") },
            leadingIcon = { Icon(Icons.Default.Search, null) },
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            singleLine = true
        )

        when {
            uiState.isLoading -> ShimmerCardList()
            uiState.error != null -> {
                Column(
                    Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(uiState.error!!, color = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = { viewModel.cargar() }) { Text("Reintentar") }
                }
            }
            uiState.filtrados.isEmpty() -> {
                Column(
                    Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Default.Person, null, Modifier.size(64.dp), tint = MaterialTheme.colorScheme.outline)
                    Spacer(Modifier.height(8.dp))
                    Text("Sin estudiantes", style = MaterialTheme.typography.bodyLarge)
                }
            }
            else -> {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(uiState.filtrados, key = { _, item -> item.id }) { index, estudiante ->
                        EstudianteCard(
                            modifier = Modifier.animateItemEntry(index).animateItem(),
                            estudiante = estudiante,
                            eliminando = uiState.operandoId == estudiante.id,
                            onEditar = { viewModel.abrirDialogEditar(estudiante) },
                            onEliminar = { confirmarEliminar = estudiante },
                            onToggleEstado = { viewModel.toggleEstado(estudiante) }
                        )
                    }
                }
            }
        }
    }

    if (uiState.dialogAbierto) {
        EstudianteFormDialog(
            editando = uiState.editando,
            sedeId = sedeId,
            sedes = uiState.sedes,
            guardando = uiState.guardando,
            error = uiState.errorGuardado,
            onCrear = { viewModel.crear(it) },
            onActualizar = { id, req -> viewModel.actualizar(id, req) },
            onDismiss = { viewModel.cerrarDialog() }
        )
    }

    uiState.duplicadoDetectado?.let { match ->
        DuplicadoNombreDialog(match, onConfirmar = { viewModel.confirmarDuplicadoYGuardar() }, onCancelar = { viewModel.cancelarDuplicado() })
    }

    confirmarEliminar?.let { est ->
        AlertDialog(
            onDismissRequest = { confirmarEliminar = null },
            title = { Text("Eliminar estudiante") },
            text = { Text("¿Eliminar a ${est.nombreCompleto}?") },
            confirmButton = {
                TextButton(onClick = { viewModel.eliminar(est.id); confirmarEliminar = null }) {
                    Text("Eliminar", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmarEliminar = null }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun EstudianteCard(
    modifier: Modifier = Modifier,
    estudiante: EstudianteListaDto,
    eliminando: Boolean,
    onEditar: () -> Unit,
    onEliminar: () -> Unit,
    onToggleEstado: () -> Unit
) {
    Card(modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(estudiante.nombreCompleto, fontWeight = FontWeight.Bold)
                Text("DNI: ${estudiante.dni}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                if (estudiante.grado != null) {
                    Text(
                        "${estudiante.grado} ${estudiante.seccion ?: ""}".trim(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            }
            AssistChip(
                onClick = onToggleEstado,
                label = { Text(if (estudiante.estado) "Activo" else "Inactivo", style = MaterialTheme.typography.labelSmall) },
                colors = AssistChipDefaults.assistChipColors(
                    containerColor = if (estudiante.estado) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                )
            )
            Spacer(Modifier.width(4.dp))
            if (eliminando) {
                CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
            } else {
                IconButton(onClick = onEditar) { Icon(Icons.Default.Edit, "Editar") }
                IconButton(onClick = onEliminar) {
                    Icon(Icons.Default.Delete, "Eliminar", tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
private fun EstudianteFormDialog(
    editando: EstudianteListaDto?,
    sedeId: Int,
    sedes: List<SedeSimpleDto>,
    guardando: Boolean,
    error: String?,
    onCrear: (CrearEstudianteRequest) -> Unit,
    onActualizar: (Int, ActualizarEstudianteRequest) -> Unit,
    onDismiss: () -> Unit
) {
    val esEdicion = editando != null
    val partes = editando?.nombreCompleto?.split(" ", limit = 2) ?: listOf("", "")
    var dni by remember { mutableStateOf(editando?.dni ?: "") }
    var nombres by remember { mutableStateOf(if (esEdicion) partes.getOrElse(1) { "" } else "") }
    var apellidos by remember { mutableStateOf(if (esEdicion) partes.getOrElse(0) { "" } else "") }
    var grado by remember { mutableStateOf(editando?.grado ?: "") }
    var seccion by remember { mutableStateOf(editando?.seccion ?: "") }
    var contrasena by remember { mutableStateOf("") }
    var selectedSedeId by remember { mutableIntStateOf(sedeId) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (esEdicion) "Editar Estudiante" else "Crear Estudiante") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!esEdicion) {
                    OutlinedTextField(
                        value = dni, onValueChange = { if (it.length <= 8) dni = it },
                        label = { Text("DNI") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = nombres, onValueChange = { nombres = it },
                    label = { Text("Nombres") }, modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = apellidos, onValueChange = { apellidos = it },
                    label = { Text("Apellidos") }, modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = grado, onValueChange = { grado = it },
                        label = { Text("Grado") }, modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = seccion, onValueChange = { seccion = it },
                        label = { Text("Sección") }, modifier = Modifier.weight(1f)
                    )
                }
                if (sedes.size > 1) {
                    SedeSelector(sedes = sedes, selectedId = selectedSedeId, onSelected = { selectedSedeId = it })
                }
                OutlinedTextField(
                    value = contrasena, onValueChange = { contrasena = PoliticaContrasena.normalizar(it) },
                    label = { Text(if (esEdicion) "Nueva contraseña (opcional)" else "Contraseña") },
                    supportingText = { Text(PoliticaContrasena.AYUDA) },
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
                error?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (editando != null) {
                        onActualizar(editando.id, ActualizarEstudianteRequest(
                            nombres = nombres, apellidos = apellidos,
                            grado = grado.ifBlank { null }, seccion = seccion.ifBlank { null },
                            sedeId = selectedSedeId,
                            contrasena = contrasena.ifBlank { null },
                            estado = editando.estado,
                            rowVersion = editando.rowVersion ?: ""
                        ))
                    } else {
                        onCrear(CrearEstudianteRequest(
                            dni = dni, nombres = nombres, apellidos = apellidos,
                            grado = grado.ifBlank { null }, seccion = seccion.ifBlank { null },
                            sedeId = selectedSedeId,
                            contrasena = contrasena.ifBlank { null }
                        ))
                    }
                },
                enabled = !guardando && nombres.isNotBlank() && apellidos.isNotBlank() && (esEdicion || dni.length == 8)
            ) {
                if (guardando) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                else Text(if (esEdicion) "Guardar" else "Crear")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

// ── Apoderados Tab ──

@Composable
private fun ApoderadosTab(viewModel: ApoderadosAdminViewModel, sedeId: Int) {
    val uiState by viewModel.uiState.collectAsState()
    val busqueda by viewModel.busqueda.collectAsState()
    var confirmarEliminar by remember { mutableStateOf<ApoderadoListaDto?>(null) }

    Column(Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = busqueda,
            onValueChange = { viewModel.buscar(it) },
            placeholder = { Text("Buscar por nombre o DNI...") },
            leadingIcon = { Icon(Icons.Default.Search, null) },
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            singleLine = true
        )

        when {
            uiState.isLoading -> ShimmerCardList()
            uiState.error != null -> {
                Column(
                    Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(uiState.error!!, color = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = { viewModel.cargar() }) { Text("Reintentar") }
                }
            }
            uiState.filtrados.isEmpty() -> {
                Column(
                    Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Default.SupervisorAccount, null, Modifier.size(64.dp), tint = MaterialTheme.colorScheme.outline)
                    Spacer(Modifier.height(8.dp))
                    Text("Sin apoderados", style = MaterialTheme.typography.bodyLarge)
                }
            }
            else -> {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(uiState.filtrados, key = { _, item -> item.id }) { index, apoderado ->
                        ApoderadoCard(
                            modifier = Modifier.animateItemEntry(index).animateItem(),
                            apoderado = apoderado,
                            eliminando = uiState.operandoId == apoderado.id,
                            onEditar = { viewModel.abrirDialogEditar(apoderado) },
                            onEliminar = { confirmarEliminar = apoderado },
                            onToggleEstado = { viewModel.toggleEstado(apoderado) }
                        )
                    }
                }
            }
        }
    }

    if (uiState.dialogAbierto) {
        ApoderadoFormDialog(
            editando = uiState.editando,
            sedeId = sedeId,
            sedes = uiState.sedes,
            guardando = uiState.guardando,
            error = uiState.errorGuardado,
            onCrear = { viewModel.crear(it) },
            onActualizar = { id, req -> viewModel.actualizar(id, req) },
            onDismiss = { viewModel.cerrarDialog() }
        )
    }

    uiState.duplicadoDetectado?.let { match ->
        DuplicadoNombreDialog(match, onConfirmar = { viewModel.confirmarDuplicadoYGuardar() }, onCancelar = { viewModel.cancelarDuplicado() })
    }

    confirmarEliminar?.let { apo ->
        AlertDialog(
            onDismissRequest = { confirmarEliminar = null },
            title = { Text("Eliminar apoderado") },
            text = { Text("¿Eliminar a ${apo.nombreCompleto}?") },
            confirmButton = {
                TextButton(onClick = { viewModel.eliminar(apo.id); confirmarEliminar = null }) {
                    Text("Eliminar", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmarEliminar = null }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun ApoderadoCard(
    modifier: Modifier = Modifier,
    apoderado: ApoderadoListaDto,
    eliminando: Boolean,
    onEditar: () -> Unit,
    onEliminar: () -> Unit,
    onToggleEstado: () -> Unit
) {
    Card(modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(apoderado.nombreCompleto, fontWeight = FontWeight.Bold)
                Text("DNI: ${apoderado.dni}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                if (apoderado.cantidadHijos > 0) {
                    Text(
                        "${apoderado.cantidadHijos} hijo(s)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                apoderado.correo?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                }
            }
            AssistChip(
                onClick = onToggleEstado,
                label = { Text(if (apoderado.estado) "Activo" else "Inactivo", style = MaterialTheme.typography.labelSmall) },
                colors = AssistChipDefaults.assistChipColors(
                    containerColor = if (apoderado.estado) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                )
            )
            Spacer(Modifier.width(4.dp))
            if (eliminando) {
                CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
            } else {
                IconButton(onClick = onEditar) { Icon(Icons.Default.Edit, "Editar") }
                IconButton(onClick = onEliminar) {
                    Icon(Icons.Default.Delete, "Eliminar", tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
private fun ApoderadoFormDialog(
    editando: ApoderadoListaDto?,
    sedeId: Int,
    sedes: List<SedeSimpleDto>,
    guardando: Boolean,
    error: String?,
    onCrear: (CrearApoderadoRequest) -> Unit,
    onActualizar: (Int, ActualizarApoderadoRequest) -> Unit,
    onDismiss: () -> Unit
) {
    val esEdicion = editando != null
    val partes = editando?.nombreCompleto?.split(" ", limit = 2) ?: listOf("", "")
    var dni by remember { mutableStateOf(editando?.dni ?: "") }
    var nombres by remember { mutableStateOf(if (esEdicion) partes.getOrElse(1) { "" } else "") }
    var apellidos by remember { mutableStateOf(if (esEdicion) partes.getOrElse(0) { "" } else "") }
    var telefono by remember { mutableStateOf(editando?.telefono ?: "") }
    var correo by remember { mutableStateOf(editando?.correo ?: "") }
    var contrasena by remember { mutableStateOf("") }
    var selectedSedeId by remember { mutableIntStateOf(sedeId) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (esEdicion) "Editar Apoderado" else "Crear Apoderado") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!esEdicion) {
                    OutlinedTextField(
                        value = dni, onValueChange = { if (it.length <= 8) dni = it },
                        label = { Text("DNI") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = nombres, onValueChange = { nombres = it },
                    label = { Text("Nombres") }, modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = apellidos, onValueChange = { apellidos = it },
                    label = { Text("Apellidos") }, modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = telefono, onValueChange = { telefono = it },
                    label = { Text("Teléfono") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = correo, onValueChange = { correo = it },
                    label = { Text("Correo") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth()
                )
                if (sedes.size > 1) {
                    SedeSelector(sedes = sedes, selectedId = selectedSedeId, onSelected = { selectedSedeId = it })
                }
                OutlinedTextField(
                    value = contrasena, onValueChange = { contrasena = PoliticaContrasena.normalizar(it) },
                    label = { Text(if (esEdicion) "Nueva contraseña (opcional)" else "Contraseña") },
                    supportingText = { Text(PoliticaContrasena.AYUDA) },
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
                error?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (editando != null) {
                        onActualizar(editando.id, ActualizarApoderadoRequest(
                            nombres = nombres, apellidos = apellidos,
                            telefono = telefono.ifBlank { null },
                            correo = correo.ifBlank { null },
                            contrasena = contrasena.ifBlank { null },
                            estado = editando.estado,
                            sedeId = selectedSedeId,
                            rowVersion = editando.rowVersion ?: ""
                        ))
                    } else {
                        onCrear(CrearApoderadoRequest(
                            dni = dni, nombres = nombres, apellidos = apellidos,
                            telefono = telefono.ifBlank { null },
                            correo = correo.ifBlank { null },
                            contrasena = contrasena,
                            sedeId = selectedSedeId
                        ))
                    }
                },
                enabled = !guardando && nombres.isNotBlank() && apellidos.isNotBlank()
                    && (esEdicion || (dni.length == 8 && contrasena.isNotBlank()))
            ) {
                if (guardando) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                else Text(if (esEdicion) "Guardar" else "Crear")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

// ── Profesores Tab ──

@Composable
private fun ProfesoresTab(
    viewModel: ProfesoresAdminViewModel,
    sedeId: Int,
    onAsignarSalones: (profesorId: Int) -> Unit,
    onAsignarCursos: (profesorId: Int) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val busqueda by viewModel.busqueda.collectAsState()
    var confirmarEliminar by remember { mutableStateOf<ProfesorListaDto?>(null) }

    Column(Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = busqueda,
            onValueChange = { viewModel.buscar(it) },
            placeholder = { Text("Buscar por nombre o DNI...") },
            leadingIcon = { Icon(Icons.Default.Search, null) },
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            singleLine = true
        )

        when {
            uiState.isLoading -> ShimmerCardList()
            uiState.error != null -> {
                Column(
                    Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(uiState.error!!, color = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = { viewModel.cargar() }) { Text("Reintentar") }
                }
            }
            uiState.filtrados.isEmpty() -> {
                Column(
                    Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Default.School, null, Modifier.size(64.dp), tint = MaterialTheme.colorScheme.outline)
                    Spacer(Modifier.height(8.dp))
                    Text("Sin profesores", style = MaterialTheme.typography.bodyLarge)
                }
            }
            else -> {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(uiState.filtrados, key = { _, item -> item.id }) { index, profesor ->
                        PersonaSimpleCard(
                            modifier = Modifier.animateItemEntry(index).animateItem(),
                            nombre = profesor.nombreCompleto,
                            dni = profesor.dni,
                            subtitulo = profesor.sede,
                            estado = profesor.estado,
                            eliminando = uiState.operandoId == profesor.id,
                            onEditar = { viewModel.abrirDialogEditar(profesor) },
                            onEliminar = { confirmarEliminar = profesor },
                            onToggleEstado = { viewModel.toggleEstado(profesor) },
                            accionesExtra = listOf(
                                AccionMenu("Asignar salones", Icons.Default.MeetingRoom) {
                                    onAsignarSalones(profesor.id)
                                },
                                AccionMenu("Asignar cursos", Icons.Default.MenuBook) {
                                    onAsignarCursos(profesor.id)
                                }
                            )
                        )
                    }
                }
            }
        }
    }

    if (uiState.dialogAbierto) {
        PersonaSimpleFormDialog(
            tipo = "Profesor",
            editando = uiState.editando?.let { PersonaSimpleEditable(it.id, it.dni, it.nombreCompleto, it.estado, it.rowVersion) },
            sedeId = sedeId,
            sedes = uiState.sedes,
            guardando = uiState.guardando,
            error = uiState.errorGuardado,
            onCrear = { dni, nombres, apellidos, contrasena, selectedSedeId ->
                viewModel.crear(CrearProfesorRequest(dni = dni, nombres = nombres, apellidos = apellidos, sedeId = selectedSedeId, contrasena = contrasena))
            },
            onActualizar = { id, nombres, apellidos, contrasena, estado, rowVersion, selectedSedeId ->
                viewModel.actualizar(id, ActualizarProfesorRequest(nombres = nombres, apellidos = apellidos, sedeId = selectedSedeId, contrasena = contrasena, estado = estado, rowVersion = rowVersion))
            },
            onDismiss = { viewModel.cerrarDialog() }
        )
    }

    uiState.duplicadoDetectado?.let { match ->
        DuplicadoNombreDialog(match, onConfirmar = { viewModel.confirmarDuplicadoYGuardar() }, onCancelar = { viewModel.cancelarDuplicado() })
    }

    confirmarEliminar?.let { prof ->
        AlertDialog(
            onDismissRequest = { confirmarEliminar = null },
            title = { Text("Eliminar profesor") },
            text = { Text("¿Eliminar a ${prof.nombreCompleto}?") },
            confirmButton = {
                TextButton(onClick = { viewModel.eliminar(prof.id); confirmarEliminar = null }) {
                    Text("Eliminar", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmarEliminar = null }) { Text("Cancelar") } }
        )
    }
}

// ── Directores Tab ──

@Composable
private fun DirectoresTab(viewModel: DirectoresAdminViewModel, sedeId: Int) {
    val uiState by viewModel.uiState.collectAsState()
    val busqueda by viewModel.busqueda.collectAsState()
    var confirmarEliminar by remember { mutableStateOf<DirectorListaDto?>(null) }

    Column(Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = busqueda,
            onValueChange = { viewModel.buscar(it) },
            placeholder = { Text("Buscar por nombre o DNI...") },
            leadingIcon = { Icon(Icons.Default.Search, null) },
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            singleLine = true
        )

        when {
            uiState.isLoading -> ShimmerCardList()
            uiState.error != null -> {
                Column(
                    Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(uiState.error!!, color = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = { viewModel.cargar() }) { Text("Reintentar") }
                }
            }
            uiState.filtrados.isEmpty() -> {
                Column(
                    Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Default.AdminPanelSettings, null, Modifier.size(64.dp), tint = MaterialTheme.colorScheme.outline)
                    Spacer(Modifier.height(8.dp))
                    Text("Sin directores", style = MaterialTheme.typography.bodyLarge)
                }
            }
            else -> {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(uiState.filtrados, key = { _, item -> item.id }) { index, director ->
                        PersonaSimpleCard(
                            modifier = Modifier.animateItemEntry(index).animateItem(),
                            nombre = director.nombreCompleto,
                            dni = director.dni,
                            subtitulo = director.sede,
                            estado = director.estado,
                            eliminando = uiState.operandoId == director.id,
                            onEditar = { viewModel.abrirDialogEditar(director) },
                            onEliminar = { confirmarEliminar = director },
                            onToggleEstado = { viewModel.toggleEstado(director) }
                        )
                    }
                }
            }
        }
    }

    if (uiState.dialogAbierto) {
        PersonaSimpleFormDialog(
            tipo = "Director",
            editando = uiState.editando?.let { PersonaSimpleEditable(it.id, it.dni, it.nombreCompleto, it.estado, it.rowVersion) },
            sedeId = sedeId,
            sedes = uiState.sedes,
            guardando = uiState.guardando,
            error = uiState.errorGuardado,
            onCrear = { dni, nombres, apellidos, contrasena, selectedSedeId ->
                viewModel.crear(CrearDirectorRequest(dni = dni, nombres = nombres, apellidos = apellidos, sedeId = selectedSedeId, contrasena = contrasena))
            },
            onActualizar = { id, nombres, apellidos, contrasena, estado, rowVersion, selectedSedeId ->
                viewModel.actualizar(id, ActualizarDirectorRequest(nombres = nombres, apellidos = apellidos, sedeId = selectedSedeId, contrasena = contrasena, estado = estado, rowVersion = rowVersion))
            },
            onDismiss = { viewModel.cerrarDialog() }
        )
    }

    uiState.duplicadoDetectado?.let { match ->
        DuplicadoNombreDialog(match, onConfirmar = { viewModel.confirmarDuplicadoYGuardar() }, onCancelar = { viewModel.cancelarDuplicado() })
    }

    confirmarEliminar?.let { dir ->
        AlertDialog(
            onDismissRequest = { confirmarEliminar = null },
            title = { Text("Eliminar director") },
            text = { Text("¿Eliminar a ${dir.nombreCompleto}?") },
            confirmButton = {
                TextButton(onClick = { viewModel.eliminar(dir.id); confirmarEliminar = null }) {
                    Text("Eliminar", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmarEliminar = null }) { Text("Cancelar") } }
        )
    }
}

// ── Diálogo de confirmación de nombre duplicado (DUPLICATE_NAME_MATCH) ──

@Composable
private fun DuplicadoNombreDialog(
    match: DuplicateNameMatchDto,
    onConfirmar: () -> Unit,
    onCancelar: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text("Posible nombre duplicado", modifier = Modifier.anclaInformativa("administracion.duplicado")) },
        text = {
            Text(
                "Ya existe un registro activo con este nombre" +
                    (match.grado?.let { g -> " en $g${match.seccion?.let { " \"$it\"" } ?: ""}" } ?: "") +
                    " (DNI termina en ${match.dniPartial}). ¿Es una persona distinta (homónimo)?"
            )
        },
        confirmButton = { TextButton(onClick = onConfirmar) { Text("Sí, continuar") } },
        dismissButton = { TextButton(onClick = onCancelar) { Text("Cancelar") } }
    )
}

// ── Composables reutilizables para Profesor/Director (misma estructura simple) ──

private data class PersonaSimpleEditable(
    val id: Int,
    val dni: String,
    val nombreCompleto: String,
    val estado: Boolean,
    val rowVersion: String?
)

/**
 * Una accion que aparece en el menu de tres puntos de [PersonaSimpleCard].
 *
 * Existe porque la card la comparten Profesores y Directores: las acciones propias de un rol
 * entran por aqui en vez de sumar parametros que el otro tab tendria que ignorar.
 */
private data class AccionMenu(
    val etiqueta: String,
    val icono: ImageVector,
    val onClick: () -> Unit
)

@Composable
private fun PersonaSimpleCard(
    modifier: Modifier = Modifier,
    nombre: String,
    dni: String,
    subtitulo: String?,
    estado: Boolean,
    eliminando: Boolean,
    onEditar: () -> Unit,
    onEliminar: () -> Unit,
    onToggleEstado: () -> Unit,
    accionesExtra: List<AccionMenu> = emptyList()
) {
    Card(modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(nombre, fontWeight = FontWeight.Bold)
                Text("DNI: $dni", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                subtitulo?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                }
            }
            AssistChip(
                onClick = onToggleEstado,
                label = { Text(if (estado) "Activo" else "Inactivo", style = MaterialTheme.typography.labelSmall) },
                colors = AssistChipDefaults.assistChipColors(
                    containerColor = if (estado) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                )
            )
            Spacer(Modifier.width(4.dp))
            if (eliminando) {
                CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
            } else {
                IconButton(onClick = onEditar) { Icon(Icons.Default.Edit, "Editar") }
                IconButton(onClick = onEliminar) {
                    Icon(Icons.Default.Delete, "Eliminar", tint = MaterialTheme.colorScheme.error)
                }
                // Las acciones extra van a un menú y no a más iconos en la fila: con cuatro
                // botones el nombre pierde el ancho que necesita para no truncarse.
                if (accionesExtra.isNotEmpty()) {
                    var menuAbierto by remember { mutableStateOf(false) }
                    Box {
                        IconButton(onClick = { menuAbierto = true }) {
                            Icon(Icons.Default.MoreVert, "Más acciones")
                        }
                        DropdownMenu(
                            expanded = menuAbierto,
                            onDismissRequest = { menuAbierto = false }
                        ) {
                            accionesExtra.forEach { accion ->
                                DropdownMenuItem(
                                    text = { Text(accion.etiqueta) },
                                    leadingIcon = { Icon(accion.icono, null) },
                                    onClick = {
                                        menuAbierto = false
                                        accion.onClick()
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PersonaSimpleFormDialog(
    tipo: String,
    editando: PersonaSimpleEditable?,
    sedeId: Int,
    sedes: List<SedeSimpleDto>,
    guardando: Boolean,
    error: String?,
    onCrear: (dni: String, nombres: String, apellidos: String, contrasena: String, sedeId: Int) -> Unit,
    onActualizar: (id: Int, nombres: String, apellidos: String, contrasena: String?, estado: Boolean, rowVersion: String, sedeId: Int) -> Unit,
    onDismiss: () -> Unit
) {
    val esEdicion = editando != null
    val partes = editando?.nombreCompleto?.split(" ", limit = 2) ?: listOf("", "")
    var dni by remember { mutableStateOf(editando?.dni ?: "") }
    var nombres by remember { mutableStateOf(if (esEdicion) partes.getOrElse(1) { "" } else "") }
    var apellidos by remember { mutableStateOf(if (esEdicion) partes.getOrElse(0) { "" } else "") }
    var contrasena by remember { mutableStateOf("") }
    var selectedSedeId by remember { mutableIntStateOf(sedeId) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (esEdicion) "Editar $tipo" else "Crear $tipo") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!esEdicion) {
                    OutlinedTextField(
                        value = dni, onValueChange = { if (it.length <= 8) dni = it },
                        label = { Text("DNI") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = nombres, onValueChange = { nombres = it },
                    label = { Text("Nombres") }, modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = apellidos, onValueChange = { apellidos = it },
                    label = { Text("Apellidos") }, modifier = Modifier.fillMaxWidth()
                )
                if (sedes.size > 1) {
                    SedeSelector(sedes = sedes, selectedId = selectedSedeId, onSelected = { selectedSedeId = it })
                }
                OutlinedTextField(
                    value = contrasena, onValueChange = { contrasena = PoliticaContrasena.normalizar(it) },
                    label = { Text(if (esEdicion) "Nueva contraseña (opcional)" else "Contraseña") },
                    supportingText = { Text(PoliticaContrasena.AYUDA) },
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
                error?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (editando != null) {
                        onActualizar(editando.id, nombres, apellidos, contrasena.ifBlank { null }, editando.estado, editando.rowVersion ?: "", selectedSedeId)
                    } else {
                        onCrear(dni, nombres, apellidos, contrasena, selectedSedeId)
                    }
                },
                enabled = !guardando && nombres.isNotBlank() && apellidos.isNotBlank()
                    && (esEdicion || (dni.length == 8 && contrasena.isNotBlank()))
            ) {
                if (guardando) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                else Text(if (esEdicion) "Guardar" else "Crear")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

// ── Selector de Sede (dropdown) ──

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SedeSelector(
    sedes: List<SedeSimpleDto>,
    selectedId: Int,
    onSelected: (Int) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedName = sedes.find { it.id == selectedId }?.nombre ?: ""

    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = selectedName,
            onValueChange = {},
            readOnly = true,
            label = { Text("Sede") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            sedes.forEach { sede ->
                DropdownMenuItem(
                    text = { Text(sede.nombre) },
                    onClick = { onSelected(sede.id); expanded = false }
                )
            }
        }
    }
}
