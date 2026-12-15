package com.aulafelis.app.ui.vercomo

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SupervisorAccount
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.koin.compose.viewmodel.koinViewModel
import com.aulafelis.app.data.network.dto.usuarios.ViewAsSujetoDto
import com.aulafelis.app.domain.model.Rol
import com.aulafelis.app.ui.common.BuscadorField
import com.aulafelis.app.ui.common.EmptyState
import com.aulafelis.app.ui.common.ShimmerCardList
import com.aulafelis.app.ui.common.anclaInformativa

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ViewAsPickerScreen(
    onBack: () -> Unit,
    onIniciado: () -> Unit,
    viewModel: ViewAsPickerViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val busqueda by viewModel.busqueda.collectAsState()

    LaunchedEffect(state.iniciado) {
        if (state.iniciado) onIniciado()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Ver como", style = MaterialTheme.typography.titleMedium) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                }
            )
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(16.dp).anclaInformativa("ver_como_picker.selector_rol")) {
                listOf(Rol.PROFESOR, Rol.ESTUDIANTE).forEachIndexed { index, rol ->
                    SegmentedButton(
                        selected = state.rolSeleccionado == rol,
                        onClick = { viewModel.cambiarRol(rol) },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = 2)
                    ) { Text(rol) }
                }
            }

            BuscadorField(
                valor = busqueda,
                onValorChange = { viewModel.busqueda.value = it },
                placeholder = "Buscar por nombre o DNI",
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
            )

            Spacer(Modifier.height(8.dp))

            when {
                state.isLoading -> ShimmerCardList(count = 5, modifier = Modifier.padding(top = 8.dp))
                state.error != null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(state.error!!, color = MaterialTheme.colorScheme.error)
                        Button(onClick = viewModel::reintentar) { Text("Reintentar") }
                    }
                }
                state.usuarios.isEmpty() -> EmptyState(icon = Icons.Default.SupervisorAccount, mensaje = "No se encontraron usuarios")
                else -> LazyColumn(Modifier.fillMaxSize()) {
                    items(state.usuarios, key = { it.id }) { usuario ->
                        UsuarioVerComoRow(usuario = usuario, onClick = { viewModel.iniciarComo(usuario) })
                        HorizontalDivider()
                    }
                }
            }
        }
    }
}

@Composable
private fun UsuarioVerComoRow(usuario: ViewAsSujetoDto, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
        }
        Column(Modifier.weight(1f)) {
            Text(usuario.nombreCompleto, fontWeight = FontWeight.Medium, style = MaterialTheme.typography.bodyLarge)
            usuario.dni?.let {
                Text("DNI: $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
