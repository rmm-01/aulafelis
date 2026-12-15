package com.aulafelis.app.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.koin.compose.viewmodel.koinViewModel
import com.aulafelis.app.domain.model.Rol
import com.aulafelis.app.core.navigation.NavRoutes
import com.aulafelis.app.ui.common.BotonModoInformativo
import com.aulafelis.app.ui.common.EmptyState
import com.aulafelis.app.ui.common.anclaInformativa

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onLogout: () -> Unit,
    onNavigate: (String) -> Unit = {},
    onSettings: () -> Unit = {},
    viewModel: HomeViewModel = koinViewModel()
) {
    val session by viewModel.session.collectAsState()
    val menuItems by viewModel.menuItems.collectAsState()
    val menuError by viewModel.menuError.collectAsState()
    val dashboard by viewModel.dashboard.collectAsState()
    val profesorDashboard by viewModel.profesorDashboard.collectAsState()
    val miAsistencia by viewModel.miAsistencia.collectAsState()
    val eventos by viewModel.eventos.collectAsState()
    val horarioHoy by viewModel.horarioHoy.collectAsState()
    val pendientes by viewModel.pendientes.collectAsState()

    val rol = session?.rol ?: ""
    val esDirector = rol in ROLES_DIRECTOR
    val esProfesor = rol == Rol.PROFESOR
    val mostrarMiAsistencia = rol == Rol.ESTUDIANTE || rol == Rol.APODERADO

    // El pull-to-refresh recarga todo, así que su spinner tiene que reflejar
    // cualquiera de las cargas: antes miraba solo el dashboard del Director y
    // para profesor, estudiante y apoderado nunca giraba.
    val refrescando = dashboard.cargando || profesorDashboard.cargando ||
        miAsistencia.cargando || horarioHoy.cargando || eventos.cargando || pendientes.cargando

    Scaffold(
        topBar = {
            TopAppBar(
                title = { SaludoUsuario(nombreCompleto = session?.nombreCompleto, rol = rol) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                actions = {
                    BotonModoInformativo()
                    IconButton(onClick = onSettings, modifier = Modifier.anclaInformativa("home.boton_configuracion")) {
                        Icon(Icons.Default.Settings, contentDescription = "Configuración")
                    }
                }
            )
        }
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = refrescando,
            onRefresh = { viewModel.recargar() },
            modifier = Modifier.fillMaxSize().padding(padding)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // El menú completo vive en la pestaña "Más": Inicio es "lo de hoy". Lo que sí se
                // queda es el aviso de permisos, porque sin él la barra aparece vacía sin explicación.
                when {
                    menuError != null -> item {
                        ErrorPermisos(
                            mensaje = menuError!!,
                            onReintentar = { viewModel.reintentarMenu() }
                        )
                    }
                    // Menú vacío sin error: el backend respondió y este rol no tiene
                    // capabilities asignadas. No es un fallo, pero tampoco puede quedar
                    // en blanco sin explicación.
                    menuItems.isEmpty() && session != null -> item {
                        Box(modifier = Modifier.fillMaxWidth().height(220.dp)) {
                            EmptyState(
                                icon = Icons.Default.Widgets,
                                mensaje = "Tu usuario no tiene accesos asignados. Consulta con el área administrativa."
                            )
                        }
                    }
                }

                if (esDirector && menuItems.any { it.ruta == "asistencia_director" }) {
                    item(key = "asistencia_hoy") {
                        SeccionAsistenciaHoy(
                            dashboard = dashboard,
                            onVerDetalle = { onNavigate("asistencia_director") },
                            onRecargar = { viewModel.recargarDashboard() }
                        )
                    }
                }

                if (esProfesor) {
                    item { SeccionProfesorStats(profesorDashboard) }
                }

                if (esProfesor || rol == Rol.ESTUDIANTE) {
                    item {
                        SeccionPendientes(pendientes, esProfesor) { item ->
                            viewModel.marcarVista(item)
                            // Profesor: a Calificaciones; estudiante: al contenido del curso, donde entrega.
                            onNavigate(if (esProfesor) NavRoutes.CALIFICACIONES else NavRoutes.contenidoCurso(item.horarioId))
                        }
                    }
                    if (horarioHoy.clases.isNotEmpty() || horarioHoy.cargando) {
                        item { SeccionHorarioHoy(horarioHoy) }
                    }
                }

                if (mostrarMiAsistencia) {
                    item {
                        SeccionMiAsistencia(
                            state = miAsistencia,
                            rol = rol,
                            onVerDetalle = { onNavigate("asistencia") }
                        )
                    }
                }

                if (eventos.eventos.isNotEmpty()) {
                    item { SeccionEventos(eventos) }
                }
            }
        }
    }
}

/**
 * Saludo de la barra superior. Absorbe al banner de bienvenida que ocupaba la
 * primera pantalla repitiendo este mismo nombre.
 */
@Composable
private fun SaludoUsuario(nombreCompleto: String?, rol: String) {
    val primerNombre = nombreCompleto?.trim()?.substringBefore(' ').orEmpty()

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .background(MaterialTheme.colorScheme.primary, MaterialTheme.shapes.small),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Default.School,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(20.dp)
            )
        }
        Column {
            Text(
                if (primerNombre.isNotEmpty()) "Hola, $primerNombre" else "Hola",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                Rol.displayName(rol),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
