package com.aulafelis.app.domain.model

object Rol {
    // Valores idénticos (case-sensitive, con espacios/tildes) a Roles.cs del backend —
    // Roles.Normalize() exige match exacto vía [ValidRole] en el login.
    const val DIRECTOR = "Director"
    const val ASISTENTE_ADMINISTRATIVO = "Asistente Administrativo"
    const val PROMOTOR = "Promotor"
    const val COORDINADOR_ACADEMICO = "Coordinador Académico"
    const val PROFESOR = "Profesor"
    const val APODERADO = "Apoderado"
    const val ADMINISTRADOR = "Administrador"
    const val ESTUDIANTE = "Estudiante"

    val TODOS = listOf(
        ESTUDIANTE, APODERADO, PROFESOR, DIRECTOR,
        ASISTENTE_ADMINISTRATIVO, PROMOTOR, COORDINADOR_ACADEMICO, ADMINISTRADOR
    )

    val ADMINISTRATIVOS = setOf(
        DIRECTOR, ASISTENTE_ADMINISTRATIVO, COORDINADOR_ACADEMICO, PROMOTOR, ADMINISTRADOR
    )

    // Mismo grupo que DirectorStrategy.SoportaRol en backend (comparten tabla Director en BD).
    val ROLES_DIRECTOR = setOf(DIRECTOR, PROMOTOR, COORDINADOR_ACADEMICO, ADMINISTRADOR)

    fun displayName(rol: String): String = rol
}
