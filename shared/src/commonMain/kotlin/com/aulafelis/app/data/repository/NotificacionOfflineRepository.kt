package com.aulafelis.app.data.repository

import com.aulafelis.app.data.local.dao.NotificacionDao
import com.aulafelis.app.data.local.entity.NotificacionEntity
import com.aulafelis.app.data.network.api.NotificacionesApi
import com.aulafelis.app.data.network.dto.notificaciones.NotificacionActivaDto
import com.aulafelis.app.data.network.extensions.errorMessage

class NotificacionOfflineRepository(
    private val api: NotificacionesApi,
    private val dao: NotificacionDao
) {
    suspend fun getNotificaciones(): Result<List<NotificacionActivaDto>> {
        return try {
            val response = api.getNotificacionesActivas()
            if (response.isSuccessful) {
                val lista = response.body()?.data ?: emptyList()
                dao.reemplazar(lista.map { it.toEntity() })
                Result.success(lista)
            } else {
                val cached = dao.getAll()
                if (cached.isNotEmpty()) Result.success(cached.map { it.toDto() })
                else Result.failure(Exception(response.errorMessage()))
            }
        } catch (e: Exception) {
            val cached = dao.getAll()
            if (cached.isNotEmpty()) Result.success(cached.map { it.toDto() })
            else Result.failure(e)
        }
    }

    suspend fun limpiarCache() {
        dao.borrarTodo()
    }
}

private fun NotificacionActivaDto.toEntity() =
    NotificacionEntity(
        id = id,
        titulo = titulo,
        mensaje = mensaje,
        tipo = tipo,
        prioridad = prioridad,
        icono = icono,
        actionUrl = actionUrl,
        actionText = actionText,
        dismissible = dismissible
    )

private fun NotificacionEntity.toDto() =
    NotificacionActivaDto(
        id = id,
        titulo = titulo,
        mensaje = mensaje,
        tipo = tipo,
        prioridad = prioridad,
        icono = icono,
        actionUrl = actionUrl,
        actionText = actionText,
        dismissible = dismissible
    )
