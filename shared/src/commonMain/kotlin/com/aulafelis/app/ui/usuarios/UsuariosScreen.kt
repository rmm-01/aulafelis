package com.aulafelis.app.ui.usuarios

import com.aulafelis.app.domain.model.PoliticaContrasena
import com.aulafelis.app.core.util.siTieneTexto
import com.aulafelis.app.ui.common.DetalleRow
import com.aulafelis.app.ui.common.TablaHeader
import com.aulafelis.app.ui.common.ColumnaTabla
import com.aulafelis.app.ui.common.BuscadorField
import com.aulafelis.app.ui.theme.ColorRol
import com.aulafelis.app.ui.common.StatsRowScroll
import com.aulafelis.app.ui.common.Stat
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import com.aulafelis.app.ui.common.animateItemEntry
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import com.aulafelis.app.ui.common.ShimmerCardList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.aulafelis.app.ui.theme.AulaFelisStatusGreen
import com.aulafelis.app.ui.theme.AulaFelisOnSurfaceVariant
import com.aulafelis.app.domain.model.Rol
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import org.koin.compose.viewmodel.koinViewModel
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.aulafelis.app.data.network.dto.usuarios.ActualizarUsuarioRequest
import com.aulafelis.app.data.network.dto.usuarios.CrearUsuarioRequest
import com.aulafelis.app.data.network.dto.usuarios.UsuarioDetalleDto
import com.aulafelis.app.data.network.dto.usuarios.UsuarioListItemDto
import com.aulafelis.app.data.network.dto.usuarios.UsuariosStatsDto
import com.aulafelis.app.data.network.dto.usuarios.SedeSimpleDto
import com.aulafelis.app.ui.common.ConfirmDeleteDialog
import com.aulafelis.app.ui.common.ConfirmDiscardDialog
import com.aulafelis.app.ui.common.EmptyState
import com.aulafelis.app.ui.common.AulaFelisSnackbarHost
import com.aulafelis.app.ui.common.ObservarError
import com.aulafelis.app.ui.common.ObservarMensajeExito
import com.aulafelis.app.ui.common.anclaInformativa

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UsuariosScreen(
    onBack: () -> Unit,
    viewModel: UsuariosViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    var initialLoadDone by remember { mutableStateOf(false) }
    if (!state.isLoading) initialLoadDone = true
    val snackbarHostState = remember { SnackbarHostState() }
    var confirmarEliminar by remember { mutableStateOf<UsuarioListItemDto?>(null) }
    var mostrarDescartarDialog by remember { mutableStateOf(false) }

    BackHandler(enabled = state.dialogAbierto) {
        mostrarDescartarDialog = true
    }

    if (mostrarDescartarDialog) {
        ConfirmDiscardDialog(
            onConfirm = { mostrarDescartarDialog = false; viewModel.cerrarDialogCrud() },
            onDismiss = { mostrarDescartarDialog = false }
        )
    }

    ObservarMensajeExito(state.mensajeExito, snackbarHostState) { viewModel.limpiarMensajeExito() }
    // eliminar se dispara desde el menú de la fila, sin diálogo abierto —
    // sin esto, un error ahí quedaba silencioso (errorGuardado seteado pero nunca mostrado)
    ObservarError(
        if (!state.dialogAbierto) state.errorGuardado else null,
        snackbarHostState
    ) { viewModel.limpiarErrorGuardado() }

    LaunchedEffect(state.error, initialLoadDone) {
        if (state.error != null && initialLoadDone) {
            val result = snackbarHostState.showSnackbar(
                message = state.error!!,
                actionLabel = "Reintentar",
                duration = SnackbarDuration.Long
            )
            if (result == SnackbarResult.ActionPerformed) viewModel.cargar()
        }
    }

    val lista by viewModel.listaFiltrada.collectAsState()
    val busqueda by viewModel.busqueda.collectAsState()
    val rolFiltro by viewModel.rolFiltro.collectAsState()
    val estadoFiltro by viewModel.estadoFiltro.collectAsState()

    // Detalle dialog
    state.detalleUsuario?.let { detalle ->
        DetalleUsuarioDialog(
            detalle = detalle,
            onDismiss = { viewModel.cerrarDetalle() }
        )
    }
    if (state.cargandoDetalle && !state.dialogAbierto) {
        Dialog(onDismissRequest = { viewModel.cerrarDetalle() }) {
            Card { Box(Modifier.padding(32.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() } }
        }
    }

    if (state.dialogAbierto) {
        UsuarioFormDialog(
            editando = state.editandoUsuario,
            sedes = state.sedes,
            rolesDisponibles = viewModel.rolesAsignables,
            sedeIdDefault = viewModel.sedeId,
            guardando = state.guardando,
            error = state.errorGuardado,
            dniExiste = state.dniExiste == true,
            onVerificarDni = viewModel::verificarDni,
            onCrear = { viewModel.crear(it) },
            onActualizar = { rol, id, req -> viewModel.actualizar(rol, id, req) },
            onDismiss = { viewModel.cerrarDialogCrud() }
        )
    }

    Scaffold(
        snackbarHost = { AulaFelisSnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Administración de Usuarios", style = MaterialTheme.typography.titleMedium)
                        Text("Gestiona todos los usuarios del sistema", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                actions = {
                    if (viewModel.puedeEditar) {
                        if (state.exportando) {
                            CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
                        } else {
                            IconButton(
                                onClick = { viewModel.exportarCredenciales(rolFiltro ?: "Estudiante") },
                                modifier = Modifier.anclaInformativa("usuarios.exportar_credenciales")
                            ) {
                                Icon(Icons.Default.Download, contentDescription = "Exportar credenciales")
                            }
                        }
                    }
                    IconButton(onClick = { viewModel.cargar() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Recargar")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
            )
        },
        floatingActionButton = {
            if (viewModel.puedeEditar) {
                FloatingActionButton(onClick = { viewModel.abrirDialogCrear() }) {
                    Icon(Icons.Default.Add, contentDescription = "Crear usuario")
                }
            }
        }
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = state.isLoading && initialLoadDone,
            onRefresh = { viewModel.cargar() },
            modifier = Modifier.fillMaxSize().padding(padding)
        ) {
            when {
                state.isLoading && !initialLoadDone -> ShimmerCardList(
                    count = 5,
                    modifier = Modifier.padding(top = 16.dp)
                )
                state.error != null && !initialLoadDone -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(state.error!!, color = MaterialTheme.colorScheme.error)
                        Button(onClick = { viewModel.cargar() }) { Text("Reintentar") }
                    }
                }
                else -> Column(Modifier.fillMaxSize()) {
                // Stats
                StatsRowScroll(statsPorRol(state.statsEfectivas))
                HorizontalDivider()
                // Filtros
                FiltrosBar(
                    busqueda = busqueda,
                    onBusquedaChange = { viewModel.busqueda.value = it },
                    rolFiltro = rolFiltro,
                    onRolChange = { viewModel.rolFiltro.value = it },
                    estadoFiltro = estadoFiltro,
                    onEstadoChange = { viewModel.estadoFiltro.value = it }
                )
                HorizontalDivider()
                // Contador resultado
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "${lista.size} usuario${if (lista.size != 1) "s" else ""}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                // Cabecera tabla
                TablaHeader(COLUMNAS_USUARIOS)
                HorizontalDivider()
                // Lista
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    itemsIndexed(lista, key = { _, u -> "${u.rol}_${u.id}" }) { index, usuario ->
                        FilaUsuario(
                            modifier = Modifier.animateItemEntry(index).animateItem(),
                            usuario = usuario,
                            toggleando = state.toggleando.contains(usuario.id),
                            eliminando = state.operandoId == usuario.id,
                            puedeEditar = viewModel.puedeEditar,
                            onVer = { viewModel.cargarDetalle(usuario.rol, usuario.id) },
                            onEditar = { viewModel.abrirDialogEditar(usuario) },
                            onEliminar = { confirmarEliminar = usuario },
                            onToggleEstado = { viewModel.toggleEstado(usuario) }
                        )
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    }
                    if (lista.isEmpty()) {
                        item {
                            EmptyState(
                                icon = Icons.Default.People,
                                mensaje = "No se encontraron usuarios",
                                modifier = Modifier.animateItem(),
                                accion = if (viewModel.puedeEditar) "Crear usuario" else null,
                                onAccion = if (viewModel.puedeEditar) ({ viewModel.abrirDialogCrear() }) else null
                            )
                        }
                    }
                }
            }
        }
        }

        confirmarEliminar?.let { usuario ->
            ConfirmDeleteDialog(
                nombre = usuario.nombreCompleto,
                onConfirm = { viewModel.eliminar(usuario) },
                onDismiss = { confirmarEliminar = null }
            )
        }
    }
}

// ─── Stats ────────────────────────────────────────────────────────────────────

@Composable
private fun statsPorRol(stats: UsuariosStatsDto): List<Stat> = buildList {
    add(Stat("Total", stats.total, "usuarios registrados", MaterialTheme.colorScheme.primary))
    // Los roles sin usuarios no ocupan espacio en la fila
    if (stats.directores > 0) add(Stat("Directores", stats.directores, "administradores", ColorRol.director))
    if (stats.asistentesAdmin > 0) add(Stat("Asist. Admin.", stats.asistentesAdmin, "apoyo administrativo", ColorRol.asistente))
    if (stats.promotores > 0) add(Stat("Promotores", stats.promotores, "promotores", ColorRol.promotor))
    if (stats.coordinadores > 0) add(Stat("Coordinadores", stats.coordinadores, "coordinadores", ColorRol.coordinador))
    if (stats.profesores > 0) add(Stat("Profesores", stats.profesores, "docentes", ColorRol.profesor))
    if (stats.estudiantes > 0) add(Stat("Estudiantes", stats.estudiantes, "alumnos", ColorRol.estudiante))
    if (stats.apoderados > 0) add(Stat("Apoderados", stats.apoderados, "tutores", ColorRol.apoderado))
}

// ─── Filtros ──────────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FiltrosBar(
    busqueda: String,
    onBusquedaChange: (String) -> Unit,
    rolFiltro: String?,
    onRolChange: (String?) -> Unit,
    estadoFiltro: Boolean?,
    onEstadoChange: (Boolean?) -> Unit
) {
    Column(modifier = Modifier.padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        BuscadorField(
            valor = busqueda,
            onValorChange = onBusquedaChange,
            placeholder = "Buscar por ID, nombre, DNI o correo…",
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
        )
        LazyRow(
            modifier = Modifier.padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(ROLES_FILTRO) { (rol, label) ->
                FilterChip(
                    selected = rolFiltro == rol,
                    onClick = { onRolChange(rol) },
                    label = { Text(label) }
                )
            }
        }
        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(null to "Todos", true to "Activos", false to "Inactivos").forEach { (valor, etiqueta) ->
                FilterChip(
                    selected = estadoFiltro == valor,
                    onClick = { onEstadoChange(valor) },
                    label = { Text(etiqueta) }
                )
            }
        }
    }
}

// ─── Tabla ────────────────────────────────────────────────────────────────────

@Composable
private fun FilaUsuario(
    modifier: Modifier = Modifier,
    usuario: UsuarioListItemDto,
    toggleando: Boolean,
    eliminando: Boolean,
    puedeEditar: Boolean,
    onVer: () -> Unit,
    onEditar: () -> Unit,
    onEliminar: () -> Unit,
    onToggleEstado: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            "${usuario.id}",
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.width(36.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            usuario.dni ?: "—",
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.width(80.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                usuario.nombreCompleto,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            usuario.correo.siTieneTexto()?.let { correo ->
                Text(
                    correo,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            usuario.sedeNombre.siTieneTexto()?.let { sede ->
                Text(
                    sede,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                    maxLines = 1,
                    fontSize = 10.sp
                )
            }
        }
        Text(
            rolCorto(usuario.rol),
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.width(90.dp),
            color = rolColor(usuario.rol)
        )
        // Estado dot
        Box(modifier = Modifier.width(32.dp), contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(
                        color = if (usuario.estado) AulaFelisStatusGreen else AulaFelisOnSurfaceVariant,
                        shape = CircleShape
                    )
            )
        }
        // Menú opciones
        Box(modifier = Modifier.width(48.dp), contentAlignment = Alignment.Center) {
            if (toggleando || eliminando) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
            } else {
                IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Default.MoreVert, contentDescription = "Opciones", modifier = Modifier.size(18.dp))
                }
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    DropdownMenuItem(
                        text = { Text("Ver detalle") },
                        leadingIcon = { Icon(Icons.Default.Visibility, null, modifier = Modifier.size(16.dp)) },
                        onClick = { menuExpanded = false; onVer() }
                    )
                    if (puedeEditar) {
                        DropdownMenuItem(
                            text = { Text("Editar") },
                            leadingIcon = { Icon(Icons.Default.Edit, null, modifier = Modifier.size(16.dp)) },
                            onClick = { menuExpanded = false; onEditar() }
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    if (usuario.estado) "Desactivar" else "Activar",
                                    color = if (usuario.estado) MaterialTheme.colorScheme.error else AulaFelisStatusGreen
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    if (usuario.estado) Icons.Default.Block else Icons.Default.CheckCircle,
                                    null,
                                    modifier = Modifier.size(16.dp),
                                    tint = if (usuario.estado) MaterialTheme.colorScheme.error else AulaFelisStatusGreen
                                )
                            },
                            onClick = { menuExpanded = false; onToggleEstado() }
                        )
                        DropdownMenuItem(
                            text = { Text("Eliminar", color = MaterialTheme.colorScheme.error) },
                            leadingIcon = { Icon(Icons.Default.Delete, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error) },
                            onClick = { menuExpanded = false; onEliminar() }
                        )
                    }
                }
            }
        }
    }
}

// ─── Detalle dialog ───────────────────────────────────────────────────────────

@Composable
private fun DetalleUsuarioDialog(detalle: UsuarioDetalleDto, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Card(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .background(rolColor(detalle.rol).copy(alpha = 0.15f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            detalle.nombreCompleto.take(1),
                            style = MaterialTheme.typography.titleLarge,
                            color = rolColor(detalle.rol),
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(detalle.nombreCompleto, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(rolCorto(detalle.rol), style = MaterialTheme.typography.labelSmall, color = rolColor(detalle.rol))
                    }
                    Box(
                        modifier = Modifier
                            .background(
                                if (detalle.estado) AulaFelisStatusGreen.copy(alpha = 0.15f) else AulaFelisOnSurfaceVariant.copy(alpha = 0.15f),
                                MaterialTheme.shapes.extraSmall
                            )
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            if (detalle.estado) "Activo" else "Inactivo",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (detalle.estado) AulaFelisStatusGreen else AulaFelisOnSurfaceVariant,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                HorizontalDivider()
                SeccionLabel("Datos personales")
                DetalleRow("DNI", detalle.dni ?: "—", icono = Icons.Default.Badge)
                detalle.fechaNacimiento.siTieneTexto()?.let { DetalleRow("Nacimiento", it.take(10), icono = Icons.Default.Cake) }
                detalle.direccion.siTieneTexto()?.let { DetalleRow("Dirección", it, icono = Icons.Default.LocationOn) }

                val correo = detalle.correo.siTieneTexto()
                val telefono = detalle.telefono.siTieneTexto()
                if (correo != null || telefono != null) {
                    SeccionLabel("Contacto")
                    correo?.let { DetalleRow("Correo", it, icono = Icons.Default.Email) }
                    telefono?.let { DetalleRow("Teléfono", it, icono = Icons.Default.Phone) }
                }

                val sede = detalle.sedeNombre.siTieneTexto()
                val salones = detalle.salonesNombres?.takeIf { it.isNotEmpty() }
                val salon = detalle.salon.siTieneTexto()
                val grado = detalle.grado.siTieneTexto()
                if (sede != null || salones != null || salon != null || grado != null) {
                    SeccionLabel("Académico")
                    sede?.let { DetalleRow("Sede", it, icono = Icons.Default.Business) }
                    if (salones != null) {
                        DetalleRow("Salones", salones.joinToString(", "), icono = Icons.Default.MeetingRoom)
                    } else if (salon != null) {
                        DetalleRow("Salón", salon, icono = Icons.Default.MeetingRoom)
                    }
                    grado?.let { DetalleRow("Grado", "$it ${detalle.seccion ?: ""}", icono = Icons.Default.School) }
                }

                SeccionLabel("Sistema")
                DetalleRow("ID", "${detalle.id}", icono = Icons.Default.Tag)
                detalle.fechaRegistro.siTieneTexto()?.let { DetalleRow("Registrado", it.take(10), icono = Icons.Default.CalendarMonth) }

                Spacer(Modifier.height(4.dp))
                Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) { Text("Cerrar") }
            }
        }
    }
}

@Composable
private fun SeccionLabel(titulo: String) {
    Text(
        titulo,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 4.dp)
    )
}

// ─── Helpers ──────────────────────────────────────────────────────────────────

private fun rolCorto(rol: String): String = when (rol) {
    Rol.ASISTENTE_ADMINISTRATIVO -> "Asistente Admin."
    Rol.COORDINADOR_ACADEMICO -> "Coordinador"
    else -> rol
}

private val coloresRol = mapOf(
    Rol.DIRECTOR to ColorRol.director,
    Rol.ASISTENTE_ADMINISTRATIVO to ColorRol.asistente,
    Rol.PROMOTOR to ColorRol.promotor,
    Rol.COORDINADOR_ACADEMICO to ColorRol.coordinador,
    Rol.PROFESOR to ColorRol.profesor,
    Rol.ESTUDIANTE to ColorRol.estudiante,
    Rol.APODERADO to ColorRol.apoderado
)

@Composable
private fun rolColor(rol: String): Color = coloresRol[rol] ?: MaterialTheme.colorScheme.onSurfaceVariant

// ─── Formulario CRUD ─────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UsuarioFormDialog(
    editando: UsuarioDetalleDto?,
    sedes: List<SedeSimpleDto>,
    rolesDisponibles: List<String>,
    sedeIdDefault: Int,
    guardando: Boolean,
    error: String?,
    dniExiste: Boolean,
    onVerificarDni: (rol: String, dni: String, exceptoId: Int?) -> Unit,
    onCrear: (CrearUsuarioRequest) -> Unit,
    onActualizar: (String, Int, ActualizarUsuarioRequest) -> Unit,
    onDismiss: () -> Unit
) {
    val esEdicion = editando != null
    var dni by remember { mutableStateOf(editando?.dni ?: "") }
    val partes = editando?.nombreCompleto?.split(" ", limit = 2) ?: listOf("", "")
    var nombres by remember { mutableStateOf(editando?.nombres ?: if (esEdicion) partes.getOrElse(1) { "" } else "") }
    var apellidos by remember { mutableStateOf(editando?.apellidos ?: if (esEdicion) partes.getOrElse(0) { "" } else "") }
    var rol by remember { mutableStateOf(editando?.rol ?: Rol.ESTUDIANTE) }
    var telefono by remember { mutableStateOf(editando?.telefono ?: "") }
    var correo by remember { mutableStateOf(editando?.correo ?: "") }
    var contrasena by remember { mutableStateOf("") }
    var rolExpanded by remember { mutableStateOf(false) }
    var sedeId by remember { mutableStateOf(editando?.sedeId ?: sedeIdDefault) }
    var sedeExpanded by remember { mutableStateOf(false) }

    val sedeSeleccionada = sedes.find { it.id == sedeId }
    // El DNI solo se escribe al crear; el backend es único por rol, así que cambiar el rol vuelve a consultar.
    if (!esEdicion) LaunchedEffect(dni, rol) { onVerificarDni(rol, dni, null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (esEdicion) "Editar Usuario" else "Crear Usuario") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!esEdicion) {
                    OutlinedTextField(
                        value = dni, onValueChange = { if (it.length <= 8) dni = it },
                        label = { Text("DNI") },
                        isError = dniExiste,
                        supportingText = if (dniExiste) {
                            { Text("Ya existe un $rol con este DNI") }
                        } else null,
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
                if (!esEdicion) {
                    ExposedDropdownMenuBox(
                        expanded = rolExpanded,
                        onExpandedChange = { rolExpanded = !rolExpanded }
                    ) {
                        OutlinedTextField(
                            value = rol,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Rol") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = rolExpanded) },
                            modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = rolExpanded, onDismissRequest = { rolExpanded = false }) {
                            rolesDisponibles.forEach { r ->
                                DropdownMenuItem(
                                    text = { Text(r) },
                                    onClick = { rol = r; rolExpanded = false }
                                )
                            }
                        }
                    }
                }
                if (sedes.size > 1) {
                    ExposedDropdownMenuBox(
                        expanded = sedeExpanded,
                        onExpandedChange = { sedeExpanded = !sedeExpanded }
                    ) {
                        OutlinedTextField(
                            value = sedeSeleccionada?.nombre ?: "Sede $sedeId",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Sede") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = sedeExpanded) },
                            modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = sedeExpanded, onDismissRequest = { sedeExpanded = false }) {
                            sedes.forEach { sede ->
                                DropdownMenuItem(
                                    text = { Text(sede.nombre) },
                                    onClick = { sedeId = sede.id; sedeExpanded = false }
                                )
                            }
                        }
                    }
                }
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
                        onActualizar(editando.rol, editando.id.toInt(), ActualizarUsuarioRequest(
                            dni = editando.dni ?: "",
                            nombres = nombres,
                            apellidos = apellidos,
                            contrasena = contrasena.ifBlank { null },
                            estado = editando.estado,
                            sedeId = sedeId,
                            telefono = telefono.ifBlank { null },
                            correo = correo.ifBlank { null },
                            rowVersion = editando.rowVersion ?: ""
                        ))
                    } else {
                        onCrear(CrearUsuarioRequest(
                            dni = dni,
                            nombres = nombres,
                            apellidos = apellidos,
                            contrasena = contrasena,
                            rol = rol,
                            sedeId = sedeId,
                            telefono = telefono.ifBlank { null },
                            correo = correo.ifBlank { null }
                        ))
                    }
                },
                enabled = !guardando && nombres.isNotBlank() && apellidos.isNotBlank()
                    && (esEdicion || (dni.length == 8 && !dniExiste && contrasena.isNotBlank()))
            ) {
                if (guardando) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                else Text(if (esEdicion) "Guardar" else "Crear")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

private val COLUMNAS_USUARIOS = listOf(
    ColumnaTabla("ID", ancho = 36.dp),
    ColumnaTabla("DNI", ancho = 80.dp),
    ColumnaTabla("NOMBRE", peso = 1f),
    ColumnaTabla("ROL", ancho = 90.dp),
    ColumnaTabla("EST.", ancho = 32.dp),
)
