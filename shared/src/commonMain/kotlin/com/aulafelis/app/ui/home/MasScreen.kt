package com.aulafelis.app.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import com.aulafelis.app.ui.common.EmptyState
import com.aulafelis.app.ui.common.anclaInformativa
import kotlinx.coroutines.flow.StateFlow
import org.koin.compose.viewmodel.koinViewModel

/** Todo el menú del rol, agrupado por sección: lo que antes ocupaba Inicio. */
class MasViewModel(private val menuDelUsuario: MenuDelUsuario) : ViewModel() {
    val items: StateFlow<List<MenuItem>> = menuDelUsuario.items

    /** Lectura local de la caché de capabilities: Inicio ya se encargó de bajarlas. */
    init { menuDelUsuario.refrescar() }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MasScreen(
    onNavigate: (String) -> Unit,
    onSettings: () -> Unit,
    viewModel: MasViewModel = koinViewModel()
) {
    val items by viewModel.items.collectAsState()

    Scaffold(topBar = { TopAppBar(title = { Text("Más") }) }) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).anclaInformativa("mas.menu"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (items.isEmpty()) {
                item {
                    Box(Modifier.fillMaxWidth().height(220.dp)) {
                        EmptyState(
                            icon = Icons.Default.Widgets,
                            mensaje = "Tu usuario no tiene accesos asignados. Consulta con el área administrativa."
                        )
                    }
                }
            }
            items.agrupadosPorSeccion().forEach { (seccion, grupo) ->
                item(key = "mas_${seccion ?: "general"}") {
                    SeccionMenuGrupo(seccion = seccion, items = grupo, onNavigate = onNavigate)
                }
            }
            item {
                Card(Modifier.fillMaxWidth().clickable(onClick = onSettings)) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Settings, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(16.dp))
                        Text("Configuración", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                    }
                }
            }
        }
    }
}
