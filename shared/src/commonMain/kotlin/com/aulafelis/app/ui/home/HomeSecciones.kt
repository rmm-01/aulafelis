package com.aulafelis.app.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aulafelis.app.domain.model.Rol
import com.aulafelis.app.ui.common.BarraStat
import com.aulafelis.app.ui.common.StatMiniCard
import com.aulafelis.app.ui.common.TarjetaStats
import com.aulafelis.app.ui.theme.EstadoAsistencia
import com.aulafelis.app.core.util.DateFormatters

// Ninguna sección aplica padding horizontal: lo pone el LazyColumn de HomeScreen
// vía contentPadding. Así siguen siendo reubicables sin arrastrar márgenes ajenos.

// ─── Encabezado común de sección ─────────────────────────────────────────────

@Composable
private fun EncabezadoSeccion(
    icono: ImageVector,
    titulo: String,
    cargando: Boolean = false,
    onVerDetalle: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            icono,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.width(6.dp))
        Text(
            titulo,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f)
        )
        if (cargando) {
            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
            Spacer(Modifier.width(8.dp))
        }
        if (onVerDetalle != null) {
            TextButton(onClick = onVerDetalle, contentPadding = PaddingValues(4.dp)) {
                Text("Ver detalle →", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

/** Card gris de una línea — el estado "no hay nada que mostrar" de las secciones. */
@Composable
private fun AvisoSutil(texto: String, accion: String? = null, onAccion: (() -> Unit)? = null) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = MaterialTheme.shapes.medium
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                texto,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (accion != null && onAccion != null) {
                TextButton(onClick = onAccion) { Text(accion) }
            }
        }
    }
}

// ─── Error de permisos ───────────────────────────────────────────────────────

@Composable
internal fun ErrorPermisos(mensaje: String, onReintentar: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.CloudOff,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onErrorContainer
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    mensaje,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
            Spacer(Modifier.height(8.dp))
            TextButton(
                onClick = onReintentar,
                modifier = Modifier.align(Alignment.End)
            ) {
                Text("Reintentar")
            }
        }
    }
}

// ─── Accesos rápidos ─────────────────────────────────────────────────────────

/**
 * Agrupa preservando el orden de aparición: los ítems sin `seccion` (compartidos,
 * o roles cortos que no la usan) quedan en un grupo `null` sin encabezado.
 */
internal fun List<MenuItem>.agrupadosPorSeccion(): List<Pair<String?, List<MenuItem>>> =
    groupBy { it.seccion }.map { it.key to it.value }

@Composable
internal fun SeccionMenuGrupo(seccion: String?, items: List<MenuItem>, onNavigate: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (seccion != null) {
            Text(
                seccion,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        MenuGrid(items = items, onNavigate = onNavigate)
    }
}

@Composable
internal fun MenuGrid(items: List<MenuItem>, onNavigate: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items.chunked(3).forEach { fila ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                fila.forEach { item ->
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clickable { onNavigate(item.ruta) },
                        elevation = CardDefaults.cardElevation(
                            defaultElevation = 3.dp,
                            pressedElevation = 6.dp
                        ),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(10.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .shadow(2.dp, MaterialTheme.shapes.medium)
                                        .background(
                                            Brush.linearGradient(
                                                colors = listOf(
                                                    MaterialTheme.colorScheme.primaryContainer,
                                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                                )
                                            ),
                                            MaterialTheme.shapes.medium
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        item.icono.vector,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                                if (item.noLeidas > 0) {
                                    Badge(
                                        modifier = Modifier.align(Alignment.TopEnd),
                                        containerColor = MaterialTheme.colorScheme.error
                                    ) {
                                        Text(
                                            if (item.noLeidas > 99) "99+" else "${item.noLeidas}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                item.titulo,
                                style = MaterialTheme.typography.labelSmall,
                                textAlign = TextAlign.Center,
                                fontWeight = FontWeight.Medium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                repeat(3 - fila.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

// ─── Asistencia de hoy (Director / Administrativos) ──────────────────────────

@Composable
internal fun SeccionAsistenciaHoy(
    dashboard: DashboardState,
    onVerDetalle: () -> Unit,
    onRecargar: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        EncabezadoSeccion(
            icono = Icons.Default.Person,
            titulo = "Asistencia de Hoy",
            cargando = dashboard.cargando,
            onVerDetalle = onVerDetalle
        )

        dashboard.statsEstudiantes?.let { est ->
            val soloEntrada = est.conEntrada - est.asistenciasCompletas
            TarjetaStats(
                titulo = "ESTUDIANTES",
                destacado = est.conEntrada,
                total = est.totalEstudiantes,
                sufijo = "presentes",
                barras = listOf(
                    BarraStat("Completas", est.asistenciasCompletas, EstadoAsistencia.presente),
                    BarraStat("Solo entrada", soloEntrada, EstadoAsistencia.tardanza),
                    BarraStat("Faltas", est.faltas, EstadoAsistencia.falta),
                )
            )
        }

        dashboard.statsProfesores?.let { prof ->
            TarjetaStats(
                titulo = "PROFESORES",
                destacado = prof.asistio + prof.tardanza,
                total = prof.total,
                sufijo = "presentes",
                barras = listOf(
                    BarraStat("Asistió", prof.asistio, EstadoAsistencia.presente),
                    BarraStat("Tardanza", prof.tardanza, EstadoAsistencia.tardanza),
                    BarraStat("Falta", prof.falta, EstadoAsistencia.falta),
                )
            )
        }

        if (!dashboard.cargando && dashboard.statsEstudiantes == null && dashboard.statsProfesores == null) {
            AvisoSutil("No se pudo cargar", accion = "Reintentar", onAccion = onRecargar)
        }
    }
}

// ─── Estadísticas del profesor ───────────────────────────────────────────────

@Composable
internal fun SeccionProfesorStats(state: ProfesorDashboardState) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        EncabezadoSeccion(
            icono = Icons.Default.School,
            titulo = "Mis Estadísticas",
            cargando = state.cargando
        )
        state.estadisticas?.let { stats ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatMiniCard("Estudiantes", "${stats.estudiantesActivos}", Modifier.weight(1f))
                StatMiniCard("Salones", "${stats.totalSalones}", Modifier.weight(1f))
                StatMiniCard("Tutor de", "${stats.salonesComoTutor}", Modifier.weight(1f))
            }
        }
    }
}

// ─── Asistencia personal (Estudiante / Apoderado) ────────────────────────────

@Composable
internal fun SeccionMiAsistencia(
    state: MiAsistenciaState,
    rol: String,
    onVerDetalle: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        EncabezadoSeccion(
            icono = Icons.Default.CheckCircle,
            titulo = if (rol == Rol.APODERADO && state.nombreHijo != null)
                "Asistencia de ${state.nombreHijo}"
            else "Mi Asistencia del Mes",
            cargando = state.cargando,
            onVerDetalle = onVerDetalle
        )

        state.resumen?.let { resumen ->
            TarjetaStats(
                titulo = "RESUMEN MENSUAL",
                destacado = resumen.diasAsistidos,
                total = resumen.totalDias,
                sufijo = "días asistidos",
                // El backend ya entrega el porcentaje; no es diasAsistidos/totalDias.
                porcentaje = resumen.porcentajeAsistencia.toFloat(),
                barras = listOf(
                    BarraStat("Asistencias", resumen.diasAsistidos, EstadoAsistencia.presente),
                    BarraStat("Tardanzas", resumen.tardanzas, EstadoAsistencia.tardanza),
                    BarraStat("Faltas", resumen.faltas, EstadoAsistencia.falta),
                )
            )
        }

        if (!state.cargando && state.resumen == null) {
            AvisoSutil("Sin datos de asistencia para este mes")
        }
    }
}

// ─── Horario de hoy (Profesor) ───────────────────────────────────────────────

@Composable
internal fun SeccionHorarioHoy(state: HorarioHoyState) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            "Mi horario hoy",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        if (state.cargando) {
            CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
        } else if (state.clases.isEmpty()) {
            AvisoSutil("Sin clases programadas para hoy")
        } else {
            state.clases.forEach { clase ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    elevation = CardDefaults.cardElevation(1.dp),
                    shape = MaterialTheme.shapes.small
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column {
                            Text(clase.horaInicio, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            Text(clase.horaFin, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(32.dp)
                                .background(MaterialTheme.colorScheme.primary, MaterialTheme.shapes.extraSmall)
                        )
                        Column(Modifier.weight(1f)) {
                            Text(clase.cursoNombre, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text(clase.salonDescripcion, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

// ─── Próximos eventos ────────────────────────────────────────────────────────

@Composable
internal fun SeccionEventos(state: EventosState) {
    val hoy = DateFormatters.hoyLocal().toString()
    val proximos = state.eventos
        .filter { (it.fechaFin ?: it.fechaInicio).take(10) >= hoy }
        .sortedBy { it.fechaInicio }
        .take(3)

    if (proximos.isEmpty()) return

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            "Próximos eventos",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        proximos.forEach { evento ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(1.dp),
                shape = MaterialTheme.shapes.small
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        Icons.Default.Event,
                        null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Column(Modifier.weight(1f)) {
                        Text(evento.titulo, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        val fechaDisplay = evento.fechaInicio.take(10) +
                            (evento.hora?.let { " · $it" } ?: "")
                        Text(fechaDisplay, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        evento.ubicacion?.let {
                            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

// ─── Pendientes (Profesor: por calificar · Estudiante: por entregar) ───────────

@Composable
internal fun SeccionPendientes(
    state: PendientesInicioState,
    esProfesor: Boolean,
    onAbrir: (PendienteInicio) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            if (esProfesor) "Por calificar" else "Mis pendientes",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        when {
            state.cargando -> CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
            state.items.isEmpty() -> AvisoSutil(
                if (esProfesor) "Todas tus evaluaciones están al día" else "No tienes tareas pendientes"
            )
            else -> state.items.take(MAX_PENDIENTES_INICIO).forEach { item ->
                Card(
                    onClick = { onAbrir(item) },
                    modifier = Modifier.fillMaxWidth(),
                    elevation = CardDefaults.cardElevation(1.dp),
                    shape = MaterialTheme.shapes.small
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(36.dp)
                                .background(
                                    if (item.urgente) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                    MaterialTheme.shapes.extraSmall
                                )
                        )
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    item.titulo,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (item.esNueva) {
                                    Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = MaterialTheme.shapes.extraSmall) {
                                        Text(
                                            "Nueva",
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                            }
                            Text(item.cursoNombre, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                item.detalle,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (item.urgente) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
        if (state.items.size > MAX_PENDIENTES_INICIO) {
            AvisoSutil("y ${state.items.size - MAX_PENDIENTES_INICIO} más")
        }
    }
}

private const val MAX_PENDIENTES_INICIO = 5
