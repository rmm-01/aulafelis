package com.aulafelis.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.aulafelis.app.data.local.entity.CalificacionEstudianteEntity
import com.aulafelis.app.data.local.entity.CalificacionPromedioEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CalificacionDao {

    @Query("SELECT * FROM calificacion_estudiante ORDER BY cursoContenidoId ASC, numeroSemana ASC")
    fun observar(): Flow<List<CalificacionEstudianteEntity>>

    @Query("SELECT * FROM calificacion_estudiante ORDER BY cursoContenidoId ASC, numeroSemana ASC")
    suspend fun getAll(): List<CalificacionEstudianteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<CalificacionEstudianteEntity>)

    @Query("DELETE FROM calificacion_estudiante")
    suspend fun borrarTodo()

    @Transaction
    suspend fun reemplazar(items: List<CalificacionEstudianteEntity>) {
        borrarTodo()
        insertAll(items)
    }

    // --- Promedios ---

    @Query("SELECT * FROM calificacion_promedio WHERE cursoContenidoId = :cursoContenidoId")
    suspend fun getPromedios(cursoContenidoId: Int): List<CalificacionPromedioEntity>

    @Query("SELECT * FROM calificacion_promedio")
    suspend fun getAllPromedios(): List<CalificacionPromedioEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPromedios(items: List<CalificacionPromedioEntity>)

    @Query("DELETE FROM calificacion_promedio")
    suspend fun borrarTodoPromedios()

    @Transaction
    suspend fun reemplazarPromedios(items: List<CalificacionPromedioEntity>) {
        borrarTodoPromedios()
        insertPromedios(items)
    }

    // --- Limpieza total ---

    @Transaction
    suspend fun limpiarTodo() {
        borrarTodo()
        borrarTodoPromedios()
    }
}
