package com.aulafelis.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlin.time.Clock

@Entity(
    tableName = "calificacion_estudiante",
    indices = [Index("cursoContenidoId")]
)
data class CalificacionEstudianteEntity(
    @PrimaryKey(autoGenerate = true) val localId: Long = 0,
    val cursoContenidoId: Int,
    val cursoNombre: String,
    val salonDescripcion: String,
    val evaluacionId: Int,
    val semanaId: Int,
    val numeroSemana: Int,
    val titulo: String,
    val peso: Double,
    val fechaEvaluacion: String,
    val tipo: String,
    val esGrupal: Boolean = false,
    val nota: Double? = null,
    val observacion: String? = null,
    val promedioGeneral: Double? = null,
    val lastSync: Long = Clock.System.now().toEpochMilliseconds()
)

@Entity(
    tableName = "calificacion_promedio",
    primaryKeys = ["cursoContenidoId", "tipoPeriodo", "clave"]
)
data class CalificacionPromedioEntity(
    val cursoContenidoId: Int,
    val tipoPeriodo: String,
    val clave: String,
    val promedio: Double? = null,
    val lastSync: Long = Clock.System.now().toEpochMilliseconds()
)
