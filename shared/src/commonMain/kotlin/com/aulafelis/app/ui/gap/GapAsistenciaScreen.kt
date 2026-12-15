package com.aulafelis.app.ui.gap

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.koin.compose.viewmodel.koinViewModel
import com.aulafelis.app.core.util.DateFormatters
import kotlinx.datetime.format
import com.aulafelis.app.data.network.dto.asistencia.AsistenciaSinCorreoDto
import com.aulafelis.app.data.network.dto.asistencia.EmailOutboxListaDto
import com.aulafelis.app.ui.common.ShimmerCardList
import com.aulafelis.app.ui.common.anclaInformativa
import com.aulafelis.app.ui.theme.AulaFelisCategoryBlue
import com.aulafelis.app.ui.theme.AulaFelisCategoryGreen
import com.aulafelis.app.ui.theme.AulaFelisCategoryOrangeDark
import kotlinx.datetime.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GapAsistenciaScreen(
    onBack: () -> Unit,
    viewModel: GapAsistenciaViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (state.estudianteSeleccionado != null) state.nombreEstudiante
                        else "Gap Asistencia",
                        modifier = Modifier.anclaInformativa("gap_asistencia.titulo")
                    )
                },
                navigationIcon = {
                    IconButton(onClick = {
                        if (state.estudianteSeleccionado != null) viewModel.volverALista()
                        else onBack()
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver")
                    }
                },
                actions = {
                    if (state.estudianteSeleccionado == null) {
                        IconButton(onClick = { viewModel.cargarGaps() }) {
                            Icon(Icons.Default.Refresh, "Recargar")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
            )
        }
    ) { padding ->
        if (state.estudianteSeleccionado != null) {
            DetalleEstudiante(
                state = state,
                modifier = Modifier.padding(padding)
            )
        } else {
            ListaGaps(
                state = state,
                onCambiarFecha = viewModel::cambiarFecha,
                onSeleccionar = viewModel::seleccionarEstudiante,
                onRefresh = viewModel::cargarGaps,
                modifier = Modifier.padding(padding)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ListaGaps(
    state: GapAsistenciaUiState,
    onCambiarFecha: (LocalDate) -> Unit,
    onSeleccionar: (Int, String) -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showDatePicker by remember { mutableStateOf(false) }
    val fmt = DateFormatters.DISPLAY_DATE

    Column(modifier = modifier.fillMaxSize()) {
        // Date selector
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Fecha: ${state.fecha.toString()}",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { showDatePicker = true }) {
                Icon(Icons.Default.CalendarMonth, "Cambiar fecha")
            }
        }

        // A un local: `state` vive en `:shared` y no hay smart cast entre módulos.
        val mensajeError = state.error
        if (state.isLoading) {
            ShimmerCardList(count = 5)
        } else if (mensajeError != null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.ErrorOutline, null, tint = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.height(8.dp))
                    Text(mensajeError, color = MaterialTheme.colorScheme.error)
                }
            }
        } else if (state.gaps.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Sin gaps de asistencia para esta fecha", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            // Stats summary
            val sinCorreo = state.gaps.count { it.outboxEstado == null }
            val fallidos = state.gaps.count { it.outboxEstado == "FAILED" }
            val pendientes = state.gaps.count { it.outboxEstado == "PENDING" }

            if (sinCorreo > 0 || fallidos > 0 || pendientes > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (sinCorreo > 0) StatusChip("Sin correo: $sinCorreo", MaterialTheme.colorScheme.error)
                    if (fallidos > 0) StatusChip("Fallidos: $fallidos", AulaFelisCategoryOrangeDark)
                    if (pendientes > 0) StatusChip("Pendientes: $pendientes", AulaFelisCategoryBlue)
                }
            }

            PullToRefreshBox(
                isRefreshing = state.isLoading,
                onRefresh = onRefresh,
                modifier = Modifier.fillMaxSize()
            ) {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(state.gaps, key = { "${it.estudianteId}_${it.tipo}_${it.horaRegistro}" }) { gap ->
                        Column(Modifier.animateItem()) {
                            GapCard(
                                gap = gap,
                                onClick = { onSeleccionar(gap.estudianteId, gap.alumno) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = state.fecha.toEpochDays() * 86400000L
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let {
                        onCambiarFecha(LocalDate.fromEpochDays((it / 86400000L).toInt()))
                    }
                    showDatePicker = false
                }) { Text("Aceptar") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancelar") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun StatusChip(text: String, color: Color) {
    Surface(
        color = color.copy(alpha = 0.12f),
        shape = MaterialTheme.shapes.small
    ) {
        Text(
            text = text,
            color = color,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun GapCard(
    gap: AsistenciaSinCorreoDto,
    onClick: () -> Unit
) {
    val estadoColor = when (gap.outboxEstado) {
        "SENT" -> AulaFelisCategoryGreen
        "FAILED" -> AulaFelisCategoryOrangeDark
        "PENDING" -> AulaFelisCategoryBlue
        else -> MaterialTheme.colorScheme.error
    }
    val estadoTexto = when (gap.outboxEstado) {
        "SENT" -> "Enviado"
        "FAILED" -> "Fallido"
        "PENDING" -> "Pendiente"
        else -> "Sin correo"
    }

    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = gap.alumno,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${gap.grado} • ${gap.salonNombre}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${gap.tipo} — ${gap.horaRegistro}",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Surface(
                color = estadoColor.copy(alpha = 0.12f),
                shape = MaterialTheme.shapes.small
            ) {
                Text(
                    text = estadoTexto,
                    color = estadoColor,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun DetalleEstudiante(
    state: GapAsistenciaUiState,
    modifier: Modifier = Modifier
) {
    if (state.cargandoDetalle) {
        ShimmerCardList(count = 4, modifier = modifier)
        return
    }

    val errorDetalle = state.errorDetalle
    if (errorDetalle != null) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(errorDetalle, color = MaterialTheme.colorScheme.error)
        }
        return
    }

    if (state.emailsEstudiante.isEmpty()) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Sin correos registrados para este estudiante", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(state.emailsEstudiante, key = { it.id }) { email ->
            Column(Modifier.animateItem()) { EmailOutboxCard(email) }
        }
    }
}

@Composable
private fun EmailOutboxCard(email: EmailOutboxListaDto) {
    val estadoColor = when (email.estado) {
        "SENT" -> AulaFelisCategoryGreen
        "FAILED" -> AulaFelisCategoryOrangeDark
        "PENDING" -> AulaFelisCategoryBlue
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.Email,
                    null,
                    tint = estadoColor,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = email.asunto,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    color = estadoColor.copy(alpha = 0.12f),
                    shape = MaterialTheme.shapes.small
                ) {
                    Text(
                        text = email.estado,
                        color = estadoColor,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Para: ${email.destinatario}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Tipo: ${email.tipo} • Intentos: ${email.intentos}/${email.maxIntentos}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!email.ultimoError.isNullOrBlank()) {
                Text(
                    text = "Error: ${email.ultimoError}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (email.fechaEnvio != null) {
                Text(
                    text = "Enviado: ${email.fechaEnvio}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
