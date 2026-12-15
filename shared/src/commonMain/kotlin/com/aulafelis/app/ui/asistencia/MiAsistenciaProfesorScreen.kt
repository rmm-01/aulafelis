package com.aulafelis.app.ui.asistencia

import com.aulafelis.app.core.util.MESES_ES
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.koin.compose.viewmodel.koinViewModel
import com.aulafelis.app.data.network.dto.asistencia.AsistenciaDetalleDto
import com.aulafelis.app.ui.theme.AulaFelisStatusBlue
import com.aulafelis.app.ui.theme.AulaFelisStatusGray
import com.aulafelis.app.ui.theme.AulaFelisStatusGreen
import com.aulafelis.app.ui.theme.AulaFelisStatusOrange
import com.aulafelis.app.ui.theme.AulaFelisStatusRed
import com.aulafelis.app.core.util.DateFormatters
import com.aulafelis.app.ui.common.anclaInformativa

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MiAsistenciaProfesorScreen(
    onBack: () -> Unit,
    viewModel: MiAsistenciaProfesorViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    val meses = MESES_ES

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Mi asistencia") },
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
        PullToRefreshBox(
            isRefreshing = uiState.isLoading,
            onRefresh = { viewModel.cargar() },
            modifier = Modifier.fillMaxSize().padding(padding)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        var mesExpanded by remember { mutableStateOf(false) }
                        ExposedDropdownMenuBox(
                            expanded = mesExpanded,
                            onExpandedChange = { mesExpanded = it },
                            modifier = Modifier.weight(1f)
                        ) {
                            OutlinedTextField(
                                value = meses[uiState.mesSeleccionado - 1],
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Mes") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(mesExpanded) },
                                modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
                                textStyle = MaterialTheme.typography.bodySmall
                            )
                            ExposedDropdownMenu(
                                expanded = mesExpanded,
                                onDismissRequest = { mesExpanded = false }
                            ) {
                                meses.forEachIndexed { index, nombre ->
                                    DropdownMenuItem(
                                        text = { Text(nombre) },
                                        onClick = {
                                            mesExpanded = false
                                            viewModel.cambiarMes(index + 1)
                                        }
                                    )
                                }
                            }
                        }

                        val anioActual = DateFormatters.hoyLocal().year
                        var anioExpanded by remember { mutableStateOf(false) }
                        ExposedDropdownMenuBox(
                            expanded = anioExpanded,
                            onExpandedChange = { anioExpanded = it },
                            modifier = Modifier.width(120.dp)
                        ) {
                            OutlinedTextField(
                                value = "${uiState.anioSeleccionado}",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Año") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(anioExpanded) },
                                modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
                                textStyle = MaterialTheme.typography.bodySmall
                            )
                            ExposedDropdownMenu(
                                expanded = anioExpanded,
                                onDismissRequest = { anioExpanded = false }
                            ) {
                                (anioActual downTo anioActual - 2).forEach { anio ->
                                    DropdownMenuItem(
                                        text = { Text("$anio") },
                                        onClick = {
                                            anioExpanded = false
                                            viewModel.cambiarAnio(anio)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                if (uiState.error != null) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                uiState.error!!,
                                modifier = Modifier.padding(12.dp),
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }

                if (uiState.asistencias.isNotEmpty()) {
                    val resumen = calcularResumen(uiState.asistencias)
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            elevation = CardDefaults.cardElevation(2.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp).fillMaxWidth().anclaInformativa("mi_asistencia_profesor.resumen"),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                ResumenChip("Asistencias", resumen.asistencias, AulaFelisStatusGreen)
                                ResumenChip("Tardanzas", resumen.tardanzas, AulaFelisStatusOrange)
                                ResumenChip("Faltas", resumen.faltas, AulaFelisStatusRed)
                            }
                        }
                    }
                }

                if (!uiState.isLoading && uiState.asistencias.isEmpty() && uiState.error == null) {
                    item {
                        Text(
                            "Sin registros de asistencia para este período",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 24.dp)
                        )
                    }
                }

                items(uiState.asistencias, key = { it.fecha }) { asistencia ->
                    Column(Modifier.animateItem()) { AsistenciaProfesorItem(asistencia) }
                }
            }
        }
    }
}

@Composable
private fun AsistenciaProfesorItem(asistencia: AsistenciaDetalleDto) {
    val colorEstado = when (asistencia.estadoCodigo) {
        "A" -> AulaFelisStatusGreen
        "T" -> AulaFelisStatusOrange
        "F" -> AulaFelisStatusRed
        "J" -> AulaFelisStatusBlue
        else -> AulaFelisStatusGray
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(colorEstado, MaterialTheme.shapes.extraSmall)
            )
            Column(Modifier.weight(1f)) {
                Text(
                    asistencia.fecha.take(10),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    asistencia.estadoDescripcion.ifEmpty { asistencia.estado },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                asistencia.horaEntrada?.let {
                    Text("E: $it", style = MaterialTheme.typography.labelSmall)
                }
                asistencia.horaSalida?.let {
                    Text("S: $it", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun ResumenChip(label: String, count: Int, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("$count", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = color)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private data class ResumenCalc(val asistencias: Int, val tardanzas: Int, val faltas: Int)

private fun calcularResumen(asistencias: List<AsistenciaDetalleDto>): ResumenCalc {
    var a = 0; var t = 0; var f = 0
    asistencias.forEach {
        when (it.estadoCodigo) {
            "A" -> a++
            "T" -> t++
            "F" -> f++
        }
    }
    return ResumenCalc(a, t, f)
}
