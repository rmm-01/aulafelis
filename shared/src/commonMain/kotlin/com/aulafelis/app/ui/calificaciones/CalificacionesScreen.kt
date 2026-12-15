package com.aulafelis.app.ui.calificaciones

import com.aulafelis.app.core.util.aDecimales
import com.aulafelis.app.ui.theme.EscalaNotas
import com.aulafelis.app.core.util.DateFormatters
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import com.aulafelis.app.ui.common.animateItemEntry
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import com.aulafelis.app.ui.common.AulaFelisSnackbarHost
import com.aulafelis.app.ui.common.ObservarMensajeExito
import com.aulafelis.app.ui.common.ShimmerCardList
import com.aulafelis.app.ui.common.anclaInformativa
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.aulafelis.app.ui.theme.AulaFelisStatusGreen
import com.aulafelis.app.ui.theme.AulaFelisStatusRed
import com.aulafelis.app.ui.theme.AulaFelisStatusPurple
import com.aulafelis.app.ui.theme.AulaFelisStatusBlue
import com.aulafelis.app.ui.theme.AulaFelisOnSurfaceVariant
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.koin.compose.viewmodel.koinViewModel
import com.aulafelis.app.data.network.dto.asistencia.HijoApoderadoDto
import com.aulafelis.app.data.network.dto.configuracion.ConfiguracionCalificacionListDto
import com.aulafelis.app.data.network.dto.calificaciones.CalificacionConMiNotaDto
import com.aulafelis.app.data.network.dto.calificaciones.CalificacionConNotasDto
import com.aulafelis.app.data.network.dto.calificaciones.EstudianteMisNotasDto
import com.aulafelis.app.data.network.dto.calificaciones.NotaEntradaDto
import com.aulafelis.app.data.network.dto.calificaciones.SalonNotasResumenDto

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalificacionesScreen(
    onBack: () -> Unit,
    viewModel: CalificacionesViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var initialLoadDone by remember { mutableStateOf(false) }
    if (!uiState.isLoading) initialLoadDone = true
    val snackbarHostState = remember { SnackbarHostState() }

    ObservarMensajeExito(
        mensajeExito = uiState.mensajeExito,
        snackbarHostState = snackbarHostState,
        onLimpiar = viewModel::limpiarMensajeExito
    )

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

    val enDetalleSalon = uiState.cursoSeleccionado != null
    val enDetalleHijo = uiState.hijoSeleccionado != null

    Scaffold(
        snackbarHost = { AulaFelisSnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        when {
                            enDetalleSalon -> "${uiState.cursoSeleccionado!!.cursoNombre} · ${uiState.cursoSeleccionado!!.grado} ${uiState.cursoSeleccionado!!.seccion}"
                            enDetalleHijo -> uiState.hijoSeleccionado!!.nombreCompleto
                            else -> "Calificaciones"
                        }
                    )
                },
                navigationIcon = {
                    IconButton(onClick = when {
                        enDetalleSalon -> viewModel::volverALista
                        enDetalleHijo -> viewModel::volverAHijos
                        else -> onBack
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                actions = {
                    if (enDetalleSalon && uiState.salonNotas != null) {
                        TextButton(
                            onClick = { viewModel.descargarBoletinSalon(uiState.salonNotas!!.salonId) },
                            enabled = !uiState.guardando
                        ) {
                            Icon(
                                Icons.Default.Download,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("Descargar todos", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    if (!enDetalleSalon) {
                        IconButton(onClick = { viewModel.cargar() }) {
                            Icon(Icons.Default.Refresh, contentDescription = "Refrescar")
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
            isRefreshing = uiState.isLoading && initialLoadDone,
            onRefresh = { viewModel.cargar() },
            modifier = Modifier.fillMaxSize().padding(padding)
        ) {
        when {
            uiState.isLoading && !initialLoadDone -> ShimmerCardList(
                count = 4,
                modifier = Modifier.padding(top = 16.dp)
            )

            uiState.error != null && !initialLoadDone -> Box(
                Modifier.fillMaxSize().padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(uiState.error!!, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
                    Button(onClick = { viewModel.cargar() }) { Text("Reintentar") }
                }
            }

            // Apoderado — hijo seleccionado (placeholder notas)
            enDetalleHijo && uiState.mensajeRol != null -> Box(
                Modifier.fillMaxSize().padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                    Row(
                        Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Default.School, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                        Text(uiState.mensajeRol!!, color = MaterialTheme.colorScheme.onSecondaryContainer)
                    }
                }
            }

            // Apoderado — selector de hijos
            uiState.hijos.isNotEmpty() && !enDetalleHijo -> VistaApoderadoHijos(
                hijos = uiState.hijos,
                onHijoClick = viewModel::seleccionarHijo
            )

            uiState.mensajeRol != null -> Box(
                Modifier.fillMaxSize().padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                    Row(
                        Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Default.School, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                        Text(uiState.mensajeRol!!, color = MaterialTheme.colorScheme.onSecondaryContainer)
                    }
                }
            }

            // Profesor — detalle notas del salón seleccionado
            enDetalleSalon -> VistaSalonNotas(
                salonNotas = uiState.salonNotas,
                guardando = uiState.guardando,
                errorGuardado = uiState.errorGuardado,
                onGuardarNotas = { calId, notas -> viewModel.guardarNotas(calId, notas) },
                onActualizarNota = { notaId, nota, obs -> viewModel.actualizarNota(notaId, nota, obs) },
                onDescargarBoletin = { estudianteId, salonId -> viewModel.descargarBoletin(estudianteId, salonId) },
                onCambiarModalidad = viewModel::previsualizarCambioModalidad
            )

            // Profesor — lista de cursos que dicta
            uiState.cursosProfesor.isNotEmpty() -> ListaCursosProfesor(
                cursos = uiState.cursosProfesor,
                onSeleccionar = { viewModel.seleccionarCurso(it) }
            )

            // Estudiante
            uiState.misNotas.isNotEmpty() -> VistaEstudiante(
                cursos = uiState.misNotas,
                onSimular = { viewModel.abrirSimulador(it) }
            )

            else -> Box(
                Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text("Sin calificaciones registradas", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        }
    }

    uiState.cambioModalidad?.let { cambio ->
        AlertDialog(
            onDismissRequest = viewModel::cancelarCambioModalidad,
            title = { Text("Pasar a ${if (cambio.esGrupalDestino) "grupal" else "individual"}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("\"${cambio.titulo}\"", fontWeight = FontWeight.SemiBold)
                    when {
                        cambio.cargando -> CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
                        cambio.error != null -> Text(cambio.error, color = MaterialTheme.colorScheme.error)
                        else -> {
                            val lineas = cambio.impacto?.let { resumenImpacto(it) }.orEmpty()
                            if (lineas.isEmpty()) Text("No afecta ninguna nota registrada.")
                            else lineas.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                            if (cambio.impacto?.tieneTareaEnlazada == true) {
                                Text(
                                    "La tarea enlazada cambia de modalidad junto con la evaluación.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = viewModel::confirmarCambioModalidad, enabled = !cambio.cargando && cambio.error == null) { Text("Confirmar") }
            },
            dismissButton = { TextButton(onClick = viewModel::cancelarCambioModalidad) { Text("Cancelar") } }
        )
    }

    uiState.simuladorCurso?.let { curso ->
        SimuladorNotasSheet(
            curso = curso,
            notasSimuladas = uiState.notasSimuladas,
            promedioSimulado = uiState.promedioSimulado,
            porcentajeEvaluado = uiState.porcentajeEvaluado,
            onNotaChange = { calId, nota -> viewModel.actualizarNotaSimulada(calId, nota) },
            onRestablecer = { viewModel.resetearSimulacion() },
            onCerrar = { viewModel.cerrarSimulador() }
        )
    }
}

// ─── Vista Profesor: lista de cursos ─────────────────────────────────────────

@Composable
private fun ListaCursosProfesor(
    cursos: List<CursoProfesorItem>,
    onSeleccionar: (CursoProfesorItem) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp, 8.dp, 12.dp, 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                "Mis cursos",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }
        itemsIndexed(cursos, key = { _, c -> "${c.salonId}_${c.cursoId}" }) { index, curso ->
            Card(
                modifier = Modifier
                    .animateItemEntry(index)
                    .animateItem()
                    .fillMaxWidth()
                    .clickable { onSeleccionar(curso) },
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Row(
                    Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .background(
                                MaterialTheme.colorScheme.primaryContainer,
                                MaterialTheme.shapes.small
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.School,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Column(Modifier.weight(1f)) {
                        Text(curso.cursoNombre, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "${curso.grado} ${curso.seccion}".trim(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        Icons.Default.Edit,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

// ─── Vista Profesor: notas del salón ─────────────────────────────────────────

@Composable
private fun VistaSalonNotas(
    salonNotas: SalonNotasResumenDto?,
    guardando: Boolean,
    errorGuardado: String?,
    onGuardarNotas: (Int, List<NotaEntradaDto>) -> Unit,
    onActualizarNota: (Int, Double, String?) -> Unit,
    onDescargarBoletin: (estudianteId: Int, salonId: Int) -> Unit = { _, _ -> },
    onCambiarModalidad: (CalificacionConNotasDto) -> Unit = {}
) {
    if (salonNotas == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    var evaluacionDialog by remember { mutableStateOf<CalificacionConNotasDto?>(null) }
    var busquedaEstudiante by remember { mutableStateOf("") }
    val estudiantesFiltrados = remember(salonNotas.estudiantes, busquedaEstudiante) {
        if (busquedaEstudiante.isBlank()) salonNotas.estudiantes
        else salonNotas.estudiantes.filter {
            it.nombreCompleto.contains(busquedaEstudiante, ignoreCase = true)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp, 8.dp, 12.dp, 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                "${salonNotas.evaluaciones.size} evaluaciones · ${salonNotas.estudiantes.size} estudiantes",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }

        if (errorGuardado != null) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                    Text(
                        errorGuardado,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        items(salonNotas.evaluaciones, key = { it.id }) { eval ->
            val calificados = eval.notas.count { it.nota > 0 }
            val total = salonNotas.estudiantes.size

            Card(
                modifier = Modifier
                    .animateItem()
                    .fillMaxWidth()
                    .clickable { evaluacionDialog = eval },
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(eval.titulo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TipoChip(eval.tipo)
                                Text(
                                    "Sem. ${eval.numeroSemana} · ${(eval.peso * 100).toInt()}% · ${DateFormatters.aDisplay(eval.fechaEvaluacion)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(
                                onClick = { onCambiarModalidad(eval) },
                                enabled = !guardando,
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Text(
                                    (if (eval.esGrupal) "Grupal" else "Individual") + " · cambiar",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                "$calificados/$total",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (calificados == total && total > 0)
                                    AulaFelisStatusGreen else MaterialTheme.colorScheme.primary
                            )
                            Text("notas", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    if (calificados < total) {
                        LinearProgressIndicator(
                            progress = { if (total > 0) calificados.toFloat() / total else 0f },
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        if (salonNotas.evaluaciones.isEmpty()) {
            item {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    Text("Sin evaluaciones registradas", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // Boletines por estudiante
        if (salonNotas.estudiantes.isNotEmpty()) {
            item {
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                Text(
                    "Boletines",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                OutlinedTextField(
                    value = busquedaEstudiante,
                    onValueChange = { busquedaEstudiante = it },
                    placeholder = { Text("Buscar alumno…", style = MaterialTheme.typography.bodySmall) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    textStyle = MaterialTheme.typography.bodySmall,
                    shape = MaterialTheme.shapes.medium
                )
            }
            items(estudiantesFiltrados, key = { it.estudianteId }) { est ->
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(est.nombreCompleto, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    OutlinedButton(
                        onClick = { onDescargarBoletin(est.estudianteId, salonNotas.salonId) },
                        modifier = Modifier.height(32.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp)
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("PDF", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }

    // Diálogo para ingresar/editar notas de una evaluación
    evaluacionDialog?.let { eval ->
        DialogCalificar(
            evaluacion = eval,
            estudiantes = salonNotas.estudiantes.map { est ->
                val notaExistente = eval.notas.firstOrNull { it.estudianteId == est.estudianteId }
                EstudianteNotaEntry(
                    estudianteId = est.estudianteId,
                    nombre = est.nombreCompleto,
                    notaId = notaExistente?.id,
                    notaActual = notaExistente?.nota,
                    esEditable = notaExistente?.esEditable ?: true
                )
            },
            guardando = guardando,
            onDismiss = { evaluacionDialog = null },
            onGuardar = { notas ->
                onGuardarNotas(eval.id, notas)
                evaluacionDialog = null
            },
            onActualizar = { notaId, nota, obs ->
                onActualizarNota(notaId, nota, obs)
                evaluacionDialog = null
            }
        )
    }
}

private data class EstudianteNotaEntry(
    val estudianteId: Int,
    val nombre: String,
    val notaId: Int?,
    val notaActual: Double?,
    val esEditable: Boolean
)

@Composable
private fun DialogCalificar(
    evaluacion: CalificacionConNotasDto,
    estudiantes: List<EstudianteNotaEntry>,
    guardando: Boolean,
    onDismiss: () -> Unit,
    onGuardar: (List<NotaEntradaDto>) -> Unit,
    onActualizar: (Int, Double, String?) -> Unit
) {
    val notasState = remember {
        mutableStateMapOf<Int, String>().also { map ->
            estudiantes.forEach { est ->
                map[est.estudianteId] = est.notaActual?.let { it.aDecimales(1) } ?: ""
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(evaluacion.titulo, style = MaterialTheme.typography.titleMedium) },
        text = {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.heightIn(max = 420.dp)
            ) {
                items(estudiantes, key = { it.estudianteId }) { est ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            est.nombre,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        OutlinedTextField(
                            value = notasState[est.estudianteId] ?: "",
                            onValueChange = { v ->
                                val filtrado = v.filter { it.isDigit() || it == '.' }
                                notasState[est.estudianteId] = filtrado
                            },
                            modifier = Modifier.width(72.dp),
                            singleLine = true,
                            enabled = est.esEditable,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            placeholder = { Text("0-20", style = MaterialTheme.typography.bodySmall) },
                            textStyle = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val sinNotaPrevia = estudiantes.filter { it.notaId == null }
                    val conNotaPrevia = estudiantes.filter { it.notaId != null && it.esEditable }

                    if (sinNotaPrevia.isNotEmpty()) {
                        val entradas = sinNotaPrevia.mapNotNull { est ->
                            val nota = notasState[est.estudianteId]?.toDoubleOrNull() ?: return@mapNotNull null
                            if (nota < 0 || nota > 20) return@mapNotNull null
                            NotaEntradaDto(est.estudianteId, nota)
                        }
                        if (entradas.isNotEmpty()) onGuardar(entradas)
                    }

                    conNotaPrevia.forEach { est ->
                        val nota = notasState[est.estudianteId]?.toDoubleOrNull() ?: return@forEach
                        if (nota < 0 || nota > 20) return@forEach
                        if (nota != est.notaActual) {
                            onActualizar(est.notaId!!, nota, null)
                        }
                    }
                },
                enabled = !guardando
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

// ─── Vista Estudiante ─────────────────────────────────────────────────────────

@Composable
private fun VistaEstudiante(cursos: List<EstudianteMisNotasDto>, onSimular: (EstudianteMisNotasDto) -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp, top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(cursos, key = { it.cursoContenidoId }) { curso ->
            CursoNotasCard(
                curso = curso,
                onSimular = { onSimular(curso) },
                modifier = Modifier.animateItem().padding(horizontal = 12.dp)
            )
        }
    }
}

@Composable
private fun CursoNotasCard(curso: EstudianteMisNotasDto, onSimular: () -> Unit, modifier: Modifier = Modifier) {
    var expandido by remember { mutableStateOf(false) }

    Card(
        modifier = modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        curso.cursoNombre,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        curso.salonDescripcion,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                val promedio = promedioCurso(curso.promedios)
                val valor = promedio.valor
                if (valor != null) {
                    PromedioChip(
                        valor = valor,
                        texto = formatearNota(valor, curso.escalaCalificacion),
                        etiqueta = if (promedio.rotulo != null) "parcial" else "promedio",
                        modifier = Modifier.anclaInformativa("calificaciones.promedio_general")
                    )
                } else if (promedio.rotulo != null) {
                    Text(promedio.rotulo, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            // "Parcial · 60 % evaluado": la cifra de arriba aún no es el promedio final del curso.
            promedioCurso(curso.promedios).takeIf { it.valor != null }?.rotulo?.let {
                Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            if (curso.promedios.porPeriodo.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    curso.promedios.porPeriodo.forEach { pp ->
                        val prom = promedioPeriodo(pp)
                        if (prom.valor != null || prom.rotulo != null) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    pp.periodoNombre,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    prom.valor?.let { formatearNota(it, curso.escalaCalificacion) } ?: "—",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = prom.valor?.let { EscalaNotas.deNota(it) } ?: MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                prom.rotulo?.let {
                                    Text(it, style = MaterialTheme.typography.labelSmall, fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
                HorizontalDivider()
            }

            val evalCount = curso.evaluaciones.size
            val conNota = curso.evaluaciones.count { it.nota != null }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = { expandido = !expandido },
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Text(
                        if (expandido) "Ocultar evaluaciones ($evalCount)"
                        else "$conNota/$evalCount evaluaciones calificadas — ver detalle",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
                if (evalCount > 0) {
                    TextButton(onClick = onSimular, modifier = Modifier.anclaInformativa("calificaciones.simular_notas")) {
                        Icon(Icons.Default.Calculate, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Simular notas", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            if (expandido) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    curso.evaluaciones.forEach { eval ->
                        FilaEvaluacion(eval = eval, escala = curso.escalaCalificacion)
                    }
                }
            }
        }
    }
}

@Composable
private fun FilaEvaluacion(eval: CalificacionConMiNotaDto, escala: ConfiguracionCalificacionListDto?) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                shape = MaterialTheme.shapes.small
            )
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(eval.titulo, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TipoChip(eval.tipo)
                Text(
                    "Sem. ${eval.numeroSemana} · ${(eval.peso * 100).toInt()}% · ${DateFormatters.aDisplay(eval.fechaEvaluacion)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            eval.observacion?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        val nota = notaPresentada(eval)
        if (nota != null) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(color = EscalaNotas.deNota(nota).copy(alpha = 0.15f), shape = MaterialTheme.shapes.small),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    formatearNota(nota, escala),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = EscalaNotas.deNota(nota)
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.small),
                contentAlignment = Alignment.Center
            ) {
                Text("—", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

// ─── Vista Apoderado: selector de hijos ──────────────────────────────────────

@Composable
private fun VistaApoderadoHijos(
    hijos: List<HijoApoderadoDto>,
    onHijoClick: (HijoApoderadoDto) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp, 8.dp, 12.dp, 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                "Selecciona un hijo para ver sus notas:",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }
        items(hijos, key = { it.estudianteId }) { hijo ->
            Card(
                modifier = Modifier
                    .animateItem()
                    .fillMaxWidth()
                    .clickable { onHijoClick(hijo) },
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Row(
                    Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .background(
                                MaterialTheme.colorScheme.primaryContainer,
                                MaterialTheme.shapes.small
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.School,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            hijo.nombreCompleto,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            "${hijo.grado} - ${hijo.seccion}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

// ─── Simulador de notas (Estudiante) ──────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SimuladorNotasSheet(
    curso: EstudianteMisNotasDto,
    notasSimuladas: Map<Int, Double?>,
    promedioSimulado: Double?,
    porcentajeEvaluado: Int,
    onNotaChange: (Int, Double?) -> Unit,
    onRestablecer: () -> Unit,
    onCerrar: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    // Incrementa en cada "Restablecer" para forzar que los OutlinedTextField relean el valor original
    var resetTrigger by remember { mutableIntStateOf(0) }

    ModalBottomSheet(onDismissRequest = onCerrar, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Simular notas", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                curso.cursoNombre,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), MaterialTheme.shapes.medium)
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Promedio simulado", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    if (porcentajeEvaluado in 1..99) {
                        Text(
                            "$porcentajeEvaluado% del curso evaluado",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    promedioSimulado?.let { it.aDecimales(1) } ?: "—",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = promedioSimulado?.let { EscalaNotas.deNota(it) } ?: MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            HorizontalDivider()

            Column(
                modifier = Modifier.heightIn(max = 340.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                curso.evaluaciones.forEach { eval ->
                    FilaEvaluacionSimulada(
                        eval = eval,
                        notaSimulada = notasSimuladas[eval.id],
                        resetTrigger = resetTrigger,
                        onNotaChange = { nota -> onNotaChange(eval.id, nota) }
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { onRestablecer(); resetTrigger++ },
                    modifier = Modifier.weight(1f)
                ) { Text("Restablecer") }
                Button(onClick = onCerrar, modifier = Modifier.weight(1f)) { Text("Cerrar") }
            }
        }
    }
}

@Composable
private fun FilaEvaluacionSimulada(
    eval: CalificacionConMiNotaDto,
    notaSimulada: Double?,
    resetTrigger: Int,
    onNotaChange: (Double?) -> Unit
) {
    var texto by remember(eval.id, resetTrigger) {
        mutableStateOf(notaSimulada?.toString() ?: "")
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(eval.titulo, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TipoChip(eval.tipo)
                Text(
                    "${(eval.peso * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        OutlinedTextField(
            value = texto,
            onValueChange = { nuevo ->
                if (nuevo.length <= 5 && nuevo.all { it.isDigit() || it == '.' }) {
                    texto = nuevo
                    onNotaChange(nuevo.toDoubleOrNull()?.coerceIn(0.0, 20.0))
                }
            },
            modifier = Modifier.width(72.dp),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            textStyle = MaterialTheme.typography.bodyMedium.copy(textAlign = TextAlign.Center)
        )
    }
}

// ─── Shared composables ───────────────────────────────────────────────────────

@Composable
private fun PromedioChip(
    valor: Double,
    modifier: Modifier = Modifier,
    texto: String = valor.aDecimales(1),
    etiqueta: String = "promedio"
) {
    Box(
        modifier = modifier
            .background(color = EscalaNotas.deNota(valor).copy(alpha = 0.15f), shape = MaterialTheme.shapes.extraLarge)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                texto,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = EscalaNotas.deNota(valor)
            )
            Text(
                etiqueta,
                style = MaterialTheme.typography.labelSmall,
                color = EscalaNotas.deNota(valor),
                fontSize = 9.sp
            )
        }
    }
}

@Composable
private fun TipoChip(tipo: String) {
    val color = when (tipo) {
        "Examen"        -> AulaFelisStatusRed
        "Tarea"         -> AulaFelisStatusBlue
        "Exposicion"    -> AulaFelisStatusPurple
        "Participacion" -> AulaFelisStatusGreen
        else            -> AulaFelisOnSurfaceVariant
    }
    Box(
        modifier = Modifier
            .background(color = color.copy(alpha = 0.15f), shape = MaterialTheme.shapes.extraSmall)
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(tipo, style = MaterialTheme.typography.labelSmall, color = color, fontWeight = FontWeight.Medium)
    }
}

