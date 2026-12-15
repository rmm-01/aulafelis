package com.aulafelis.app.ui.vercomo

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Grade
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.koin.compose.viewmodel.koinViewModel
import com.aulafelis.app.domain.model.ViewAsIdentity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aulafelis.app.core.logging.Log
import com.aulafelis.app.core.session.ViewAsSessionHolder
import com.aulafelis.app.data.network.api.UsuariosApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import com.aulafelis.app.domain.model.Rol
import com.aulafelis.app.ui.common.EmptyState
import com.aulafelis.app.ui.common.ViewAsBannerViewModel
import com.aulafelis.app.ui.common.anclaInformativa

private data class AccesoVerComo(
    val titulo: String,
    val descripcion: String,
    val icono: ImageVector,
    val ruta: String,
    // Capability que el SUJETO debe tener para ver el acceso (mismo código que su menú real).
    val capability: String
)

// Solo pantallas que leen la identidad efectiva (SesionEfectiva) o endpoints que el backend
// resuelve con las cabeceras X-View-As-*; agregar aquí una pantalla que no lo haga mostraría
// los datos del usuario real.
private val ACCESOS_PROFESOR = listOf(
    AccesoVerComo("Calificaciones", "Registrar y consultar notas", Icons.Default.Grade, "calificaciones", "CALIFICACIONES_PROFESOR_PAGE_VIEW"),
    AccesoVerComo("Asistencia de curso", "Tomar asistencia por horario", Icons.AutoMirrored.Filled.Assignment, "asistencia_curso", "ASISTENCIA_CURSO"),
    AccesoVerComo("Mis estudiantes", "Ver estudiantes del salón asignado", Icons.Default.Groups, "mis_estudiantes", "PROFESOR_ESTUDIANTES")
)

private val ACCESOS_ESTUDIANTE = listOf(
    AccesoVerComo("Mis notas", "Notas y promedios por curso", Icons.Default.Grade, "calificaciones", "CALIFICACIONES_ESTUDIANTE_PAGE_VIEW")
)

/**
 * Mini-menú de accesos directos mientras hay una identidad "ver como" activa.
 * No pasa por `menuItemsParaRol` (filtra por capabilities del rol REAL, no del impersonado) —
 * la lista está fijada a las pantallas que [com.aulafelis.app.core.session.SesionEfectiva]
 * migró explícitamente.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ViewAsMenuScreen(
    onBack: () -> Unit,
    onNavigate: (String) -> Unit,
    viewModel: ViewAsBannerViewModel = koinViewModel(),
    menuViewModel: ViewAsMenuViewModel = koinViewModel()
) {
    val identidad by viewModel.activa.collectAsState()
    val capsSujeto by menuViewModel.capabilities.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Ver como", style = MaterialTheme.typography.titleMedium, modifier = Modifier.anclaInformativa("ver_como.titulo")) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                }
            )
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            identidad?.let { EncabezadoIdentidad(it) }
            val candidatos = when (identidad?.rol) {
                Rol.PROFESOR -> ACCESOS_PROFESOR
                Rol.ESTUDIANTE -> ACCESOS_ESTUDIANTE
                else -> emptyList()
            }
            // Sin capabilities del sujeto (aún cargando o falló) no se ofrece nada: mismo criterio
            // sin fail-open que el menú de Home.
            val accesos = capsSujeto?.let { caps -> candidatos.filter { it.capability.lowercase() in caps } }
            when {
                capsSujeto == null && candidatos.isNotEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                !accesos.isNullOrEmpty() -> LazyColumn(Modifier.fillMaxSize()) {
                    items(accesos) { acceso ->
                        AccesoRow(acceso = acceso, onClick = { onNavigate(acceso.ruta) })
                        HorizontalDivider()
                    }
                }
                else -> EmptyState(
                    icon = Icons.Default.Info,
                    mensaje = "No hay pantallas disponibles en \"ver como\" para este usuario"
                )
            }
        }
    }
}

@Composable
private fun EncabezadoIdentidad(identidad: ViewAsIdentity) {
    Column(Modifier.fillMaxWidth().padding(16.dp)) {
        Text(identidad.nombreCompleto, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(identidad.rol, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun AccesoRow(acceso: AccesoVerComo, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Icon(acceso.icono, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Column {
            Text(acceso.titulo, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(acceso.descripcion, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Capabilities del sujeto impersonado (en minúsculas), para filtrar sus accesos. */
class ViewAsMenuViewModel(
    private val usuariosApi: UsuariosApi,
    viewAsSessionHolder: ViewAsSessionHolder
) : ViewModel() {
    private val _capabilities = MutableStateFlow<Set<String>?>(null)
    val capabilities: StateFlow<Set<String>?> = _capabilities.asStateFlow()

    init {
        viewAsSessionHolder.activa.value?.let { identidad ->
            viewModelScope.launch {
                _capabilities.value = try {
                    usuariosApi.getCapabilitiesViewAs(identidad.rol, identidad.entityId)
                        .body()?.data.orEmpty().map { it.codigo.lowercase() }.toSet()
                } catch (e: Exception) {
                    Log.w("ViewAsMenuVM", "Error cargando capabilities del sujeto", e)
                    emptySet()
                }
            }
        }
    }
}
