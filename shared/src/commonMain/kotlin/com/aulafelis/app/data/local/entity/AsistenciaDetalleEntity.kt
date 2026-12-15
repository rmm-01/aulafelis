package com.aulafelis.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import kotlin.time.Clock

@Entity(
    tableName = "asistencia_detalle",
    primaryKeys = ["propietarioId", "tipoConsulta", "fecha"],
    indices = [Index("propietarioId", "tipoConsulta", "mes", "anio")]
)
data class AsistenciaDetalleEntity(
    val propietarioId: Int,
    val tipoConsulta: String,
    val mes: Int,
    val anio: Int,
    val asistenciaId: Int = 0,
    val fecha: String,
    val horaEntrada: String? = null,
    val horaSalida: String? = null,
    val estado: String = "",
    val estadoCodigo: String = "",
    val estadoDescripcion: String = "",
    val estadoIngreso: String = "",
    val estadoSalida: String = "",
    val observacion: String? = null,
    val puedeJustificar: Boolean = false,
    val esJustificado: Boolean = false,
    val tipoPersona: String = "E",
    val lastSync: Long = Clock.System.now().toEpochMilliseconds()
)

@Entity(
    tableName = "asistencia_resumen",
    primaryKeys = ["propietarioId", "tipoConsulta", "mes", "anio"]
)
data class AsistenciaResumenEntity(
    val propietarioId: Int,
    val tipoConsulta: String,
    val mes: Int,
    val anio: Int,
    val totalDias: Int = 0,
    val diasAsistidos: Int = 0,
    val faltas: Int = 0,
    val tardanzas: Int = 0,
    val porcentajeAsistencia: Double = 0.0,
    val conteoAsistio: Int = 0,
    val conteoTardanza: Int = 0,
    val conteoFalta: Int = 0,
    val conteoJustificado: Int = 0,
    val conteoPendiente: Int = 0,
    val graOrden: Int? = null,
    val lastSync: Long = Clock.System.now().toEpochMilliseconds()
)

@Entity(
    tableName = "hijo_apoderado",
    primaryKeys = ["estudianteId"]
)
data class HijoApoderadoEntity(
    val estudianteId: Int,
    val nombreCompleto: String,
    val grado: String,
    val seccion: String,
    val lastSync: Long = Clock.System.now().toEpochMilliseconds()
)
