package com.aulafelis.app.data.network.dto.contenido

import kotlinx.serialization.Serializable

// ─── Response DTOs ────────────────────────────────────────────────────────────

@Serializable
data class CursoContenidoDetalleDto(
    val id: Int,
    val horarioId: Int,
    val numeroSemanas: Int,
    val estado: Boolean,
    val cursoNombre: String,
    val salonDescripcion: String,
    val semanas: List<CursoContenidoSemanaDto> = emptyList(),
    val rowVersion: String? = null,
    // Número de la semana en curso según el calendario académico; null fuera de periodo.
    val semanaVigente: Int? = null
)

@Serializable
data class CursoContenidoSemanaDto(
    val id: Int,
    val numeroSemana: Int,
    val titulo: String? = null,
    val descripcion: String? = null,
    val mensajeDocente: String? = null,
    val archivos: List<CursoContenidoArchivoDto> = emptyList(),
    val tareas: List<CursoContenidoTareaDto> = emptyList(),
    val publicado: Boolean = true
)

@Serializable
data class CursoContenidoArchivoDto(
    val id: Int,
    val nombreArchivo: String,
    val urlArchivo: String,
    val tipoArchivo: String? = null,
    val tamanoBytes: Long? = null,
    val fechaReg: String? = null,
    val publicado: Boolean = true
)

@Serializable
data class CursoContenidoTareaDto(
    val id: Int,
    val titulo: String,
    val descripcion: String? = null,
    val fechaLimite: String? = null,
    val esGrupal: Boolean = false,
    val fechaReg: String? = null,
    val archivos: List<TareaArchivoDto> = emptyList(),
    val tipo: String = "TAREA",
    val duracionMinutos: Int? = null,
    val publicado: Boolean = true
)

@Serializable
data class TareaArchivoDto(
    val id: Int,
    val nombreArchivo: String,
    val urlArchivo: String,
    val tipoArchivo: String? = null,
    val tamanoBytes: Long? = null,
    val fechaReg: String? = null,
    val publicado: Boolean = true
)

@Serializable
data class EstudianteArchivoDto(
    val id: Int,
    val estudianteId: Int,
    val estudianteNombre: String,
    val nombreArchivo: String,
    val urlArchivo: String,
    val tipoArchivo: String? = null,
    val tamanoBytes: Long? = null,
    val fechaReg: String? = null
)

@Serializable
data class EstudianteTareaArchivoDto(
    val id: Int,
    val estudianteId: Int,
    val estudianteNombre: String,
    val nombreArchivo: String,
    val urlArchivo: String,
    val tipoArchivo: String? = null,
    val tamanoBytes: Long? = null,
    val fechaReg: String? = null,
    // Borrador (false) solo lo ve su autor y no cuenta como entrega.
    val publicado: Boolean = true
)

@Serializable
data class EstudianteArchivosGroupDto(
    val estudianteId: Int,
    val estudianteNombre: String,
    val archivos: List<EstudianteArchivoDto> = emptyList()
)

@Serializable
data class EstudianteTareaArchivosGroupDto(
    val estudianteId: Int,
    val estudianteNombre: String,
    val archivos: List<EstudianteTareaArchivoDto> = emptyList()
)

@Serializable
data class SemanaEstudianteArchivosDto(
    val semanaId: Int,
    val numeroSemana: Int,
    val titulo: String? = null,
    val estudiantes: List<EstudianteArchivosGroupDto> = emptyList()
)

@Serializable
data class UploadFileResponseDto(
    val url: String,
    val fileName: String,
    val containerName: String
)

// ─── Request DTOs ─────────────────────────────────────────────────────────────

@Serializable
data class CrearCursoContenidoRequest(
    val horarioId: Int,
    val numeroSemanas: Int
)

@Serializable
data class ActualizarSemanaRequest(
    val titulo: String?,
    val descripcion: String?,
    val mensajeDocente: String?
)

// `publicado` va sin default para que kotlinx siempre lo serialice: si se omite, el backend
// registra el archivo como borrador, y la app no tiene cómo publicarlo después.
@Serializable
data class RegistrarArchivoRequest(
    val nombreArchivo: String,
    val urlArchivo: String,
    val tipoArchivo: String? = null,
    val tamanoBytes: Long? = null,
    val publicado: Boolean
)

@Serializable
data class CrearTareaRequest(
    val titulo: String,
    val descripcion: String? = null,
    val fechaLimite: String? = null,
    val esGrupal: Boolean = false
)

// `tipo` sin default: el backend lo sobrescribe en cada edición, y omitirlo convertía un EXAMEN
// en TAREA.
@Serializable
data class ActualizarTareaRequest(
    val titulo: String,
    val descripcion: String? = null,
    val fechaLimite: String? = null,
    val esGrupal: Boolean = false,
    val tipo: String,
    val duracionMinutos: Int? = null
)

@Serializable
data class RegistrarEstudianteArchivoRequest(
    val nombreArchivo: String,
    val urlArchivo: String,
    val tipoArchivo: String? = null,
    val tamanoBytes: Long? = null,
    val publicado: Boolean
)

@Serializable
data class RegistrarEstudianteTareaArchivoRequest(
    val nombreArchivo: String,
    val urlArchivo: String,
    val tipoArchivo: String? = null,
    val tamanoBytes: Long? = null,
    val publicado: Boolean
)

/** `PATCH .../{id}/publicacion`. false = borrador: solo lo ve su autor. */
@Serializable
data class CambiarPublicacionRequest(
    val publicado: Boolean
)
