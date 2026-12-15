package com.aulafelis.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.aulafelis.app.data.local.entity.RespuestaCacheEntity

@Dao
interface RespuestaCacheDao {

    @Query("SELECT * FROM respuesta_cache WHERE clave = :clave")
    suspend fun get(clave: String): RespuestaCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardar(item: RespuestaCacheEntity)

    @Query("DELETE FROM respuesta_cache")
    suspend fun borrarTodo()
}
