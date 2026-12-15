package com.aulafelis.app.ui.home

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.EventNote
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * El dibujo de cada [IconoMenu] en Android.
 *
 * Es la mitad de plataforma del menú: `MenuItem` vive en `:shared` y solo nombra el icono,
 * porque `ImageVector` es de compose-ui y no existe en `commonMain`. Cuando haya iOS, esta
 * misma tabla se escribirá una vez más contra SF Symbols.
 *
 * El `when` es exhaustivo a propósito: si alguien añade una constante al enum y olvida el
 * vector, no compila.
 */
val IconoMenu.vector: ImageVector
    get() = when (this) {
        IconoMenu.NOTIFICACIONES -> Icons.Default.Notifications
        IconoMenu.CALENDARIO -> Icons.Default.CalendarMonth
        IconoMenu.AYUDA -> Icons.AutoMirrored.Filled.HelpOutline
        IconoMenu.CURSOS -> Icons.Default.Book
        IconoMenu.SALONES -> Icons.Default.School
        IconoMenu.HORARIOS -> Icons.Default.DateRange
        IconoMenu.PERIODOS -> Icons.AutoMirrored.Filled.EventNote
        IconoMenu.CONFIG_CALIFICACIONES -> Icons.Default.Tune
        IconoMenu.USUARIOS -> Icons.Default.Person
        IconoMenu.ESTUDIANTES -> Icons.Default.Groups
        IconoMenu.PERMISOS -> Icons.Default.Shield
        IconoMenu.CAPABILITIES -> Icons.Default.Visibility
        IconoMenu.VER_COMO -> Icons.Default.SupervisorAccount
        IconoMenu.ASISTENCIAS -> Icons.Default.EditCalendar
        IconoMenu.GAP_ASISTENCIA -> Icons.Default.MarkEmailUnread
        IconoMenu.CIERRE_ASISTENCIA -> Icons.Default.LockClock
        IconoMenu.ASISTENCIA_ADMIN -> Icons.Default.Fingerprint
        IconoMenu.PERMISOS_SALUD -> Icons.Default.Favorite
        IconoMenu.EVENTOS -> Icons.Default.Event
        IconoMenu.AVISOS -> Icons.Default.Campaign
        IconoMenu.CALIFICACIONES -> Icons.Default.Star
        IconoMenu.MI_ASISTENCIA -> Icons.Default.CheckCircle
        IconoMenu.APROBACION -> Icons.Default.TaskAlt
        IconoMenu.FORO -> Icons.Default.Forum
        IconoMenu.MENSAJERIA -> Icons.Default.Email
        IconoMenu.RENDIMIENTO -> Icons.Default.Insights
        IconoMenu.EXPLICACIONES -> Icons.Default.Lightbulb
        IconoMenu.JUSTIFICACION_ASISTENCIA_APROBAR -> Icons.AutoMirrored.Filled.FactCheck
        IconoMenu.VIDEOCONFERENCIAS -> Icons.Default.VideoCall
    }
