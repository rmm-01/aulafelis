package com.aulafelis.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.aulafelis.app.data.local.entity.AsistenciaDetalleEntity
import com.aulafelis.app.data.local.entity.AsistenciaResumenEntity
import com.aulafelis.app.data.local.entity.HijoApoderadoEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AsistenciaDao {

    // --- Detalle ---

    @Query("SELECT * FROM asistencia_detalle WHERE propietarioId = :propietarioId AND tipoConsulta = :tipo AND mes = :mes AND anio = :anio ORDER BY fecha ASC")
    fun observarDetalle(propietarioId: Int, tipo: String, mes: Int, anio: Int): Flow<List<AsistenciaDetalleEntity>>

    @Query("SELECT * FROM asistencia_detalle WHERE propietarioId = :propietarioId AND tipoConsulta = :tipo AND mes = :mes AND anio = :anio ORDER BY fecha ASC")
    suspend fun getDetalle(propietarioId: Int, tipo: String, mes: Int, anio: Int): List<AsistenciaDetalleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDetalle(items: List<AsistenciaDetalleEntity>)

    @Query("DELETE FROM asistencia_detalle WHERE propietarioId = :propietarioId AND tipoConsulta = :tipo AND mes = :mes AND anio = :anio")
    suspend fun borrarDetalle(propietarioId: Int, tipo: String, mes: Int, anio: Int)

    @Transaction
    suspend fun reemplazarDetalle(propietarioId: Int, tipo: String, mes: Int, anio: Int, items: List<AsistenciaDetalleEntity>) {
        borrarDetalle(propietarioId, tipo, mes, anio)
        insertDetalle(items)
    }

    // --- Resumen ---

    @Query("SELECT * FROM asistencia_resumen WHERE propietarioId = :propietarioId AND tipoConsulta = :tipo AND mes = :mes AND anio = :anio")
    suspend fun getResumen(propietarioId: Int, tipo: String, mes: Int, anio: Int): AsistenciaResumenEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertResumen(resumen: AsistenciaResumenEntity)

    // --- Hijos apoderado ---

    @Query("SELECT * FROM hijo_apoderado")
    fun observarHijos(): Flow<List<HijoApoderadoEntity>>

    @Query("SELECT * FROM hijo_apoderado")
    suspend fun getHijos(): List<HijoApoderadoEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHijos(hijos: List<HijoApoderadoEntity>)

    @Query("DELETE FROM hijo_apoderado")
    suspend fun borrarHijos()

    @Transaction
    suspend fun reemplazarHijos(hijos: List<HijoApoderadoEntity>) {
        borrarHijos()
        insertHijos(hijos)
    }

    // --- Limpieza ---

    @Query("DELETE FROM asistencia_detalle")
    suspend fun borrarTodoDetalle()

    @Query("DELETE FROM asistencia_resumen")
    suspend fun borrarTodoResumen()

    @Query("DELETE FROM hijo_apoderado")
    suspend fun borrarTodoHijos()
}
