package com.aulafelis.app.ui.calendario

import com.aulafelis.app.ui.common.RecargaDeslizando
import com.aulafelis.app.core.util.DateFormatters
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.koin.compose.viewmodel.koinViewModel
import com.aulafelis.app.data.network.dto.sistema.EventoCalendarioDto
import com.aulafelis.app.ui.common.EmptyState
import com.aulafelis.app.ui.common.ShimmerCardList
import com.aulafelis.app.ui.common.anclaInformativa
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarioScreen(
    onBack: () -> Unit,
    viewModel: CalendarioViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val filtrados by viewModel.listaFiltrada.collectAsState()
    var busquedaInput by remember { mutableStateOf("") }

    LaunchedEffect(busquedaInput) {
        delay(300)
        viewModel.buscar(busquedaInput)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Calendario") },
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
        RecargaDeslizando(refrescando = uiState.isLoading, onRefrescar = { viewModel.cargar() }, padding = padding) {
            Column(Modifier.fillMaxSize().padding(padding)) {
                // Selector de año
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { viewModel.cambiarAnio(uiState.anioSeleccionado - 1) }) {
                        Icon(Icons.Default.ChevronLeft, "Año anterior")
                    }
                    Text(
                        "${uiState.anioSeleccionado}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.anclaInformativa("calendario.selector_anio")
                    )
                    val anioActual = DateFormatters.hoyLocal().year
                    IconButton(
                        onClick = { viewModel.cambiarAnio(uiState.anioSeleccionado + 1) },
                        enabled = uiState.anioSeleccionado < anioActual
                    ) {
                        Icon(Icons.Default.ChevronRight, "Año siguiente")
                    }
                }
    
                // Búsqueda
                OutlinedTextField(
                    value = busquedaInput,
                    onValueChange = { busquedaInput = it },
                    placeholder = { Text("Buscar evento...") },
                    leadingIcon = { Icon(Icons.Default.Search, null) },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    singleLine = true
                )
    
                // Filtro de mes
                val meses = listOf(
                    "Ene", "Feb", "Mar", "Abr", "May", "Jun",
                    "Jul", "Ago", "Sep", "Oct", "Nov", "Dic"
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        FilterChip(
                            selected = uiState.mesSeleccionado == null,
                            onClick = { viewModel.filtrarMes(null) },
                            label = { Text("Todos") }
                        )
                    }
                    items(meses.size) { index ->
                        FilterChip(
                            selected = uiState.mesSeleccionado == index + 1,
                            onClick = {
                                viewModel.filtrarMes(if (uiState.mesSeleccionado == index + 1) null else index + 1)
                            },
                            label = { Text(meses[index]) }
                        )
                    }
                }
    
                when {
                    uiState.isLoading -> ShimmerCardList()
                    uiState.error != null -> {
                        Column(
                            Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(uiState.error!!, color = MaterialTheme.colorScheme.error)
                            Spacer(Modifier.height(8.dp))
                            Button(onClick = { viewModel.cargar() }) { Text("Reintentar") }
                        }
                    }
                    filtrados.isEmpty() -> {
                        EmptyState(icon = Icons.Default.CalendarMonth, mensaje = "No hay eventos este mes")
                    }
                    else -> {
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(filtrados, key = { it.id }) { evento ->
                                EventoCard(evento, modifier = Modifier.animateItem())
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EventoCard(evento: EventoCalendarioDto, modifier: Modifier = Modifier) {
    val iconoTipo = when (evento.tipo.lowercase()) {
        "feriado" -> Icons.Default.BeachAccess
        "académico", "academico" -> Icons.Default.School
        "institucional" -> Icons.Default.Business
        "deportivo" -> Icons.Default.SportsBasketball
        "cultural" -> Icons.Default.TheaterComedy
        else -> Icons.Default.Event
    }

    Card(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(12.dp)) {
            Icon(
                iconoTipo, null,
                modifier = Modifier.size(40.dp).padding(end = 12.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Column(Modifier.weight(1f)) {
                Text(evento.titulo, fontWeight = FontWeight.Bold)
                evento.descripcion?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                Spacer(Modifier.height(4.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AssistChip(
                        onClick = {},
                        label = { Text(evento.tipo, style = MaterialTheme.typography.labelSmall) },
                        leadingIcon = { Icon(iconoTipo, null, Modifier.size(16.dp)) },
                        modifier = Modifier.anclaInformativa("calendario.tipo_evento")
                    )
                }

                Spacer(Modifier.height(4.dp))

                val fechaTexto = buildString {
                    append(DateFormatters.aDisplay(evento.fechaInicio))
                    evento.fechaFin?.let { append(" — ${DateFormatters.aDisplay(it)}") }
                    evento.hora?.let { append(" · $it") }
                }
                Text(fechaTexto, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)

                evento.ubicacion?.let {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.LocationOn, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.outline)
                        Spacer(Modifier.width(4.dp))
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                    }
                }
            }
        }
    }
}

