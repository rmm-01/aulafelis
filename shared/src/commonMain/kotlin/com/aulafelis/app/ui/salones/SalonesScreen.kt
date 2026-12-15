package com.aulafelis.app.ui.salones

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import com.aulafelis.app.ui.common.animateItemEntry
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PersonOff
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.*
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import com.aulafelis.app.data.network.dto.salones.EstudianteDisponibleDto
import com.aulafelis.app.data.network.dto.salones.SalonEstudianteListDto
import com.aulafelis.app.ui.common.AulaFelisSnackbarHost
import com.aulafelis.app.ui.common.EmptyState
import com.aulafelis.app.ui.common.ObservarError
import com.aulafelis.app.ui.common.ObservarMensajeExito
import com.aulafelis.app.ui.common.ShimmerCardList
import com.aulafelis.app.ui.common.anclaInformativa
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import com.aulafelis.app.ui.theme.AulaFelisStatusGreen
import org.koin.compose.viewmodel.koinViewModel
import com.aulafelis.app.data.network.dto.salones.GradoConSeccionesDto
import com.aulafelis.app.data.network.dto.salones.SalonListDto
import com.aulafelis.app.core.util.DateFormatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SalonesScreen(
    onBack: () -> Unit,
    viewModel: SalonesViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var initialLoadDone by remember { mutableStateOf(false) }
    if (!uiState.isLoading) initialLoadDone = true
    val puedeEditar = viewModel.puedeEditar
    var busquedaInput by remember { mutableStateOf("") }
    var busqueda by remember { mutableStateOf("") }
    var showCrear by remember { mutableStateOf(false) }
    var salonEditar by remember { mutableStateOf<SalonListDto?>(null) }
    var salonEliminar by remember { mutableStateOf<SalonListDto?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(busquedaInput) {
        delay(300)
        busqueda = busquedaInput
    }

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

    ObservarMensajeExito(uiState.mensajeExito, snackbarHostState) { viewModel.limpiarMensajeExito() }
    ObservarError(uiState.errorGuardado, snackbarHostState) { viewModel.limpiarErrorGuardado() }

    val salonEstudiantes = uiState.salonSeleccionadoId?.let { id ->
        uiState.salones.firstOrNull { it.salonId == id }
    }

    val salonesFiltrados = remember(uiState.salones, busqueda) {
        if (busqueda.isBlank()) uiState.salones
        else uiState.salones.filter {
            it.nombreSalon.contains(busqueda, ignoreCase = true) ||
            it.grado.contains(busqueda, ignoreCase = true) ||
            it.seccion.contains(busqueda, ignoreCase = true)
        }
    }

    Scaffold(
        snackbarHost = { AulaFelisSnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Salones") },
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
        },
        floatingActionButton = {
            if (puedeEditar) {
                FloatingActionButton(onClick = { showCrear = true }) {
                    Icon(Icons.Default.Add, contentDescription = "Nuevo salón")
                }
            }
        }
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = uiState.isLoading && initialLoadDone,
            onRefresh = { viewModel.cargar() },
            modifier = Modifier.fillMaxSize().padding(padding)
        ) {
            when {
                uiState.isLoading && !initialLoadDone -> ShimmerCardList(
                    count = 5,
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

                else -> if (viewModel.esEstudiante) {
                    VistaEstudiante(uiState.salonesEstudiante)
                } else {
                    Column(Modifier.fillMaxSize()) {
                    // Buscador
                    OutlinedTextField(
                        value = busquedaInput,
                        onValueChange = { busquedaInput = it },
                        placeholder = { Text("Buscar salón, grado, sección...") },
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        singleLine = true
                    )

                    // Stats rápidas
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val total = uiState.salones.size
                        val activos = uiState.salones.count { it.estado }
                        StatChip("Total", total.toString())
                        StatChip("Activos", activos.toString(), activos > 0)
                        StatChip("Inactivos", (total - activos).toString())
                    }

                    Spacer(Modifier.height(4.dp))

                    if (uiState.errorGuardado != null) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Text(
                                uiState.errorGuardado!!,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(12.dp),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }

                    LazyColumn(
                        contentPadding = PaddingValues(12.dp, 8.dp, 12.dp, 88.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(salonesFiltrados, key = { _, salon -> salon.salonId }) { index, salon ->
                            Column(Modifier.animateItemEntry(index).animateItem()) {
                                FilaSalon(
                                    salon = salon,
                                    puedeEditar = puedeEditar,
                                    onEstudiantes = { viewModel.cargarEstudiantesSalon(salon.salonId) },
                                    onEditar = { salonEditar = salon },
                                    onEliminar = { salonEliminar = salon }
                                )
                            }
                        }
                        if (salonesFiltrados.isEmpty()) {
                            item {
                                EmptyState(icon = Icons.Default.MeetingRoom, mensaje = "No se encontraron salones")
                            }
                        }
                    }
                }
                }
        }
        }
    }

    // Bottom sheet gestión estudiantes
    if (salonEstudiantes != null) {
        EstudiantesSalonSheet(
            salonNombre = salonEstudiantes.nombreSalon,
            estudiantes = uiState.estudiantesSalon,
            disponibles = uiState.estudiantesDisponibles,
            cargando = uiState.cargandoEstudiantes,
            guardando = uiState.guardando,
            salones = uiState.salones,
            salonActualId = salonEstudiantes.salonId,
            advertencias = uiState.advertenciasConfirmacion,
            onBuscar = { viewModel.buscarEstudiantesSinSalon(it) },
            onAgregar = { viewModel.agregarEstudiante(it) },
            onTransferir = { estId, salonDestinoId, confirmar -> viewModel.transferirEstudiante(estId, salonDestinoId, confirmar) },
            onRetirar = { estId, motivo, confirmar -> viewModel.retirarEstudiante(estId, motivo, confirmar) },
            onLimpiarAdvertencias = { viewModel.limpiarAdvertencias() },
            onDismiss = { viewModel.cerrarEstudiantes() }
        )
    }

    // Diálogo crear
    if (showCrear) {
        DialogSalon(
            titulo = "Nuevo salón",
            grados = uiState.grados,
            guardando = uiState.guardando,
            onDismiss = { showCrear = false; viewModel.limpiarErrorGuardado() },
            onGuardar = { gradoId, seccionId, anio ->
                viewModel.crear(gradoId, seccionId, anio) { showCrear = false }
            }
        )
    }

    // Diálogo editar
    salonEditar?.let { salon ->
        DialogSalon(
            titulo = "Editar salón",
            grados = uiState.grados,
            gradoIdInicial = salon.gradoId,
            seccionIdInicial = salon.seccionId,
            anioInicial = salon.anio,
            guardando = uiState.guardando,
            onDismiss = { salonEditar = null; viewModel.limpiarErrorGuardado() },
            onGuardar = { gradoId, seccionId, anio ->
                viewModel.actualizar(salon.salonId, gradoId, seccionId, anio) { salonEditar = null }
            }
        )
    }

    // Confirmación eliminar
    salonEliminar?.let { salon ->
        AlertDialog(
            onDismissRequest = { salonEliminar = null },
            title = { Text("Eliminar salón") },
            text = { Text("¿Eliminar \"${salon.nombreSalon}\"? Esta acción no se puede deshacer.") },
            confirmButton = {
                Button(
                    onClick = { viewModel.eliminar(salon.salonId); salonEliminar = null },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(onClick = { salonEliminar = null }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun FilaSalon(
    salon: SalonListDto,
    puedeEditar: Boolean,
    onEstudiantes: () -> Unit,
    onEditar: () -> Unit,
    onEliminar: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Indicador de estado (●)
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .background(
                        color = if (salon.estado) AulaFelisStatusGreen
                                else MaterialTheme.colorScheme.error,
                        shape = CircleShape
                    )
            )
            Spacer(Modifier.width(10.dp))

            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    salon.nombreSalon,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "${salon.grado} · Sección ${salon.seccion} · ${salon.anio}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "${salon.totalEstudiantes} alumnos",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    salon.tutorNombre?.let {
                        Text(
                            "Tutor: $it",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (puedeEditar) {
                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Opciones")
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Estudiantes") },
                            leadingIcon = { Icon(Icons.Default.People, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            onClick = { menuExpanded = false; onEstudiantes() }
                        )
                        DropdownMenuItem(
                            text = { Text("Editar") },
                            leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            onClick = { menuExpanded = false; onEditar() }
                        )
                        DropdownMenuItem(
                            text = { Text("Eliminar", color = MaterialTheme.colorScheme.error) },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            onClick = { menuExpanded = false; onEliminar() }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DialogSalon(
    titulo: String,
    grados: List<GradoConSeccionesDto>,
    gradoIdInicial: Int = 0,
    seccionIdInicial: Int = 0,
    anioInicial: Int = DateFormatters.hoyLocal().year,
    guardando: Boolean,
    onDismiss: () -> Unit,
    onGuardar: (gradoId: Int, seccionId: Int, anio: Int) -> Unit
) {
    var gradoSeleccionado by remember {
        mutableStateOf(grados.firstOrNull { it.id == gradoIdInicial })
    }
    var seccionSeleccionada by remember {
        mutableStateOf(
            grados.firstOrNull { it.id == gradoIdInicial }
                ?.secciones?.firstOrNull { it.id == seccionIdInicial }
        )
    }
    var anio by remember { mutableStateOf(anioInicial.toString()) }

    var gradoExpanded by remember { mutableStateOf(false) }
    var seccionExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(titulo) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {

                // Dropdown Grado
                ExposedDropdownMenuBox(
                    expanded = gradoExpanded,
                    onExpandedChange = { gradoExpanded = it }
                ) {
                    OutlinedTextField(
                        value = gradoSeleccionado?.nombre ?: "Seleccionar grado",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Grado") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = gradoExpanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = gradoExpanded,
                        onDismissRequest = { gradoExpanded = false }
                    ) {
                        grados.forEach { grado ->
                            DropdownMenuItem(
                                text = { Text(grado.nombre) },
                                onClick = {
                                    gradoSeleccionado = grado
                                    seccionSeleccionada = null
                                    gradoExpanded = false
                                }
                            )
                        }
                    }
                }

                // Dropdown Sección (filtrado por grado)
                val secciones = gradoSeleccionado?.secciones ?: emptyList()
                ExposedDropdownMenuBox(
                    expanded = seccionExpanded,
                    onExpandedChange = { if (secciones.isNotEmpty()) seccionExpanded = it }
                ) {
                    OutlinedTextField(
                        value = seccionSeleccionada?.nombre ?: "Seleccionar sección",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Sección") },
                        enabled = secciones.isNotEmpty(),
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = seccionExpanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = seccionExpanded,
                        onDismissRequest = { seccionExpanded = false }
                    ) {
                        secciones.forEach { seccion ->
                            DropdownMenuItem(
                                text = { Text(seccion.nombre) },
                                onClick = {
                                    seccionSeleccionada = seccion
                                    seccionExpanded = false
                                }
                            )
                        }
                    }
                }

                // Año
                OutlinedTextField(
                    value = anio,
                    onValueChange = { v -> if (v.length <= 4 && v.all { it.isDigit() }) anio = v },
                    label = { Text("Año") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val g = gradoSeleccionado ?: return@Button
                    val s = seccionSeleccionada ?: return@Button
                    val a = anio.toIntOrNull() ?: return@Button
                    onGuardar(g.id, s.id, a)
                },
                enabled = !guardando && gradoSeleccionado != null && seccionSeleccionada != null && anio.length == 4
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
private fun StatChip(label: String, valor: String, destacado: Boolean = false) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (destacado)
                MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                valor,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (destacado) MaterialTheme.colorScheme.onPrimaryContainer
                        else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = if (destacado) MaterialTheme.colorScheme.onPrimaryContainer
                        else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun VistaEstudiante(salones: List<EstudianteSalonItem>) {
    if (salones.isEmpty()) {
        EmptyState(icon = Icons.Default.MeetingRoom, mensaje = "No tienes salones asignados")
        return
    }

    LazyColumn(
        contentPadding = PaddingValues(12.dp, 8.dp, 12.dp, 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(salones, key = { it.salonId }) { salon ->
            Card(
                modifier = Modifier.animateItem().fillMaxWidth(),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        salon.salonDescripcion,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "${salon.cursos.size} curso${if (salon.cursos.size != 1) "s" else ""}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    salon.cursos.forEach { curso ->
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(curso.cursoNombre, style = MaterialTheme.typography.bodyMedium)
                            curso.profesorNombre?.let {
                                Text(
                                    it,
                                    style = MaterialTheme.typography.bodySmall,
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EstudiantesSalonSheet(
    salonNombre: String,
    estudiantes: List<SalonEstudianteListDto>,
    disponibles: List<EstudianteDisponibleDto>,
    cargando: Boolean,
    guardando: Boolean,
    salones: List<SalonListDto>,
    salonActualId: Int,
    advertencias: List<String>,
    onBuscar: (String) -> Unit,
    onAgregar: (Int) -> Unit,
    onTransferir: (estudianteId: Int, salonDestinoId: Int, confirmar: Boolean) -> Unit,
    onRetirar: (estudianteId: Int, motivo: String, confirmar: Boolean) -> Unit,
    onLimpiarAdvertencias: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var busquedaInput by remember { mutableStateOf("") }
    var tabIndex by remember { mutableIntStateOf(0) }
    var estudianteAccion by remember { mutableStateOf<SalonEstudianteListDto?>(null) }
    var accionTipo by remember { mutableStateOf("") }
    var salonDestinoId by remember { mutableIntStateOf(0) }
    var motivoRetiro by remember { mutableStateOf("") }

    LaunchedEffect(busquedaInput) {
        delay(300)
        if (busquedaInput.length >= 2) onBuscar(busquedaInput)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .heightIn(min = 400.dp)
        ) {
            Text(
                "Estudiantes — $salonNombre",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            PrimaryTabRow(selectedTabIndex = tabIndex) {
                Tab(selected = tabIndex == 0, onClick = { tabIndex = 0 }, text = { Text("Matriculados (${estudiantes.size})") })
                Tab(selected = tabIndex == 1, onClick = { tabIndex = 1 }, text = { Text("Agregar") })
            }

            Spacer(Modifier.height(8.dp))

            when (tabIndex) {
                0 -> {
                    if (cargando) {
                        Box(Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    } else if (estudiantes.isEmpty()) {
                        EmptyState(icon = Icons.Default.PersonOff, mensaje = "Sin estudiantes matriculados")
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.heightIn(max = 400.dp)
                        ) {
                            items(estudiantes, key = { it.estudianteId }) { est ->
                                var menuExp by remember { mutableStateOf(false) }
                                Card(Modifier.fillMaxWidth()) {
                                    Row(
                                        Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text(est.nombreCompleto, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Text("DNI: ${est.dni}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                BadgeEstadoMatricula(est.estadoMatricula)
                                            }
                                        }
                                        Box {
                                            IconButton(onClick = { menuExp = true }) {
                                                Icon(Icons.Default.MoreVert, contentDescription = "Acciones")
                                            }
                                            DropdownMenu(expanded = menuExp, onDismissRequest = { menuExp = false }) {
                                                DropdownMenuItem(
                                                    text = { Text("Transferir") },
                                                    leadingIcon = { Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                                    onClick = {
                                                        menuExp = false
                                                        estudianteAccion = est
                                                        accionTipo = "transferir"
                                                    }
                                                )
                                                DropdownMenuItem(
                                                    text = { Text("Retirar", color = MaterialTheme.colorScheme.error) },
                                                    leadingIcon = { Icon(Icons.Default.PersonRemove, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp)) },
                                                    onClick = {
                                                        menuExp = false
                                                        estudianteAccion = est
                                                        accionTipo = "retirar"
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    OutlinedTextField(
                        value = busquedaInput,
                        onValueChange = { busquedaInput = it },
                        placeholder = { Text("Buscar por nombre o DNI...") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Spacer(Modifier.height(8.dp))
                    if (disponibles.isEmpty() && busquedaInput.length >= 2) {
                        Text(
                            "No se encontraron estudiantes sin salón",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 16.dp)
                        )
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.heightIn(max = 350.dp)
                        ) {
                            items(disponibles, key = { it.estudianteId }) { est ->
                                Card(Modifier.fillMaxWidth()) {
                                    Row(
                                        Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text(est.nombreCompleto, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                            Text("DNI: ${est.dni}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        FilledTonalButton(
                                            onClick = { onAgregar(est.estudianteId) },
                                            enabled = !guardando,
                                            contentPadding = PaddingValues(horizontal = 12.dp)
                                        ) {
                                            if (guardando) {
                                                CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp)
                                            } else {
                                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Agregar")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }

    if (estudianteAccion != null && accionTipo == "transferir") {
        val salonesDestino = salones.filter { it.salonId != salonActualId && it.estado }
        AlertDialog(
            onDismissRequest = { estudianteAccion = null; accionTipo = ""; onLimpiarAdvertencias() },
            title = { Text("Transferir estudiante") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Transferir a ${estudianteAccion!!.nombreCompleto} a otro salón.")
                    if (advertencias.isNotEmpty()) {
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                            Column(Modifier.padding(12.dp)) {
                                Text("Advertencias:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                                advertencias.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                            }
                        }
                    }
                    var salonExpanded by remember { mutableStateOf(false) }
                    val salonDest = salonesDestino.firstOrNull { it.salonId == salonDestinoId }
                    ExposedDropdownMenuBox(expanded = salonExpanded, onExpandedChange = { salonExpanded = it }) {
                        OutlinedTextField(
                            value = salonDest?.nombreSalon ?: "Seleccionar salón destino",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Salón destino") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = salonExpanded) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(expanded = salonExpanded, onDismissRequest = { salonExpanded = false }) {
                            salonesDestino.forEach { s ->
                                DropdownMenuItem(
                                    text = { Text(s.nombreSalon) },
                                    onClick = { salonDestinoId = s.salonId; salonExpanded = false }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val confirmar = advertencias.isNotEmpty()
                        onTransferir(estudianteAccion!!.estudianteId, salonDestinoId, confirmar)
                        if (confirmar) { estudianteAccion = null; accionTipo = "" }
                    },
                    enabled = !guardando && salonDestinoId > 0
                ) {
                    if (guardando) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                    else Text(if (advertencias.isNotEmpty()) "Confirmar transferencia" else "Transferir")
                }
            },
            dismissButton = {
                TextButton(onClick = { estudianteAccion = null; accionTipo = ""; onLimpiarAdvertencias() }) { Text("Cancelar") }
            }
        )
    }

    if (estudianteAccion != null && accionTipo == "retirar") {
        AlertDialog(
            onDismissRequest = { estudianteAccion = null; accionTipo = ""; onLimpiarAdvertencias() },
            title = { Text("Retirar estudiante") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Retirar a ${estudianteAccion!!.nombreCompleto} de este salón.")
                    if (advertencias.isNotEmpty()) {
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                            Column(Modifier.padding(12.dp)) {
                                Text("Advertencias:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                                advertencias.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = motivoRetiro,
                        onValueChange = { motivoRetiro = it },
                        label = { Text("Motivo del retiro") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val confirmar = advertencias.isNotEmpty()
                        onRetirar(estudianteAccion!!.estudianteId, motivoRetiro, confirmar)
                        if (confirmar) { estudianteAccion = null; accionTipo = ""; motivoRetiro = "" }
                    },
                    enabled = !guardando && motivoRetiro.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    if (guardando) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                    else Text(if (advertencias.isNotEmpty()) "Confirmar retiro" else "Retirar")
                }
            },
            dismissButton = {
                TextButton(onClick = { estudianteAccion = null; accionTipo = ""; motivoRetiro = ""; onLimpiarAdvertencias() }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun BadgeEstadoMatricula(estado: String) {
    val (text, color) = when (estado) {
        "CURSANDO" -> "Cursando" to MaterialTheme.colorScheme.primary
        "CONFIRMADO" -> "Confirmado" to AulaFelisStatusGreen
        "PAGADO" -> "Pagado" to AulaFelisStatusGreen
        "PENDIENTE_PAGO" -> "Pend. pago" to MaterialTheme.colorScheme.tertiary
        "PREASIGNADO" -> "Preasignado" to MaterialTheme.colorScheme.outline
        "FINALIZADO" -> "Finalizado" to MaterialTheme.colorScheme.onSurfaceVariant
        "RETIRADO" -> "Retirado" to MaterialTheme.colorScheme.error
        "ANULADO" -> "Anulado" to MaterialTheme.colorScheme.error
        else -> estado to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Text(
        text,
        style = MaterialTheme.typography.labelSmall,
        color = color,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.anclaInformativa("salones.estado_matricula")
    )
}
