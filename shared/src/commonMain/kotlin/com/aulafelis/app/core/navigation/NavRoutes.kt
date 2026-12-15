package com.aulafelis.app.core.navigation

import io.ktor.http.encodeURLParameter

object NavRoutes {
    const val ONBOARDING = "onboarding"
    const val LOGIN = "login"
    const val HOME = "home"
    /** Pestaña "Más" de la barra inferior: el menú completo del rol. */
    const val MAS = "mas"
    const val ASISTENCIA = "asistencia"
    const val ASISTENCIA_DIRECTOR = "asistencia_director"
    const val HORARIO = "horario"
    const val NOTIFICACIONES = "notificaciones"
    const val USUARIOS = "usuarios_admin"
    const val CURSOS = "cursos_admin"
    const val SALONES = "salones_admin"
    const val CALIFICACIONES = "calificaciones"
    const val MENSAJERIA = "mensajeria?profesorNombre={profesorNombre}"
    const val PERMISOS_SALUD = "permisos_salud"
    const val FORO = "foro"
    const val RECUPERAR_CONTRASENA = "recuperar_contrasena"
    const val ASISTENCIA_CURSO = "asistencia_curso"
    const val ASISTENCIA_CURSO_ESTUDIANTE = "asistencia_curso_estudiante"
    const val SETTINGS = "settings"
    const val CAMBIAR_CONTRASENA = "cambiar_contrasena"
    const val GAP_ASISTENCIA = "gap_asistencia"
    const val CIERRE_ASISTENCIA = "cierre_asistencia"
    const val SESIONES = "sesiones"
    const val CONTENIDO_CURSO = "contenido_curso/{horarioId}"
    const val REPORTAR_PROBLEMA = "reportar_problema"
    const val MI_ASISTENCIA_PROFESOR = "mi_asistencia_profesor"
    const val ASISTENCIA_SALONES_PROFESOR = "asistencia_salones_profesor"
    const val MIS_ESTUDIANTES = "mis_estudiantes"
    const val APROBACION = "aprobacion"
    const val JUSTIFICACION_ASISTENCIA_BANDEJA = "justificacion_asistencia_bandeja"
    const val PERIODOS_ACADEMICOS = "periodos_academicos"
    const val EVENTOS_CALENDARIO = "eventos_calendario"
    const val NOTIFICACIONES_ADMIN = "notificaciones_admin"
    const val CONFIG_CALIFICACIONES = "config_calificaciones"
    const val CALENDARIO = "calendario"
    const val ADMINISTRACION = "administracion"
    const val GESTION_PERMISOS = "gestion_permisos"
    const val ASISTENCIA_ADMIN = "asistencia_admin"
    const val VISTAS_PERMISOS = "vistas_permisos"
    const val PROFESOR_SALON = "profesor_salon/{profesorId}"
    const val PROFESOR_CURSO = "profesor_curso/{profesorId}"
    const val MI_RENDIMIENTO = "mi_rendimiento"
    const val AYUDA = "ayuda"
    const val VIDEOCONFERENCIAS = "videoconferencias"
    const val VER_COMO_PICKER = "ver_como_picker"
    const val VER_COMO_MENU = "ver_como_menu"
    const val RENDIMIENTO_ADMIN = "rendimiento_admin"
    const val RENDIMIENTO_CURSO = "rendimiento_curso/{cursoContenidoId}"
    const val EXPLICACIONES_ADMIN = "explicaciones_admin"
    fun contenidoCurso(horarioId: Int) = "contenido_curso/$horarioId"
    fun profesorSalon(profesorId: Int) = "profesor_salon/$profesorId"
    fun profesorCurso(profesorId: Int) = "profesor_curso/$profesorId"
    fun rendimientoCurso(cursoContenidoId: Int) = "rendimiento_curso/$cursoContenidoId"
    /**
     * El encoder es el de Ktor y no `java.net.URLEncoder`, que no existe fuera de la JVM.
     *
     * No es un cambio equivalente, y es a mejor: `URLEncoder` aplica *form* encoding y convierte
     * el espacio en `+`, pero quien decodifica al otro lado es Navigation, que trata el `+` como
     * un caracter literal. Un profesor con espacio en el nombre llegaba con el `+` incrustado.
     * `encodeURLParameter` emite `%20`, que si se decodifica bien.
     */
    fun mensajeria(profesorNombre: String? = null) =
        "mensajeria?profesorNombre=${profesorNombre?.encodeURLParameter() ?: ""}"
}
