package com.aulafelis.app.core.navigation

/**
 * El destino que trae una notificacion push. Publico, no `internal`: desde la fase 5.5 vive en
 * `:shared` y quien lo construye es la plataforma — en Android, `MainActivity` leyendo el `Intent`.
 */
data class DeepLink(val route: String, val targetId: String?) {
    fun resolveNavRoute(): String? = when (route) {
        "notificaciones"      -> NavRoutes.NOTIFICACIONES
        "mensajeria"          -> NavRoutes.mensajeria()
        "foro"                -> NavRoutes.FORO
        "asistencia"          -> NavRoutes.ASISTENCIA
        "asistencia_director" -> NavRoutes.ASISTENCIA_DIRECTOR
        "asistencia_curso"    -> NavRoutes.ASISTENCIA_CURSO
        "horario"             -> NavRoutes.HORARIO
        "videoconferencias"   -> NavRoutes.VIDEOCONFERENCIAS
        "calificaciones"      -> NavRoutes.CALIFICACIONES
        "cursos"              -> NavRoutes.CURSOS
        "salones"             -> NavRoutes.SALONES
        "usuarios"            -> NavRoutes.USUARIOS
        "permisos-salud"      -> NavRoutes.PERMISOS_SALUD
        "gap_asistencia"      -> NavRoutes.GAP_ASISTENCIA
        "cierre_asistencia"   -> NavRoutes.CIERRE_ASISTENCIA
        "contenido_curso"     -> targetId?.toIntOrNull()?.let { NavRoutes.contenidoCurso(it) }
        else                  -> null
    }
}
