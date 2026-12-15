package com.aulafelis.app.ui.theme

import androidx.compose.ui.graphics.Color

// ─── Brand AulaFelis ───────────────────────────────────────────────────────────
// Paleta tomada del logo: azul (#2F80ED / #449EF0), azul navy y amarillo.
// Sin verdes de marca: el acento principal es el azul del logo.

val AulaFelisBlue         = Color(0xFF2F80ED)  // azul logo — acento principal
val AulaFelisBlueLight    = Color(0xFF449EF0)  // azul logo claro para dark theme
val AulaFelisBlueDark     = Color(0xFF1A5BB8)  // variante oscura / pressed
val AulaFelisBlueContainer = Color(0xFF102B4D) // contenedor en dark theme

val AulaFelisNavy         = Color(0xFF1B3F75)  // azul navy — secundario
val AulaFelisNavyLight    = Color(0xFF4A6FA5)  // variante clara
val AulaFelisNavyContainer = Color(0xFF0D2040) // contenedor en dark theme

val AulaFelisYellow       = Color(0xFFF5C518)  // amarillo — borla y punto del logo
val AulaFelisYellowContainer = Color(0xFF3D3000)

// ─── Superficies dark theme ───────────────────────────────────────────────────
val AulaFelisSurface      = Color(0xFF1E1E1E)  // cards/superficies
val AulaFelisBackground   = Color(0xFF121212)  // fondo general
val AulaFelisSurfaceVariant = Color(0xFF2A2A2A)

// ─── Semánticos ───────────────────────────────────────────────────────────────
val AulaFelisError        = Color(0xFFCF6679)
val AulaFelisOnPrimary    = Color.White
val AulaFelisOnSurface    = Color(0xFFE8E8E8)
val AulaFelisOnSurfaceVariant = Color(0xFF9E9E9E)

// ══════════════════════════════════════════════════════════════════════════════
//  Tokens por significado
// ══════════════════════════════════════════════════════════════════════════════
//
//  Antes había ~20 constantes planas nombradas por color (`AulaFelisStatusGreen`) que
//  servían a varios significados a la vez: el mismo color era "asistió", "activo"
//  y "nota aprobatoria". Cambiar uno obligaba a cambiarlos todos.
//
//  Estos objetos nombran el **rol** del color. Los alias planos de más abajo se
//  mantienen porque hay ~200 usos repartidos en 21 archivos; apuntan aquí, así
//  que ya no hay valores duplicados aunque la migración sea gradual.

/** Estado de una marca de asistencia (estudiante o profesor). */
object EstadoAsistencia {
    val presente     = Color(0xFF2F80ED)
    val tardanza     = Color(0xFFFF9800)
    val tardanzaCurso = Color(0xFFFFA000)  // ámbar — asistencia por curso
    val falta        = Color(0xFFF44336)
    val justificado  = Color(0xFF9C27B0)
    val sinRegistro  = Color(0xFF757575)

    /**
     * Color del código que envía el backend, o null si no lo reconoce —
     * el llamador decide el color neutro que le corresponde a su superficie.
     */
    fun deCodigo(codigo: String): Color? = when (codigo) {
        "A" -> presente
        "T" -> tardanza
        "F" -> falta
        "J" -> justificado
        "X" -> sinRegistro
        else -> null
    }
}

/** Escala vigesimal peruana usada en calificaciones. */
object EscalaNotas {
    val logrado  = Color(0xFF2F80ED)  // ≥ 17
    val proceso  = Color(0xFF00A6C7)  // 11 – 16
    val inicio   = Color(0xFFFF9800)  // 8 – 10
    val critico  = Color(0xFFF44336)  // < 8

    /** Escala vigesimal peruana: ≥11 aprobado. */
    fun deNota(nota: Double): Color = when {
        nota >= 17 -> logrado
        nota >= 11 -> proceso
        nota >= 8 -> inicio
        else -> critico
    }
}

/** Cola de sincronización offline (outbox y gaps de asistencia). */
object EstadoSync {
    val pendiente = Color(0xFF1565C0)
    val enviado   = Color(0xFF2F80ED)
    val fallido   = Color(0xFFFF6F00)
}

/** Prioridad de avisos y categoría de eventos del calendario. */
object Prioridad {
    val alta  = Color(0xFFF44336)
    val media = Color(0xFFFF9800)
    val baja  = Color(0xFF757575)
}

/** Color identificatorio por rol — usado en chips y avatares. */
object ColorRol {
    val director     = Color(0xFF7B1FA2)
    val asistente    = Color(0xFF1976D2)
    val promotor     = Color(0xFFF57C00)
    val coordinador  = Color(0xFF0097A7)
    val profesor     = Color(0xFF2F80ED)
    val estudiante   = Color(0xFF5D4037)
    val apoderado    = Color(0xFF455A64)
}

// ─── Alias planos (compatibilidad) ────────────────────────────────────────────
// Migrar a los objetos de arriba al tocar cada pantalla. No agregar nuevos.

val AulaFelisStatusGreen      = EstadoAsistencia.presente
val AulaFelisStatusOrange     = EstadoAsistencia.tardanza
val AulaFelisStatusAmber      = EstadoAsistencia.tardanzaCurso
val AulaFelisStatusRed        = EstadoAsistencia.falta
val AulaFelisStatusPurple     = EstadoAsistencia.justificado
val AulaFelisStatusBlue       = EscalaNotas.proceso
val AulaFelisStatusGray       = EstadoAsistencia.sinRegistro
val AulaFelisStatusGrayLight   = Color(0xFFBDBDBD)  // línea / separador sutil

val AulaFelisCategoryOrange     = Prioridad.media
val AulaFelisCategoryBlue       = EstadoSync.pendiente
val AulaFelisCategoryOrangeDark = EstadoSync.fallido
val AulaFelisCategoryGreen      = EstadoSync.enviado

val AulaFelisRoleDirector     = ColorRol.director
val AulaFelisRoleAsistente    = ColorRol.asistente
val AulaFelisRolePromotor     = ColorRol.promotor
val AulaFelisRoleCoordinador  = ColorRol.coordinador
val AulaFelisRoleProfesor     = ColorRol.profesor
val AulaFelisRoleEstudiante   = ColorRol.estudiante
val AulaFelisRoleApoderado    = ColorRol.apoderado
val AulaFelisRoleDarkRed      = Color(0xFFC62828)  // usado en paleta horario

// ─── Scrollbar ────────────────────────────────────────────────────────────
val AulaFelisScrollbar         = Color(0x88888888)  // thumb semitransparente

// ─── Contraste sobre badges / fondos de color ────────────────────────────
val AulaFelisOnStatus          = Color.White         // texto/ícono sobre badges de estado
val AulaFelisStatusFallback    = Color.Gray           // fallback sin estado

// ─── Outline dark ─────────────────────────────────────────────────────────
val AulaFelisDarkOutlineSubtle = Color(0xFF3A3A3A)  // outline sutil dark theme

// ─── Light theme ──────────────────────────────────────────────────────────
val AulaFelisLightPrimaryContainer    = Color(0xFFD9E9FF)
val AulaFelisLightSecondaryContainer  = Color(0xFFD6E3F5)
val AulaFelisLightTertiaryContainer   = Color(0xFFFFF3CC)
val AulaFelisLightOnTertiaryContainer = Color(0xFF3D3000)
val AulaFelisLightBackground          = Color(0xFFFAFAFA)
val AulaFelisLightOnBackground        = Color(0xFF1C1C1C)
val AulaFelisLightOnSurface           = Color(0xFF1C1C1C)
val AulaFelisLightSurfaceVariant      = Color(0xFFF0F0F0)
val AulaFelisLightOnSurfaceVariant    = Color(0xFF5E5E5E)
val AulaFelisLightError               = Color(0xFFB00020)
val AulaFelisLightOutline             = Color(0xFFD0D0D0)
val AulaFelisLightOutlineVariant      = Color(0xFFE0E0E0)
