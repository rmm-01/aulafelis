package com.aulafelis.app.ui.rendimiento

import com.aulafelis.app.ui.common.RecargaDeslizando
import com.aulafelis.app.core.util.aDecimales
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.koin.compose.viewmodel.koinViewModel
import com.aulafelis.app.data.network.dto.rendimiento.RendimientoPeriodoEstudianteDto
import com.aulafelis.app.data.network.dto.rendimiento.RendimientoPropioCursoDto
import com.aulafelis.app.ui.common.ShimmerCardList
import com.aulafelis.app.ui.common.anclaInformativa
import com.aulafelis.app.ui.theme.EscalaNotas
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MiRendimientoScreen(
    onBack: () -> Unit,
    viewModel: MiRendimientoViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Mi Rendimiento") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    ) { padding ->
        RecargaDeslizando(refrescando = state.isLoading, onRefrescar = { viewModel.cargar() }, padding = padding) {
            Box(Modifier.fillMaxSize().padding(padding)) {
                when {
                    state.isLoading -> ShimmerCardList()
                    state.error != null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.ErrorOutline, null, tint = MaterialTheme.colorScheme.error)
                            Spacer(Modifier.height(8.dp))
                            Text(state.error ?: "", color = MaterialTheme.colorScheme.error)
                            Spacer(Modifier.height(8.dp))
                            TextButton(onClick = { viewModel.cargar() }) { Text("Reintentar") }
                        }
                    }
                    state.cursos.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Aún no hay rendimiento registrado", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    else -> LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(state.cursos, key = { it.cursoContenidoId }) { curso ->
                            CursoRendimientoCard(curso)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CursoRendimientoCard(curso: RendimientoPropioCursoDto) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(curso.cursoNombre, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("Año ${curso.anio}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(12.dp))
            if (curso.periodos.isEmpty()) {
                Text("Sin períodos con calificaciones aún", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                curso.periodos.sortedBy { it.periodoOrden }.forEach { periodo ->
                    FilaPeriodo(periodo)
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun FilaPeriodo(periodo: RendimientoPeriodoEstudianteDto) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(periodo.periodoNombre, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            OutlierIndicador(periodo)
            Spacer(Modifier.width(8.dp))
            val promedio = periodo.promedio
            Text(
                text = promedio?.let { it.aDecimales(1) } ?: "—",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = promedio?.let { EscalaNotas.deNota(it) } ?: MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        val promedio = periodo.promedio
        if (promedio != null) {
            LinearProgressIndicator(
                progress = { (promedio / 20.0).toFloat().coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                color = EscalaNotas.deNota(promedio),
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        }
    }
}

/**
 * Los outliers comparan el promedio del período contra el anterior y contra el mismo período
 * del año previo — cualquiera de los dos que venga no-nulo señala una variación atípica.
 */
@Composable
private fun OutlierIndicador(periodo: RendimientoPeriodoEstudianteDto) {
    val outlier = periodo.outlierVsPeriodoAnterior ?: periodo.outlierVsAnioAnterior ?: return
    val subio = outlier >= 0
    val icono = if (subio) Icons.Default.TrendingUp else Icons.Default.TrendingDown
    val color = if (subio) EscalaNotas.logrado else EscalaNotas.critico
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.anclaInformativa("mi_rendimiento.outlier")) {
        Icon(icono, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
        Text(
            text = abs(outlier).aDecimales(1),
            style = MaterialTheme.typography.labelSmall,
            color = color
        )
    }
}
