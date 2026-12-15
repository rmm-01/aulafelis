package com.aulafelis.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.aulafelis.app.data.local.entity.NotificacionEntity

@Dao
interface NotificacionDao {

    @Query("SELECT * FROM notificacion ORDER BY prioridad DESC, id DESC")
    suspend fun getAll(): List<NotificacionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<NotificacionEntity>)

    @Query("DELETE FROM notificacion")
    suspend fun borrarTodo()

    @Transaction
    suspend fun reemplazar(items: List<NotificacionEntity>) {
        borrarTodo()
        insertAll(items)
    }
}
