package com.aulafelis.app.data.network.dto.profesor

import kotlinx.serialization.Serializable

@Serializable
data class ProfesorEstadisticasDto(
    val totalEstudiantes: Int = 0,
    val estudiantesActivos: Int = 0,
    val estudiantesInactivos: Int = 0,
    val totalSalones: Int = 0,
    val salonesComoTutor: Int = 0
)
