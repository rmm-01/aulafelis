package com.aulafelis.app.ui.permisosgestion

import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.koin.compose.viewmodel.koinViewModel
import com.aulafelis.app.data.network.dto.permisos.CapabilityCatalogDto
import com.aulafelis.app.ui.common.ConfirmDeleteDialog
import com.aulafelis.app.ui.common.ConfirmDiscardDialog
import com.aulafelis.app.ui.common.EmptyState
import com.aulafelis.app.ui.common.AulaFelisSnackbarHost
import com.aulafelis.app.ui.common.ShimmerCardList
import com.aulafelis.app.ui.common.ObservarError
import com.aulafelis.app.ui.common.ObservarMensajeExito
import com.aulafelis.app.ui.common.anclaInformativa

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VistasScreen(
    onBack: () -> Unit,
    viewModel: VistasViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val busqueda by viewModel.busqueda.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var confirmarEliminar by remember { mutableStateOf<CapabilityCatalogDto?>(null) }
    var mostrarDescartarDialog by remember { mutableStateOf(false) }

    BackHandler(enabled = state.dialogAbierto) {
        mostrarDescartarDialog = true
    }

    if (mostrarDescartarDialog) {
        ConfirmDiscardDialog(
            onConfirm = { mostrarDescartarDialog = false; viewModel.cerrarDialog() },
            onDismiss = { mostrarDescartarDialog = false }
        )
    }

    ObservarMensajeExito(state.mensajeExito, snackbarHostState) { viewModel.limpiarMensajeExito() }
    // eliminar se confirma desde un AlertDialog que se cierra al instante —
    // sin esto, un error ahí quedaba silencioso (sin diálogo abierto para mostrarlo inline)
    ObservarError(
        if (!state.dialogAbierto) state.errorGuardado else null,
        snackbarHostState
    ) { viewModel.limpiarErrorGuardado() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Capabilities del Sistema", modifier = Modifier.anclaInformativa("vistas_permisos.titulo")) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver") } },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
            )
        },
        snackbarHost = { AulaFelisSnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(onClick = { viewModel.abrirDialogCrear() }) {
                Icon(Icons.Default.Add, "Crear")
            }
        }
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = state.isLoading && state.filtradas.isNotEmpty(),
            onRefresh = { viewModel.cargar() },
            modifier = Modifier.fillMaxSize().padding(padding)
        ) {
        Column(Modifier.fillMaxSize()) {
            OutlinedTextField(
                value = busqueda,
                onValueChange = { viewModel.buscar(it) },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                placeholder = { Text("Buscar por código, nombre o módulo...") },
                leadingIcon = { Icon(Icons.Default.Search, null) },
                singleLine = true
            )

            if (state.modulos.isNotEmpty()) {
                Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
                    Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Text("Total: ${state.capabilities.size}", style = MaterialTheme.typography.labelLarge)
                        Text("Módulos: ${state.modulos.size}", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            when {
                state.isLoading -> ShimmerCardList()
                state.error != null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(state.error!!, color = MaterialTheme.colorScheme.error)
                        TextButton(onClick = { viewModel.cargar() }) { Text("Reintentar") }
                    }
                }
                state.filtradas.isEmpty() && !state.isLoading && state.error == null -> {
                    EmptyState(
                        icon = Icons.Default.Visibility,
                        mensaje = "No hay capabilities registradas",
                        accion = "Crear capability",
                        onAccion = { viewModel.abrirDialogCrear() }
                    )
                }
                else -> LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(state.filtradas, key = { it.id }) { cap ->
                        CapabilityCard(
                            modifier = Modifier.animateItem(),
                            cap = cap,
                            onEditar = { viewModel.abrirDialogEditar(cap) },
                            onEliminar = { confirmarEliminar = cap },
                            eliminando = state.operandoId == cap.id
                        )
                    }
                }
            }
        }
        }
    }

    confirmarEliminar?.let { cap ->
        ConfirmDeleteDialog(
            nombre = cap.nombre,
            onConfirm = { viewModel.eliminar(cap.id); confirmarEliminar = null },
            onDismiss = { confirmarEliminar = null }
        )
    }

    if (state.dialogAbierto) {
        CapabilityFormDialog(
            editando = state.editando,
            guardando = state.guardando,
            error = state.errorGuardado,
            onDismiss = { viewModel.cerrarDialog() },
            onGuardar = { codigo, nombre, modulo, descripcion -> viewModel.guardar(codigo, nombre, modulo, descripcion) }
        )
    }
}

@Composable
private fun CapabilityCard(modifier: Modifier = Modifier, cap: CapabilityCatalogDto, onEditar: () -> Unit, onEliminar: () -> Unit, eliminando: Boolean) {
    Card(modifier.fillMaxWidth()) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(cap.codigo, style = MaterialTheme.typography.titleSmall)
                Text(cap.nombre, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(cap.modulo, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                cap.descripcion?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            IconButton(onClick = onEditar) { Icon(Icons.Default.Edit, "Editar") }
            IconButton(onClick = onEliminar, enabled = !eliminando) {
                if (eliminando) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                else Icon(Icons.Default.Delete, "Eliminar")
            }
        }
    }
}

@Composable
private fun CapabilityFormDialog(
    editando: CapabilityCatalogDto?,
    guardando: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onGuardar: (codigo: String, nombre: String, modulo: String, descripcion: String?) -> Unit
) {
    var codigo by remember(editando) { mutableStateOf(editando?.codigo ?: "") }
    var nombre by remember(editando) { mutableStateOf(editando?.nombre ?: "") }
    var modulo by remember(editando) { mutableStateOf(editando?.modulo ?: "") }
    var descripcion by remember(editando) { mutableStateOf(editando?.descripcion ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (editando != null) "Editar Capability" else "Nueva Capability") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = codigo, onValueChange = { codigo = it },
                    label = { Text("Código") }, singleLine = true,
                    enabled = editando == null,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(value = nombre, onValueChange = { nombre = it }, label = { Text("Nombre") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = modulo, onValueChange = { modulo = it }, label = { Text("Módulo") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = descripcion, onValueChange = { descripcion = it }, label = { Text("Descripción (opcional)") }, modifier = Modifier.fillMaxWidth())
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(
                onClick = { onGuardar(codigo.trim(), nombre.trim(), modulo.trim(), descripcion.trim().ifBlank { null }) },
                enabled = !guardando
            ) {
                if (guardando) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                else Text("Guardar")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}
