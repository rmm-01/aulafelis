package com.aulafelis.app.ui.contenido

import com.aulafelis.app.ui.common.AvisoDatosGuardados
import com.aulafelis.app.core.archivos.ArchivoRef
import com.aulafelis.app.core.archivos.LocalSelectorArchivos
import com.aulafelis.app.core.archivos.VisorArchivos
import org.koin.compose.koinInject
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Article
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import com.aulafelis.app.data.network.dto.calificaciones.TipoEvaluacion
import kotlin.math.roundToInt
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.koin.compose.viewmodel.koinViewModel
import com.aulafelis.app.data.network.dto.contenido.*
import com.aulafelis.app.ui.theme.AulaFelisStatusGreen
import com.aulafelis.app.ui.theme.AulaFelisStatusOrange
import com.aulafelis.app.core.util.DateFormatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContenidoCursoScreen(
    horarioId: Int,
    onBack: () -> Unit,
    onVerRendimiento: (Int) -> Unit,
    viewModel: ContenidoCursoViewModel = koinViewModel()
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
            if (result == SnackbarResult.ActionPerformed) viewModel.cargar(horarioId)
        }
    }

    val visorArchivos = koinInject<VisorArchivos>()

    LaunchedEffect(horarioId) { viewModel.cargar(horarioId) }

    // Diálogos
    uiState.semanaEditando?.let { semana ->
        DialogEditarSemana(
            semana = semana,
            guardando = uiState.guardando,
            error = uiState.errorGuardado,
            onDismiss = { viewModel.cerrarEditorSemana() },
            onGuardar = { t, d, m -> viewModel.guardarSemana(semana.id, t, d, m) }
        )
    }

    uiState.evaluacionDialog?.let { dialog ->
        DialogNuevaEvaluacion(
            dialog = dialog,
            guardando = uiState.guardando,
            error = uiState.errorGuardado,
            onDismiss = viewModel::cerrarNuevaEvaluacion,
            onCrear = viewModel::crearEvaluacion
        )
    }

    uiState.tareaDialog?.let { dialog ->
        DialogTarea(
            tarea = dialog.tarea,
            guardando = uiState.guardando,
            error = uiState.errorGuardado,
            onDismiss = { viewModel.cerrarDialogTarea() },
            onGuardar = { t, d, f, g -> viewModel.guardarTarea(t, d, f, g) }
        )
    }

    uiState.entregasDialog?.let { entregas ->
        DialogEntregas(
            entregas = entregas,
            onDismiss = { viewModel.cerrarEntregas() }
        )
    }

    uiState.entregasTareaDialog?.let { entregas ->
        DialogEntregasTarea(
            entregas = entregas,
            onDismiss = { viewModel.cerrarEntregas() }
        )
    }

    uiState.gruposDialog?.let { grupos ->
        DialogGrupos(
            grupos = grupos,
            esProfesor = uiState.esProfesor,
            miEstudianteId = uiState.miEstudianteId,
            guardando = uiState.guardando,
            onCrearGrupo = { nombre -> viewModel.crearGrupo(nombre) },
            onActualizarGrupo = { id, nombre -> viewModel.actualizarGrupo(id, nombre) },
            onEliminarGrupo = { id -> viewModel.eliminarGrupo(id) },
            onAsignarEstudiantes = { grupoId, ids -> viewModel.asignarEstudiantes(grupoId, ids) },
            onRemoverEstudiante = { grupoId, estId -> viewModel.removerEstudiante(grupoId, estId) },
            onDismiss = { viewModel.cerrarGrupos() }
        )
    }

    if (uiState.cargandoGrupos) {
        androidx.compose.ui.window.Dialog(onDismissRequest = {}) {
            Card { Box(Modifier.padding(32.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() } }
        }
    }

    if (uiState.cargandoEntregas) {
        androidx.compose.ui.window.Dialog(onDismissRequest = {}) {
            Card { Box(Modifier.padding(32.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() } }
        }
    }

    Scaffold(
        snackbarHost = { AulaFelisSnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            uiState.contenido?.cursoNombre ?: "Contenido del curso",
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        uiState.contenido?.salonDescripcion?.let {
                            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                actions = {
                    if (uiState.contenido != null) {
                        IconButton(onClick = { viewModel.verGrupos() }, modifier = Modifier.anclaInformativa("contenido_curso.grupos")) {
                            Icon(Icons.Default.Group, contentDescription = "Grupos")
                        }
                    }
                    if (uiState.esProfesor && uiState.contenido != null) {
                        IconButton(onClick = { viewModel.verEntregas() }, modifier = Modifier.anclaInformativa("contenido_curso.ver_entregas")) {
                            Icon(Icons.Default.Folder, contentDescription = "Ver entregas")
                        }
                        IconButton(onClick = { onVerRendimiento(uiState.contenido!!.id) }) {
                            Icon(Icons.AutoMirrored.Filled.TrendingUp, contentDescription = "Rendimiento")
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
            isRefreshing = initialLoadDone && uiState.isLoading,
            onRefresh = { viewModel.cargar(horarioId) },
            modifier = Modifier.fillMaxSize().padding(padding)
        ) {
            when {
                uiState.isLoading && !initialLoadDone -> ShimmerCardList(
                    count = 4,
                    modifier = Modifier.padding(top = 16.dp)
                )

                uiState.error != null && !initialLoadDone -> Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(uiState.error!!, color = MaterialTheme.colorScheme.error)
                        Button(onClick = { viewModel.cargar(horarioId) }) { Text("Reintentar") }
                    }
                }

                uiState.contenido == null && uiState.esProfesor -> {
                    // Profesor sin contenido — ofrecer crearlo
                    EmptyStateProfesor(
                        guardando = uiState.guardando,
                        error = uiState.errorGuardado,
                        onCrear = { semanas -> viewModel.crearContenido(semanas) }
                    )
                }

                uiState.contenido == null -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Sin contenido disponible aún", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                else -> {
                    val contenido = uiState.contenido!!
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(12.dp, 8.dp, 12.dp, 24.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (uiState.guardadoEnMs != null) {
                            item { AvisoDatosGuardados(uiState.guardadoEnMs) }
                        }
                        if (uiState.errorGuardado != null) {
                            item {
                                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                                    Row(
                                        Modifier.fillMaxWidth().padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(uiState.errorGuardado!!, color = MaterialTheme.colorScheme.onErrorContainer, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                        IconButton(onClick = { viewModel.limpiarError() }, modifier = Modifier.size(24.dp)) {
                                            Icon(Icons.Default.Close, null, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }

                        items(contenido.semanas, key = { it.id }) { semana ->
                            Column(Modifier.animateItem()) {
                                SemanaCard(
                                    semana = semana,
                                    esVigente = semana.numeroSemana == contenido.semanaVigente,
                                    misEntregas = uiState.misEntregas,
                                    onEliminarMiEntrega = viewModel::eliminarMiEntrega,
                                    onPublicacion = viewModel::cambiarPublicacion,
                                    onNuevaEvaluacion = { viewModel.abrirNuevaEvaluacion(semana) },
                                    esProfesor = uiState.esProfesor,
                                    guardando = uiState.guardando,
                                    onEditarSemana = { viewModel.abrirEditorSemana(semana) },
                                    onAgregarArchivoSemana = { ref -> viewModel.subirArchivoSemana(semana.id, ref) },
                                    onEliminarArchivoSemana = { archivoId -> viewModel.eliminarArchivoSemana(archivoId) },
                                    onNuevaTarea = { viewModel.abrirDialogTarea(semana.id) },
                                    onEditarTarea = { tarea -> viewModel.abrirDialogTarea(semana.id, tarea) },
                                    onEliminarTarea = { tareaId -> viewModel.eliminarTarea(tareaId) },
                                    onAgregarArchivoTarea = { tareaId, ref -> viewModel.subirArchivoTarea(tareaId, ref) },
                                    onEliminarArchivoTarea = { archivoId -> viewModel.eliminarArchivoTarea(archivoId) },
                                    onVerEntregasTarea = { tareaId -> viewModel.verEntregasTarea(tareaId) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ─── Estado vacío Profesor ────────────────────────────────────────────────────

@Composable
private fun EmptyStateProfesor(
    guardando: Boolean,
    error: String?,
    onCrear: (Int) -> Unit
) {
    var semanas by remember { mutableStateOf("16") }
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.primary)
                Text("Sin contenido creado", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("Crea el contenido del curso definiendo el número de semanas.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(
                    value = semanas,
                    onValueChange = { v -> if (v.length <= 2 && v.all { it.isDigit() }) semanas = v },
                    label = { Text("Número de semanas") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                Button(
                    onClick = { semanas.toIntOrNull()?.let { if (it in 1..52) onCrear(it) } },
                    enabled = !guardando && semanas.toIntOrNull()?.let { it in 1..52 } == true,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (guardando) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                    else Text("Crear contenido")
                }
            }
        }
    }
}

// ─── Semana card ──────────────────────────────────────────────────────────────

@Composable
private fun SemanaCard(
    semana: CursoContenidoSemanaDto,
    esVigente: Boolean,
    misEntregas: Map<Int, List<EstudianteTareaArchivoDto>>?,
    onEliminarMiEntrega: (Int) -> Unit,
    onPublicacion: (ContenidoCursoViewModel.Publicable, Int, Boolean) -> Unit,
    onNuevaEvaluacion: () -> Unit,
    esProfesor: Boolean,
    guardando: Boolean,
    onEditarSemana: () -> Unit,
    onAgregarArchivoSemana: (ArchivoRef) -> Unit,
    onEliminarArchivoSemana: (Int) -> Unit,
    onNuevaTarea: () -> Unit,
    onEditarTarea: (CursoContenidoTareaDto) -> Unit,
    onEliminarTarea: (Int) -> Unit,
    onAgregarArchivoTarea: (tareaId: Int, ArchivoRef) -> Unit,
    onEliminarArchivoTarea: (Int) -> Unit,
    onVerEntregasTarea: (Int) -> Unit = {}
) {
    var expandida by remember { mutableStateOf(false) }
    val selector = LocalSelectorArchivos.current

    Card(modifier = Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(1.dp)) {
        Column {
            // Header de semana
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (expandida) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f) else MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "Semana ${semana.numeroSemana}${semana.titulo?.let { " — $it" } ?: ""}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (!semana.publicado) ChipBorrador()
                        if (esVigente) {
                            Surface(color = MaterialTheme.colorScheme.primary, shape = MaterialTheme.shapes.extraSmall) {
                                Text(
                                    "Esta semana",
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                    }
                    val resumen = buildString {
                        if (semana.archivos.isNotEmpty()) append("${semana.archivos.size} archivo${if (semana.archivos.size != 1) "s" else ""}")
                        if (semana.tareas.isNotEmpty()) {
                            if (isNotEmpty()) append(" · ")
                            append("${semana.tareas.size} tarea${if (semana.tareas.size != 1) "s" else ""}")
                        }
                    }
                    if (resumen.isNotBlank()) {
                        Text(resumen, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                if (esProfesor) {
                    BotonPublicacion(publicado = semana.publicado, enabled = !guardando) {
                        onPublicacion(ContenidoCursoViewModel.Publicable.SEMANA, semana.id, !semana.publicado)
                    }
                    IconButton(onClick = onEditarSemana, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Edit, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                IconButton(onClick = { expandida = !expandida }, modifier = Modifier.size(32.dp)) {
                    Icon(
                        if (expandida) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (expandida) "Colapsar" else "Expandir"
                    )
                }
            }

            if (expandida) {
                HorizontalDivider()
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {

                    // Descripción / mensaje docente
                    semana.descripcion?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    semana.mensajeDocente?.let {
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                            Row(Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.AutoMirrored.Filled.Message, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSecondaryContainer)
                                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
                            }
                        }
                    }

                    // Materiales
                    SeccionMateriales(
                        archivos = semana.archivos,
                        esProfesor = esProfesor,
                        guardando = guardando,
                        onAgregar = { selector.elegirDocumento { onAgregarArchivoSemana(it.ref) } },
                        onEliminar = onEliminarArchivoSemana,
                        onPublicacion = { id, publicar -> onPublicacion(ContenidoCursoViewModel.Publicable.ARCHIVO_SEMANA, id, publicar) }
                    )

                    // Tareas
                    SeccionTareas(
                        tareas = semana.tareas,
                        misEntregas = misEntregas,
                        onEliminarMiEntrega = onEliminarMiEntrega,
                        onPublicacion = onPublicacion,
                        esProfesor = esProfesor,
                        guardando = guardando,
                        onNuevaTarea = onNuevaTarea,
                        onEditarTarea = onEditarTarea,
                        onEliminarTarea = onEliminarTarea,
                        onAgregarArchivoTarea = onAgregarArchivoTarea,
                        onEliminarArchivoTarea = onEliminarArchivoTarea,
                        onVerEntregasTarea = onVerEntregasTarea
                    )

                    if (esProfesor) {
                        OutlinedButton(onClick = onNuevaEvaluacion, enabled = !guardando) {
                            Icon(Icons.Default.Grade, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Nueva evaluación", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}

// ─── Materiales ───────────────────────────────────────────────────────────────

@Composable
private fun SeccionMateriales(
    archivos: List<CursoContenidoArchivoDto>,
    esProfesor: Boolean,
    guardando: Boolean,
    onAgregar: () -> Unit,
    onEliminar: (Int) -> Unit,
    onPublicacion: (archivoId: Int, publicar: Boolean) -> Unit
) {
    val visorArchivos = koinInject<VisorArchivos>()
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("Materiales", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            if (esProfesor) {
                TextButton(onClick = onAgregar, enabled = !guardando, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)) {
                    Icon(Icons.Default.AttachFile, null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Adjuntar", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        if (archivos.isEmpty()) {
            Text("Sin archivos", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            archivos.forEach { archivo ->
                ArchivoChip(
                    nombre = archivo.nombreArchivo,
                    url = archivo.urlArchivo,
                    onAbrir = {
                        visorArchivos.abrirUrl(archivo.urlArchivo)
                    },
                    onEliminar = if (esProfesor) ({ onEliminar(archivo.id) }) else null,
                    borrador = !archivo.publicado,
                    onCambiarPublicacion = if (esProfesor) ({ onPublicacion(archivo.id, !archivo.publicado) }) else null
                )
            }
        }
    }
}

// ─── Tareas ───────────────────────────────────────────────────────────────────

@Composable
private fun SeccionTareas(
    tareas: List<CursoContenidoTareaDto>,
    misEntregas: Map<Int, List<EstudianteTareaArchivoDto>>?,
    onEliminarMiEntrega: (Int) -> Unit,
    onPublicacion: (ContenidoCursoViewModel.Publicable, Int, Boolean) -> Unit,
    esProfesor: Boolean,
    guardando: Boolean,
    onNuevaTarea: () -> Unit,
    onEditarTarea: (CursoContenidoTareaDto) -> Unit,
    onEliminarTarea: (Int) -> Unit,
    onAgregarArchivoTarea: (tareaId: Int, ArchivoRef) -> Unit,
    onEliminarArchivoTarea: (Int) -> Unit,
    onVerEntregasTarea: (Int) -> Unit = {}
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("Tareas", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            if (esProfesor) {
                TextButton(onClick = onNuevaTarea, enabled = !guardando, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)) {
                    Icon(Icons.Default.Add, null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Nueva tarea", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        if (tareas.isEmpty()) {
            Text("Sin tareas", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            tareas.forEach { tarea ->
                TareaCard(
                    tarea = tarea,
                    misArchivos = misEntregas?.let { it[tarea.id].orEmpty() },
                    onEliminarMiEntrega = onEliminarMiEntrega,
                    onPublicacion = onPublicacion,
                    esProfesor = esProfesor,
                    guardando = guardando,
                    onEditar = { onEditarTarea(tarea) },
                    onEliminar = { onEliminarTarea(tarea.id) },
                    onAgregarArchivo = { uri -> onAgregarArchivoTarea(tarea.id, uri) },
                    onEliminarArchivo = onEliminarArchivoTarea,
                    onVerEntregas = { onVerEntregasTarea(tarea.id) }
                )
            }
        }
    }
}

@Composable
private fun TareaCard(
    tarea: CursoContenidoTareaDto,
    misArchivos: List<EstudianteTareaArchivoDto>?,
    onEliminarMiEntrega: (Int) -> Unit,
    onPublicacion: (ContenidoCursoViewModel.Publicable, Int, Boolean) -> Unit,
    esProfesor: Boolean,
    guardando: Boolean,
    onEditar: () -> Unit,
    onEliminar: () -> Unit,
    onAgregarArchivo: (ArchivoRef) -> Unit,
    onEliminarArchivo: (Int) -> Unit,
    onVerEntregas: () -> Unit = {}
) {
    val visorArchivos = koinInject<VisorArchivos>()
    val selector = LocalSelectorArchivos.current
    var menuExpanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        elevation = CardDefaults.cardElevation(0.dp)
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(tarea.titulo, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (!tarea.publicado) ChipBorrador()
                        if (tarea.esGrupal) {
                            AssistChip(
                                onClick = {},
                                label = { Text("Grupal", style = MaterialTheme.typography.labelSmall) },
                                leadingIcon = { Icon(Icons.Default.Group, null, modifier = Modifier.size(12.dp)) },
                                modifier = Modifier.height(24.dp).anclaInformativa("contenido_curso.tarea_grupal")
                            )
                        }
                        tarea.fechaLimite?.let { fecha ->
                            val vencida = fecha.take(10) < DateFormatters.hoyLocal().toString()
                            AssistChip(
                                onClick = {},
                                label = { Text(fecha.take(10), style = MaterialTheme.typography.labelSmall) },
                                leadingIcon = { Icon(Icons.Default.CalendarToday, null, modifier = Modifier.size(12.dp)) },
                                modifier = Modifier.height(24.dp),
                                colors = AssistChipDefaults.assistChipColors(
                                    labelColor = if (vencida) MaterialTheme.colorScheme.error else AulaFelisStatusOrange
                                )
                            )
                        }
                    }
                }
                if (esProfesor) {
                    Box {
                        IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Default.MoreVert, null, modifier = Modifier.size(16.dp))
                        }
                        DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                            DropdownMenuItem(
                                text = { Text("Editar") },
                                leadingIcon = { Icon(Icons.Default.Edit, null, modifier = Modifier.size(16.dp)) },
                                onClick = { menuExpanded = false; onEditar() }
                            )
                            DropdownMenuItem(
                                text = { Text("Adjuntar material") },
                                leadingIcon = { Icon(Icons.Default.AttachFile, null, modifier = Modifier.size(16.dp)) },
                                onClick = { menuExpanded = false; selector.elegirDocumento { onAgregarArchivo(it.ref) } }
                            )
                            DropdownMenuItem(
                                text = { Text(if (tarea.publicado) "Pasar a borrador" else "Publicar") },
                                leadingIcon = { Icon(if (tarea.publicado) Icons.Default.VisibilityOff else Icons.Default.Visibility, null, modifier = Modifier.size(16.dp)) },
                                onClick = { menuExpanded = false; onPublicacion(ContenidoCursoViewModel.Publicable.TAREA, tarea.id, !tarea.publicado) }
                            )
                            DropdownMenuItem(
                                text = { Text("Ver entregas") },
                                leadingIcon = { Icon(Icons.Default.People, null, modifier = Modifier.size(16.dp)) },
                                onClick = { menuExpanded = false; onVerEntregas() }
                            )
                            DropdownMenuItem(
                                text = { Text("Eliminar tarea", color = MaterialTheme.colorScheme.error) },
                                leadingIcon = { Icon(Icons.Default.Delete, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error) },
                                onClick = { menuExpanded = false; onEliminar() }
                            )
                        }
                    }
                }
            }
            tarea.descripcion?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            // Archivos del profesor para esta tarea
            if (tarea.archivos.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    tarea.archivos.forEach { archivo ->
                        ArchivoChip(
                            nombre = archivo.nombreArchivo,
                            url = archivo.urlArchivo,
                            onAbrir = {
                                visorArchivos.abrirUrl(archivo.urlArchivo)
                            },
                            onEliminar = if (esProfesor) ({ onEliminarArchivo(archivo.id) }) else null,
                            borrador = !archivo.publicado,
                            onCambiarPublicacion = if (esProfesor) ({
                                onPublicacion(ContenidoCursoViewModel.Publicable.ARCHIVO_TAREA, archivo.id, !archivo.publicado)
                            }) else null
                        )
                    }
                }
            }
            // Estudiante: plazo, estado y su propia entrega
            if (!esProfesor) {
                Text(
                    tarea.fechaLimite?.let { "Entrega hasta el ${DateFormatters.aDisplay(it)}" } ?: "Sin fecha límite",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                estadoEntrega(tarea.fechaLimite, misArchivos, DateFormatters.hoyLocal())?.let { estado ->
                    val color = when (estado) {
                        EstadoEntrega.ENTREGADA -> MaterialTheme.colorScheme.tertiary
                        EstadoEntrega.PENDIENTE -> AulaFelisStatusOrange
                        EstadoEntrega.VENCIDA -> MaterialTheme.colorScheme.error
                    }
                    Surface(color = color.copy(alpha = 0.15f), shape = MaterialTheme.shapes.extraSmall) {
                        Text(
                            estado.etiqueta,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = color
                        )
                    }
                }
                if (!misArchivos.isNullOrEmpty()) {
                    Text("Mi entrega", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    misArchivos.forEach { archivo ->
                        ArchivoChip(
                            nombre = archivo.nombreArchivo,
                            url = archivo.urlArchivo,
                            onAbrir = { visorArchivos.abrirUrl(archivo.urlArchivo) },
                            onEliminar = { onEliminarMiEntrega(archivo.id) },
                            borrador = !archivo.publicado,
                            onCambiarPublicacion = {
                                onPublicacion(ContenidoCursoViewModel.Publicable.MI_ENTREGA, archivo.id, !archivo.publicado)
                            }
                        )
                    }
                }
                OutlinedButton(
                    onClick = { selector.elegirDocumento { onAgregarArchivo(it.ref) } },
                    enabled = !guardando,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.height(32.dp)
                ) {
                    Icon(Icons.Default.Upload, null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Subir entrega", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

// ─── Archivo chip ─────────────────────────────────────────────────────────────

@Composable
private fun ArchivoChip(
    nombre: String,
    url: String,
    onAbrir: () -> Unit,
    onEliminar: (() -> Unit)?,
    borrador: Boolean = false,
    // null = el usuario no puede cambiarla (p. ej. el estudiante sobre el material del profesor).
    onCambiarPublicacion: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        OutlinedButton(
            onClick = onAbrir,
            modifier = Modifier.weight(1f).height(32.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            shape = MaterialTheme.shapes.small
        ) {
            Icon(iconoArchivo(nombre), null, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text(nombre, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (borrador) ChipBorrador()
        if (onCambiarPublicacion != null) {
            BotonPublicacion(publicado = !borrador, enabled = true, onClick = onCambiarPublicacion)
        }
        if (onEliminar != null) {
            IconButton(onClick = onEliminar, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Default.Close, null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.error)
            }
        }
    }
}

private fun iconoArchivo(nombre: String) = when {
    nombre.endsWith(".pdf", ignoreCase = true) -> Icons.Default.PictureAsPdf
    nombre.endsWith(".doc", ignoreCase = true) || nombre.endsWith(".docx", ignoreCase = true) -> Icons.AutoMirrored.Filled.Article
    nombre.endsWith(".jpg", ignoreCase = true) || nombre.endsWith(".png", ignoreCase = true) || nombre.endsWith(".jpeg", ignoreCase = true) -> Icons.Default.Image
    nombre.endsWith(".mp4", ignoreCase = true) || nombre.endsWith(".webm", ignoreCase = true) -> Icons.Default.VideoFile
    else -> Icons.AutoMirrored.Filled.InsertDriveFile
}

// ─── Diálogos ─────────────────────────────────────────────────────────────────

@Composable
private fun DialogEditarSemana(
    semana: CursoContenidoSemanaDto,
    guardando: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onGuardar: (titulo: String?, descripcion: String?, mensajeDocente: String?) -> Unit
) {
    var titulo by remember(semana) { mutableStateOf(semana.titulo ?: "") }
    var descripcion by remember(semana) { mutableStateOf(semana.descripcion ?: "") }
    var mensajeDocente by remember(semana) { mutableStateOf(semana.mensajeDocente ?: "") }

    AlertDialog(
        onDismissRequest = { if (!guardando) onDismiss() },
        title = { Text("Semana ${semana.numeroSemana}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = titulo, onValueChange = { titulo = it }, label = { Text("Título") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = descripcion, onValueChange = { descripcion = it }, label = { Text("Descripción") }, maxLines = 4, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = mensajeDocente, onValueChange = { mensajeDocente = it }, label = { Text("Mensaje para estudiantes") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                if (error != null) Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(onClick = { onGuardar(titulo, descripcion, mensajeDocente) }, enabled = !guardando) {
                if (guardando) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                else Text("Guardar")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !guardando) { Text("Cancelar") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DialogTarea(
    tarea: CursoContenidoTareaDto?,
    guardando: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onGuardar: (titulo: String, descripcion: String?, fechaLimite: String?, esGrupal: Boolean) -> Unit
) {
    var titulo by remember(tarea) { mutableStateOf(tarea?.titulo ?: "") }
    var descripcion by remember(tarea) { mutableStateOf(tarea?.descripcion ?: "") }
    var fechaLimite by remember(tarea) { mutableStateOf(tarea?.fechaLimite?.take(10) ?: "") }
    var esGrupal by remember(tarea) { mutableStateOf(tarea?.esGrupal ?: false) }

    AlertDialog(
        onDismissRequest = { if (!guardando) onDismiss() },
        title = { Text(if (tarea == null) "Nueva tarea" else "Editar tarea") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = titulo, onValueChange = { titulo = it }, label = { Text("Título *") }, singleLine = true, modifier = Modifier.fillMaxWidth(), isError = titulo.isBlank())
                OutlinedTextField(value = descripcion, onValueChange = { descripcion = it }, label = { Text("Descripción") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = fechaLimite,
                    onValueChange = { if (it.length <= 10 && it.all { c -> c.isDigit() || c == '-' }) fechaLimite = it },
                    label = { Text("Fecha límite (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("2025-12-31") }
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Checkbox(checked = esGrupal, onCheckedChange = { esGrupal = it })
                    Text("Tarea grupal", style = MaterialTheme.typography.bodyMedium)
                }
                if (tarea == null) {
                    Text(
                        "Esta tarea no se calificará automáticamente. Crea la evaluación correspondiente en Calificaciones.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (error != null) Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(
                onClick = { onGuardar(titulo, descripcion.takeIf { it.isNotBlank() }, fechaLimite.takeIf { it.length == 10 }, esGrupal) },
                enabled = !guardando && titulo.isNotBlank()
            ) {
                if (guardando) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                else Text("Guardar")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !guardando) { Text("Cancelar") } }
    )
}

@Composable
private fun DialogEntregas(
    entregas: List<SemanaEstudianteArchivosDto>,
    onDismiss: () -> Unit
) {
    val visorArchivos = koinInject<VisorArchivos>()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Entregas de estudiantes") },
        text = {
            if (entregas.isEmpty()) {
                Text("Sin entregas registradas", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 400.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    entregas.forEach { semana ->
                        val totalArchivos = semana.estudiantes.sumOf { it.archivos.size }
                        if (totalArchivos > 0) {
                            item {
                                Text(
                                    "Semana ${semana.numeroSemana}${semana.titulo?.let { " — $it" } ?: ""}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            semana.estudiantes.filter { it.archivos.isNotEmpty() }.forEach { est ->
                                item {
                                    Column(Modifier.padding(start = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(est.estudianteNombre, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                        est.archivos.forEach { archivo ->
                                            TextButton(
                                                onClick = {
                                                    visorArchivos.abrirUrl(archivo.urlArchivo)
                                                },
                                                contentPadding = PaddingValues(0.dp),
                                                modifier = Modifier.height(24.dp)
                                            ) {
                                                Icon(Icons.AutoMirrored.Filled.InsertDriveFile, null, modifier = Modifier.size(12.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(archivo.nombreArchivo, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cerrar") } }
    )
}

@Composable
private fun DialogGrupos(
    grupos: GruposResumenDto,
    esProfesor: Boolean,
    miEstudianteId: Int?,
    guardando: Boolean,
    onCrearGrupo: (String) -> Unit,
    onActualizarGrupo: (Int, String) -> Unit,
    onEliminarGrupo: (Int) -> Unit,
    onAsignarEstudiantes: (Int, List<Int>) -> Unit,
    onRemoverEstudiante: (Int, Int) -> Unit,
    onDismiss: () -> Unit
) {
    var nuevoGrupoNombre by remember { mutableStateOf("") }
    var editandoGrupoId by remember { mutableStateOf<Int?>(null) }
    var editandoNombre by remember { mutableStateOf("") }
    var asignandoGrupoId by remember { mutableStateOf<Int?>(null) }
    var seleccionados by remember { mutableStateOf(setOf<Int>()) }

    AlertDialog(
        onDismissRequest = { if (!guardando) onDismiss() },
        title = { Text("Grupos de trabajo") },
        text = {
            LazyColumn(modifier = Modifier.heightIn(max = 450.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // Grupos existentes
                items(grupos.grupos, key = { it.id }) { grupo ->
                    val esMiGrupo = miEstudianteId != null && grupo.estudiantes.any { it.estudianteId == miEstudianteId }
                    Card(
                        modifier = Modifier.animateItem().fillMaxWidth()
                            .then(
                                if (esMiGrupo) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, MaterialTheme.shapes.medium)
                                else Modifier
                            ),
                        colors = CardDefaults.cardColors(
                            containerColor = if (esMiGrupo) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant
                        )
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (editandoGrupoId == grupo.id) {
                                    OutlinedTextField(
                                        value = editandoNombre,
                                        onValueChange = { editandoNombre = it },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f),
                                        textStyle = MaterialTheme.typography.bodySmall
                                    )
                                    IconButton(onClick = {
                                        if (editandoNombre.isNotBlank()) onActualizarGrupo(grupo.id, editandoNombre)
                                        editandoGrupoId = null
                                    }, modifier = Modifier.size(28.dp)) {
                                        Icon(Icons.Default.Check, null, modifier = Modifier.size(16.dp))
                                    }
                                } else {
                                    Text(grupo.nombre, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                    if (esMiGrupo) {
                                        Text(
                                            "TU GRUPO",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(end = 6.dp)
                                        )
                                    }
                                    Text("${grupo.estudiantes.size}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    if (esProfesor) {
                                        IconButton(onClick = { editandoGrupoId = grupo.id; editandoNombre = grupo.nombre }, modifier = Modifier.size(28.dp)) {
                                            Icon(Icons.Default.Edit, null, modifier = Modifier.size(14.dp))
                                        }
                                        IconButton(onClick = { onEliminarGrupo(grupo.id) }, modifier = Modifier.size(28.dp)) {
                                            Icon(Icons.Default.Delete, null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                            grupo.estudiantes.forEach { est ->
                                Row(Modifier.padding(start = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Person, null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(Modifier.width(4.dp))
                                    val esMiNombre = miEstudianteId != null && est.estudianteId == miEstudianteId
                                    Text(
                                        est.estudianteNombre,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = if (esMiNombre) FontWeight.Bold else FontWeight.Normal,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (esMiNombre) {
                                        Text(
                                            "Tú",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(end = 4.dp)
                                        )
                                    }
                                    if (esProfesor) {
                                        IconButton(onClick = { onRemoverEstudiante(grupo.id, est.estudianteId) }, modifier = Modifier.size(24.dp)) {
                                            Icon(Icons.Default.Close, null, modifier = Modifier.size(12.dp), tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                            if (esProfesor && grupos.estudiantesSinGrupo.isNotEmpty()) {
                                if (asignandoGrupoId == grupo.id) {
                                    Text("Selecciona estudiantes:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    grupos.estudiantesSinGrupo.forEach { est ->
                                        Row(Modifier.padding(start = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Checkbox(
                                                checked = est.estudianteId in seleccionados,
                                                onCheckedChange = { checked ->
                                                    seleccionados = if (checked) seleccionados + est.estudianteId else seleccionados - est.estudianteId
                                                },
                                                modifier = Modifier.size(24.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(est.estudianteNombre, style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        TextButton(onClick = {
                                            if (seleccionados.isNotEmpty()) onAsignarEstudiantes(grupo.id, seleccionados.toList())
                                            asignandoGrupoId = null; seleccionados = emptySet()
                                        }, enabled = seleccionados.isNotEmpty() && !guardando) { Text("Asignar") }
                                        TextButton(onClick = { asignandoGrupoId = null; seleccionados = emptySet() }) { Text("Cancelar") }
                                    }
                                } else {
                                    TextButton(onClick = { asignandoGrupoId = grupo.id; seleccionados = emptySet() }, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)) {
                                        Icon(Icons.Default.PersonAdd, null, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Agregar", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }

                // Estudiantes sin grupo
                if (grupos.estudiantesSinGrupo.isNotEmpty()) {
                    item {
                        HorizontalDivider(Modifier.padding(vertical = 4.dp))
                        Text("Sin grupo (${grupos.estudiantesSinGrupo.size})", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    items(grupos.estudiantesSinGrupo, key = { it.estudianteId }) { est ->
                        Row(Modifier.animateItem().padding(start = 8.dp)) {
                            Icon(Icons.Default.Person, null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.width(4.dp))
                            Text(est.estudianteNombre, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                // Crear nuevo grupo (profesor)
                if (esProfesor) {
                    item {
                        HorizontalDivider(Modifier.padding(vertical = 4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = nuevoGrupoNombre,
                                onValueChange = { nuevoGrupoNombre = it },
                                label = { Text("Nuevo grupo") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                textStyle = MaterialTheme.typography.bodySmall
                            )
                            IconButton(
                                onClick = {
                                    if (nuevoGrupoNombre.isNotBlank()) {
                                        onCrearGrupo(nuevoGrupoNombre)
                                        nuevoGrupoNombre = ""
                                    }
                                },
                                enabled = nuevoGrupoNombre.isNotBlank() && !guardando
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Crear grupo")
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cerrar") } }
    )
}

@Composable
private fun DialogEntregasTarea(
    entregas: List<EstudianteTareaArchivosGroupDto>,
    onDismiss: () -> Unit
) {
    val visorArchivos = koinInject<VisorArchivos>()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Entregas de tarea") },
        text = {
            if (entregas.isEmpty() || entregas.all { it.archivos.isEmpty() }) {
                Text("Sin entregas registradas", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 400.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    entregas.filter { it.archivos.isNotEmpty() }.forEach { est ->
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(est.estudianteNombre, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                est.archivos.forEach { archivo ->
                                    TextButton(
                                        onClick = {
                                            visorArchivos.abrirUrl(archivo.urlArchivo)
                                        },
                                        contentPadding = PaddingValues(0.dp),
                                        modifier = Modifier.height(24.dp)
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.InsertDriveFile, null, modifier = Modifier.size(12.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(archivo.nombreArchivo, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cerrar") } }
    )
}

// ─── Publicación (borrador / publicado) ──────────────────────────────────────

/** Lo que está en borrador solo lo ve su autor. */
@Composable
private fun ChipBorrador() {
    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = MaterialTheme.shapes.extraSmall) {
        Text(
            "Borrador",
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun BotonPublicacion(publicado: Boolean, enabled: Boolean, onClick: () -> Unit) {
    IconButton(onClick = onClick, enabled = enabled, modifier = Modifier.size(28.dp)) {
        Icon(
            if (publicado) Icons.Default.Visibility else Icons.Default.VisibilityOff,
            contentDescription = if (publicado) "Pasar a borrador" else "Publicar",
            modifier = Modifier.size(16.dp),
            tint = if (publicado) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

// ─── Nueva evaluación (Profesor) ─────────────────────────────────────────────

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DialogNuevaEvaluacion(
    dialog: EvaluacionDialogState,
    guardando: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onCrear: (titulo: String, tipo: String, pesoPorcentaje: Int?, fecha: String, esGrupal: Boolean, tareaId: Int?) -> Unit
) {
    var titulo by remember { mutableStateOf("") }
    var tipo by remember { mutableStateOf(TipoEvaluacion.TODOS.first()) }
    var peso by remember { mutableStateOf("") }
    var fecha by remember { mutableStateOf(DateFormatters.hoy()) }
    var esGrupal by remember { mutableStateOf(false) }
    var tareaId by remember { mutableStateOf<Int?>(null) }
    val cupo = dialog.cupoRestante?.let { (it * 100).roundToInt() }

    AlertDialog(
        onDismissRequest = { if (!guardando) onDismiss() },
        title = { Text("Nueva evaluación — Semana ${dialog.semana.numeroSemana}") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = titulo, onValueChange = { titulo = it }, label = { Text("Título") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TipoEvaluacion.TODOS.forEach { t ->
                        FilterChip(selected = tipo == t, onClick = { tipo = t }, label = { Text(TipoEvaluacion.etiqueta(t)) })
                    }
                }
                OutlinedTextField(
                    value = peso,
                    onValueChange = { v -> if (v.length <= 3 && v.all { it.isDigit() }) peso = v },
                    label = { Text("Peso (%)") },
                    supportingText = { Text(cupo?.let { "Disponible en el curso: $it %" } ?: "Consultando cupo disponible…") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(value = fecha, onValueChange = { fecha = it }, label = { Text("Fecha (AAAA-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                if (dialog.semana.tareas.isNotEmpty()) {
                    Text("Vincular a una tarea (opcional)", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = tareaId == null, onClick = { tareaId = null }, label = { Text("Ninguna") })
                        dialog.semana.tareas.forEach { t ->
                            FilterChip(selected = tareaId == t.id, onClick = { tareaId = t.id; esGrupal = t.esGrupal }, label = { Text(t.titulo) })
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Grupal", modifier = Modifier.weight(1f))
                    Switch(checked = esGrupal, onCheckedChange = { esGrupal = it })
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(onClick = { onCrear(titulo, tipo, peso.toIntOrNull(), fecha.trim(), esGrupal, tareaId) }, enabled = !guardando) {
                if (guardando) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp) else Text("Crear")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !guardando) { Text("Cancelar") } }
    )
}
