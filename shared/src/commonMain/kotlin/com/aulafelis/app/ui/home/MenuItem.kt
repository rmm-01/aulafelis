package com.aulafelis.app.ui.home

import com.aulafelis.app.domain.model.Rol

/**
 * Los iconos del menú, como enum en vez de `ImageVector`.
 *
 * `ImageVector` vive en `compose-ui`, que es Android — y era lo único que ataba este archivo
 * (y con él `HomeViewModel`) a `:app`. El menú es una decisión de negocio: qué entradas ve cada
 * rol y qué capability las habilita. Cuál es el dibujo concreto es cosa de la plataforma, así
 * que aquí se nombra el icono y `:app` lo resuelve en `IconosMenu.kt`.
 *
 * Al añadir una constante hay que darle su vector allí; el `when` es exhaustivo, así que el
 * compilador avisa. En iOS el mismo enum se mapeará a SF Symbols.
 */
enum class IconoMenu {
    NOTIFICACIONES, CALENDARIO, AYUDA,
    CURSOS, SALONES, HORARIOS, PERIODOS, CONFIG_CALIFICACIONES,
    USUARIOS, ESTUDIANTES, PERMISOS, CAPABILITIES, VER_COMO,
    ASISTENCIAS, GAP_ASISTENCIA, CIERRE_ASISTENCIA, ASISTENCIA_ADMIN, PERMISOS_SALUD,
    EVENTOS, AVISOS,
    CALIFICACIONES, MI_ASISTENCIA, APROBACION, FORO, MENSAJERIA, RENDIMIENTO, EXPLICACIONES,
    JUSTIFICACION_ASISTENCIA_APROBAR, VIDEOCONFERENCIAS,
}

data class MenuItem(
    val titulo: String,
    val capability: String,
    val icono: IconoMenu,
    val ruta: String,
    val noLeidas: Int = 0,
    val seccion: String? = null
)

// Compartidos (todos los roles)
private val ITEM_NOTIFICACIONES = MenuItem("Notificaciones", "INTRANET", IconoMenu.NOTIFICACIONES, "notificaciones")
private val ITEM_CALENDARIO = MenuItem("Calendario", "CALENDARIO_PAGE_USE", IconoMenu.CALENDARIO, "calendario")
private val ITEM_AYUDA = MenuItem("Ayuda", "INTRANET", IconoMenu.AYUDA, "ayuda")

// Items admin/director
private val ITEMS_ADMIN = listOf(
    MenuItem("Cursos",         "CURSOS_VIEW",              IconoMenu.CURSOS,                "cursos",              seccion = "Académico"),
    MenuItem("Salones",        "SALONES_VIEW",             IconoMenu.SALONES,               "salones",             seccion = "Académico"),
    MenuItem("Horarios",       "HORARIOS_VIEW",            IconoMenu.HORARIOS,              "horario",             seccion = "Académico"),
    MenuItem("Videoconferencias", "VIDEOCONFERENCIAS_PAGE_USE",     IconoMenu.VIDEOCONFERENCIAS,     "videoconferencias",   seccion = "Académico"),
    MenuItem("Períodos",       "PERIODOS_VIEW",            IconoMenu.PERIODOS,              "periodos_academicos", seccion = "Académico"),
    MenuItem("Config. Calif.", "CALIFICACIONES_CONFIG",    IconoMenu.CONFIG_CALIFICACIONES, "config_calificaciones", seccion = "Académico"),
    MenuItem("Rendimiento",    "REPORTES_RENDIMIENTO",     IconoMenu.RENDIMIENTO,           "rendimiento_admin",  seccion = "Académico"),
    MenuItem("Usuarios",       "USUARIOS_API_MANAGE",           IconoMenu.USUARIOS,              "usuarios",            seccion = "Personas"),
    MenuItem("Estudiantes",    "USUARIOS_ESTUDIANTE_API_MANAGE",           IconoMenu.ESTUDIANTES,           "administracion",      seccion = "Personas"),
    MenuItem("Permisos",       "PERMISOS_ROL_API_MANAGE",     IconoMenu.PERMISOS,              "gestion_permisos",    seccion = "Personas"),
    MenuItem("Capabilities",   "PERMISOS_ROL_API_MANAGE",     IconoMenu.CAPABILITIES,          "vistas_permisos",     seccion = "Personas"),
    MenuItem("Ver como",       "USUARIOS_API_IMPERSONATE",           IconoMenu.VER_COMO,              "ver_como",            seccion = "Personas"),
    MenuItem("Asistencias",    "ASISTENCIA_CONSULT_ADMIN", IconoMenu.ASISTENCIAS,           "asistencia_director", seccion = "Asistencia"),
    MenuItem("Gap Asistencia", "ASISTENCIA_CONSULT_ADMIN", IconoMenu.GAP_ASISTENCIA,        "gap_asistencia",      seccion = "Asistencia"),
    MenuItem("Cierre Asist.",  "ASISTENCIA_API_CLOSE",       IconoMenu.CIERRE_ASISTENCIA,     "cierre_asistencia",   seccion = "Asistencia"),
    MenuItem("Asist. Admin",   "ASISTENCIA_ADMIN",         IconoMenu.ASISTENCIA_ADMIN,      "asistencia_admin",    seccion = "Asistencia"),
    MenuItem("Permisos Salud", "PERMISOS_SALUD",           IconoMenu.PERMISOS_SALUD,        "permisos-salud",      seccion = "Asistencia"),
    MenuItem("Justificaciones", "JUSTIFICACION_ASISTENCIA_API_APPROVE", IconoMenu.JUSTIFICACION_ASISTENCIA_APROBAR, "justificacion_asistencia_bandeja", seccion = "Asistencia"),
    MenuItem("Eventos",        "EVENTOS_CALENDARIO_API_MANAGE", IconoMenu.EVENTOS,               "eventos_calendario",  seccion = "Comunicación"),
    MenuItem("Avisos",         "NOTIFICACIONES_API_SEND",     IconoMenu.AVISOS,                "notificaciones_admin", seccion = "Comunicación"),
    MenuItem("Explicaciones",  "EXPLICACIONES_API_MANAGE",     IconoMenu.EXPLICACIONES,         "explicaciones_admin", seccion = "Comunicación"),
)

// Items profesor
private val ITEMS_PROFESOR = listOf(
    MenuItem("Mis Cursos",     "CURSOS_PROFESOR_PAGE_VIEW",          IconoMenu.CURSOS,          "cursos"),
    MenuItem("Mis Salones",    "SALONES_PROFESOR_PAGE_VIEW",         IconoMenu.SALONES,         "salones"),
    MenuItem("Mi Horario",     "HORARIOS_PROFESOR_PAGE_VIEW",        IconoMenu.HORARIOS,        "horario"),
    MenuItem("Videoconferencias", "VIDEOCONFERENCIAS_PAGE_USE",     IconoMenu.VIDEOCONFERENCIAS, "videoconferencias"),
    MenuItem("Calificaciones", "CALIFICACIONES_PROFESOR_PAGE_VIEW",  IconoMenu.CALIFICACIONES,  "calificaciones"),
    MenuItem("Mi Asistencia",  "ASISTENCIA_PROFESOR_PAGE_VIEW",      IconoMenu.MI_ASISTENCIA,   "mi_asistencia_profesor"),
    MenuItem("Asist. Curso",   "ASISTENCIA_CURSO",         IconoMenu.ASISTENCIAS,     "asistencia_curso"),
    MenuItem("Asist. Salones", "ASISTENCIA_CONSULT_PROFESOR", IconoMenu.ASISTENCIAS,     "asistencia_salones_profesor"),
    MenuItem("Mis Estudiantes","PROFESOR_ESTUDIANTES",     IconoMenu.ESTUDIANTES,     "mis_estudiantes"),
    MenuItem("Aprobación",     "APROBACION_VIEW",          IconoMenu.APROBACION,      "aprobacion"),
    MenuItem("Justificaciones","JUSTIFICACION_ASISTENCIA_API_APPROVE", IconoMenu.JUSTIFICACION_ASISTENCIA_APROBAR, "justificacion_asistencia_bandeja"),
    MenuItem("Foro",           "FORO_PROFESOR_PAGE_USE",            IconoMenu.FORO,            "foro"),
    MenuItem("Mensajería",     "MENSAJERIA_PROFESOR_PAGE_USE",      IconoMenu.MENSAJERIA,      "mensajeria"),
)

// Items estudiante
private val ITEMS_ESTUDIANTE = listOf(
    MenuItem("Mis Salones",      "SALONES_ESTUDIANTE_PAGE_VIEW",     IconoMenu.SALONES,        "salones"),
    MenuItem("Horario y Cursos", "HORARIOS_ESTUDIANTE_PAGE_VIEW",    IconoMenu.HORARIOS,       "horario"),
    MenuItem("Videoconferencias", "VIDEOCONFERENCIAS_PAGE_USE",     IconoMenu.VIDEOCONFERENCIAS, "videoconferencias"),
    MenuItem("Mis Notas",        "CALIFICACIONES_ESTUDIANTE_PAGE_VIEW",       IconoMenu.CALIFICACIONES, "calificaciones"),
    MenuItem("Mi Rendimiento",   "REPORTES_RENDIMIENTO",   IconoMenu.RENDIMIENTO,    "mi_rendimiento"),
    MenuItem("Mi Asistencia",    "ASISTENCIA_ESTUDIANTE_PAGE_VIEW",  IconoMenu.MI_ASISTENCIA,  "asistencia"),
    MenuItem("Asist. Curso",     "ASISTENCIA_CONSULT_ESTUDIANTE", IconoMenu.ASISTENCIAS, "asistencia_curso_est"),
    MenuItem("Mi Foro",          "FORO_ESTUDIANTE_PAGE_USE",        IconoMenu.FORO,           "foro"),
    MenuItem("Mensajería",       "MENSAJERIA_ESTUDIANTE_PAGE_USE",  IconoMenu.MENSAJERIA,     "mensajeria"),
)

// Items apoderado
private val ITEMS_APODERADO = listOf(
    MenuItem("Asistencia",      "ASISTENCIA_CONSULT_APODERADO", IconoMenu.MI_ASISTENCIA,  "asistencia"),
    MenuItem("Calificaciones",  "CALIFICACIONES_ESTUDIANTE_PAGE_VIEW",             IconoMenu.CALIFICACIONES, "calificaciones"),
)

// Items Asistente Administrativo — mismas entradas que el admin completo.
private val ITEMS_ASISTENTE_ADMIN = ITEMS_ADMIN

val ROLES_DIRECTOR = Rol.ROLES_DIRECTOR

fun menuItemsParaRol(rol: String): List<MenuItem> = when (rol) {
    Rol.ASISTENTE_ADMINISTRATIVO -> listOf(ITEM_NOTIFICACIONES, ITEM_CALENDARIO, ITEM_AYUDA) + ITEMS_ASISTENTE_ADMIN
    in ROLES_DIRECTOR -> listOf(ITEM_NOTIFICACIONES, ITEM_CALENDARIO, ITEM_AYUDA) + ITEMS_ADMIN
    Rol.PROFESOR      -> listOf(ITEM_NOTIFICACIONES, ITEM_CALENDARIO, ITEM_AYUDA) + ITEMS_PROFESOR
    Rol.ESTUDIANTE    -> listOf(ITEM_NOTIFICACIONES, ITEM_CALENDARIO, ITEM_AYUDA) + ITEMS_ESTUDIANTE
    Rol.APODERADO     -> listOf(ITEM_NOTIFICACIONES, ITEM_CALENDARIO, ITEM_AYUDA) + ITEMS_APODERADO
    else              -> listOf(ITEM_NOTIFICACIONES, ITEM_CALENDARIO, ITEM_AYUDA) + ITEMS_ADMIN
}

/**
 * El menú que el usuario puede abrir: candidatos del rol filtrados por capability (exacto,
 * INV-PERM02). Lo comparten Inicio, Más y la barra inferior para que nunca discrepen.
 */
fun menuVisible(rol: String, tieneCapability: (String) -> Boolean): List<MenuItem> =
    menuItemsParaRol(rol)
        .filter { tieneCapability(it.capability) }
        .map { if (it.ruta == "asistencia" && rol in ROLES_DIRECTOR) it.copy(ruta = "asistencia_director") else it }
