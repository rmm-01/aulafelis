package com.aulafelis.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.aulafelis.app.data.local.entity.HorarioEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface HorarioDao {

    @Query("SELECT * FROM horario WHERE rol = :rol ORDER BY diaSemana ASC, horaInicio ASC")
    fun observar(rol: String): Flow<List<HorarioEntity>>

    @Query("SELECT * FROM horario WHERE rol = :rol ORDER BY diaSemana ASC, horaInicio ASC")
    suspend fun getAll(rol: String): List<HorarioEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<HorarioEntity>)

    @Query("DELETE FROM horario WHERE rol = :rol")
    suspend fun borrarPorRol(rol: String)

    @Transaction
    suspend fun reemplazar(rol: String, items: List<HorarioEntity>) {
        borrarPorRol(rol)
        insertAll(items)
    }

    @Query("DELETE FROM horario")
    suspend fun borrarTodo()
}
