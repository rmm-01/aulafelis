package com.aulafelis.app.ui.permisosgestion

import com.aulafelis.app.ui.common.RecargaDeslizando
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.ui.state.ToggleableState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.koin.compose.viewmodel.koinViewModel
import com.aulafelis.app.data.network.dto.permisos.*
import com.aulafelis.app.ui.common.EmptyState
import com.aulafelis.app.ui.common.AulaFelisSnackbarHost
import com.aulafelis.app.ui.common.ObservarMensajeExito
import com.aulafelis.app.ui.common.ShimmerCardList
import com.aulafelis.app.ui.common.anclaInformativa

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PermisosGestionScreen(
    onBack: () -> Unit,
    viewModel: PermisosGestionViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val busqueda by viewModel.busqueda.collectAsState()
    val tabs = listOf("Por Rol", "Por Usuario")
    val snackbarHostState = remember { SnackbarHostState() }

    ObservarMensajeExito(state.mensajeExito, snackbarHostState) { viewModel.limpiarMensajeExito() }

    Scaffold(
        snackbarHost = { AulaFelisSnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Gestión de Capabilities") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
            )
        }
    ) { padding ->
        RecargaDeslizando(refrescando = state.isLoading, onRefrescar = { viewModel.cargar() }, padding = padding) {
            Column(modifier = Modifier.padding(padding)) {
                SecondaryTabRow(selectedTabIndex = state.tabIndex) {
                    tabs.forEachIndexed { i, title ->
                        Tab(selected = state.tabIndex == i, onClick = { viewModel.cambiarTab(i) },
                            text = { Text(title) })
                    }
                }
    
                OutlinedTextField(
                    value = busqueda,
                    onValueChange = { viewModel.buscar(it) },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    placeholder = { Text("Buscar...") },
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
                } else {
                    when (state.tabIndex) {
                        0 -> RolCapabilitiesTab(
                            matrix = state.filtradosRol,
                            catalog = state.catalog,
                            onEditar = { viewModel.abrirDialogEditarRol(it.rolId) }
                        )
                        1 -> UsuarioCapabilitiesTab(
                            matrix = state.matrix,
                            busquedaUsuarios = state.busquedaUsuarios,
                            buscandoUsuarios = state.buscandoUsuarios,
                            onBuscarUsuario = { termino, rol -> viewModel.buscarUsuarios(termino, rol) },
                            onSeleccionarUsuario = { entityId, rolId -> viewModel.cargarUsuarioOverview(entityId, rolId) }
                        )
                    }
                }
            }
        }
    }

    // Dialog: editar capabilities de un rol
    if (state.dialogAbierto && state.editandoRolId != null) {
        val rolId = state.editandoRolId!!
        val row = state.matrix.find { it.rolId == rolId }
        RolCapabilitiesDialog(
            rolNombre = row?.rolNombre ?: "Rol #$rolId",
            catalog = state.catalog,
            selectedIds = row?.capabilityIds ?: emptyList(),
            guardando = state.guardando,
            errorGuardado = state.errorGuardado,
            onDismiss = { viewModel.cerrarDialog() },
            onGuardar = { ids -> viewModel.guardarCapabilitiesRol(rolId, ids) }
        )
    }

    // Dialog: editar overrides de un usuario
    if (state.dialogAbierto && state.editandoUsuarioEntityId != null && state.editandoUsuarioRolId != null) {
        val overview = state.usuarioOverview
        UsuarioOverridesDialog(
            entityId = state.editandoUsuarioEntityId!!,
            rolId = state.editandoUsuarioRolId!!,
            catalog = state.catalog,
            overview = overview,
            guardando = state.guardando,
            errorGuardado = state.errorGuardado,
            onDismiss = { viewModel.cerrarDialog() },
            onGuardar = { grants, denies ->
                viewModel.guardarOverridesUsuario(
                    state.editandoUsuarioEntityId!!, state.editandoUsuarioRolId!!, grants, denies
                )
            }
        )
    }
}

// ── Tabs ──

@Composable
private fun RolCapabilitiesTab(
    matrix: List<RolCapabilityMatrixRowDto>,
    catalog: List<CapabilityCatalogDto>,
    onEditar: (RolCapabilityMatrixRowDto) -> Unit
) {
    if (matrix.isEmpty()) {
        EmptyState(icon = Icons.Default.Security, mensaje = "No hay roles configurados")
        return
    }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(matrix, key = { it.rolId }) { row ->
            RolMatrixCard(
                modifier = Modifier.animateItem(),
                row = row,
                totalCatalog = catalog.size,
                onEditar = { onEditar(row) }
            )
        }
    }
}

@Composable
private fun UsuarioCapabilitiesTab(
    matrix: List<RolCapabilityMatrixRowDto>,
    busquedaUsuarios: List<UsuarioBusquedaDto>,
    buscandoUsuarios: Boolean,
    onBuscarUsuario: (String, String?) -> Unit,
    onSeleccionarUsuario: (Int, Int) -> Unit
) {
    var termino by remember { mutableStateOf("") }

    Column(Modifier.padding(horizontal = 16.dp)) {
        OutlinedTextField(
            value = termino,
            onValueChange = {
                termino = it
                if (it.length >= 2) onBuscarUsuario(it, null)
            },
            label = { Text("Buscar usuario por nombre o DNI") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            trailingIcon = {
                if (buscandoUsuarios) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
            }
        )

        if (busquedaUsuarios.isEmpty() && termino.length >= 2 && !buscandoUsuarios) {
            Spacer(Modifier.height(16.dp))
            EmptyState(icon = Icons.Default.PersonSearch, mensaje = "No se encontraron usuarios")
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(busquedaUsuarios, key = { it.id }) { usuario ->
                Card(
                    onClick = {
                        val rolId = matrix.find { it.rolNombre.equals(usuario.rol, ignoreCase = true) }?.rolId ?: 0
                        onSeleccionarUsuario(usuario.id.toInt(), rolId)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Person, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text(usuario.nombreCompleto, style = MaterialTheme.typography.titleSmall)
                            Text(usuario.rol, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            usuario.dni?.let { Text("DNI: $it", style = MaterialTheme.typography.bodySmall) }
                        }
                        Icon(Icons.Default.ChevronRight, null)
                    }
                }
            }
        }
    }
}

// ── Cards ──

@Composable
private fun RolMatrixCard(
    modifier: Modifier = Modifier,
    row: RolCapabilityMatrixRowDto,
    totalCatalog: Int,
    onEditar: () -> Unit
) {
    Card(modifier = modifier.fillMaxWidth(), onClick = onEditar) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Shield, null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text(row.rolNombre, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                Icon(Icons.Default.Edit, "Editar")
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "${row.capabilityIds.size} / $totalCatalog capabilities asignadas",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (totalCatalog > 0) {
                Spacer(Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { row.capabilityIds.size.toFloat() / totalCatalog },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

// ── Dialogs ──

@Composable
private fun RolCapabilitiesDialog(
    rolNombre: String,
    catalog: List<CapabilityCatalogDto>,
    selectedIds: List<Int>,
    guardando: Boolean,
    errorGuardado: String?,
    onDismiss: () -> Unit,
    onGuardar: (List<Int>) -> Unit
) {
    val selected = remember(selectedIds) { mutableStateListOf(*selectedIds.toTypedArray()) }
    val grouped = remember(catalog) { catalog.groupBy { it.modulo } }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Capabilities: $rolNombre") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()).heightIn(max = 400.dp)) {
                grouped.forEach { (modulo, caps) ->
                    Text(modulo, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp))
                    caps.forEach { cap ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Checkbox(
                                checked = cap.id in selected,
                                onCheckedChange = { checked ->
                                    if (checked) selected.add(cap.id) else selected.remove(cap.id)
                                }
                            )
                            Column(Modifier.weight(1f)) {
                                Text(cap.nombre, style = MaterialTheme.typography.bodyMedium)
                                Text(cap.codigo, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                errorGuardado?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onGuardar(selected.toList()) }, enabled = !guardando) {
                if (guardando) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                else Text("Guardar")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
private fun UsuarioOverridesDialog(
    entityId: Int,
    rolId: Int,
    catalog: List<CapabilityCatalogDto>,
    overview: UsuarioCapabilityOverviewDto?,
    guardando: Boolean,
    errorGuardado: String?,
    onDismiss: () -> Unit,
    onGuardar: (grants: List<Int>, denies: List<Int>) -> Unit
) {
    val grants = remember(overview) { mutableStateListOf(*(overview?.grantIds?.toTypedArray() ?: emptyArray())) }
    val denies = remember(overview) { mutableStateListOf(*(overview?.denyIds?.toTypedArray() ?: emptyArray())) }
    val inherited = overview?.inheritedCapabilityIds ?: emptyList()
    val grouped = remember(catalog) { catalog.groupBy { it.modulo } }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Overrides Usuario #$entityId") },
        text = {
            if (overview == null && errorGuardado != null) {
                Box(Modifier.fillMaxWidth().height(100.dp), contentAlignment = Alignment.Center) {
                    Text(errorGuardado, color = MaterialTheme.colorScheme.error)
                }
            } else if (overview == null) {
                Box(Modifier.fillMaxWidth().height(100.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                Column(Modifier.verticalScroll(rememberScrollState()).heightIn(max = 400.dp)) {
                    Text(
                        "Inherited: ${inherited.size} | Grants: ${grants.size} | Denies: ${denies.size}",
                        style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.anclaInformativa("permisos_gestion.overrides")
                    )
                    Spacer(Modifier.height(8.dp))

                    grouped.forEach { (modulo, caps) ->
                        Text(modulo, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 8.dp, bottom = 4.dp))
                        caps.forEach { cap ->
                            val isInherited = cap.id in inherited
                            val isGranted = cap.id in grants
                            val isDenied = cap.id in denies

                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                TriStateCheckbox(
                                    state = when {
                                        isDenied -> ToggleableState.Off
                                        isGranted -> ToggleableState.On
                                        isInherited -> ToggleableState.On
                                        else -> ToggleableState.Off
                                    },
                                    onClick = {
                                        when {
                                            isDenied -> { denies.remove(cap.id) }
                                            isGranted -> { grants.remove(cap.id); denies.add(cap.id) }
                                            isInherited -> { denies.add(cap.id) }
                                            else -> { grants.add(cap.id) }
                                        }
                                    }
                                )
                                Column(Modifier.weight(1f)) {
                                    Text(cap.nombre, style = MaterialTheme.typography.bodyMedium)
                                    val tag = when {
                                        isDenied -> "DENY"
                                        isGranted -> "GRANT"
                                        isInherited -> "heredado"
                                        else -> "sin acceso"
                                    }
                                    Text("${cap.codigo} ($tag)", style = MaterialTheme.typography.bodySmall,
                                        color = when {
                                            isDenied -> MaterialTheme.colorScheme.error
                                            isGranted -> MaterialTheme.colorScheme.primary
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                        })
                                }
                            }
                        }
                    }
                    errorGuardado?.let {
                        Spacer(Modifier.height(8.dp))
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onGuardar(grants.toList(), denies.toList()) },
                enabled = !guardando && overview != null
            ) {
                if (guardando) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                else Text("Guardar")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}
