package com.aulafelis.app.ui.asistencia

import kotlinx.datetime.number
import com.aulafelis.app.core.util.nombreMes
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import com.aulafelis.app.ui.common.AulaFelisSnackbarHost
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import com.aulafelis.app.ui.common.ShimmerCardList
import com.aulafelis.app.ui.common.anclaInformativa
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.aulafelis.app.ui.theme.AulaFelisStatusGreen
import com.aulafelis.app.ui.theme.AulaFelisStatusOrange
import com.aulafelis.app.ui.theme.AulaFelisStatusRed
import com.aulafelis.app.ui.theme.AulaFelisStatusPurple
import com.aulafelis.app.ui.theme.AulaFelisStatusGray
import com.aulafelis.app.ui.theme.AulaFelisOnSurfaceVariant
import com.aulafelis.app.ui.theme.AulaFelisOnStatus
import com.aulafelis.app.ui.theme.AulaFelisStatusFallback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.koin.compose.viewmodel.koinViewModel
import com.aulafelis.app.data.network.dto.asistencia.AsistenciaDetalleDto
import com.aulafelis.app.data.network.dto.asistencia.HijoApoderadoDto

private val ESTADO_COLOR = mapOf(
    "A" to AulaFelisStatusGreen,
    "T" to AulaFelisStatusOrange,
    "F" to AulaFelisStatusRed,
    "J" to AulaFelisStatusPurple,
    "-" to AulaFelisOnSurfaceVariant,
    "X" to AulaFelisStatusGray
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AsistenciaScreen(
    onBack: () -> Unit,
    viewModel: AsistenciaViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var initialLoadDone by remember { mutableStateOf(false) }
    if (!uiState.isLoading) initialLoadDone = true
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(uiState.error, initialLoadDone) {
        if (uiState.error != null && initialLoadDone) {
            val result = snackbarHostState.showSnackbar(
                message = uiState.error!!,
                actionLabel = "Reintentar",
                duration = SnackbarDuration.Long
            )
            if (result == SnackbarResult.ActionPerformed) viewModel.cargar()
        }
    }

    Scaffold(
        snackbarHost = { AulaFelisSnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Mi Asistencia") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.cargar() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refrescar")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
            )
        }
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = initialLoadDone && uiState.isLoading,
            onRefresh = { viewModel.cargar() },
            modifier = Modifier.fillMaxSize().padding(padding)
        ) {
            val hijoSeleccionado = uiState.hijoSeleccionado
            when {
                uiState.isLoading && !initialLoadDone -> ShimmerCardList(
                    count = 3,
                    modifier = Modifier.padding(top = 16.dp)
                )
                uiState.error != null && !initialLoadDone -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(uiState.error!!, color = MaterialTheme.colorScheme.error)
                        Button(onClick = { viewModel.cargar() }) { Text("Reintentar") }
                    }
                }
                uiState.mensajeRol != null -> Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                        Text(uiState.mensajeRol!!, modifier = Modifier.padding(16.dp))
                    }
                }
                hijoSeleccionado != null -> VistaEstudiante(
                    uiState = uiState,
                    onCambiarMes = viewModel::cambiarMes,
                    titulo = hijoSeleccionado.nombreCompleto,
                    onBack = viewModel::volverAHijos
                )
                uiState.hijos.isNotEmpty() -> VistaApoderado(
                    hijos = uiState.hijos,
                    onHijoClick = viewModel::seleccionarHijo
                )
                else -> VistaEstudiante(uiState = uiState, onCambiarMes = viewModel::cambiarMes)
            }
        }
    }
}

// ─── Vista Estudiante ─────────────────────────────────────────────────────────

@Composable
private fun VistaEstudiante(
    uiState: AsistenciaUiState,
    onCambiarMes: (Int, Int) -> Unit,
    titulo: String? = null,
    onBack: (() -> Unit)? = null
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        if (onBack != null && titulo != null) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(onClick = onBack) { Text("← Hijos") }
                    Spacer(Modifier.width(8.dp))
                    Text(titulo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Leyenda
        item { Leyenda() }

        // Resumen stats
        item {
            ResumenStats(
                asistencias = uiState.conteo.asistio,
                tardanzas = uiState.conteo.tardanza,
                faltas = uiState.conteo.falta,
                justificados = uiState.conteo.justificado,
                total = uiState.totalDias
            )
        }

        // Selector de mes
        item {
            SelectorMes(
                mes = uiState.mes,
                anio = uiState.anio,
                onCambiar = onCambiarMes
            )
        }

        // Calendario semanal
        item {
            CalendarioMensual(
                mes = uiState.mes,
                anio = uiState.anio,
                detalle = uiState.detalle
            )
        }
    }
}

// ─── Leyenda ──────────────────────────────────────────────────────────────────

@Composable
private fun Leyenda() {
    Card(
        modifier = Modifier.fillMaxWidth().padding(12.dp).anclaInformativa("asistencia.leyenda"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf("A" to "Asistió", "T" to "Tardanza", "F" to "Falta", "J" to "Justificado", "-" to "Pendiente").forEach { (code, label) ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .background(ESTADO_COLOR[code] ?: AulaFelisStatusFallback, MaterialTheme.shapes.extraSmall)
                    )
                    Text("$code = $label", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

// ─── Resumen stats ────────────────────────────────────────────────────────────

@Composable
private fun ResumenStats(asistencias: Int, tardanzas: Int, faltas: Int, justificados: Int, total: Int) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        StatBadge("${tardanzas}T", AulaFelisStatusOrange, Modifier.weight(1f))
        StatBadge("${asistencias}A", AulaFelisStatusGreen, Modifier.weight(1f))
        StatBadge("${faltas}F", AulaFelisStatusRed, Modifier.weight(1f))
        StatBadge("${justificados}J", AulaFelisStatusPurple, Modifier.weight(1f))
        StatBadge("${total}D", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
    }
}

@Composable
private fun StatBadge(texto: String, color: Color, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.15f))
    ) {
        Text(
            texto,
            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}

// ─── Selector de mes ──────────────────────────────────────────────────────────

@Composable
private fun SelectorMes(mes: Int, anio: Int, onCambiar: (Int, Int) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        IconButton(onClick = {
            val prev = LocalDate(anio, mes, 1).minus(1, DateTimeUnit.MONTH)
            onCambiar(prev.month.number, prev.year)
        }) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Mes anterior")
        }
        Text(
            "${nombreMes(mes)} $anio",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        IconButton(onClick = {
            val next = LocalDate(anio, mes, 1).plus(1, DateTimeUnit.MONTH)
            onCambiar(next.month.number, next.year)
        }) {
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Mes siguiente")
        }
    }
}

// ─── Calendario mensual ───────────────────────────────────────────────────────

@Composable
private fun CalendarioMensual(mes: Int, anio: Int, detalle: List<AsistenciaDetalleDto>) {
    // estadoCodigo es "A","T","F","J","-","X" — el campo que corresponde a colores
    val mapaEstados = detalle.associate { reg ->
        reg.fecha.take(10) to reg.estadoCodigo.ifBlank { reg.estadoIngreso }.ifBlank { "-" }
    }

    val primerDia = LocalDate(anio, mes, 1)
    // kotlinx-datetime no tiene `YearMonth`: el último día se saca del primero del mes siguiente.
    val ultimoDia = primerDia.plus(1, DateTimeUnit.MONTH).minus(1, DateTimeUnit.DAY)

    // Agrupar días del mes en semanas (Lun=0..Dom=6)
    // Semanas: cada fila es Lun-Vie del mes
    val semanas = mutableListOf<List<LocalDate?>>()
    var semanaActual = mutableListOf<LocalDate?>()

    // Relleno inicial si el mes no empieza en lunes
    val offsetInicio = (primerDia.dayOfWeek.isoDayNumber - 1) % 7  // Lun=0
    repeat(offsetInicio) { semanaActual.add(null) }

    var dia = primerDia
    while (dia <= ultimoDia) {
        semanaActual.add(dia)
        if (semanaActual.size == 7) {
            semanas.add(semanaActual.toList())
            semanaActual = mutableListOf()
        }
        dia = dia.plus(1, DateTimeUnit.DAY)
    }
    if (semanaActual.isNotEmpty()) {
        while (semanaActual.size < 7) semanaActual.add(null)
        semanas.add(semanaActual.toList())
    }

    val borderColor = MaterialTheme.colorScheme.outlineVariant
    val surfaceVariant = MaterialTheme.colorScheme.surfaceVariant
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .border(1.dp, borderColor, MaterialTheme.shapes.small)
    ) {
        // Cabecera días
        Row(modifier = Modifier.fillMaxWidth().background(surfaceVariant, RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))) {
            Box(modifier = Modifier.width(64.dp).padding(6.dp))
            listOf("Lun", "Mar", "Mié", "Jue", "Vie", "Sáb", "Dom").forEach { dia ->
                Text(
                    dia,
                    modifier = Modifier.weight(1f).padding(vertical = 6.dp),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = onSurfaceVariant
                )
            }
            Text(
                "Total",
                modifier = Modifier.width(44.dp).padding(vertical = 6.dp),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = onSurfaceVariant
            )
        }

        HorizontalDivider(color = borderColor)

        semanas.forEachIndexed { idx, semana ->
            // Calcular total de la semana (A+T contados como presencias)
            val presencias = semana.filterNotNull().count { d ->
                val est = mapaEstados[d.toString()]
                est == "A" || est == "T"
            }
            val diasHabiles = semana.filterNotNull().count { d ->
                val est = mapaEstados[d.toString()]
                est != null && est != "X"
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Etiqueta semana
                Text(
                    "Sem ${idx + 1}",
                    modifier = Modifier.width(64.dp).padding(vertical = 10.dp, horizontal = 4.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                semana.forEach { fecha ->
                    Box(
                        modifier = Modifier.weight(1f).aspectRatio(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        if (fecha != null) {
                            val estado = mapaEstados[fecha.toString()]
                            val bgColor = ESTADO_COLOR[estado]
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(2.dp)
                                    .background(
                                        bgColor?.copy(alpha = 0.85f) ?: Color.Transparent,
                                        MaterialTheme.shapes.extraSmall
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        "${fecha.day}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                        color = if (bgColor != null) AulaFelisOnStatus else onSurfaceVariant,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (estado != null && estado != "X") {
                                        Text(
                                            estado,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                            color = AulaFelisOnStatus,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Total semana
                Text(
                    if (diasHabiles > 0) "$presencias/$diasHabiles" else "0/0",
                    modifier = Modifier.width(44.dp),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall,
                    color = onSurfaceVariant
                )
            }

            if (idx < semanas.size - 1) HorizontalDivider(color = borderColor, thickness = 0.5.dp)
        }
    }
    Spacer(Modifier.height(16.dp))
}

// ─── Vista Apoderado ──────────────────────────────────────────────────────────

@Composable
private fun VistaApoderado(
    hijos: List<HijoApoderadoDto>,
    onHijoClick: (HijoApoderadoDto) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item { Text("Selecciona un hijo:", style = MaterialTheme.typography.titleMedium) }
        items(hijos, key = { it.estudianteId }) { hijo ->
            Card(
                modifier = Modifier.animateItem().fillMaxWidth().clickable { onHijoClick(hijo) },
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(hijo.nombreCompleto, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                        Text("${hijo.grado} - ${hijo.seccion}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
