package com.aulafelis.app.data.repository

import com.aulafelis.app.data.local.dao.HorarioDao
import com.aulafelis.app.data.local.entity.HorarioEntity
import com.aulafelis.app.data.network.api.HorarioApi
import com.aulafelis.app.data.network.dto.horario.HorarioItemDto
import com.aulafelis.app.data.network.dto.horario.EstudianteHorarioItemDto
import com.aulafelis.app.data.network.extensions.errorMessage

class HorarioOfflineRepository(
    private val api: HorarioApi,
    private val dao: HorarioDao
) {
    suspend fun getHorarios(rol: String): Result<List<HorarioEntity>> {
        return try {
            val response = api.getHorarios()
            if (response.isSuccessful) {
                val items = (response.body()?.data ?: emptyList()).map { it.toEntity(rol) }
                dao.reemplazar(rol, items)
                Result.success(items)
            } else {
                val cached = dao.getAll(rol)
                if (cached.isNotEmpty()) Result.success(cached)
                else Result.failure(Exception(response.errorMessage()))
            }
        } catch (e: Exception) {
            val cached = dao.getAll(rol)
            if (cached.isNotEmpty()) Result.success(cached)
            else Result.failure(e)
        }
    }

    suspend fun getMisHorarios(rol: String): Result<List<HorarioEntity>> {
        return try {
            val response = api.getMisHorarios()
            if (response.isSuccessful) {
                val items = (response.body()?.data ?: emptyList()).map { it.toEntity(rol) }
                dao.reemplazar(rol, items)
                Result.success(items)
            } else {
                val cached = dao.getAll(rol)
                if (cached.isNotEmpty()) Result.success(cached)
                else Result.failure(Exception(response.errorMessage()))
            }
        } catch (e: Exception) {
            val cached = dao.getAll(rol)
            if (cached.isNotEmpty()) Result.success(cached)
            else Result.failure(e)
        }
    }

    suspend fun limpiarCache() {
        dao.borrarTodo()
    }
}

private fun HorarioItemDto.toEntity(rol: String) =
    HorarioEntity(
        id = id,
        cursoId = cursoId,
        cursoNombre = cursoNombre,
        profesorNombre = profesorNombre,
        diaSemana = if (diaSemana == 7) 0 else diaSemana,
        horaInicio = horaInicio,
        horaFin = horaFin,
        aula = aula,
        grado = grado,
        seccion = seccion,
        salonId = salonId,
        rowVersion = rowVersion,
        rol = rol
    )

private fun EstudianteHorarioItemDto.toEntity(rol: String) =
    HorarioEntity(
        id = id,
        cursoId = cursoId,
        cursoNombre = cursoNombre,
        profesorNombre = profesorNombreCompleto,
        diaSemana = if (diaSemana == 7) 0 else diaSemana,
        horaInicio = horaInicio,
        horaFin = horaFin,
        aula = null,
        grado = null,
        seccion = null,
        salonId = salonId,
        rowVersion = null,
        rol = rol
    )
