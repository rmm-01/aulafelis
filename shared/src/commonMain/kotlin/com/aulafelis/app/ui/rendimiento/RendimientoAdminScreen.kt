package com.aulafelis.app.ui.rendimiento

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.koin.compose.viewmodel.koinViewModel
import com.aulafelis.app.core.util.aDecimales
import com.aulafelis.app.data.network.dto.rendimiento.ReporteRendimientoDto
import com.aulafelis.app.ui.common.EmptyState
import com.aulafelis.app.ui.common.ShimmerCardList
import com.aulafelis.app.ui.common.anclaInformativa
import com.aulafelis.app.ui.theme.EscalaNotas

/**
 * Rendimiento institucional (Director/Admin/Coordinador/Promotor). Un curso por tarjeta,
 * ordenado por mayor desvío primero — paridad con `admin-rendimiento` de aulafelis-web (brief 492).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RendimientoAdminScreen(
    onBack: () -> Unit,
    onVerCurso: (Int) -> Unit,
    viewModel: RendimientoAdminViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Rendimiento") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = state.isLoading,
            onRefresh = { viewModel.cargar() },
            modifier = Modifier.fillMaxSize().padding(padding)
        ) {
            when {
                state.isLoading && state.cursos.isEmpty() -> ShimmerCardList()
                state.error != null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(state.error!!, color = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.height(8.dp))
                        TextButton(onClick = { viewModel.cargar() }) { Text("Reintentar") }
                    }
                }
                state.cursos.isEmpty() -> EmptyState(
                    icon = Icons.Default.Assessment,
                    mensaje = "No hay cursos con calificaciones registradas"
                )
                else -> Column(Modifier.fillMaxSize()) {
                    KpisRendimientoInstitucional(state.kpis)
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(state.cursosOrdenados, key = { it.cursoContenidoId }) { curso ->
                            CursoRendimientoAdminCard(curso, onClick = { onVerCurso(curso.cursoContenidoId) })
                        }
                    }
                }
            }
        }
    }
}

/**
 * Los mismos 3 KPIs que `admin-rendimiento` en aulafelis-web. `StatCard` espera un `Int` como cifra
 * destacada, así que el promedio institucional (decimal) va en una tarjeta propia en vez de
 * forzarlo — truncarlo a entero perdería el `.5` que sí importa en una escala de 0 a 20.
 */
@Composable
private fun KpisRendimientoInstitucional(kpis: RendimientoAdminKpis) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        com.aulafelis.app.ui.common.StatCard(
            titulo = "Cursos evaluados",
            valor = kpis.totalCursos,
            subtitulo = "total",
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f)
        )
        com.aulafelis.app.ui.common.StatCard(
            titulo = "Con desvío",
            valor = kpis.cursosConOutlier,
            subtitulo = "cursos",
            color = if (kpis.cursosConOutlier > 0) EscalaNotas.critico else MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f).anclaInformativa("rendimiento_admin.con_desvio")
        )
        Card(Modifier.weight(1f)) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Promedio inst.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                Text(
                    kpis.promedioInstitucional?.aDecimales(1) ?: "—",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = kpis.promedioInstitucional?.let { EscalaNotas.deNota(it) } ?: MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun CursoRendimientoAdminCard(curso: ReporteRendimientoDto, onClick: () -> Unit) {
    val ultimoPeriodo = curso.periodos.maxByOrNull { it.periodoOrden }
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(curso.cursoNombre, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(curso.salonDescripcion, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (ultimoPeriodo != null) {
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        val promedio = ultimoPeriodo.promedioCurso
                        Text(
                            promedio?.aDecimales(1) ?: "—",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = promedio?.let { EscalaNotas.deNota(it) } ?: MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "· ${ultimoPeriodo.periodoNombre} · ${ultimoPeriodo.totalEstudiantesConNota} estudiantes",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlierDelCurso(ultimoPeriodo.outlierVsPeriodoAnterior ?: ultimoPeriodo.outlierVsAnioAnterior)
                }
            }
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun OutlierDelCurso(outlier: Double?) {
    if (outlier == null) return
    val subio = outlier >= 0
    val icono = if (subio) Icons.AutoMirrored.Filled.TrendingUp else Icons.AutoMirrored.Filled.TrendingDown
    val color = if (subio) EscalaNotas.logrado else EscalaNotas.critico
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(top = 4.dp).anclaInformativa("rendimiento_admin.outlier")
    ) {
        Icon(icono, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
        Text(
            (if (subio) "+" else "") + outlier.aDecimales(1),
            style = MaterialTheme.typography.labelSmall,
            color = color
        )
    }
}
