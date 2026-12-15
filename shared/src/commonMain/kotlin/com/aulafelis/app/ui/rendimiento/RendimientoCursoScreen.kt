package com.aulafelis.app.ui.rendimiento

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.koin.compose.viewmodel.koinViewModel
import com.aulafelis.app.core.util.aDecimales
import com.aulafelis.app.data.network.dto.rendimiento.RendimientoEstudianteDto
import com.aulafelis.app.data.network.dto.rendimiento.RendimientoPeriodoDto
import com.aulafelis.app.ui.common.ShimmerCardList
import com.aulafelis.app.ui.common.anclaInformativa
import com.aulafelis.app.ui.theme.EscalaNotas
import kotlin.math.abs

/**
 * Detalle de rendimiento de un curso: agregado por período arriba, desglose por estudiante abajo
 * (paridad con `salon-rendimiento-tab` de aulafelis-web, brief 494). Entra desde el drill-down del
 * panel institucional (Director/Admin) o desde el botón "Ver rendimiento" que el profesor tiene
 * en `ContenidoCursoScreen` para su propio curso.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RendimientoCursoScreen(
    cursoContenidoId: Int,
    onBack: () -> Unit,
    viewModel: RendimientoCursoViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsState()

    LaunchedEffect(cursoContenidoId) { viewModel.cargar(cursoContenidoId) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            state.curso?.cursoNombre ?: "Rendimiento",
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        state.curso?.salonDescripcion?.let {
                            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when {
                state.isLoading -> ShimmerCardList()
                state.error != null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(state.error!!, color = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.height(8.dp))
                        TextButton(onClick = { viewModel.cargar(cursoContenidoId) }) { Text("Reintentar") }
                    }
                }
                else -> {
                    val curso = state.curso
                    val estudiantes = state.estudiantes?.estudiantes ?: emptyList()
                    val enRiesgo = estudiantes.count { RendimientoCursoViewModel.esEnRiesgo(it) }

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (curso != null && curso.periodos.isNotEmpty()) {
                            item {
                                Text("Por período", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                            items(curso.periodos.sortedBy { it.periodoOrden }, key = { "p${it.periodoId}" }) { periodo ->
                                PeriodoCursoCard(periodo)
                            }
                            item { Spacer(Modifier.height(4.dp)) }
                        }

                        item {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "Por estudiante",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                if (enRiesgo > 0) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.anclaInformativa("rendimiento_curso.en_riesgo")
                                    ) {
                                        Icon(Icons.Default.WarningAmber, contentDescription = null, tint = EscalaNotas.critico, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            "$enRiesgo en riesgo",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = EscalaNotas.critico
                                        )
                                    }
                                }
                            }
                        }

                        if (estudiantes.isEmpty()) {
                            item {
                                Text(
                                    "Sin estudiantes con calificaciones aún",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                            }
                        } else {
                            items(estudiantes, key = { it.estudianteId }) { estudiante ->
                                EstudianteRendimientoCard(estudiante)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PeriodoCursoCard(periodo: RendimientoPeriodoDto) {
    Card(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(periodo.periodoNombre, style = MaterialTheme.typography.bodyMedium)
                Text(
                    "${periodo.totalEstudiantesConNota} estudiantes con nota",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            OutlierIndicador(periodo.outlierVsPeriodoAnterior ?: periodo.outlierVsAnioAnterior)
            Spacer(Modifier.width(8.dp))
            val promedio = periodo.promedioCurso
            Text(
                promedio?.aDecimales(1) ?: "—",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = promedio?.let { EscalaNotas.deNota(it) } ?: MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun EstudianteRendimientoCard(estudiante: RendimientoEstudianteDto) {
    val ultimo = estudiante.periodos.maxByOrNull { it.periodoOrden }
    val enRiesgo = RendimientoCursoViewModel.esEnRiesgo(estudiante)
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (enRiesgo) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f)
            else MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(estudiante.estudianteNombre, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (ultimo != null) {
                    Text(ultimo.periodoNombre, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (ultimo != null) {
                OutlierIndicador(ultimo.outlierVsPeriodoAnterior ?: ultimo.outlierVsAnioAnterior)
                Spacer(Modifier.width(8.dp))
                Text(
                    ultimo.promedio?.aDecimales(1) ?: "—",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = ultimo.promedio?.let { EscalaNotas.deNota(it) } ?: MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/** Ambos outliers (curso y por-estudiante) llegan como `Double?` sueltos en este punto. */
@Composable
private fun OutlierIndicador(outlier: Double?) {
    if (outlier == null) return
    val subio = outlier >= 0
    val icono = if (subio) Icons.AutoMirrored.Filled.TrendingUp else Icons.AutoMirrored.Filled.TrendingDown
    val color = if (subio) EscalaNotas.logrado else EscalaNotas.critico
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icono, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
        Text(abs(outlier).aDecimales(1), style = MaterialTheme.typography.labelSmall, color = color)
    }
}
