package com.aulafelis.app.ui.videoconferencias

import com.aulafelis.app.ui.common.RecargaDeslizando
import com.aulafelis.app.ui.common.AulaFelisSnackbarHost
import com.aulafelis.app.ui.common.ShimmerCardList
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.VideoCall
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import org.koin.compose.viewmodel.koinViewModel
import kotlin.time.Duration

private val DIAS_LABEL = arrayOf("Domingo", "Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoconferenciasScreen(
    onBack: () -> Unit,
    viewModel: VideoconferenciasViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var motivoTexto by remember { mutableStateOf("") }

    LaunchedEffect(state.error) {
        state.error?.let {
            snackbarHostState.showSnackbar(it, duration = SnackbarDuration.Short)
            viewModel.limpiarError()
        }
    }
    LaunchedEffect(state.errorAccion) {
        state.errorAccion?.let {
            snackbarHostState.showSnackbar(it, duration = SnackbarDuration.Long)
            viewModel.limpiarErrorAccion()
        }
    }
    // El estudiante espera a que el profesor abra la sala: la apertura la calcula el backend
    // (presencia o intervalo), así que se refresca la lista mientras la pantalla está visible.
    if (!viewModel.esModerador) {
        LaunchedEffect(Unit) {
            while (true) {
                delay(30_000)
                viewModel.cargar(silencioso = true)
            }
        }
    }

    state.aperturaItem?.let { item ->
        AperturaSalaDialog(
            cursoNombre = item.cursoNombre,
            guardando = state.aperturaGuardando,
            onConfirmar = viewModel::confirmarApertura,
            onCancelar = viewModel::cerrarApertura
        )
    }

    state.excepcionItem?.let { item ->
        AlertDialog(
            onDismissRequest = { motivoTexto = ""; viewModel.cerrarExcepcion() },
            title = { Text("Habilitar fuera de horario") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Indica el motivo para entrar a la sala de \"${item.cursoNombre}\" fuera de la ventana horaria.")
                    OutlinedTextField(
                        value = motivoTexto,
                        onValueChange = { if (it.length <= 500) motivoTexto = it },
                        label = { Text("Motivo") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.confirmarExcepcion(motivoTexto.trim()); motivoTexto = "" },
                    enabled = motivoTexto.isNotBlank() && !state.excepcionGuardando
                ) {
                    if (state.excepcionGuardando) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Text("Confirmar")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { motivoTexto = ""; viewModel.cerrarExcepcion() }, enabled = !state.excepcionGuardando) {
                    Text("Cancelar")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Videoconferencias") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        snackbarHost = { AulaFelisSnackbarHost(snackbarHostState) }
    ) { padding ->
        RecargaDeslizando(refrescando = state.isLoading, onRefrescar = { viewModel.cargar() }, padding = padding) {
            Column(Modifier.fillMaxSize().padding(padding)) {
                val enSala = state.presenciaHorarioId?.let { id -> state.items.firstOrNull { it.horarioId == id } }
                if (enSala != null) {
                    Surface(color = MaterialTheme.colorScheme.tertiaryContainer, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Estás en la sala de ${enSala.cursoNombre}. Mientras sigas aquí, tus estudiantes pueden entrar.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = viewModel::detenerPresencia) { Text("Salí de la sala") }
                        }
                    }
                }
            Box(Modifier.fillMaxSize()) {
                when {
                    state.isLoading -> ShimmerCardList()
                    state.items.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("No tienes cursos con videoconferencia disponible", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    else -> LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(state.items, key = { it.horarioId }) { item ->
                            VideoconferenciaCard(
                                item = item,
                                estado = viewModel.estadoDe(item),
                                esModerador = viewModel.esModerador,
                                resolviendoHabilitacion = state.resolviendoHabilitacionId == item.horarioId,
                                onToggleHabilitacion = { viewModel.toggleHabilitacion(item) },
                                onUnirse = { viewModel.unirse(item) },
                                onSolicitarExcepcion = { viewModel.abrirExcepcion(item) }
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
private fun AperturaSalaDialog(
    cursoNombre: String,
    guardando: Boolean,
    onConfirmar: (String, Duration?) -> Unit,
    onCancelar: () -> Unit
) {
    var motivo by remember { mutableStateOf("") }
    var duracion by remember { mutableStateOf<Duration?>(null) }
    AlertDialog(
        onDismissRequest = { if (!guardando) onCancelar() },
        title = { Text("Abrir sala fuera de horario") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Vas a abrir \"$cursoNombre\" a los estudiantes fuera del horario de clase. " +
                        "Queda registrado con tu nombre y el motivo."
                )
                OutlinedTextField(
                    value = motivo,
                    onValueChange = { if (it.length <= 500) motivo = it },
                    label = { Text("Motivo *") },
                    placeholder = { Text("Ej: clase de recuperación") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("¿Hasta cuándo?", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DURACIONES_APERTURA.forEach { opcion ->
                        FilterChip(
                            selected = duracion == opcion,
                            onClick = { duracion = opcion },
                            label = { Text(opcion?.let { "Próximas ${it.inWholeHours} h" } ?: "Mientras esté en la sala") }
                        )
                    }
                }
                if (duracion == null) {
                    Text(
                        "La sala solo estará abierta mientras estés dentro (entra con \"Habilitar fuera de horario\").",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = { onConfirmar(motivo, duracion) }, enabled = motivo.isNotBlank() && !guardando) {
                if (guardando) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                else Text("Abrir sala")
            }
        },
        dismissButton = {
            TextButton(onClick = onCancelar, enabled = !guardando) { Text("Cancelar") }
        }
    )
}

@Composable
private fun VideoconferenciaCard(
    item: VideoconferenciaItem,
    estado: EstadoSala,
    esModerador: Boolean,
    resolviendoHabilitacion: Boolean,
    onToggleHabilitacion: () -> Unit,
    onUnirse: () -> Unit,
    onSolicitarExcepcion: () -> Unit
) {
    val (estadoTexto, estadoColor) = when (estado) {
        EstadoSala.DISPONIBLE -> "Disponible ahora" to MaterialTheme.colorScheme.tertiary
        EstadoSala.FUERA_DE_HORARIO -> "Fuera de horario" to MaterialTheme.colorScheme.error
        EstadoSala.ESPERANDO_APERTURA -> "Esperando al profesor" to MaterialTheme.colorScheme.secondary
        EstadoSala.NO_HABILITADA -> "Sala no habilitada" to MaterialTheme.colorScheme.error
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(item.cursoNombre, fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.weight(1f))
                if (item.salonDescripcion.isNotBlank()) {
                    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceVariant) {
                        Text(item.salonDescripcion, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp), fontSize = 12.sp)
                    }
                }
            }

            DetalleRow(Icons.Default.CalendarMonth, DIAS_LABEL[item.diaSemana])
            DetalleRow(Icons.Default.Schedule, "${item.horaInicio} - ${item.horaFin}")
            item.profesorNombre?.let { DetalleRow(Icons.Default.Person, it) }
            item.cantidadEstudiantes?.let { DetalleRow(Icons.Default.Groups, "$it estudiantes inscritos") }

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(shape = MaterialTheme.shapes.medium, color = estadoColor.copy(alpha = 0.15f)) {
                    Text(
                        estadoTexto,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = estadoColor
                    )
                }
                if (esModerador) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Habilitada", fontSize = 12.sp, modifier = Modifier.padding(end = 4.dp))
                        if (resolviendoHabilitacion) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        } else {
                            Switch(checked = item.habilitada, onCheckedChange = { onToggleHabilitacion() })
                        }
                    }
                }
            }

            when {
                estado == EstadoSala.DISPONIBLE -> Button(onClick = onUnirse, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.VideoCall, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Unirse a Sala")
                }
                esModerador -> OutlinedButton(onClick = onSolicitarExcepcion, modifier = Modifier.fillMaxWidth()) {
                    Text("Habilitar fuera de horario")
                }
                else -> Button(onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth()) {
                    Text(estadoTexto)
                }
            }
        }
    }
}

@Composable
private fun DetalleRow(icono: androidx.compose.ui.graphics.vector.ImageVector, texto: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(icono, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(texto, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
