package com.aulafelis.app.ui.asistencia

import com.aulafelis.app.core.util.MESES_ES
import com.aulafelis.app.core.util.siTieneTexto
import com.aulafelis.app.ui.common.TablaHeader
import com.aulafelis.app.ui.common.ColumnaTabla
import com.aulafelis.app.ui.theme.EstadoAsistencia
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.rememberScrollableState
import androidx.compose.foundation.gestures.scrollable
import kotlinx.coroutines.launch
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import com.aulafelis.app.ui.common.animateItemEntry
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.filled.Search
import androidx.compose.foundation.rememberScrollState
import com.aulafelis.app.ui.common.verticalScrollbar
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import com.aulafelis.app.ui.common.AulaFelisSnackbarHost
import com.aulafelis.app.ui.common.ShimmerCardList
import com.aulafelis.app.ui.common.ObservarError
import com.aulafelis.app.ui.common.ObservarMensajeExito
import com.aulafelis.app.ui.common.anclaInformativa
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import com.aulafelis.app.ui.theme.AulaFelisStatusGreen
import com.aulafelis.app.ui.theme.AulaFelisStatusOrange
import com.aulafelis.app.ui.theme.AulaFelisStatusRed
import com.aulafelis.app.ui.theme.AulaFelisStatusPurple
import com.aulafelis.app.ui.theme.AulaFelisStatusGray
import com.aulafelis.app.ui.theme.AulaFelisOnSurfaceVariant
import com.aulafelis.app.ui.theme.AulaFelisOnStatus
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.koin.compose.viewmodel.koinViewModel
import com.aulafelis.app.data.network.dto.asistencia.AsistenciaAsistenteAdminDto
import com.aulafelis.app.data.network.dto.asistencia.AsistenciaDiaDto
import com.aulafelis.app.data.network.dto.asistencia.AsistenciaProfesorDto
import com.aulafelis.app.data.network.dto.asistencia.EstadisticasDiaDto
import com.aulafelis.app.data.network.dto.asistencia.EstadisticasMultiRolDiaDto
import com.aulafelis.app.data.network.dto.asistencia.EstadisticasReporteDto
import com.aulafelis.app.data.network.dto.asistencia.EstadisticasSalonDto
import com.aulafelis.app.data.network.dto.asistencia.EstudianteAsistenciaDto
import com.aulafelis.app.data.network.dto.asistencia.PersonaReporteDto
import com.aulafelis.app.data.network.dto.asistencia.ReporteFiltradoAsistenciaDto
import com.aulafelis.app.data.network.dto.asistencia.SalonDto
import com.aulafelis.app.core.util.DateFormatters
import kotlinx.datetime.format
import kotlinx.datetime.LocalDate

private val FMT_DISPLAY = DateFormatters.DISPLAY_DATE

/** `kotlinx.datetime.Month` no trae `getDisplayName`: los nombres localizados son cosa de la JVM. */
private val MESES_CORTOS = listOf(
    "ene", "feb", "mar", "abr", "may", "jun",
    "jul", "ago", "sep", "oct", "nov", "dic"
)

private val LEYENDA = listOf(
    "A" to "Asistió",
    "T" to "Tardanza",
    "F" to "Falta",
    "J" to "Justificado",
    "-" to "Pendiente",
    "X" to "Sin registro"
)

// ─── Screen ──────────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DirectorAsistenciaScreen(
    onBack: () -> Unit,
    viewModel: DirectorAsistenciaViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsState()
    var tabIndex by remember { mutableIntStateOf(0) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showMesPicker by remember { mutableStateOf(false) }
    var showSemanaPicker by remember { mutableStateOf(false) }
    var vistaProf by remember { mutableStateOf(VistaAsistencia.DIA) }
    var vistaAdmin by remember { mutableStateOf(VistaAsistencia.DIA) }
    var vistaCoord by remember { mutableStateOf(VistaAsistencia.DIA) }
    var vistaPromo by remember { mutableStateOf(VistaAsistencia.DIA) }
    var vistaDir by remember { mutableStateOf(VistaAsistencia.DIA) }

    val snackbarHostState = remember { SnackbarHostState() }
    ObservarMensajeExito(state.mensajeExito, snackbarHostState) { viewModel.limpiarMensajes() }
    ObservarError(state.errorGuardado, snackbarHostState) { viewModel.limpiarMensajes() }

    LaunchedEffect(tabIndex) {
        when (tabIndex) {
            1 -> {
                viewModel.cargarProfesores()
                viewModel.cargarProfesoresAsistencia()
            }
            2 -> viewModel.cargarAsistentesAdmin()
            3 -> viewModel.cargarStaff("C")
            4 -> viewModel.cargarStaff("M")
            5 -> viewModel.cargarStaff("D")
        }
    }

    if (showDatePicker) {
        FechaPickerDialog(
            fechaActual = state.fechaSeleccionada,
            onConfirm = { fecha ->
                showDatePicker = false
                viewModel.cambiarFecha(fecha, tabIndex)
            },
            onDismiss = { showDatePicker = false }
        )
    }

    if (showMesPicker) {
        MesPickerDialog(
            mesActual = state.mesSeleccionado,
            anioActual = state.anioSeleccionado,
            onConfirm = { mes, anio ->
                showMesPicker = false
                viewModel.cambiarMes(mes, anio)
            },
            onDismiss = { showMesPicker = false }
        )
    }

    if (showSemanaPicker) {
        FechaPickerDialog(
            fechaActual = state.fechaSemana,
            onConfirm = { fecha ->
                showSemanaPicker = false
                viewModel.cambiarFechaSemana(fecha, tabIndex)
            },
            onDismiss = { showSemanaPicker = false }
        )
    }

    Scaffold(
        snackbarHost = { AulaFelisSnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Asistencias")
                        val vistaActual = when (tabIndex) {
                            1 -> vistaProf; 2 -> vistaAdmin; 3 -> vistaCoord
                            4 -> vistaPromo; 5 -> vistaDir; else -> state.vista
                        }
                        VistaToggle(
                            vista = vistaActual,
                            onChange = { v ->
                                when (tabIndex) {
                                    0 -> viewModel.cambiarVista(v)
                                    1 -> { vistaProf = v; if (v == VistaAsistencia.MES) viewModel.cargarMesProfesores() }
                                    2 -> { vistaAdmin = v; if (v == VistaAsistencia.MES) viewModel.cargarMesAdmin() }
                                    3 -> { vistaCoord = v; if (v == VistaAsistencia.MES) viewModel.cargarMesStaff("C") }
                                    4 -> { vistaPromo = v; if (v == VistaAsistencia.MES) viewModel.cargarMesStaff("M") }
                                    5 -> { vistaDir = v; if (v == VistaAsistencia.MES) viewModel.cargarMesStaff("D") }
                                }
                            }
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                actions = {
                    val vistaActual = when (tabIndex) {
                        1 -> vistaProf; 2 -> vistaAdmin; 3 -> vistaCoord
                        4 -> vistaPromo; 5 -> vistaDir; else -> state.vista
                    }
                    if (vistaActual == VistaAsistencia.MES) {
                        // El rango "bimestre" solo existe para estudiantes (pestaña 0).
                        val conBimestre = tabIndex == 0 && state.bimestres.isNotEmpty()
                        val rangoVisible = if (state.rangoReporte == "bimestre" && !conBimestre) "mes" else state.rangoReporte
                        RangoReporteToggle(
                            rango = rangoVisible,
                            conBimestre = conBimestre,
                            onChange = { r ->
                                val bim = state.bimestreSeleccionado
                                if (r == "bimestre" && bim != null) viewModel.seleccionarBimestre(bim, tabIndex)
                                else viewModel.cambiarRangoReporte(r, tabIndex)
                            }
                        )
                        Spacer(Modifier.width(4.dp))
                        if (rangoVisible == "bimestre") {
                            var menuBimestres by remember { mutableStateOf(false) }
                            Box {
                                TextButton(onClick = { menuBimestres = true }) {
                                    Icon(Icons.Default.DateRange, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(state.bimestreSeleccionado?.nombre ?: "Bimestre")
                                }
                                DropdownMenu(expanded = menuBimestres, onDismissRequest = { menuBimestres = false }) {
                                    state.bimestres.forEach { b ->
                                        DropdownMenuItem(
                                            text = { Text("${b.nombre} (${DateFormatters.aDisplay(b.fechaInicio)} – ${DateFormatters.aDisplay(b.fechaFin)})") },
                                            onClick = { menuBimestres = false; viewModel.seleccionarBimestre(b, tabIndex) }
                                        )
                                    }
                                }
                            }
                        } else if (rangoVisible == "semana") {
                            TextButton(onClick = { showSemanaPicker = true }) {
                                Icon(Icons.Default.DateRange, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Sem. ${state.fechaSemana.format(FMT_DISPLAY)}")
                            }
                        } else {
                            val mesNombre = MESES_CORTOS[state.mesSeleccionado - 1]
                            TextButton(onClick = { showMesPicker = true }) {
                                Icon(Icons.Default.DateRange, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("$mesNombre ${state.anioSeleccionado}")
                            }
                        }
                    } else {
                        TextButton(onClick = { showDatePicker = true }) {
                            Icon(Icons.Default.DateRange, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(state.fechaSeleccionada.format(FMT_DISPLAY))
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
            )
        }
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = state.isLoading && state.salones.isNotEmpty(),
            onRefresh = { viewModel.recargar() },
            modifier = Modifier.fillMaxSize().padding(padding)
        ) {
            Column(Modifier.fillMaxSize()) {
                Box {
                    PrimaryScrollableTabRow(selectedTabIndex = tabIndex, edgePadding = 0.dp) {
                        Tab(selected = tabIndex == 0, onClick = { tabIndex = 0 }, text = { Text("Estudiantes") })
                        Tab(selected = tabIndex == 1, onClick = { tabIndex = 1 }, text = { Text("Profesores") })
                        Tab(selected = tabIndex == 2, onClick = { tabIndex = 2 }, text = { Text("Asist. Admin") })
                        Tab(selected = tabIndex == 3, onClick = { tabIndex = 3 }, text = { Text("Coordinadores") })
                        Tab(selected = tabIndex == 4, onClick = { tabIndex = 4 }, text = { Text("Promotores") })
                        Tab(selected = tabIndex == 5, onClick = { tabIndex = 5 }, text = { Text("Directores") })
                    }
                    val showHint = tabIndex < 3
                    androidx.compose.animation.AnimatedVisibility(
                        visible = showHint,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier.align(Alignment.CenterEnd)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .background(
                                    brush = androidx.compose.ui.graphics.Brush.horizontalGradient(
                                        colors = listOf(
                                            MaterialTheme.colorScheme.surface.copy(alpha = 0f),
                                            MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                                            MaterialTheme.colorScheme.surface
                                        )
                                    )
                                )
                                .padding(start = 24.dp, end = 8.dp, top = 4.dp, bottom = 4.dp)
                        ) {
                            Icon(
                                Icons.Default.ChevronRight,
                                contentDescription = "Más roles",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                when {
                    state.isLoading && state.salones.isEmpty() -> ShimmerCardList()
                    tabIndex == 0 -> TabEstudiantes(state = state, viewModel = viewModel)
                    tabIndex == 1 -> TabProfesores(state = state, vista = vistaProf, viewModel = viewModel)
                    tabIndex == 2 -> TabAsistentesAdmin(state = state, vista = vistaAdmin, viewModel = viewModel)
                    tabIndex == 3 -> TabStaff(
                        personas = state.asistenciaCoordinadores, estadisticas = state.estadisticasCoordinadores,
                        cargando = state.cargandoCoordinadores, vista = vistaCoord, personaLabel = "COORDINADOR",
                        searchPlaceholder = "Buscar coordinador…", state = state, viewModel = viewModel, tabIdx = 3,
                        reporte = state.reporteMensualCoordinadores, cargandoMes = state.cargandoMesCoordinadores
                    )
                    tabIndex == 4 -> TabStaff(
                        personas = state.asistenciaPromotores, estadisticas = state.estadisticasPromotores,
                        cargando = state.cargandoPromotores, vista = vistaPromo, personaLabel = "PROMOTOR",
                        searchPlaceholder = "Buscar promotor…", state = state, viewModel = viewModel, tabIdx = 4,
                        reporte = state.reporteMensualPromotores, cargandoMes = state.cargandoMesPromotores
                    )
                    tabIndex == 5 -> TabStaff(
                        personas = state.asistenciaDirectores, estadisticas = state.estadisticasDirectores,
                        cargando = state.cargandoDirectores, vista = vistaDir, personaLabel = "DIRECTOR",
                        searchPlaceholder = "Buscar director…", state = state, viewModel = viewModel, tabIdx = 5,
                        reporte = state.reporteMensualDirectores, cargandoMes = state.cargandoMesDirectores
                    )
                }
            }
        }
    }
}

// ─── Toggle Día / Mes ─────────────────────────────────────────────────────────

@Composable
private fun VistaToggle(vista: VistaAsistencia, onChange: (VistaAsistencia) -> Unit) {
    Row(
        modifier = Modifier
            .background(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.extraLarge
            )
            .padding(2.dp)
    ) {
        listOf(VistaAsistencia.DIA to "Día", VistaAsistencia.MES to "Mes").forEach { (v, label) ->
            val selected = vista == v
            Box(
                modifier = Modifier
                    .background(
                        color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                        shape = MaterialTheme.shapes.large
                    )
                    .clickable { onChange(v) }
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selected) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                )
            }
        }
    }
}

// ─── Toggle Mes / Semana (rango del reporte) ─────────────────────────────────

@Composable
private fun RangoReporteToggle(rango: String, conBimestre: Boolean, onChange: (String) -> Unit) {
    Row(
        modifier = Modifier
            .background(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.extraLarge
            )
            .padding(2.dp)
    ) {
        (listOf("mes" to "Mes", "semana" to "Sem") + if (conBimestre) listOf("bimestre" to "Bim") else emptyList()).forEach { (v, label) ->
            val selected = rango == v
            Box(
                modifier = Modifier
                    .background(
                        color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                        shape = MaterialTheme.shapes.large
                    )
                    .clickable { onChange(v) }
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                )
            }
        }
    }
}

// ─── Tab Estudiantes ──────────────────────────────────────────────────────────

@Composable
private fun TabEstudiantes(state: DirectorAsistenciaState, viewModel: DirectorAsistenciaViewModel) {
    if (state.salonSeleccionado != null) {
        DetalleSalonScreen(state = state, onBack = { viewModel.deseleccionarSalon() }, viewModel = viewModel)
    } else {
        ListaSalonesScreen(state = state, viewModel = viewModel, onSalonClick = { viewModel.seleccionarSalon(it) })
    }
}

// ─── Leyenda ──────────────────────────────────────────────────────────────────

@Composable
internal fun LeyendaEstados() {
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LEYENDA.forEach { (codigo, desc) ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .background(
                                color = EstadoAsistencia.deCodigo(codigo) ?: AulaFelisOnSurfaceVariant,
                                shape = MaterialTheme.shapes.extraSmall
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            if (codigo == "-") "-" else codigo,
                            color = AulaFelisOnStatus,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(desc, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

// ─── Lista salones ────────────────────────────────────────────────────────────

@Composable
private fun ListaSalonesScreen(state: DirectorAsistenciaState, viewModel: DirectorAsistenciaViewModel, onSalonClick: (SalonDto) -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item { LeyendaEstados() }

        state.estadisticasGlobales?.let { est ->
            item { StatsGlobalesCard(est) }
        }

        state.estadisticasMultiRol?.let { multiRol ->
            item { StatsMultiRolCard(multiRol) }
        }

        item {
            PeriodoToggle(
                esVerano = state.esVerano,
                onChange = { viewModel.cambiarPeriodo(it) }
            )
        }

        item {
            Text(
                "Salones (${state.salonesFiltrados.size}):",
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
            )
        }

        itemsIndexed(state.salonesFiltrados, key = { _, s -> s.salonId }) { index, salon ->
            SalonCard(salon = salon, modifier = Modifier.animateItemEntry(index).animateItem().padding(horizontal = 12.dp), onClick = { onSalonClick(salon) })
        }

        if (state.salonesFiltrados.isEmpty() && state.salones.isNotEmpty()) {
            item {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    Text(
                        "No hay salones para el período ${if (state.esVerano) "verano" else "regular"}",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

// ─── Toggle Período ──────────────────────────────────────────────────────────

@Composable
private fun PeriodoToggle(esVerano: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(Icons.Default.DateRange, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
        Text("Período:", style = MaterialTheme.typography.labelMedium)
        Row(
            modifier = Modifier
                .background(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = MaterialTheme.shapes.extraLarge
                )
                .padding(2.dp)
        ) {
            listOf(false to "Regular", true to "Verano").forEach { (valor, label) ->
                val selected = esVerano == valor
                Box(
                    modifier = Modifier
                        .background(
                            color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                            shape = MaterialTheme.shapes.large
                        )
                        .clickable { onChange(valor) }
                        .padding(horizontal = 14.dp, vertical = 5.dp)
                ) {
                    Text(
                        label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }
    }
}

// ─── Stats Multi-Rol ─────────────────────────────────────────────────────────

// Keys = ASP_TipoPersona (código de una letra en BD), no el nombre completo del rol.
private val TIPO_PERSONA_LABEL = mapOf(
    "E" to "Estudiantes",
    "P" to "Profesores",
    "A" to "Asist. Admin",
    "C" to "Coordinadores",
    "M" to "Promotores",
    "D" to "Directores",
    "N" to "Administradores"
)

@Composable
private fun StatsMultiRolCard(stats: EstadisticasMultiRolDiaDto) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(
                "Asistencia por rol",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))
            stats.roles.forEach { rol ->
                val label = TIPO_PERSONA_LABEL[rol.tipoPersona] ?: rol.tipoPersona
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(100.dp))
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(16.dp)
                            .background(
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f),
                                shape = MaterialTheme.shapes.small
                            )
                    ) {
                        if (rol.total > 0) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(fraction = (rol.porcentaje / 100.0).toFloat().coerceIn(0f, 1f))
                                    .background(
                                        color = AulaFelisStatusGreen,
                                        shape = MaterialTheme.shapes.small
                                    )
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "${rol.porcentaje.toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.width(36.dp),
                        textAlign = TextAlign.End
                    )
                    Text(
                        "${rol.conEntrada}/${rol.total}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(48.dp),
                        textAlign = TextAlign.End
                    )
                    if (rol.tardanza > 0) {
                        Spacer(Modifier.width(4.dp))
                        Box(
                            modifier = Modifier
                                .background(
                                    color = AulaFelisStatusOrange.copy(alpha = 0.15f),
                                    shape = MaterialTheme.shapes.extraSmall
                                )
                                .padding(horizontal = 4.dp, vertical = 1.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "${rol.tardanza}T",
                                style = MaterialTheme.typography.labelSmall,
                                color = AulaFelisStatusOrange,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
            if (stats.totalSalones != null) {
                Spacer(Modifier.height(6.dp))
                Text(
                    "Salones: ${stats.salonesConRegistro ?: 0}/${stats.totalSalones} con registro",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// ─── Detalle salón ────────────────────────────────────────────────────────────

@Composable
private fun DetalleSalonScreen(state: DirectorAsistenciaState, onBack: () -> Unit, viewModel: DirectorAsistenciaViewModel? = null) {
    val salon = state.salonSeleccionado ?: return

    Column(Modifier.fillMaxSize()) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(onClick = onBack) { Text("← Salones") }
            Spacer(Modifier.width(8.dp))
            Column {
                Text(salon.nombreSalon, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("${salon.totalEstudiantes} alumnos", style = MaterialTheme.typography.bodySmall)
            }
        }

        // Banner INV-C11
        if (!salon.tieneBiometrico) {
            BannerSinBiometrico()
            return
        }

        LeyendaEstados()

        when (state.vista) {
            VistaAsistencia.DIA -> VistaDia(
                cargando = state.cargandoSalon,
                asistencia = state.asistenciaSalon,
                guardando = state.guardando,
                onJustificar = { id, obs -> viewModel?.justificarAsistencia(id, state.fechaSeleccionada.toString(), obs) },
                onQuitarJustificacion = { id -> viewModel?.quitarJustificacion(id, state.fechaSeleccionada.toString()) }
            )
            VistaAsistencia.MES -> if (viewModel != null) VistaMes(state, viewModel) else {}
        }
    }
}

@Composable
internal fun BannerSinBiometrico() {
    Card(
        modifier = Modifier.fillMaxWidth().padding(12.dp).anclaInformativa("asistencia_director.sin_biometrico"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
            Spacer(Modifier.width(12.dp))
            Text(
                "Filtro activo — Solo se registra asistencia biométrica desde 2do Primaria en adelante. " +
                "Los grados inferiores están fuera del alcance del sistema CrossChex.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }
}

// ─── Vista Día ────────────────────────────────────────────────────────────────

@Composable
internal fun VistaDia(
    cargando: Boolean,
    asistencia: AsistenciaDiaDto?,
    guardando: Boolean,
    onJustificar: (estudianteId: Int, observacion: String) -> Unit,
    onQuitarJustificacion: (estudianteId: Int) -> Unit
) {
    var justificando by remember { mutableStateOf<EstudianteAsistenciaDto?>(null) }
    justificando?.let { est ->
        JustificarDialog(
            estudiante = est,
            guardando = guardando,
            onDismiss = { justificando = null },
            onJustificar = { obs -> onJustificar(est.estudianteId, obs); justificando = null },
            onQuitar = { onQuitarJustificacion(est.estudianteId); justificando = null }
        )
    }
    when {
        cargando -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        asistencia == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Sin datos para esta fecha", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        else -> {
            var busqueda by remember { mutableStateOf("") }
            val estudiantesFiltrados = remember(asistencia.estudiantes, busqueda) {
                if (busqueda.isBlank()) asistencia.estudiantes
                else asistencia.estudiantes.filter { it.nombreCompleto.contains(busqueda, ignoreCase = true) }
            }
            val listState = rememberLazyListState()

            Column(Modifier.fillMaxSize()) {
                OutlinedTextField(
                    value = busqueda,
                    onValueChange = { busqueda = it },
                    placeholder = { Text("Buscar alumno…", style = MaterialTheme.typography.bodySmall) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                    textStyle = MaterialTheme.typography.bodySmall,
                    shape = MaterialTheme.shapes.medium
                )
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize().verticalScrollbar(listState),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                        item {
                            StatsBarSalon(asistencia)
                            Spacer(Modifier.height(4.dp))
                            TablaHeaderAsistencia()
                        }
                        estudiantesFiltrados.forEachIndexed { idx, est ->
                            item {
                                Column(Modifier.animateItem()) {
                                    FilaEstudianteDia(
                                        numero = idx + 1,
                                        estudiante = est,
                                        onClick = if (puedeJustificar(est.asistencias.firstOrNull())) {
                                            { justificando = est }
                                        } else null
                                    )
                                }
                            }
                        }
                        if (estudiantesFiltrados.isEmpty()) {
                            item {
                                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                                    Text("Sin resultados", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
            }
        }
    }
}

@Composable
private fun FilaEstudianteDia(numero: Int, estudiante: EstudianteAsistenciaDto, onClick: (() -> Unit)? = null) {
    val det = estudiante.asistencias.firstOrNull()
    val codigo = det?.estadoCodigo ?: "-"
    val color = EstadoAsistencia.deCodigo(codigo) ?: AulaFelisOnSurfaceVariant

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClickLabel = "Justificar", onClick = onClick) else Modifier)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            "$numero",
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.width(28.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Column(Modifier.weight(1f)) {
            Text(estudiante.nombreCompleto, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
            det?.observacion?.takeIf { det.esJustificado && it.isNotBlank() }?.let {
                Text("Justificado: $it", style = MaterialTheme.typography.labelSmall, color = AulaFelisStatusPurple)
            }
            if (!estudiante.dni.isNullOrBlank()) {
                Text("DNI: ${estudiante.dni}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Text(
            formatearHora(det?.horaEntrada),
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.width(56.dp),
            textAlign = TextAlign.Center
        )
        Text(
            formatearHora(det?.horaSalida),
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.width(56.dp),
            textAlign = TextAlign.Center
        )
        Box(
            modifier = Modifier
                .width(36.dp)
                .background(color = color, shape = MaterialTheme.shapes.extraSmall)
                .padding(vertical = 3.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(codigo, color = AulaFelisOnStatus, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
    }
    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
}

// ─── Filtro reporte dropdown ─────────────────────────────────────────────────

private val FILTROS_REPORTE = listOf(
    "todos" to "Todos",
    "faltando" to "Faltando",
    "viniendo" to "Asistiendo",
    "tarde" to "Tarde",
    "temprano" to "Temprano"
)

@Composable
private fun FiltroReporteDropdown(filtroActual: String, onCambiar: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val label = FILTROS_REPORTE.firstOrNull { it.first == filtroActual }?.second ?: "Todos"
    Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
        OutlinedButton(onClick = { expanded = true }) {
            Icon(Icons.Default.FilterList, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Filtro: $label", style = MaterialTheme.typography.labelMedium)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            FILTROS_REPORTE.forEach { (valor, texto) ->
                DropdownMenuItem(
                    text = { Text(texto) },
                    onClick = { expanded = false; onCambiar(valor) },
                    leadingIcon = {
                        if (valor == filtroActual) Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                )
            }
        }
    }
}

// ─── Stats bar reporte ──────────────────────────────────────────────────────

@Composable
private fun StatsBarReporte(est: EstadisticasReporteDto) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        shape = RoundedCornerShape(0.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            MiniStat("Asistió", est.asistio.toString(), AulaFelisStatusGreen)
            MiniStat("Tardanza", est.tardanza.toString(), AulaFelisStatusOrange)
            MiniStat("Falta", est.falta.toString(), AulaFelisStatusRed)
            MiniStat("Justif.", est.justificado.toString(), AulaFelisStatusPurple)
            MiniStat("Pendiente", est.pendiente.toString(), AulaFelisOnSurfaceVariant)
        }
    }
}

// ─── Vista Mes ────────────────────────────────────────────────────────────────

@Composable
private fun VistaMes(state: DirectorAsistenciaState, viewModel: DirectorAsistenciaViewModel) {
    // Local: `state` viene de :shared y Kotlin no hace smart cast sobre propiedades de otro módulo.
    val reporte = state.reporteMensual
    when {
        state.cargandoMes -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        reporte == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Sin datos para este mes", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        else -> {
            val salon = reporte.salones.firstOrNull()
            val personas = salon?.estudiantes ?: emptyList()
            val diasEnMes = salon?.diasEnMes ?: 30
            val feriados = reporte.diasFeriados?.toSet() ?: emptySet()

            var busqueda by remember { mutableStateOf("") }
            val personasFiltradas = remember(personas, busqueda) {
                if (busqueda.isBlank()) personas
                else personas.filter { it.nombreCompleto.contains(busqueda, ignoreCase = true) }
            }
            val listState = rememberLazyListState()

            Column(Modifier.fillMaxSize()) {
                FiltroReporteDropdown(
                    filtroActual = state.filtroReporte,
                    onCambiar = { viewModel.cambiarFiltroReporte(it, 0) }
                )
                salon?.estadisticas?.let { StatsBarReporte(it) }

                OutlinedTextField(
                    value = busqueda,
                    onValueChange = { busqueda = it },
                    placeholder = { Text("Buscar alumno…", style = MaterialTheme.typography.bodySmall) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                    textStyle = MaterialTheme.typography.bodySmall,
                    shape = MaterialTheme.shapes.medium
                )
                VistaMesMatriz(
                    personas = personasFiltradas,
                    diasEnMes = diasEnMes,
                    feriados = feriados,
                    personaLabel = "ESTUDIANTE",
                    listState = listState
                )
            }
        }
    }
}

// ─── Vista Mes Matriz (reutilizable) ─────────────────────────────────────────

@Composable
internal fun VistaMesMatriz(
    personas: List<PersonaReporteDto>,
    diasEnMes: Int,
    feriados: Set<Int>,
    personaLabel: String,
    listState: androidx.compose.foundation.lazy.LazyListState = rememberLazyListState()
) {
    val dias = (1..diasEnMes).toList()
    val hScrollState = rememberScrollState()

    val totalesWidth = 100.dp // 4 columnas ATFJ × 25dp

    Column(modifier = Modifier.fillMaxSize()) {
        // Header: nombre fijo | días scroll | ATFJ fijo
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                personaLabel,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .width(140.dp)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            )
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(hScrollState)
            ) {
                dias.forEach { dia ->
                    val esFeriado = dia in feriados
                    Text(
                        "$dia",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.width(28.dp),
                        textAlign = TextAlign.Center,
                        color = if (esFeriado) AulaFelisStatusGray else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            // ATFJ fijo a la derecha
            Row(modifier = Modifier.width(totalesWidth)) {
                Text("A", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.width(25.dp), textAlign = TextAlign.Center, color = AulaFelisStatusGreen)
                Text("F", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.width(25.dp), textAlign = TextAlign.Center, color = AulaFelisStatusRed)
                Text("T", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.width(25.dp), textAlign = TextAlign.Center, color = AulaFelisStatusOrange)
                Text("J", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.width(25.dp), textAlign = TextAlign.Center, color = AulaFelisStatusPurple)
            }
        }
        HorizontalDivider()

        // Indicador scroll horizontal (solo zona de días)
        HorizontalScrollHint(hScrollState)

        // Filas con scroll horizontal compartido via offset
        val coroutineScope = rememberCoroutineScope()
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .verticalScrollbar(listState)
                .scrollable(
                    state = rememberScrollableState { delta ->
                        val maxVal = hScrollState.maxValue
                        if (maxVal <= 0) return@rememberScrollableState 0f
                        val old = hScrollState.value
                        val target = (old - delta.toInt()).coerceIn(0, maxVal)
                        coroutineScope.launch { hScrollState.scrollTo(target) }
                        (old - target).toFloat()
                    },
                    orientation = Orientation.Horizontal
                ),
            contentPadding = PaddingValues(bottom = 12.dp)
        ) {
            items(personas, key = { it.dni ?: it.nombreCompleto }) { persona ->
                Column(Modifier.animateItem()) {
                    FilaPersonaMatriz(persona = persona, dias = dias, feriados = feriados, scrollOffset = hScrollState.value, totalesWidth = totalesWidth)
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                }
            }

            if (personas.isEmpty()) {
                item {
                    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        Text("Sin resultados", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun HorizontalScrollHint(scrollState: androidx.compose.foundation.ScrollState) {
    val maxVal = scrollState.maxValue
    if (maxVal <= 0) return

    val fraction = scrollState.value.toFloat() / maxVal.toFloat()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 140.dp, end = 108.dp, top = 3.dp, bottom = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Default.ChevronLeft,
            contentDescription = null,
            modifier = Modifier.size(12.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (fraction > 0.01f) 0.7f else 0.2f)
        )
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .height(3.dp)
                .background(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                    shape = RoundedCornerShape(1.5.dp)
                )
        ) {
            val thumbFraction = 0.3f
            val thumbWidth = maxWidth * thumbFraction
            val maxOffset = maxWidth - thumbWidth
            val offset = maxOffset * fraction
            Box(
                modifier = Modifier
                    .offset(x = offset)
                    .width(thumbWidth)
                    .fillMaxHeight()
                    .background(
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(1.5.dp)
                    )
            )
        }
        Icon(
            Icons.Default.ChevronRight,
            contentDescription = null,
            modifier = Modifier.size(12.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (fraction < 0.99f) 0.7f else 0.2f)
        )
    }
}

@Composable
private fun FilaPersonaMatriz(
    persona: PersonaReporteDto,
    dias: List<Int>,
    feriados: Set<Int>,
    scrollOffset: Int,
    totalesWidth: androidx.compose.ui.unit.Dp
) {
    val diaMap = persona.asistenciasDiarias?.associateBy { it.dia } ?: emptyMap()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Columna fija izquierda: nombre
        Column(
            modifier = Modifier
                .width(140.dp)
                .padding(horizontal = 8.dp)
        ) {
            Text(
                persona.nombreCompleto,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                maxLines = 2
            )
            persona.dni.siTieneTexto()?.let { dni ->
                Text(
                    dni,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        // Columna central scrollable: días
        Box(
            modifier = Modifier
                .weight(1f)
                .clipToBounds()
        ) {
            Row(modifier = Modifier
                .wrapContentWidth(align = Alignment.Start, unbounded = true)
                .offset { androidx.compose.ui.unit.IntOffset(-scrollOffset, 0) }
            ) {
                dias.forEach { dia ->
                    val celda = diaMap[dia]
                    val esFeriado = celda?.esFeriado == true || dia in feriados
                    val codigo = celda?.estadoCodigo ?: "-"

                    if (esFeriado && codigo == "-") {
                        Box(
                            modifier = Modifier
                                .width(28.dp)
                                .padding(horizontal = 2.dp, vertical = 2.dp)
                                .background(color = AulaFelisStatusGray.copy(alpha = 0.3f), shape = RoundedCornerShape(3.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "—",
                                color = AulaFelisStatusGray,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(vertical = 3.dp)
                            )
                        }
                    } else {
                        val color = EstadoAsistencia.deCodigo(codigo) ?: AulaFelisOnSurfaceVariant
                        Box(
                            modifier = Modifier
                                .width(28.dp)
                                .padding(horizontal = 2.dp, vertical = 2.dp)
                                .background(
                                    color = if (codigo != "-") color else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(3.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (codigo == "-") "—" else codigo,
                                color = if (codigo != "-") AulaFelisOnStatus else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }
        // Columna fija derecha: totales ATFJ
        Row(modifier = Modifier.width(totalesWidth)) {
            TotalChip(persona.totalAsistencias ?: 0, AulaFelisStatusGreen)
            TotalChip(persona.totalFaltas ?: 0, AulaFelisStatusRed)
            TotalChip(persona.totalTardanzas ?: 0, AulaFelisStatusOrange)
            TotalChip(persona.totalJustificados ?: 0, AulaFelisStatusPurple)
        }
    }
}

@Composable
private fun TotalChip(valor: Int, color: Color) {
    Box(
        modifier = Modifier
            .width(24.dp)
            .padding(horizontal = 1.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            "$valor",
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}

// ─── Shared components ────────────────────────────────────────────────────────

@Composable
private fun StatsBarSalon(asistencia: AsistenciaDiaDto) {
    val est = asistencia.estadisticas
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 0.dp, vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        shape = RoundedCornerShape(0.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            MiniStat("Asistió", est.asistio.toString(), AulaFelisStatusGreen)
            MiniStat("Tardanza", est.tardanza.toString(), AulaFelisStatusOrange)
            MiniStat("Falta", est.falta.toString(), AulaFelisStatusRed)
            MiniStat("Justif.", est.justificado.toString(), AulaFelisStatusPurple)
            MiniStat("Pendiente", est.pendiente.toString(), AulaFelisOnSurfaceVariant)
        }
    }
}

@Composable
private fun StatsGlobalesCard(est: EstadisticasDiaDto) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(
                "Resumen del día — ${est.fecha}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                MiniStat("Total", est.totalEstudiantes.toString(), MaterialTheme.colorScheme.primary)
                MiniStat("Con entrada", est.conEntrada.toString(), AulaFelisStatusGreen)
                MiniStat("Faltas", est.faltas.toString(), AulaFelisStatusRed)
                MiniStat("Asist. %", "${est.porcentajeAsistencia.toInt()}%", AulaFelisStatusPurple)
            }
        }
    }
}

@Composable
internal fun SalonCard(salon: SalonDto, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val tieneBiometrico = salon.tieneBiometrico
    Card(
        modifier = modifier.fillMaxWidth().clickable(onClick = onClick),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (tieneBiometrico)
                MaterialTheme.colorScheme.surface
            else
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        )
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.School,
                contentDescription = null,
                tint = if (tieneBiometrico) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(32.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    salon.nombreSalon,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = if (tieneBiometrico) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!tieneBiometrico) {
                    Text(
                        "Sin registro biométrico",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Text(
                "${salon.totalEstudiantes} alumnos",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.width(4.dp))
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

// ─── Tab Profesores ───────────────────────────────────────────────────────────

@Composable
private fun TabProfesores(state: DirectorAsistenciaState, vista: VistaAsistencia = VistaAsistencia.DIA, viewModel: DirectorAsistenciaViewModel? = null) {
    if (vista == VistaAsistencia.MES) {
        TabPersonasMes(
            reporte = state.reporteMensualProfesores,
            cargando = state.cargandoMesProfesores,
            filtroReporte = state.filtroReporte,
            onCambiarFiltro = { viewModel?.cambiarFiltroReporte(it, 1) },
            personaLabel = "PROFESOR",
            searchPlaceholder = "Buscar profesor…"
        )
        return
    }
    when {
        state.cargandoProfesoresAsistencia -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        else -> {
            var busqueda by remember { mutableStateOf("") }
            val profesoresFiltrados = remember(state.asistenciaProfesores, busqueda) {
                if (busqueda.isBlank()) state.asistenciaProfesores
                else state.asistenciaProfesores.filter { it.nombreCompleto.contains(busqueda, ignoreCase = true) }
            }
            val listState = rememberLazyListState()

            Column(Modifier.fillMaxSize()) {
                OutlinedTextField(
                    value = busqueda,
                    onValueChange = { busqueda = it },
                    placeholder = { Text("Buscar profesor…", style = MaterialTheme.typography.bodySmall) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                    textStyle = MaterialTheme.typography.bodySmall,
                    shape = MaterialTheme.shapes.medium
                )
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize().verticalScrollbar(listState),
                    contentPadding = PaddingValues(bottom = 12.dp)
                ) {
                    item { LeyendaEstados() }
                    state.estadisticasProfesores?.let { est ->
                        item { StatsBarGenerico(est) }
                    }
                    item { TablaHeaderAsistencia(personaLabel = "PROFESOR") }
                    profesoresFiltrados.forEachIndexed { idx, prof ->
                        item { Column(Modifier.animateItem()) { FilaProfesorDia(numero = idx + 1, profesor = prof) } }
                    }
                    if (profesoresFiltrados.isEmpty() && !state.cargandoProfesoresAsistencia) {
                        item {
                            Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    if (busqueda.isBlank()) "Sin datos para esta fecha" else "Sin resultados",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
private fun FilaProfesorDia(numero: Int, profesor: AsistenciaProfesorDto) {
    val det = profesor.asistencias.firstOrNull()
    val codigo = det?.estadoCodigo ?: "-"
    val color = EstadoAsistencia.deCodigo(codigo) ?: AulaFelisOnSurfaceVariant

    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            "$numero",
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.width(28.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Column(Modifier.weight(1f)) {
            Text(profesor.nombreCompleto, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
            if (!profesor.dni.isNullOrBlank()) {
                Text("DNI: ${profesor.dni}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Text(
            formatearHora(det?.horaEntrada),
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.width(56.dp),
            textAlign = TextAlign.Center
        )
        Text(
            formatearHora(det?.horaSalida),
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.width(56.dp),
            textAlign = TextAlign.Center
        )
        Box(
            modifier = Modifier
                .width(36.dp)
                .background(color = color, shape = MaterialTheme.shapes.extraSmall)
                .padding(vertical = 3.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(codigo, color = AulaFelisOnStatus, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
    }
    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
}

@Composable
private fun StatsBarGenerico(est: EstadisticasSalonDto) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        shape = RoundedCornerShape(0.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            MiniStat("Asistió", est.asistio.toString(), AulaFelisStatusGreen)
            MiniStat("Tardanza", est.tardanza.toString(), AulaFelisStatusOrange)
            MiniStat("Falta", est.falta.toString(), AulaFelisStatusRed)
            MiniStat("Justif.", est.justificado.toString(), AulaFelisStatusPurple)
            MiniStat("Pendiente", est.pendiente.toString(), AulaFelisOnSurfaceVariant)
        }
    }
}

// ─── Tab Asistentes Administrativos ──────────────────────────────────────────

@Composable
private fun TabAsistentesAdmin(state: DirectorAsistenciaState, vista: VistaAsistencia = VistaAsistencia.DIA, viewModel: DirectorAsistenciaViewModel? = null) {
    if (vista == VistaAsistencia.MES) {
        TabPersonasMes(
            reporte = state.reporteMensualAdmin,
            cargando = state.cargandoMesAdmin,
            filtroReporte = state.filtroReporte,
            onCambiarFiltro = { viewModel?.cambiarFiltroReporte(it, 2) },
            personaLabel = "ASIST. ADMIN",
            searchPlaceholder = "Buscar asistente…"
        )
        return
    }
    when {
        state.cargandoAsistentesAdmin -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        else -> {
            var busqueda by remember { mutableStateOf("") }
            val aaFiltrados = remember(state.asistenciaAsistentesAdmin, busqueda) {
                if (busqueda.isBlank()) state.asistenciaAsistentesAdmin
                else state.asistenciaAsistentesAdmin.filter { it.nombreCompleto.contains(busqueda, ignoreCase = true) }
            }
            val listState = rememberLazyListState()

            Column(Modifier.fillMaxSize()) {
                OutlinedTextField(
                    value = busqueda,
                    onValueChange = { busqueda = it },
                    placeholder = { Text("Buscar asistente…", style = MaterialTheme.typography.bodySmall) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                    textStyle = MaterialTheme.typography.bodySmall,
                    shape = MaterialTheme.shapes.medium
                )
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize().verticalScrollbar(listState),
                    contentPadding = PaddingValues(bottom = 12.dp)
                ) {
                    item { LeyendaEstados() }
                    state.estadisticasAsistentesAdmin?.let { est ->
                        item { StatsBarGenerico(est) }
                    }
                    item { TablaHeaderAsistencia(personaLabel = "ASISTENTE ADMIN") }
                    aaFiltrados.forEachIndexed { idx, aa ->
                        item { Column(Modifier.animateItem()) { FilaAsistenteAdminDia(numero = idx + 1, asistenteAdmin = aa) } }
                    }
                    if (aaFiltrados.isEmpty() && !state.cargandoAsistentesAdmin) {
                        item {
                            Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    if (busqueda.isBlank()) "Sin datos para esta fecha" else "Sin resultados",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
private fun FilaAsistenteAdminDia(numero: Int, asistenteAdmin: AsistenciaAsistenteAdminDto) {
    val det = asistenteAdmin.asistencias.firstOrNull()
    val codigo = det?.estadoCodigo ?: "-"
    val color = EstadoAsistencia.deCodigo(codigo) ?: AulaFelisOnSurfaceVariant

    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            "$numero",
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.width(28.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Column(Modifier.weight(1f)) {
            Text(asistenteAdmin.nombreCompleto, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
            if (!asistenteAdmin.dni.isNullOrBlank()) {
                Text("DNI: ${asistenteAdmin.dni}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Text(
            formatearHora(det?.horaEntrada),
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.width(56.dp),
            textAlign = TextAlign.Center
        )
        Text(
            formatearHora(det?.horaSalida),
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.width(56.dp),
            textAlign = TextAlign.Center
        )
        Box(
            modifier = Modifier
                .width(36.dp)
                .background(color = color, shape = MaterialTheme.shapes.extraSmall)
                .padding(vertical = 3.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(codigo, color = AulaFelisOnStatus, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
    }
    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
}

// ─── Tab Staff genérico (Coordinadores / Promotores / Directores) ───────────

@Composable
private fun TabStaff(
    personas: List<AsistenciaAsistenteAdminDto>,
    estadisticas: EstadisticasSalonDto?,
    cargando: Boolean,
    vista: VistaAsistencia,
    personaLabel: String,
    searchPlaceholder: String,
    state: DirectorAsistenciaState,
    viewModel: DirectorAsistenciaViewModel,
    tabIdx: Int,
    reporte: ReporteFiltradoAsistenciaDto?,
    cargandoMes: Boolean
) {
    if (vista == VistaAsistencia.MES) {
        TabPersonasMes(
            reporte = reporte,
            cargando = cargandoMes,
            filtroReporte = state.filtroReporte,
            onCambiarFiltro = { viewModel.cambiarFiltroReporte(it, tabIdx) },
            personaLabel = personaLabel,
            searchPlaceholder = searchPlaceholder
        )
        return
    }
    when {
        cargando -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        else -> {
            var busqueda by remember { mutableStateOf("") }
            val filtrados = remember(personas, busqueda) {
                if (busqueda.isBlank()) personas
                else personas.filter { it.nombreCompleto.contains(busqueda, ignoreCase = true) }
            }
            val listState = rememberLazyListState()

            Column(Modifier.fillMaxSize()) {
                OutlinedTextField(
                    value = busqueda,
                    onValueChange = { busqueda = it },
                    placeholder = { Text(searchPlaceholder, style = MaterialTheme.typography.bodySmall) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                    textStyle = MaterialTheme.typography.bodySmall,
                    shape = MaterialTheme.shapes.medium
                )
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize().verticalScrollbar(listState),
                    contentPadding = PaddingValues(bottom = 12.dp)
                ) {
                    item { LeyendaEstados() }
                    estadisticas?.let { est ->
                        item { StatsBarGenerico(est) }
                    }
                    item { TablaHeaderAsistencia(personaLabel = personaLabel) }
                    filtrados.forEachIndexed { idx, aa ->
                        item { Column(Modifier.animateItem()) { FilaAsistenteAdminDia(numero = idx + 1, asistenteAdmin = aa) } }
                    }
                    if (filtrados.isEmpty() && !cargando) {
                        item {
                            Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    if (busqueda.isBlank()) "Sin datos para esta fecha" else "Sin resultados",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ─── Tab genérica mes (profesores / admin) ──────────────────────────────────

@Composable
private fun TabPersonasMes(
    reporte: ReporteFiltradoAsistenciaDto?,
    cargando: Boolean,
    filtroReporte: String,
    onCambiarFiltro: (String) -> Unit,
    personaLabel: String,
    searchPlaceholder: String
) {
    when {
        cargando -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        reporte == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Sin datos para este mes", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        else -> {
            val personas = reporte.profesores ?: reporte.asistentesAdmin ?: reporte.coordinadores ?: reporte.promotores ?: emptyList()
            val feriados = reporte.diasFeriados?.toSet() ?: emptySet()
            val diasEnMes = reporte.salones.firstOrNull()?.diasEnMes ?: 30

            var busqueda by remember { mutableStateOf("") }
            val personasFiltradas = remember(personas, busqueda) {
                if (busqueda.isBlank()) personas
                else personas.filter { it.nombreCompleto.contains(busqueda, ignoreCase = true) }
            }
            val listState = rememberLazyListState()

            Column(Modifier.fillMaxSize()) {
                FiltroReporteDropdown(filtroActual = filtroReporte, onCambiar = onCambiarFiltro)
                reporte.estadisticas.let { StatsBarReporte(it) }

                OutlinedTextField(
                    value = busqueda,
                    onValueChange = { busqueda = it },
                    placeholder = { Text(searchPlaceholder, style = MaterialTheme.typography.bodySmall) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                    textStyle = MaterialTheme.typography.bodySmall,
                    shape = MaterialTheme.shapes.medium
                )
                LeyendaEstados()
                VistaMesMatriz(
                    personas = personasFiltradas,
                    diasEnMes = diasEnMes,
                    feriados = feriados,
                    personaLabel = personaLabel,
                    listState = listState
                )
            }
        }
    }
}

// ─── Dialogs ──────────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FechaPickerDialog(
    fechaActual: LocalDate,
    onConfirm: (LocalDate) -> Unit,
    onDismiss: () -> Unit
) {
    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = fechaActual.toEpochDays() * 86400000L
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                datePickerState.selectedDateMillis?.let { millis ->
                    onConfirm(LocalDate.fromEpochDays((millis / 86400000L).toInt()))
                }
            }) { Text("Confirmar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    ) {
        DatePicker(state = datePickerState)
    }
}

@Composable
private fun MesPickerDialog(
    mesActual: Int,
    anioActual: Int,
    onConfirm: (Int, Int) -> Unit,
    onDismiss: () -> Unit
) {
    val meses = MESES_ES
    var mesIdx by remember { mutableIntStateOf(mesActual - 1) }
    var anio by remember { mutableIntStateOf(anioActual) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Seleccionar mes") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Selector año
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
                    @Suppress("DEPRECATION")
                    IconButton(onClick = { anio-- }) { Icon(Icons.Default.KeyboardArrowLeft, null) }
                    Text(anio.toString(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    @Suppress("DEPRECATION")
                    IconButton(onClick = { anio++ }) { Icon(Icons.Default.KeyboardArrowRight, null) }
                }
                // Grid meses
                val cols = 3
                for (row in 0 until 4) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        for (col in 0 until cols) {
                            val idx = row * cols + col
                            val selected = idx == mesIdx
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .background(
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                        shape = MaterialTheme.shapes.small
                                    )
                                    .clickable { mesIdx = idx }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    meses[idx].take(3),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(mesIdx + 1, anio) }) { Text("Confirmar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

// ─── Helpers ──────────────────────────────────────────────────────────────────

@Composable
private fun MiniStat(label: String, valor: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(valor, style = MaterialTheme.typography.titleMedium, color = color, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

// "2026-05-04T07:30:00" → "07:30" | null/blank → "-"
private fun formatearHora(isoDateTime: String?): String {
    if (isoDateTime.isNullOrBlank()) return "-"
    val tIdx = isoDateTime.indexOf('T')
    return if (tIdx >= 0 && tIdx + 6 <= isoDateTime.length)
        isoDateTime.substring(tIdx + 1, tIdx + 6)
    else "-"
}

/** Encabezado de las tablas de asistencia: sin hueco final y con padding propio. */
@Composable
private fun TablaHeaderAsistencia(personaLabel: String = "ESTUDIANTE") = TablaHeader(
    columnas = listOf(
        ColumnaTabla("#", ancho = 28.dp),
        ColumnaTabla(personaLabel, peso = 1f),
        ColumnaTabla("ENTRADA", ancho = 56.dp, alineacion = TextAlign.Center),
        ColumnaTabla("SALIDA", ancho = 56.dp, alineacion = TextAlign.Center),
        ColumnaTabla("EST.", ancho = 36.dp, alineacion = TextAlign.Center),
    ),
    paddingHorizontal = 8.dp,
    espacioFinal = 0.dp,
)

@Composable
private fun JustificarDialog(
    estudiante: EstudianteAsistenciaDto,
    guardando: Boolean,
    onDismiss: () -> Unit,
    onJustificar: (String) -> Unit,
    onQuitar: () -> Unit
) {
    val det = estudiante.asistencias.firstOrNull()
    val yaJustificado = det?.esJustificado == true
    var observacion by remember(estudiante.estudianteId) { mutableStateOf(if (yaJustificado) det?.observacion.orEmpty() else "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (yaJustificado) "Editar justificación" else "Justificar asistencia") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(estudiante.nombreCompleto, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                det?.estadoDescripcion?.takeIf { it.isNotBlank() }?.let {
                    Text("Estado: $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                OutlinedTextField(
                    value = observacion,
                    onValueChange = { observacion = it },
                    label = { Text("Motivo *") },
                    placeholder = { Text("Ej.: cita médica, motivo familiar") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                if (yaJustificado) {
                    TextButton(onClick = onQuitar, enabled = !guardando) {
                        Text("Quitar justificación", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onJustificar(observacion.trim()) }, enabled = !guardando && observacion.isNotBlank()) {
                Text("Guardar")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}
