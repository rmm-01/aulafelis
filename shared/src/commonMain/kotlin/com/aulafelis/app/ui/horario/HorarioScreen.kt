package com.aulafelis.app.ui.horario

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.VideoCall
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import com.aulafelis.app.ui.common.AulaFelisSnackbarHost
import com.aulafelis.app.ui.common.ObservarError
import com.aulafelis.app.ui.common.ObservarMensajeExito
import com.aulafelis.app.ui.common.Stat
import com.aulafelis.app.ui.common.StatsRowScroll
import com.aulafelis.app.ui.theme.AulaFelisStatusGreen
import com.aulafelis.app.ui.theme.AulaFelisStatusOrange
import com.aulafelis.app.ui.theme.AulaFelisStatusRed
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import com.aulafelis.app.ui.common.ShimmerCardList
import com.aulafelis.app.ui.common.anclaInformativa
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.aulafelis.app.ui.theme.AulaFelisRoleDirector
import com.aulafelis.app.ui.theme.AulaFelisRoleAsistente
import com.aulafelis.app.ui.theme.AulaFelisRolePromotor
import com.aulafelis.app.ui.theme.AulaFelisRoleCoordinador
import com.aulafelis.app.ui.theme.AulaFelisRoleProfesor
import com.aulafelis.app.ui.theme.AulaFelisRoleEstudiante
import com.aulafelis.app.ui.theme.AulaFelisRoleApoderado
import com.aulafelis.app.ui.theme.AulaFelisRoleDarkRed
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.koin.compose.viewmodel.koinViewModel
import com.aulafelis.app.data.network.dto.cursos.CursoListaDto
import com.aulafelis.app.data.network.dto.salones.SalonListDto

private val DIAS = listOf(
    1 to "Lun",
    2 to "Mar",
    3 to "Mié",
    4 to "Jue",
    5 to "Vie",
    6 to "Sáb"
)

private val DIAS_LABEL = mapOf(1 to "Lunes", 2 to "Martes", 3 to "Miércoles", 4 to "Jueves", 5 to "Viernes", 6 to "Sábado")

private val COLORES_CURSO = listOf(
    AulaFelisRoleAsistente,
    AulaFelisRoleProfesor,
    AulaFelisRoleDirector,
    AulaFelisRolePromotor,
    AulaFelisRoleCoordinador,
    AulaFelisRoleDarkRed,
    AulaFelisRoleEstudiante,
    AulaFelisRoleApoderado,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HorarioScreen(
    onBack: () -> Unit,
    onVerContenido: (horarioId: Int) -> Unit = {},
    onEscribirProfesor: (nombreProfesor: String) -> Unit = {},
    viewModel: HorarioViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    var initialLoadDone by remember { mutableStateOf(false) }
    if (!state.isLoading) initialLoadDone = true
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.error, initialLoadDone) {
        if (state.error != null && initialLoadDone) {
            val result = snackbarHostState.showSnackbar(
                message = state.error!!,
                actionLabel = "Reintentar",
                duration = SnackbarDuration.Long
            )
            if (result == SnackbarResult.ActionPerformed) viewModel.recargar()
        }
    }

    ObservarMensajeExito(state.mensajeExito, snackbarHostState) { viewModel.limpiarMensajeExito() }
    ObservarError(state.errorGuardado, snackbarHostState) { viewModel.limpiarErrorGuardado() }

    val puedeEditar = viewModel.puedeEditar
    val puedeVerContenido = viewModel.puedeVerContenido

    var showCrear by remember { mutableStateOf(false) }
    var itemEditar by remember { mutableStateOf<HorarioItem?>(null) }
    var itemEliminar by remember { mutableStateOf<HorarioItem?>(null) }

    Scaffold(
        snackbarHost = { AulaFelisSnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Horario") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.recargar() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Recargar")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
            )
        },
        floatingActionButton = {
            if (puedeEditar) {
                FloatingActionButton(onClick = { showCrear = true }) {
                    Icon(Icons.Default.Add, contentDescription = "Nuevo horario")
                }
            }
        }
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = state.isLoading && initialLoadDone,
            onRefresh = { viewModel.recargar() },
            modifier = Modifier.fillMaxSize().padding(padding)
        ) {
        when {
            state.isLoading && !initialLoadDone -> ShimmerCardList(
                count = 5,
                modifier = Modifier.padding(top = 16.dp)
            )

            state.error != null && !initialLoadDone -> Box(
                Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(state.error!!, color = MaterialTheme.colorScheme.error)
                    Button(onClick = { viewModel.recargar() }) { Text("Reintentar") }
                }
            }

            state.horarioPorDia.isEmpty() -> Box(
                Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) { Text("Sin horario asignado", color = MaterialTheme.colorScheme.onSurfaceVariant) }

            else -> Column(Modifier.fillMaxSize()) {
                if (puedeEditar) {
                    state.estadisticasAdmin?.let { PanelEstadisticasHorarios(it) }
                }
                if (state.errorGuardado != null) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text(
                            state.errorGuardado!!,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
                SelectorDias(
                    diasConClases = state.horarioPorDia.keys,
                    diaSeleccionado = state.diaSeleccionado,
                    onDiaClick = { viewModel.seleccionarDia(it) }
                )
                HorizontalDivider()
                val clases = state.horarioPorDia[state.diaSeleccionado] ?: emptyList()
                if (clases.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Sin clases este día", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    ListaClases(
                        clases = clases,
                        puedeEditar = puedeEditar,
                        puedeVerContenido = puedeVerContenido,
                        puedeEscribirProfesor = viewModel.esEstudiante,
                        onEditar = { itemEditar = it },
                        onEliminar = { itemEliminar = it },
                        onVideollamada = { viewModel.unirseVideoconferencia(it) },
                        onVerContenido = { onVerContenido(it.id) },
                        onEscribirProfesor = { it.profesorNombre?.let(onEscribirProfesor) }
                    )
                }
            }
        }
        }
    }

    // Diálogo crear
    if (showCrear) {
        DialogHorario(
            titulo = "Nuevo horario",
            salones = state.salones,
            cursos = state.cursos,
            diaInicial = state.diaSeleccionado.takeIf { it in 1..6 } ?: 1,
            guardando = state.guardando,
            onDismiss = { showCrear = false; viewModel.limpiarErrorGuardado() },
            onGuardar = { dia, hInicio, hFin, salonId, cursoId ->
                viewModel.crear(dia, hInicio, hFin, salonId, cursoId) { showCrear = false }
            }
        )
    }

    // Diálogo editar
    itemEditar?.let { item ->
        DialogHorario(
            titulo = "Editar horario",
            salones = state.salones,
            cursos = state.cursos,
            diaInicial = item.diaSemana.takeIf { it in 1..6 } ?: 1,
            salonIdInicial = item.salonId,
            cursoIdInicial = item.cursoId,
            horaInicioInicial = item.horaInicio,
            horaFinInicial = item.horaFin,
            guardando = state.guardando,
            onDismiss = { itemEditar = null; viewModel.limpiarErrorGuardado() },
            onGuardar = { dia, hInicio, hFin, salonId, cursoId ->
                viewModel.actualizar(item, dia, hInicio, hFin, salonId, cursoId) { itemEditar = null }
            }
        )
    }

    // Confirmación eliminar
    itemEliminar?.let { item ->
        AlertDialog(
            onDismissRequest = { itemEliminar = null },
            title = { Text("Eliminar horario") },
            text = { Text("¿Eliminar \"${item.cursoNombre}\" del ${DIAS_LABEL[item.diaSemana] ?: "día"}?") },
            confirmButton = {
                Button(
                    onClick = { viewModel.eliminar(item.id); itemEliminar = null },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(onClick = { itemEliminar = null }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun SelectorDias(
    diasConClases: Set<Int>,
    diaSeleccionado: Int,
    onDiaClick: (Int) -> Unit
) {
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        items(DIAS, key = { it.first }) { (num, label) ->
            val tieneClases = diasConClases.contains(num)
            val seleccionado = diaSeleccionado == num
            Box(
                modifier = Modifier
                    .background(
                        color = when {
                            seleccionado -> MaterialTheme.colorScheme.primary
                            tieneClases -> MaterialTheme.colorScheme.primaryContainer
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        },
                        shape = MaterialTheme.shapes.extraLarge
                    )
                    .clickable(enabled = tieneClases) { onDiaClick(num) }
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (seleccionado) FontWeight.Bold else FontWeight.Normal,
                    color = when {
                        seleccionado -> MaterialTheme.colorScheme.onPrimary
                        tieneClases -> MaterialTheme.colorScheme.onPrimaryContainer
                        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                    }
                )
            }
        }
    }
}

@Composable
private fun ListaClases(
    clases: List<HorarioItem>,
    puedeEditar: Boolean,
    puedeVerContenido: Boolean = false,
    puedeEscribirProfesor: Boolean = false,
    onEditar: (HorarioItem) -> Unit,
    onEliminar: (HorarioItem) -> Unit,
    onVideollamada: (HorarioItem) -> Unit,
    onVerContenido: (HorarioItem) -> Unit = {},
    onEscribirProfesor: (HorarioItem) -> Unit = {}
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp, 8.dp, 12.dp, 88.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(clases, key = { it.id }) { clase ->
            Column(Modifier.animateItem()) {
                ClaseCard(
                    clase = clase,
                    colorIndex = clases.indexOf(clase) % COLORES_CURSO.size,
                    puedeEditar = puedeEditar,
                    puedeVerContenido = puedeVerContenido,
                    puedeEscribirProfesor = puedeEscribirProfesor,
                    onEditar = { onEditar(clase) },
                    onEliminar = { onEliminar(clase) },
                    onVideollamada = { onVideollamada(clase) },
                    onVerContenido = { onVerContenido(clase) },
                    onEscribirProfesor = { onEscribirProfesor(clase) }
                )
            }
        }
    }
}

@Composable
private fun ClaseCard(
    clase: HorarioItem,
    colorIndex: Int,
    puedeEditar: Boolean,
    puedeVerContenido: Boolean = false,
    puedeEscribirProfesor: Boolean = false,
    onEditar: () -> Unit,
    onEliminar: () -> Unit,
    onVideollamada: () -> Unit,
    onVerContenido: () -> Unit = {},
    onEscribirProfesor: () -> Unit = {}
) {
    val accentColor = COLORES_CURSO[colorIndex]
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .height(IntrinsicSize.Min)
                    .background(accentColor)
                    .defaultMinSize(minHeight = 72.dp)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    clase.cursoNombre,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = accentColor
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        Icons.Default.Schedule,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "${clase.horaInicio} – ${clase.horaFin}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                clase.profesorNombre?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                val subtitulo = when {
                    !clase.aula.isNullOrBlank() -> clase.aula
                    clase.grado != null && clase.seccion != null -> "${clase.grado} – ${clase.seccion}"
                    else -> null
                }
                subtitulo?.let {
                    Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
                }
                if (clase.validationStatus != null && clase.validationStatus != "valid") {
                    AssistChip(
                        onClick = {},
                        label = { Text(
                            when (clase.validationStatus) {
                                "conflict" -> "Conflicto"
                                "incomplete" -> "Incompleto"
                                else -> clase.validationStatus!!
                            },
                            style = MaterialTheme.typography.labelSmall
                        ) },
                        leadingIcon = { Icon(Icons.Default.Warning, null, Modifier.size(14.dp)) },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            labelColor = MaterialTheme.colorScheme.onErrorContainer,
                            leadingIconContentColor = MaterialTheme.colorScheme.onErrorContainer
                        ),
                        modifier = Modifier.anclaInformativa("horario.validation_status")
                    )
                }
            }
            Box(modifier = Modifier.align(Alignment.CenterVertically).padding(end = 8.dp)) {
                var menuExpandido by remember { mutableStateOf(false) }
                Button(
                    onClick = { menuExpandido = true },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.height(36.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Icon(Icons.Default.MoreVert, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Opciones", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
                DropdownMenu(
                    expanded = menuExpandido,
                    onDismissRequest = { menuExpandido = false }
                ) {
                    if (puedeVerContenido) {
                        DropdownMenuItem(
                            text = { Text("Ver contenido del curso") },
                            leadingIcon = { Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                            onClick = { menuExpandido = false; onVerContenido() }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("Unirse a videollamada") },
                        leadingIcon = { Icon(Icons.Default.VideoCall, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                        onClick = { menuExpandido = false; onVideollamada() }
                    )
                    if (puedeEscribirProfesor && clase.profesorNombre != null) {
                        DropdownMenuItem(
                            text = { Text("Escribir a mi profesor") },
                            leadingIcon = { Icon(Icons.AutoMirrored.Filled.Message, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                            onClick = { menuExpandido = false; onEscribirProfesor() }
                        )
                    }
                    if (puedeEditar) {
                        DropdownMenuItem(
                            text = { Text("Editar") },
                            leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                            onClick = { menuExpandido = false; onEditar() }
                        )
                        DropdownMenuItem(
                            text = { Text("Eliminar", color = MaterialTheme.colorScheme.error) },
                            leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                            onClick = { menuExpandido = false; onEliminar() }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DialogHorario(
    titulo: String,
    salones: List<SalonListDto>,
    cursos: List<CursoListaDto>,
    diaInicial: Int = 1,
    salonIdInicial: Int? = null,
    cursoIdInicial: Int? = null,
    horaInicioInicial: String = "",
    horaFinInicial: String = "",
    guardando: Boolean,
    onDismiss: () -> Unit,
    onGuardar: (diaSemana: Int, horaInicio: String, horaFin: String, salonId: Int, cursoId: Int) -> Unit
) {
    var diaSeleccionado by remember { mutableIntStateOf(diaInicial) }
    var salonSeleccionado by remember { mutableStateOf(salones.firstOrNull { it.salonId == salonIdInicial }) }
    var cursoSeleccionado by remember { mutableStateOf(cursos.firstOrNull { it.id == cursoIdInicial }) }
    var horaInicio by remember { mutableStateOf(horaInicioInicial) }
    var horaFin by remember { mutableStateOf(horaFinInicial) }

    var diaExpanded by remember { mutableStateOf(false) }
    var salonExpanded by remember { mutableStateOf(false) }
    var cursoExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(titulo) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {

                // Día
                ExposedDropdownMenuBox(expanded = diaExpanded, onExpandedChange = { diaExpanded = it }) {
                    OutlinedTextField(
                        value = DIAS_LABEL[diaSeleccionado] ?: "",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Día") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = diaExpanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(expanded = diaExpanded, onDismissRequest = { diaExpanded = false }) {
                        DIAS.forEach { (num, label) ->
                            DropdownMenuItem(
                                text = { Text(label) },
                                onClick = { diaSeleccionado = num; diaExpanded = false }
                            )
                        }
                    }
                }

                // Hora inicio
                OutlinedTextField(
                    value = horaInicio,
                    onValueChange = { horaInicio = it },
                    label = { Text("Hora inicio (HH:mm)") },
                    placeholder = { Text("08:00") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Hora fin
                OutlinedTextField(
                    value = horaFin,
                    onValueChange = { horaFin = it },
                    label = { Text("Hora fin (HH:mm)") },
                    placeholder = { Text("09:00") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Salón
                ExposedDropdownMenuBox(expanded = salonExpanded, onExpandedChange = { if (salones.isNotEmpty()) salonExpanded = it }) {
                    OutlinedTextField(
                        value = salonSeleccionado?.nombreSalon ?: "Seleccionar salón",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Salón") },
                        enabled = salones.isNotEmpty(),
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = salonExpanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(expanded = salonExpanded, onDismissRequest = { salonExpanded = false }) {
                        salones.forEach { salon ->
                            DropdownMenuItem(
                                text = { Text("${salon.nombreSalon} · ${salon.grado}") },
                                onClick = { salonSeleccionado = salon; salonExpanded = false }
                            )
                        }
                    }
                }

                // Curso
                ExposedDropdownMenuBox(expanded = cursoExpanded, onExpandedChange = { if (cursos.isNotEmpty()) cursoExpanded = it }) {
                    OutlinedTextField(
                        value = cursoSeleccionado?.nombre ?: "Seleccionar curso",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Curso") },
                        enabled = cursos.isNotEmpty(),
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = cursoExpanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(expanded = cursoExpanded, onDismissRequest = { cursoExpanded = false }) {
                        cursos.forEach { curso ->
                            DropdownMenuItem(
                                text = { Text(curso.nombre) },
                                onClick = { cursoSeleccionado = curso; cursoExpanded = false }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            val horaRegex = Regex("^([01]\\d|2[0-3]):[0-5]\\d$")
            val valido = salonSeleccionado != null && cursoSeleccionado != null &&
                    horaRegex.matches(horaInicio) && horaRegex.matches(horaFin)
            Button(
                onClick = {
                    onGuardar(diaSeleccionado, horaInicio, horaFin, salonSeleccionado!!.salonId, cursoSeleccionado!!.id)
                },
                enabled = !guardando && valido
            ) {
                if (guardando) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                else Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
private fun PanelEstadisticasHorarios(stats: HorarioEstadisticas) {
    StatsRowScroll(
        listOf(
            Stat("Total Horarios", stats.totalHorarios, "registrados", MaterialTheme.colorScheme.primary),
            Stat("Activos", stats.horariosActivos, "habilitados", AulaFelisStatusGreen),
            Stat("Sin profesor", stats.horariosSinProfesor, "por asignar", AulaFelisStatusOrange),
            Stat("Sin estudiantes", stats.horariosSinEstudiantes, "sin matrícula", AulaFelisStatusOrange),
            Stat("Conflictos", stats.horariosConConflicto, "cruces de horario", AulaFelisStatusRed),
        )
    )
}
