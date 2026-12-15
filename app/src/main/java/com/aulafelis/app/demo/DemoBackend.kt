package com.aulafelis.app.demo

import com.aulafelis.app.core.logging.Log
import com.aulafelis.app.core.mensajeria.CanalChat
import com.aulafelis.app.core.mensajeria.TypingEvent
import com.aulafelis.app.core.network.EstadoConexion
import com.aulafelis.app.data.network.dto.asistencia.AsistenciaDetalleDto
import com.aulafelis.app.data.network.dto.asistencia.AsistenciaDiaProfesoresDto
import com.aulafelis.app.data.network.dto.asistencia.AsistenciaProfesorDto
import com.aulafelis.app.data.network.dto.asistencia.ConteoEstadosDto
import com.aulafelis.app.data.network.dto.asistencia.ConteoEstadosMensualDto
import com.aulafelis.app.data.network.dto.asistencia.EstadisticasDiaDto
import com.aulafelis.app.data.network.dto.asistencia.EstadisticasSalonDto
import com.aulafelis.app.data.network.dto.asistencia.HijoApoderadoDto
import com.aulafelis.app.data.network.dto.asistencia.ResumenAsistenciaDto
import com.aulafelis.app.data.network.dto.auth.CapabilityAuthDto
import com.aulafelis.app.data.network.dto.auth.LoginResponseDto
import com.aulafelis.app.data.network.dto.calificaciones.CalificacionConMiNotaDto
import com.aulafelis.app.data.network.dto.calificaciones.EstudianteMisNotasDto
import com.aulafelis.app.data.network.dto.calificaciones.PeriodoCalificacionDto
import com.aulafelis.app.data.network.dto.calificaciones.PromedioPeriodoDto
import com.aulafelis.app.data.network.dto.calificaciones.PromedioSemanaDto
import com.aulafelis.app.data.network.dto.calificaciones.PromediosDto
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.configuracion.VersionMovilDto
import com.aulafelis.app.data.network.dto.contenido.CursoContenidoArchivoDto
import com.aulafelis.app.data.network.dto.contenido.CursoContenidoDetalleDto
import com.aulafelis.app.data.network.dto.contenido.CursoContenidoSemanaDto
import com.aulafelis.app.data.network.dto.contenido.CursoContenidoTareaDto
import com.aulafelis.app.data.network.dto.contenido.EstudianteTareaArchivoDto
import com.aulafelis.app.data.network.dto.horario.EstudianteHorarioItemDto
import com.aulafelis.app.data.network.dto.horario.HorarioHoyItemDto
import com.aulafelis.app.data.network.dto.horario.HorarioItemDto
import com.aulafelis.app.data.network.dto.inicio.CalificacionPendienteProfesorDto
import com.aulafelis.app.data.network.dto.inicio.PlazoCalificacionProfesorDto
import com.aulafelis.app.data.network.dto.inicio.PlazoTareaEstudianteDto
import com.aulafelis.app.data.network.dto.inicio.TareaPendienteEstudianteDto
import com.aulafelis.app.data.network.dto.mensajeria.ConversacionDetalleDto
import com.aulafelis.app.data.network.dto.mensajeria.ConversacionListDto
import com.aulafelis.app.data.network.dto.mensajeria.DestinatarioDto
import com.aulafelis.app.data.network.dto.mensajeria.DestinatariosDisponiblesDto
import com.aulafelis.app.data.network.dto.mensajeria.MensajeDto
import com.aulafelis.app.data.network.dto.mensajeria.ParticipanteDto
import com.aulafelis.app.data.network.dto.notificaciones.NotificacionActivaDto
import com.aulafelis.app.data.network.dto.profesor.ProfesorEstadisticasDto
import com.aulafelis.app.data.network.dto.roles.RolDto
import com.aulafelis.app.data.network.dto.sistema.EventoCalendarioDto
import com.aulafelis.app.data.network.serialization.AulaFelisJson
import com.aulafelis.app.domain.model.Rol
import com.aulafelis.app.ui.home.menuItemsParaRol
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.OutgoingContent
import io.ktor.http.headersOf
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import kotlin.math.roundToInt

/**
 * Backend simulado para el build de portafolio: `-PAULAFELIS_DEMO=true`.
 *
 * Responde en memoria con datos ficticios a los endpoints que usan las pantallas principales.
 * No se compila en un build normal salvo como rama inactiva (`BuildConfig.DEMO = false`).
 */
fun crearDemoEngine(): HttpClientEngine = MockEngine { peticion ->
    respond(
        content = respuestaDemo(peticion),
        status = HttpStatusCode.OK,
        headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
    )
}

/** Sin SignalR en modo demo: el hub no intenta abrir sockets contra un servidor inexistente. */
class DemoCanalChat : CanalChat {
    override val mensajes: SharedFlow<MensajeDto> = MutableSharedFlow()
    override val typing: SharedFlow<TypingEvent> = MutableSharedFlow()
    override val conectado: StateFlow<Boolean> = MutableStateFlow(true)
    override val reconectando: StateFlow<Boolean> = MutableStateFlow(false)
    override val recienReconectado: SharedFlow<Unit> = MutableSharedFlow()
    override fun conectar() = Unit
    override fun desconectar() = Unit
    override fun joinConversacion(id: Int) = Unit
    override fun leaveConversacion(id: Int) = Unit
    override fun sendTyping(id: Int) = Unit
}

/** En modo demo siempre hay conexión: MockEngine responde localmente. */
object DemoEstadoConexion : EstadoConexion {
    override val enLinea: Flow<Boolean> = flowOf(true)
}

private inline fun <reified T> ok(data: T): String =
    AulaFelisJson.encodeToString(ApiResponse(success = true, data = data))

private const val OK_UNIT = """{"success":true}"""

private data class PerfilDemo(val nombre: String, val entityId: Int)

private fun perfilDemo(rol: String, dni: String): PerfilDemo = when (rol) {
    Rol.PROFESOR -> PerfilDemo("Diego Salazar Ponce", 201)
    Rol.DIRECTOR -> PerfilDemo("Lucía Mendoza Ríos", 301)
    Rol.APODERADO -> PerfilDemo("Elena Torres Vega", 401)
    else -> {
        val rolConocido = if (rol in Rol.TODOS) rol else Rol.ESTUDIANTE
        if (rolConocido == Rol.ESTUDIANTE) PerfilDemo("Camila Torres Vega", 101)
        else PerfilDemo("Usuario Demo", 501)
    }
}

private fun cuerpoJson(peticion: HttpRequestData): JsonObject? {
    val bytes = (peticion.body as? OutgoingContent.ByteArrayContent)?.bytes() ?: return null
    return runCatching {
        AulaFelisJson.parseToJsonElement(bytes.decodeToString()).jsonObject
    }.getOrNull()
}

private fun respuestaDemo(peticion: HttpRequestData): String {
    val ruta = peticion.url.encodedPath.trim('/').lowercase()
    val metodo = peticion.method.value.uppercase()
    val parametros = peticion.url.parameters

    return when {
        metodo == "POST" && ruta == "api/auth/mobile/login" -> loginDemo(peticion)
        ruta == "api/auth/logout" -> OK_UNIT
        ruta == "api/auth/capabilities" -> ok(capacidadesDemo())
        ruta == "api/roles" -> ok(rolesDemo())
        ruta == "api/configuracion/version-movil" -> ok(
            VersionMovilDto(
                versionMinima = "1.0",
                versionActual = "1.0.0",
                forzarActualizacion = false,
                mensaje = "Estás usando la versión más reciente.",
            )
        )

        ruta == "api/sistema/notificaciones/activas" -> ok(notificacionesDemo())
        ruta == "api/sistema/eventoscalendario/activos" -> ok(eventosDemo())
        ruta == "api/conversaciones/listar" -> ok(conversacionesDemo(parametros["horarioId"]?.toIntOrNull()))
        ruta == "api/conversaciones/destinatarios" -> ok(destinatariosDemo())
        ruta == "api/conversaciones/crear" || ruta == "api/conversaciones/mensaje" -> OK_UNIT
        Regex("api/conversaciones/\\d+/leido").matches(ruta) -> OK_UNIT
        Regex("api/conversaciones/(\\d+)").matches(ruta) ->
            ok(conversacionDetalleDemo(ruta.substringAfterLast('/').toInt()))

        ruta == "api/estudiantecurso/mis-notas" -> ok(calificacionesDemo())
        ruta == "api/estudiantecurso/mis-tareas-pendientes" -> ok(tareasPendientesDemo())
        ruta == "api/estudiantecurso/mis-tareas-por-vencer" -> ok(tareasPorVencerDemo())
        ruta == "api/estudiantecurso/mis-horarios" -> ok(horariosEstudianteDemo())
        ruta == "api/horario/mi-horario-hoy" -> ok(horarioHoyDemo())
        ruta == "api/horario" -> ok(horarioGeneralDemo())
        Regex("api/estudiantecurso/horario/(\\d+)/contenido").matches(ruta) ->
            ok(contenidoDemo(ruta.split('/')[3].toInt()))
        Regex("api/estudiantecurso/tarea/(\\d+)/mis-archivos").matches(ruta) ->
            ok(emptyList<EstudianteTareaArchivoDto>())
        Regex("api/estudiantecurso/tarea/\\d+/vista").matches(ruta) -> ok(true)

        ruta == "api/consultaasistencia/estudiante/mis-asistencias" -> ok(
            resumenAsistenciaDemo(
                mes = parametros["mes"]?.toIntOrNull() ?: LocalDate.now().monthValue,
                anio = parametros["anio"]?.toIntOrNull() ?: LocalDate.now().year,
            )
        )
        ruta == "api/consultaasistencia/apoderado/hijos" -> ok(
            listOf(HijoApoderadoDto(estudianteId = 101, nombreCompleto = "Camila Torres Vega", grado = "3.º", seccion = "A"))
        )
        Regex("api/consultaasistencia/apoderado/hijo/\\d+/asistencias").matches(ruta) -> ok(
            resumenAsistenciaDemo(
                mes = parametros["mes"]?.toIntOrNull() ?: LocalDate.now().monthValue,
                anio = parametros["anio"]?.toIntOrNull() ?: LocalDate.now().year,
            )
        )
        ruta == "api/consultaasistencia/director/estadisticas" -> ok(
            EstadisticasDiaDto(
                fecha = parametros["fecha"] ?: fechaIso(),
                totalEstudiantes = 420,
                conEntrada = 392,
                asistenciasCompletas = 356,
                faltas = 18,
                porcentajeAsistencia = 93.3,
            )
        )
        ruta == "api/consultaasistencia/director/profesores-asistencia-dia" -> ok(
            AsistenciaDiaProfesoresDto(
                profesores = listOf(
                    AsistenciaProfesorDto(profesorId = 201, dni = "70000002", nombreCompleto = "Diego Salazar Ponce"),
                ),
                estadisticas = EstadisticasSalonDto(
                    total = 24,
                    asistio = 21,
                    tardanza = 2,
                    falta = 1,
                    justificado = 0,
                    pendiente = 0,
                ),
            )
        )

        ruta == "api/profesor/estadisticas" -> ok(
            ProfesorEstadisticasDto(
                totalEstudiantes = 84,
                estudiantesActivos = 84,
                estudiantesInactivos = 0,
                totalSalones = 3,
                salonesComoTutor = 1,
            )
        )
        ruta == "api/calificacion/pendientes" -> ok(
            listOf(
                CalificacionPendienteProfesorDto(
                    calificacionId = 701,
                    titulo = "Práctica calificada 2",
                    cursoNombre = "Matemática",
                    horarioId = 111,
                    cursoId = 11,
                    salonId = 201,
                    numeroSemana = 14,
                    fechaEvaluacion = fechaIso(-2),
                    totalEstudiantes = 28,
                    sinNota = 6,
                ),
                CalificacionPendienteProfesorDto(
                    calificacionId = 702,
                    titulo = "Informe de laboratorio",
                    cursoNombre = "Ciencia y Tecnología",
                    horarioId = 113,
                    cursoId = 13,
                    salonId = 203,
                    numeroSemana = 14,
                    fechaEvaluacion = fechaIso(-4),
                    totalEstudiantes = 28,
                    sinNota = 12,
                ),
            )
        )
        ruta == "api/calificacion/por-congelarse" -> ok(
            listOf(
                PlazoCalificacionProfesorDto(
                    evaluacionId = 703,
                    titulo = "Examen bimestral",
                    cursoNombre = "Matemática",
                    fechaLimiteEdicion = fechaIso(1),
                    horarioId = 111,
                    cursoId = 11,
                )
            )
        )

        else -> {
            Log.w("DemoBackend", "Endpoint no simulado: $metodo /$ruta")
            """{"success":true,"data":null}"""
        }
    }
}

private fun loginDemo(peticion: HttpRequestData): String {
    val cuerpo = cuerpoJson(peticion)
    val rolPedido = cuerpo?.get("Rol")?.jsonPrimitive?.contentOrNull
    val rol = Rol.TODOS.firstOrNull { it.equals(rolPedido, ignoreCase = true) } ?: Rol.ESTUDIANTE
    val perfil = perfilDemo(rol, cuerpo?.get("DNI")?.jsonPrimitive?.contentOrNull.orEmpty())
    val respuesta = LoginResponseDto(
        success = true,
        token = "demo-token-${perfil.entityId}",
        refreshToken = null,
        rol = rol,
        nombreCompleto = perfil.nombre,
        entityId = perfil.entityId,
        sedeId = 1,
        mensaje = "Sesión demo iniciada",
    )
    return ok(respuesta)
}

private fun capacidadesDemo(): List<CapabilityAuthDto> =
    Rol.TODOS
        .flatMap { menuItemsParaRol(it) }
        .map { CapabilityAuthDto(codigo = it.capability) }
        .distinctBy { it.codigo.uppercase() }

private fun rolesDemo(): List<RolDto> = Rol.TODOS.mapIndexed { index, rol ->
    RolDto(
        id = index + 1,
        codigo = when (rol) {
            Rol.ESTUDIANTE -> "E"
            Rol.PROFESOR -> "P"
            Rol.ASISTENTE_ADMINISTRATIVO -> "A"
            Rol.COORDINADOR_ACADEMICO -> "C"
            Rol.PROMOTOR -> "M"
            Rol.DIRECTOR -> "D"
            Rol.APODERADO -> "O"
            else -> "N"
        },
        nombre = Rol.displayName(rol),
        esStaff = rol in Rol.ADMINISTRATIVOS,
        esPasivo = rol == Rol.DIRECTOR || rol == Rol.ADMINISTRADOR,
        requiereSalon = rol == Rol.ESTUDIANTE,
        orden = index + 1,
    )
}

private fun notificacionesDemo(): List<NotificacionActivaDto> = listOf(
    NotificacionActivaDto(
        id = 1,
        titulo = "Semana de evaluaciones",
        mensaje = "Revisa el calendario de tu curso para conocer las fechas de tus próximas evaluaciones.",
        tipo = "ACADEMICO",
        prioridad = "ALTA",
        icono = "calendar",
        dismissible = true,
    ),
    NotificacionActivaDto(
        id = 2,
        titulo = "Material nuevo disponible",
        mensaje = "Se publicaron las guías de la semana 14 en tus cursos.",
        tipo = "CONTENIDO",
        prioridad = "MEDIA",
        icono = "book",
        dismissible = true,
    ),
    NotificacionActivaDto(
        id = 3,
        titulo = "Actualiza tus datos de contacto",
        mensaje = "Verifica que tu correo y teléfono estén actualizados en Secretaría.",
        tipo = "ADMINISTRATIVO",
        prioridad = "BAJA",
        icono = "info",
        dismissible = true,
    ),
)

private fun eventosDemo(): List<EventoCalendarioDto> = listOf(
    EventoCalendarioDto(
        id = 1,
        titulo = "Feria de Ciencias",
        descripcion = "Exposición de proyectos de los estudiantes de secundaria.",
        tipo = "ACADEMICO",
        icono = "science",
        fechaInicio = fechaIso(2),
        fechaFin = fechaIso(2),
        hora = "10:00",
        ubicacion = "Patio central",
    ),
    EventoCalendarioDto(
        id = 2,
        titulo = "Reunión de familias",
        descripcion = "Encuentro informativo del bimestre.",
        tipo = "COMUNIDAD",
        icono = "groups",
        fechaInicio = fechaIso(4),
        fechaFin = fechaIso(4),
        hora = "17:30",
        ubicacion = "Auditorio",
    ),
    EventoCalendarioDto(
        id = 3,
        titulo = "Día del Logro",
        descripcion = "Presentación de aprendizajes y logros del periodo.",
        tipo = "INSTITUCIONAL",
        icono = "emoji_events",
        fechaInicio = fechaIso(8),
        fechaFin = fechaIso(8),
        hora = "09:00",
        ubicacion = "Patio principal",
    ),
)

private const val FORO_ASUNTO = "Foro: Dudas sobre la lectura de la semana"

private fun conversacionesDemo(horarioId: Int?): List<ConversacionListDto> {
    val lista = listOf(
        ConversacionListDto(
            id = 1,
            asunto = "Consulta sobre el proyecto de ciencias",
            creadorDni = "70000002",
            creadorNombre = "Diego Salazar Ponce",
            fechaCreacion = fechaHoraIso(horasAtras = 26),
            ultimoMensajeFecha = fechaHoraIso(horasAtras = 2),
            ultimoMensajePreview = "Claro, revisa la rúbrica que subí al curso.",
            totalParticipantes = 2,
            mensajesNoLeidos = 1,
            esGrupal = false,
        ),
        ConversacionListDto(
            id = 2,
            asunto = FORO_ASUNTO,
            creadorDni = "70000002",
            creadorNombre = "Diego Salazar Ponce",
            fechaCreacion = fechaHoraIso(horasAtras = 30),
            ultimoMensajeFecha = fechaHoraIso(horasAtras = 5),
            ultimoMensajePreview = "¿Alguien ya revisó la guía de análisis?",
            totalParticipantes = 28,
            mensajesNoLeidos = 2,
            esGrupal = true,
        ),
        ConversacionListDto(
            id = 3,
            asunto = "Coordinación de entrega de trabajos",
            creadorDni = "70000003",
            creadorNombre = "Lucía Mendoza Ríos",
            fechaCreacion = fechaHoraIso(horasAtras = 72),
            ultimoMensajeFecha = fechaHoraIso(horasAtras = 20),
            ultimoMensajePreview = "Gracias por avisar, lo tendremos en cuenta.",
            totalParticipantes = 3,
            mensajesNoLeidos = 0,
            esGrupal = false,
        ),
    )
    return if (horarioId == null) lista else lista.filter { it.asunto.startsWith("Foro:") }
}

private fun destinatariosDemo(): DestinatariosDisponiblesDto = DestinatariosDisponiblesDto(
    profesores = listOf(
        DestinatarioDto(dni = "70000002", nombre = "Diego Salazar Ponce", detalle = "Matemática"),
        DestinatarioDto(dni = "70000004", nombre = "Rosa Huamán Díaz", detalle = "Comunicación"),
    ),
    companeros = listOf(
        DestinatarioDto(dni = "70000010", nombre = "Mateo Ríos Campos", detalle = "3.º A"),
        DestinatarioDto(dni = "70000011", nombre = "Valeria Núñez Soto", detalle = "3.º A"),
    ),
)

private fun conversacionDetalleDemo(id: Int): ConversacionDetalleDto = when (id) {
    2 -> ConversacionDetalleDto(
        id = 2,
        asunto = FORO_ASUNTO,
        creadorDni = "70000002",
        fechaCreacion = fechaHoraIso(horasAtras = 30),
        participantes = listOf(
            ParticipanteDto(dni = "70000002", nombre = "Diego Salazar Ponce", rol = Rol.PROFESOR),
            ParticipanteDto(dni = "70000001", nombre = "Camila Torres Vega", rol = Rol.ESTUDIANTE),
            ParticipanteDto(dni = "70000010", nombre = "Mateo Ríos Campos", rol = Rol.ESTUDIANTE),
        ),
        mensajes = listOf(
            MensajeDto(
                id = 21,
                remitenteDni = "70000002",
                remitenteNombre = "Diego Salazar Ponce",
                contenido = "Compartan aquí sus dudas sobre la lectura de la semana.",
                fechaEnvio = fechaHoraIso(horasAtras = 28),
            ),
            MensajeDto(
                id = 22,
                remitenteDni = "70000010",
                remitenteNombre = "Mateo Ríos Campos",
                contenido = "¿Alguien ya revisó la guía de análisis?",
                fechaEnvio = fechaHoraIso(horasAtras = 6),
            ),
            MensajeDto(
                id = 23,
                remitenteDni = "70000001",
                remitenteNombre = "Camila Torres Vega",
                contenido = "Sí, la revisé anoche. La idea principal está en el segundo párrafo.",
                fechaEnvio = fechaHoraIso(horasAtras = 5),
                esMio = true,
            ),
        ),
    )

    else -> ConversacionDetalleDto(
        id = if (id == 3) 3 else 1,
        asunto = if (id == 3) "Coordinación de entrega de trabajos" else "Consulta sobre el proyecto de ciencias",
        creadorDni = if (id == 3) "70000003" else "70000002",
        fechaCreacion = fechaHoraIso(horasAtras = 26),
        participantes = listOf(
            ParticipanteDto(dni = "70000002", nombre = "Diego Salazar Ponce", rol = Rol.PROFESOR),
            ParticipanteDto(dni = "70000001", nombre = "Camila Torres Vega", rol = Rol.ESTUDIANTE),
        ),
        mensajes = listOf(
            MensajeDto(
                id = 11,
                remitenteDni = "70000002",
                remitenteNombre = "Diego Salazar Ponce",
                contenido = "Hola Camila, ¿tienes alguna duda sobre el informe de laboratorio?",
                fechaEnvio = fechaHoraIso(horasAtras = 25),
            ),
            MensajeDto(
                id = 12,
                remitenteDni = "70000001",
                remitenteNombre = "Camila Torres Vega",
                contenido = "Sí, profesor. ¿Puedo incluir gráficos adicionales?",
                fechaEnvio = fechaHoraIso(horasAtras = 24),
                esMio = true,
            ),
            MensajeDto(
                id = 13,
                remitenteDni = "70000002",
                remitenteNombre = "Diego Salazar Ponce",
                contenido = "Claro que sí. Revisa la rúbrica que subí al curso.",
                fechaEnvio = fechaHoraIso(horasAtras = 2),
            ),
            MensajeDto(
                id = 14,
                remitenteDni = "70000001",
                remitenteNombre = "Camila Torres Vega",
                contenido = "Perfecto, muchas gracias.",
                fechaEnvio = fechaHoraIso(horasAtras = 1),
                esMio = true,
            ),
        ),
    )
}

private fun calificacionesDemo(): List<EstudianteMisNotasDto> {
    val hoy = LocalDate.now()
    val periodos = listOf(
        PeriodoCalificacionDto(id = 1, nombre = "Bimestre 1", orden = 1, semanaInicio = 1, semanaFin = 8),
        PeriodoCalificacionDto(id = 2, nombre = "Bimestre 2", orden = 2, semanaInicio = 9, semanaFin = 16),
    )
    val promedios = PromediosDto(
        porSemana = listOf(PromedioSemanaDto(11, 15.5), PromedioSemanaDto(12, 16.2), PromedioSemanaDto(13, 15.8)),
        porPeriodo = listOf(
            PromedioPeriodoDto("Bimestre 1", 15.7),
            PromedioPeriodoDto("Bimestre 2", 15.9),
        ),
        general = 15.8,
    )
    fun eval(
        id: Int,
        contenidoId: Int,
        titulo: String,
        peso: Double,
        semana: Int,
        tipo: String,
        nota: Double?,
        diasAtras: Long,
        observacion: String? = null,
    ) = CalificacionConMiNotaDto(
        id = id,
        cursoContenidoId = contenidoId,
        semanaId = semana,
        numeroSemana = semana,
        titulo = titulo,
        peso = peso,
        fechaEvaluacion = hoy.minusDays(diasAtras).toString(),
        tipo = tipo,
        nota = nota,
        observacion = observacion,
        promedioGeneral = 15.8,
    )

    return listOf(
        EstudianteMisNotasDto(
            cursoContenidoId = 1001,
            cursoNombre = "Matemática",
            salonDescripcion = "3.º A - Aula 201",
            cursoId = 11,
            periodos = periodos,
            promedios = promedios.copy(general = 15.4, porPeriodo = listOf(PromedioPeriodoDto("Bimestre 1", 15.8), PromedioPeriodoDto("Bimestre 2", 15.0))),
            evaluaciones = listOf(
                eval(1, 1001, "Práctica calificada 1", 0.20, 11, "Examen", 16.0, 38),
                eval(2, 1001, "Resolución de problemas", 0.25, 12, "Tarea", 14.5, 26, "Buen desarrollo; revisa la justificación final."),
                eval(3, 1001, "Práctica calificada 2", 0.20, 13, "Examen", 16.0, 12),
                eval(4, 1001, "Examen bimestral", 0.35, 14, "Examen", null, -3),
            ),
        ),
        EstudianteMisNotasDto(
            cursoContenidoId = 1002,
            cursoNombre = "Comunicación",
            salonDescripcion = "3.º A - Aula 202",
            cursoId = 12,
            periodos = periodos,
            promedios = promedios.copy(general = 16.2, porPeriodo = listOf(PromedioPeriodoDto("Bimestre 1", 16.5), PromedioPeriodoDto("Bimestre 2", 16.0))),
            evaluaciones = listOf(
                eval(5, 1002, "Lectura crítica", 0.25, 11, "Tarea", 17.0, 35),
                eval(6, 1002, "Ensayo argumentativo", 0.30, 12, "Tarea", 15.5, 22),
                eval(7, 1002, "Exposición oral", 0.20, 13, "Exposicion", 16.0, 9),
                eval(8, 1002, "Ensayo: literatura contemporánea", 0.25, 14, "Tarea", null, -6),
            ),
        ),
        EstudianteMisNotasDto(
            cursoContenidoId = 1003,
            cursoNombre = "Ciencia y Tecnología",
            salonDescripcion = "3.º A - Lab. 1",
            cursoId = 13,
            periodos = periodos,
            promedios = promedios.copy(general = 16.4, porPeriodo = listOf(PromedioPeriodoDto("Bimestre 1", 16.2), PromedioPeriodoDto("Bimestre 2", 16.6))),
            evaluaciones = listOf(
                eval(9, 1003, "Cuestionario de repaso", 0.20, 11, "Tarea", 17.0, 36),
                eval(10, 1003, "Examen bimestral", 0.35, 12, "Examen", 14.8, 20),
                eval(11, 1003, "Informe de laboratorio", 0.30, 14, "Tarea", null, -2),
            ),
        ),
        EstudianteMisNotasDto(
            cursoContenidoId = 1004,
            cursoNombre = "Inglés",
            salonDescripcion = "3.º A - Aula 205",
            cursoId = 14,
            periodos = periodos,
            promedios = promedios.copy(general = 16.1, porPeriodo = listOf(PromedioPeriodoDto("Bimestre 1", 16.0), PromedioPeriodoDto("Bimestre 2", 16.2))),
            evaluaciones = listOf(
                eval(12, 1004, "Listening test", 0.25, 11, "Examen", 16.0, 33),
                eval(13, 1004, "Oral presentation", 0.25, 12, "Exposicion", 15.0, 18),
                eval(14, 1004, "Reading comprehension", 0.20, 13, "Tarea", 17.5, 7),
            ),
        ),
    )
}

private fun tareasPendientesDemo(): List<TareaPendienteEstudianteDto> = listOf(
    TareaPendienteEstudianteDto(
        tareaId = 501,
        titulo = "Informe de laboratorio: ecosistemas",
        cursoNombre = "Ciencia y Tecnología",
        fechaLimite = fechaIso(2),
        horarioId = 113,
        cursoId = 13,
        esNueva = true,
    ),
    TareaPendienteEstudianteDto(
        tareaId = 502,
        titulo = "Resolución de problemas de álgebra",
        cursoNombre = "Matemática",
        fechaLimite = fechaIso(4),
        horarioId = 111,
        cursoId = 11,
        esNueva = false,
    ),
    TareaPendienteEstudianteDto(
        tareaId = 503,
        titulo = "Ensayo: literatura contemporánea",
        cursoNombre = "Comunicación",
        fechaLimite = fechaIso(6),
        horarioId = 112,
        cursoId = 12,
        esNueva = false,
    ),
)

private fun tareasPorVencerDemo(): List<PlazoTareaEstudianteDto> = listOf(
    PlazoTareaEstudianteDto(
        tareaId = 501,
        titulo = "Informe de laboratorio: ecosistemas",
        cursoNombre = "Ciencia y Tecnología",
        fechaLimite = fechaIso(2),
        horarioId = 113,
        cursoId = 13,
    ),
    PlazoTareaEstudianteDto(
        tareaId = 502,
        titulo = "Resolución de problemas de álgebra",
        cursoNombre = "Matemática",
        fechaLimite = fechaIso(4),
        horarioId = 111,
        cursoId = 11,
    ),
)

private data class ClaseDemo(
    val id: Int,
    val dia: Int,
    val horaInicio: String,
    val horaFin: String,
    val cursoNombre: String,
    val salonId: Int,
    val salonDescripcion: String,
    val profesor: String,
)

private val CLASES_DEMO = listOf(
    ClaseDemo(101, 1, "08:00", "09:30", "Matemática", 201, "Aula 201 - 3.º A", "Diego Salazar Ponce"),
    ClaseDemo(102, 1, "09:45", "11:15", "Comunicación", 202, "Aula 202 - 3.º A", "Rosa Huamán Díaz"),
    ClaseDemo(103, 1, "11:30", "13:00", "Ciencia y Tecnología", 203, "Laboratorio 1 - 3.º A", "Andrés Paredes Luna"),
    ClaseDemo(104, 1, "14:00", "15:30", "Educación Física", 301, "Cancha principal", "Luis Medina Paz"),

    ClaseDemo(111, 2, "08:00", "09:30", "Matemática", 201, "Aula 201 - 3.º A", "Diego Salazar Ponce"),
    ClaseDemo(112, 2, "09:45", "11:15", "Comunicación", 202, "Aula 202 - 3.º A", "Rosa Huamán Díaz"),
    ClaseDemo(113, 2, "11:30", "13:00", "Ciencia y Tecnología", 203, "Laboratorio 1 - 3.º A", "Andrés Paredes Luna"),
    ClaseDemo(114, 2, "14:00", "15:30", "Arte y Cultura", 204, "Taller de arte - 3.º A", "Elena Vargas Soto"),

    ClaseDemo(121, 3, "08:00", "09:30", "Inglés", 205, "Aula 205 - 3.º A", "Marina Cordero Ruiz"),
    ClaseDemo(122, 3, "09:45", "11:15", "Matemática", 201, "Aula 201 - 3.º A", "Diego Salazar Ponce"),
    ClaseDemo(123, 3, "11:30", "13:00", "Comunicación", 202, "Aula 202 - 3.º A", "Rosa Huamán Díaz"),

    ClaseDemo(131, 4, "08:00", "09:30", "Ciencia y Tecnología", 203, "Laboratorio 1 - 3.º A", "Andrés Paredes Luna"),
    ClaseDemo(132, 4, "09:45", "11:15", "Historia", 206, "Aula 206 - 3.º A", "Jorge Campos León"),
    ClaseDemo(133, 4, "11:30", "13:00", "Matemática", 201, "Aula 201 - 3.º A", "Diego Salazar Ponce"),

    ClaseDemo(141, 5, "08:00", "09:30", "Comunicación", 202, "Aula 202 - 3.º A", "Rosa Huamán Díaz"),
    ClaseDemo(142, 5, "09:45", "11:15", "Inglés", 205, "Aula 205 - 3.º A", "Marina Cordero Ruiz"),
    ClaseDemo(143, 5, "11:30", "12:15", "Tutoría", 201, "Aula 201 - 3.º A", "Diego Salazar Ponce"),
)

private fun horariosEstudianteDemo(): List<EstudianteHorarioItemDto> =
    CLASES_DEMO.map { clase ->
        EstudianteHorarioItemDto(
            id = clase.id,
            salonId = clase.salonId,
            salonDescripcion = clase.salonDescripcion,
            cursoId = when (clase.cursoNombre) {
                "Matemática" -> 11
                "Comunicación" -> 12
                "Ciencia y Tecnología" -> 13
                "Inglés" -> 14
                else -> 15
            },
            cursoNombre = clase.cursoNombre,
            profesorNombreCompleto = clase.profesor,
            diaSemana = clase.dia,
            horaInicio = clase.horaInicio,
            horaFin = clase.horaFin,
            cantidadEstudiantes = 28,
            habilitada = false,
        )
    }

private fun horarioHoyDemo(): List<HorarioHoyItemDto> {
    val dia = LocalDate.now().dayOfWeek.value.let { if (it in 1..5) it else 1 }
    return CLASES_DEMO
        .filter { it.dia == dia }
        .map {
            HorarioHoyItemDto(
                horarioId = it.id,
                horaInicio = it.horaInicio,
                horaFin = it.horaFin,
                cursoNombre = it.cursoNombre,
                salonId = it.salonId,
                salonDescripcion = it.salonDescripcion,
                profesorNombre = it.profesor,
            )
        }
}

private fun horarioGeneralDemo(): List<HorarioItemDto> =
    CLASES_DEMO.map { clase ->
        HorarioItemDto(
            id = clase.id,
            cursoId = 11,
            cursoNombre = clase.cursoNombre,
            profesorId = 201,
            profesorNombre = clase.profesor,
            salonId = clase.salonId,
            salonDescripcion = clase.salonDescripcion,
            grado = "3.º",
            seccion = "A",
            estado = true,
            cantidadEstudiantes = 28,
            diaSemana = clase.dia,
            horaInicio = clase.horaInicio,
            horaFin = clase.horaFin,
            anio = LocalDate.now().year,
        )
    }

private fun contenidoDemo(horarioId: Int): CursoContenidoDetalleDto {
    val clase = CLASES_DEMO.firstOrNull { it.id == horarioId } ?: CLASES_DEMO.first()
    val base = 1000 + horarioId
    val tarea = when (clase.cursoNombre) {
        "Ciencia y Tecnología" -> CursoContenidoTareaDto(
            id = 501,
            titulo = "Informe de laboratorio: ecosistemas",
            descripcion = "Presenta los resultados del experimento de la semana 14.",
            fechaLimite = fechaIso(2),
            esGrupal = true,
        )
        "Matemática" -> CursoContenidoTareaDto(
            id = 502,
            titulo = "Resolución de problemas de álgebra",
            descripcion = "Resuelve la ficha de ejercicios propuestos.",
            fechaLimite = fechaIso(4),
        )
        "Comunicación" -> CursoContenidoTareaDto(
            id = 503,
            titulo = "Ensayo: literatura contemporánea",
            descripcion = "Elige una obra y desarrolla tu análisis en dos páginas.",
            fechaLimite = fechaIso(6),
        )
        else -> CursoContenidoTareaDto(
            id = 650 + horarioId,
            titulo = "Actividad de la semana 14",
            descripcion = "Completa la actividad propuesta por el docente.",
            fechaLimite = fechaIso(5),
        )
    }
    return CursoContenidoDetalleDto(
        id = base,
        horarioId = horarioId,
        numeroSemanas = 4,
        estado = true,
        cursoNombre = clase.cursoNombre,
        salonDescripcion = clase.salonDescripcion,
        semanaVigente = 3,
        semanas = listOf(
            CursoContenidoSemanaDto(
                id = base * 10 + 1,
                numeroSemana = 1,
                titulo = "Diagnóstico y repaso",
                descripcion = "Repaso de conceptos clave y evaluación inicial.",
                mensajeDocente = "Revisen la guía antes de la primera clase.",
                archivos = listOf(
                    CursoContenidoArchivoDto(
                        id = base * 100 + 1,
                        nombreArchivo = "guia_semana_1.pdf",
                        urlArchivo = "https://example.com/demo/guia_semana_1.pdf",
                        tipoArchivo = "application/pdf",
                        tamanoBytes = 184320,
                        fechaReg = fechaHoraIso(horasAtras = 240),
                    )
                ),
            ),
            CursoContenidoSemanaDto(
                id = base * 10 + 2,
                numeroSemana = 2,
                titulo = "Aplicación de conceptos",
                descripcion = "Ejercicios guiados y trabajo en equipo.",
                mensajeDocente = "Suban sus avances antes del viernes.",
                archivos = listOf(
                    CursoContenidoArchivoDto(
                        id = base * 100 + 2,
                        nombreArchivo = "ficha_aplicacion.pdf",
                        urlArchivo = "https://example.com/demo/ficha_aplicacion.pdf",
                        tipoArchivo = "application/pdf",
                        tamanoBytes = 128000,
                        fechaReg = fechaHoraIso(horasAtras = 120),
                    )
                ),
            ),
            CursoContenidoSemanaDto(
                id = base * 10 + 3,
                numeroSemana = 3,
                titulo = "Trabajo colaborativo",
                descripcion = "Proyecto de aplicación y retroalimentación entre pares.",
                mensajeDocente = "Recuerden revisar la rúbrica de evaluación antes de entregar.",
                tareas = listOf(tarea),
            ),
        ),
    )
}

private fun resumenAsistenciaDemo(mes: Int, anio: Int): ResumenAsistenciaDto {
    val hoy = LocalDate.now()
    val periodo = YearMonth.of(anio, mes)
    val fin = if (periodo == YearMonth.from(hoy)) hoy else periodo.atEndOfMonth()
    val detalle = mutableListOf<AsistenciaDetalleDto>()
    var dia = periodo.atDay(1)
    var id = 1
    while (!dia.isAfter(fin)) {
        if (dia.dayOfWeek.value <= 5) {
            val codigo = when {
                dia.dayOfMonth % 9 == 0 -> "F"
                dia.dayOfMonth % 7 == 0 -> "T"
                dia.dayOfMonth % 11 == 0 -> "J"
                else -> "A"
            }
            val (estado, descripcion) = when (codigo) {
                "T" -> "TARDANZA" to "Tardanza"
                "F" -> "FALTA" to "Falta"
                "J" -> "JUSTIFICADO" to "Justificado"
                else -> "PRESENTE" to "Asistió"
            }
            detalle += AsistenciaDetalleDto(
                asistenciaId = id++,
                fecha = dia.toString(),
                horaEntrada = when (codigo) {
                    "F", "J" -> null
                    "T" -> "08:12"
                    else -> "07:55"
                },
                horaSalida = if (codigo == "F") null else "13:05",
                estado = estado,
                estadoCodigo = codigo,
                estadoDescripcion = descripcion,
                estadoIngreso = codigo,
                estadoSalida = if (codigo == "F") "" else "A",
                esJustificado = codigo == "J",
                tipoPersona = "E",
            )
        }
        dia = dia.plusDays(1)
    }
    val asistio = detalle.count { it.estadoCodigo == "A" }
    val tardanza = detalle.count { it.estadoCodigo == "T" }
    val falta = detalle.count { it.estadoCodigo == "F" }
    val justificado = detalle.count { it.estadoCodigo == "J" }
    val total = detalle.size
    val diasAsistidos = asistio + tardanza
    val porcentaje = if (total == 0) 0.0 else ((diasAsistidos * 1000.0 / total).roundToInt() / 10.0)
    return ResumenAsistenciaDto(
        totalDias = total,
        diasAsistidos = diasAsistidos,
        faltas = falta,
        tardanzas = tardanza,
        porcentajeAsistencia = porcentaje,
        detalle = detalle,
        conteoEstados = ConteoEstadosMensualDto(
            ingresos = ConteoEstadosDto(
                asistio = asistio,
                tardanza = tardanza,
                falta = falta,
                justificado = justificado,
                pendiente = 0,
            )
        ),
        graOrden = 12,
    )
}

private fun hoy(): LocalDate = LocalDate.now()

private fun fechaIso(offsetDias: Long = 0): String = hoy().plusDays(offsetDias).toString()

private fun fechaHoraIso(horasAtras: Long = 0): String =
    LocalDateTime.now().minusHours(horasAtras).withNano(0).withSecond(0).toString()
