package com.aulanova.app.data.repository

import com.aulanova.app.data.local.dao.HorarioDao
import com.aulanova.app.data.local.entity.HorarioEntity
import com.aulanova.app.data.network.api.HorarioApi
import com.aulanova.app.data.network.dto.horario.HorarioItemDto
import com.aulanova.app.data.network.dto.horario.EstudianteHorarioItemDto
import com.aulanova.app.data.network.extensions.errorMessage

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
