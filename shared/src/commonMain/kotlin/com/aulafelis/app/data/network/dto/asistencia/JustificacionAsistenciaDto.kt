package com.aulafelis.app.data.network.dto.asistencia

import kotlinx.serialization.Serializable

@Serializable
data class SolicitudJustificacionAsistenciaDto(
    val id: Int = 0,
    val asistenciaCursoId: Int = 0,
    val horarioId: Int = 0,
    val cursoNombre: String = "",
    val salonDescripcion: String = "",
    val fecha: String = "",
    val estudianteId: Int = 0,
    val estudianteNombre: String = "",
    val estado: String = "",
    val comentario: String? = null,
    val documentoUrl: String? = null,
    val documentoNombre: String? = null,
    val motivoRechazo: String? = null,
    val resueltoPorRol: String? = null,
    val fechaResolucion: String? = null,
    val fechaSolicitud: String = ""
)

@Serializable
data class RechazarSolicitudJustificacionRequest(
    val motivo: String
)
