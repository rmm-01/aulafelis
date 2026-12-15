package com.aulafelis.app.ui.asistencia

import com.aulafelis.app.ui.common.RecargaDeslizando
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aulafelis.app.core.util.DateFormatters
import com.aulafelis.app.core.util.nombreMes
import com.aulafelis.app.ui.common.AulaFelisSnackbarHost
import com.aulafelis.app.ui.common.ObservarError
import com.aulafelis.app.ui.common.ObservarMensajeExito
import com.aulafelis.app.ui.common.anclaInformativa
import kotlinx.datetime.format
import kotlinx.datetime.number
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfesorAsistenciaSalonesScreen(
    onBack: () -> Unit,
    viewModel: ProfesorAsistenciaSalonesViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val salon = state.salonSeleccionado
    var elegirFecha by remember { mutableStateOf(false) }
    // Un único salón se abre solo: "atrás" sale de la pantalla en vez de mostrar una lista de uno
    val conLista = state.salones.size > 1

    val snackbarHostState = remember { SnackbarHostState() }
    ObservarMensajeExito(state.mensajeExito, snackbarHostState) { viewModel.limpiarMensajes() }
    ObservarError(state.errorGuardado, snackbarHostState) { viewModel.limpiarMensajes() }

    if (elegirFecha) {
        FechaPickerDialog(
            fechaActual = state.fecha,
            onConfirm = { elegirFecha = false; viewModel.cambiarFecha(it) },
            onDismiss = { elegirFecha = false }
        )
    }

    Scaffold(
        snackbarHost = { AulaFelisSnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Asistencia de mis salones")
                        salon?.let { Text(it.nombreSalon, style = MaterialTheme.typography.bodySmall) }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { if (salon != null && conLista) viewModel.volverASalones() else onBack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                }
            )
        }
    ) { padding ->
        RecargaDeslizando(refrescando = state.isLoading || state.cargandoDetalle, onRefrescar = { viewModel.recargar() }, padding = padding) {
            Column(Modifier.fillMaxSize().padding(padding)) {
                when {
                    state.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                    state.error != null && state.salones.isEmpty() -> Mensaje(state.error ?: "", onReintentar = viewModel::cargarSalones)
                    state.salones.isEmpty() -> Mensaje("No tienes salones asignados.")
                    salon == null -> LazyColumn(
                        modifier = Modifier.fillMaxSize().anclaInformativa("asistencia_salones_profesor.lista"),
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(state.salones, key = { it.salonId }) { s -> SalonCard(s, onClick = { viewModel.seleccionarSalon(s) }) }
                    }
                    !salon.tieneBiometrico -> BannerSinBiometrico()
                    else -> {
                        BarraPeriodo(
                            vista = state.vista,
                            etiqueta = if (state.vista == VistaAsistencia.DIA) state.fecha.format(DateFormatters.DISPLAY_DATE)
                            else "${nombreMes(state.fecha.month.number)} ${state.fecha.year}",
                            onVista = viewModel::cambiarVista,
                            onElegirFecha = { elegirFecha = true },
                            onMoverMes = viewModel::moverMes
                        )
                        LeyendaEstados()
                        when (state.vista) {
                            VistaAsistencia.DIA -> VistaDia(
                                cargando = state.cargandoDetalle,
                                asistencia = state.asistenciaDia,
                                guardando = state.guardando,
                                onJustificar = viewModel::justificar,
                                onQuitarJustificacion = viewModel::quitarJustificacion
                            )
                            VistaAsistencia.MES -> if (state.cargandoDetalle) {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                            } else {
                                val personas = remember(state.asistenciaMes) { aMatrizMensual(state.asistenciaMes) }
                                VistaMesMatriz(
                                    personas = personas,
                                    diasEnMes = diasDelMes(state.fecha.year, state.fecha.month.number),
                                    feriados = emptySet(),
                                    personaLabel = "ESTUDIANTE"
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
private fun BarraPeriodo(
    vista: VistaAsistencia,
    etiqueta: String,
    onVista: (VistaAsistencia) -> Unit,
    onElegirFecha: () -> Unit,
    onMoverMes: (Int) -> Unit
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SingleChoiceSegmentedButtonRow {
            VistaAsistencia.entries.forEachIndexed { i, v ->
                SegmentedButton(
                    selected = vista == v,
                    onClick = { onVista(v) },
                    shape = SegmentedButtonDefaults.itemShape(i, VistaAsistencia.entries.size)
                ) { Text(if (v == VistaAsistencia.DIA) "Día" else "Mes") }
            }
        }
        Spacer(Modifier.weight(1f))
        if (vista == VistaAsistencia.DIA) {
            TextButton(onClick = onElegirFecha) {
                Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(etiqueta)
            }
        } else {
            IconButton(onClick = { onMoverMes(-1) }) { Icon(Icons.Default.ChevronLeft, contentDescription = "Mes anterior") }
            Text(etiqueta, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium)
            IconButton(onClick = { onMoverMes(1) }) { Icon(Icons.Default.ChevronRight, contentDescription = "Mes siguiente") }
        }
    }
}

@Composable
private fun Mensaje(texto: String, onReintentar: (() -> Unit)? = null) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(texto, color = MaterialTheme.colorScheme.onSurfaceVariant)
        onReintentar?.let { TextButton(onClick = it) { Text("Reintentar") } }
    }
}

private fun diasDelMes(anio: Int, mes: Int): Int = when (mes) {
    2 -> if ((anio % 4 == 0 && anio % 100 != 0) || anio % 400 == 0) 29 else 28
    4, 6, 9, 11 -> 30
    else -> 31
}
