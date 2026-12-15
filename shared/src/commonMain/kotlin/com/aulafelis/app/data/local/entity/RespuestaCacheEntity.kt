package com.aulafelis.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Una respuesta del backend guardada tal cual (JSON) para mostrarla sin conexión.
 *
 * A diferencia de las otras tablas, no copia los campos del DTO: el contenido de un curso es un
 * árbol (semanas → tareas → archivos) que en columnas pediría media docena de tablas. Guardar el
 * JSON con el mismo serializer del DTO lo mantiene al día solo cuando el DTO cambia.
 *
 * [clave] siempre empieza con el usuario (`rol:entityId:`): con "Ver como" o con otro usuario en el
 * mismo teléfono, nunca se lee lo que guardó otra identidad.
 */
@Entity(tableName = "respuesta_cache")
data class RespuestaCacheEntity(
    @PrimaryKey val clave: String,
    val json: String,
    val guardadoEnMs: Long
)
