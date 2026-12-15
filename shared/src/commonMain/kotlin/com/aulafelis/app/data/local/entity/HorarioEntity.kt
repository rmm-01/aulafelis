package com.aulafelis.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlin.time.Clock

@Entity(tableName = "horario")
data class HorarioEntity(
    @PrimaryKey val id: Int,
    val cursoId: Int? = null,
    val cursoNombre: String,
    val profesorNombre: String? = null,
    val diaSemana: Int,
    val horaInicio: String,
    val horaFin: String,
    val aula: String? = null,
    val grado: String? = null,
    val seccion: String? = null,
    val salonId: Int? = null,
    val rowVersion: String? = null,
    val rol: String,
    val lastSync: Long = Clock.System.now().toEpochMilliseconds()
)
