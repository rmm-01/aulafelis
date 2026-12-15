package com.aulafelis.app.ui.explicaciones

import com.aulafelis.app.ui.common.RecargaDeslizando
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.koin.compose.viewmodel.koinViewModel
import com.aulafelis.app.data.network.dto.explicaciones.ExplicacionAdminDto
import com.aulafelis.app.data.network.dto.permisos.CapabilityCatalogDto
import com.aulafelis.app.data.network.dto.roles.RolDto
import com.aulafelis.app.ui.common.BuscadorField
import com.aulafelis.app.ui.common.ConfirmDiscardDialog
import com.aulafelis.app.ui.common.AulaFelisSnackbarHost
import com.aulafelis.app.ui.common.EmptyState
import com.aulafelis.app.ui.common.ObservarError
import com.aulafelis.app.ui.common.ObservarMensajeExito
import com.aulafelis.app.ui.common.ShimmerCardList

/**
 * CRUD del contenido explicativo del modo informativo (`EXPLICACIONES_MANAGE`). Cada fila es un
 * default (sin rol) o un override para un rol concreto — el backend exige un solo default y un
 * solo override por rol por ancla (índices únicos filtrados), así que un ancla mal tipeada dos
 * veces con el mismo alcance vuelve como 409/400 del propio servidor, no se valida acá.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExplicacionesAdminScreen(
    onBack: () -> Unit,
    viewModel: ExplicacionesAdminViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val lista by viewModel.listaFiltrada.collectAsState()
    val busqueda by viewModel.busqueda.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var mostrarDescartarDialog by remember { mutableStateOf(false) }
    var eliminarPendiente by remember { mutableStateOf<ExplicacionAdminDto?>(null) }

    ObservarMensajeExito(uiState.mensajeExito, snackbarHostState, viewModel::limpiarMensajeExito)
    ObservarError(uiState.errorGuardado, snackbarHostState, viewModel::limpiarErrorGuardado)

    if (mostrarDescartarDialog) {
        ConfirmDiscardDialog(
            onConfirm = { mostrarDescartarDialog = false; viewModel.cerrarDialog() },
            onDismiss = { mostrarDescartarDialog = false }
        )
    }

    eliminarPendiente?.let { explicacion ->
        AlertDialog(
            onDismissRequest = { eliminarPendiente = null },
            title = { Text("¿Eliminar explicación?") },
            text = { Text("Se eliminará la explicación para \"${explicacion.ancla}\"" + (explicacion.rolNombre?.let { " ($it)" } ?: " (default)") + ".") },
            confirmButton = {
                TextButton(onClick = { viewModel.eliminar(explicacion.id); eliminarPendiente = null }) { Text("Eliminar") }
            },
            dismissButton = { TextButton(onClick = { eliminarPendiente = null }) { Text("Cancelar") } }
        )
    }

    if (uiState.dialogAbierto) {
        ExplicacionFormDialog(
            editando = uiState.editando,
            roles = uiState.roles,
            capabilities = uiState.capabilities,
            guardando = uiState.guardando,
            error = uiState.errorGuardado,
            onGuardar = { ancla, rolId, texto, capId -> viewModel.guardar(ancla, rolId, texto, capId) },
            onDismiss = { mostrarDescartarDialog = true }
        )
    }

    Scaffold(
        snackbarHost = { AulaFelisSnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Explicaciones") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { viewModel.abrirDialogCrear() }) {
                Icon(Icons.Default.Add, contentDescription = "Nueva explicación")
            }
        }
    ) { padding ->
        RecargaDeslizando(refrescando = uiState.isLoading, onRefrescar = { viewModel.cargar() }, padding = padding) {
            Column(Modifier.fillMaxSize().padding(padding)) {
                BuscadorField(
                    valor = busqueda,
                    onValorChange = { viewModel.busqueda.value = it },
                    placeholder = "Buscar por ancla o texto",
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
                )
                when {
                    uiState.isLoading -> ShimmerCardList()
                    uiState.error != null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(uiState.error!!, color = MaterialTheme.colorScheme.error)
                            Spacer(Modifier.height(8.dp))
                            Button(onClick = { viewModel.cargar() }) { Text("Reintentar") }
                        }
                    }
                    lista.isEmpty() -> EmptyState(icon = Icons.Default.Info, mensaje = "No hay explicaciones cargadas")
                    else -> LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(lista, key = { it.id }) { explicacion ->
                            ExplicacionCard(
                                explicacion = explicacion,
                                onEditar = { viewModel.abrirDialogEditar(explicacion) },
                                onEliminar = { eliminarPendiente = explicacion }
                            )
                        }
                        item { Spacer(Modifier.height(72.dp)) } // deja lugar al FAB
                    }
                }
            }
        }
    }
}

@Composable
private fun ExplicacionCard(
    explicacion: ExplicacionAdminDto,
    onEditar: () -> Unit,
    onEliminar: () -> Unit
) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(explicacion.ancla, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AssistChip(
                            onClick = {},
                            label = { Text(explicacion.rolNombre ?: "Default (todos)", style = MaterialTheme.typography.labelSmall) }
                        )
                        explicacion.capabilityCodigo?.let {
                            AssistChip(onClick = {}, label = { Text(it, style = MaterialTheme.typography.labelSmall) })
                        }
                    }
                }
                IconButton(onClick = onEditar) { Icon(Icons.Default.Edit, "Editar") }
                IconButton(onClick = onEliminar) {
                    Icon(Icons.Default.Delete, "Eliminar", tint = MaterialTheme.colorScheme.error)
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(explicacion.texto, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExplicacionFormDialog(
    editando: ExplicacionAdminDto?,
    roles: List<RolDto>,
    capabilities: List<CapabilityCatalogDto>,
    guardando: Boolean,
    error: String?,
    onGuardar: (String, Int?, String, Int?) -> Unit,
    onDismiss: () -> Unit
) {
    var ancla by remember { mutableStateOf(editando?.ancla ?: "") }
    var texto by remember { mutableStateOf(editando?.texto ?: "") }
    var rolSeleccionado by remember { mutableStateOf(roles.find { it.id == editando?.rolId }) }
    var capSeleccionada by remember { mutableStateOf(capabilities.find { it.id == editando?.capabilityId }) }

    var expandedRol by remember { mutableStateOf(false) }
    var expandedCap by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (editando == null) "Nueva explicación" else "Editar explicación") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = ancla,
                    onValueChange = { ancla = it },
                    label = { Text("Ancla") },
                    supportingText = { Text("Código único del elemento, ej. \"home.boton_configuracion\"") },
                    enabled = editando == null, // el ancla es parte de la identidad de la fila; cambiarla en un override existente rompería el vínculo rol+ancla que el backend indexa
                    modifier = Modifier.fillMaxWidth()
                )

                ExposedDropdownMenuBox(expanded = expandedRol, onExpandedChange = { expandedRol = it }) {
                    OutlinedTextField(
                        value = rolSeleccionado?.nombre ?: "Default (todos los roles)",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Rol") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expandedRol) },
                        modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = expandedRol, onDismissRequest = { expandedRol = false }) {
                        DropdownMenuItem(
                            text = { Text("Default (todos los roles)") },
                            onClick = { rolSeleccionado = null; expandedRol = false }
                        )
                        roles.forEach { rol ->
                            DropdownMenuItem(
                                text = { Text(rol.nombre) },
                                onClick = { rolSeleccionado = rol; expandedRol = false }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = texto,
                    onValueChange = { texto = it },
                    label = { Text("Texto") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                ExposedDropdownMenuBox(expanded = expandedCap, onExpandedChange = { expandedCap = it }) {
                    OutlinedTextField(
                        value = capSeleccionada?.nombre ?: "Ninguna",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Capability (opcional)") },
                        supportingText = { Text("Si se elige, la explicación solo aparece para quien tenga esa capability") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expandedCap) },
                        modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = expandedCap, onDismissRequest = { expandedCap = false }) {
                        DropdownMenuItem(
                            text = { Text("Ninguna") },
                            onClick = { capSeleccionada = null; expandedCap = false }
                        )
                        capabilities.forEach { cap ->
                            DropdownMenuItem(
                                text = { Text(cap.nombre) },
                                onClick = { capSeleccionada = cap; expandedCap = false }
                            )
                        }
                    }
                }

                error?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onGuardar(ancla, rolSeleccionado?.id, texto, capSeleccionada?.id) },
                enabled = !guardando
            ) {
                if (guardando) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                else Text(if (editando == null) "Crear" else "Guardar")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}
