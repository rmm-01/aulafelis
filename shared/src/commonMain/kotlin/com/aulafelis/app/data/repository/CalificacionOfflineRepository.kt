package com.aulafelis.app.data.repository

import com.aulafelis.app.data.local.dao.CalificacionDao
import com.aulafelis.app.data.local.entity.CalificacionEstudianteEntity
import com.aulafelis.app.data.local.entity.CalificacionPromedioEntity
import com.aulafelis.app.data.network.api.CalificacionesApi
import com.aulafelis.app.data.network.dto.calificaciones.CalificacionConMiNotaDto
import com.aulafelis.app.data.network.dto.calificaciones.EstudianteMisNotasDto
import com.aulafelis.app.data.network.dto.calificaciones.PromediosDto
import com.aulafelis.app.data.network.dto.calificaciones.PromedioSemanaDto
import com.aulafelis.app.data.network.dto.calificaciones.PromedioPeriodoDto
import com.aulafelis.app.data.network.extensions.errorMessage

class CalificacionOfflineRepository(
    private val api: CalificacionesApi,
    private val dao: CalificacionDao
) {
    suspend fun getMisNotas(): Result<List<EstudianteMisNotasDto>> {
        return try {
            val response = api.getMisNotas()
            if (response.isSuccessful) {
                val cursos = response.body()?.data ?: emptyList()
                guardarEnCache(cursos)
                Result.success(cursos)
            } else {
                cargarDesdeCache()
                    ?: Result.failure(Exception(response.errorMessage()))
            }
        } catch (e: Exception) {
            cargarDesdeCache()
                ?: Result.failure(e)
        }
    }

    private suspend fun guardarEnCache(cursos: List<EstudianteMisNotasDto>) {
        val entities = cursos.flatMap { curso ->
            curso.evaluaciones.map { eval ->
                CalificacionEstudianteEntity(
                    cursoContenidoId = curso.cursoContenidoId,
                    cursoNombre = curso.cursoNombre,
                    salonDescripcion = curso.salonDescripcion,
                    evaluacionId = eval.id,
                    semanaId = eval.semanaId,
                    numeroSemana = eval.numeroSemana,
                    titulo = eval.titulo,
                    peso = eval.peso,
                    fechaEvaluacion = eval.fechaEvaluacion,
                    tipo = eval.tipo,
                    esGrupal = eval.esGrupal,
                    nota = eval.nota,
                    observacion = eval.observacion,
                    promedioGeneral = eval.promedioGeneral
                )
            }
        }
        dao.reemplazar(entities)

        val promedios = cursos.flatMap { curso ->
            val porSemana = curso.promedios.porSemana.map { s ->
                CalificacionPromedioEntity(
                    cursoContenidoId = curso.cursoContenidoId,
                    tipoPeriodo = "semana",
                    clave = s.numeroSemana.toString(),
                    promedio = s.promedio
                )
            }
            val porPeriodo = curso.promedios.porPeriodo.map { p ->
                CalificacionPromedioEntity(
                    cursoContenidoId = curso.cursoContenidoId,
                    tipoPeriodo = "periodo",
                    clave = p.periodoNombre,
                    promedio = p.promedio
                )
            }
            val general = listOf(
                CalificacionPromedioEntity(
                    cursoContenidoId = curso.cursoContenidoId,
                    tipoPeriodo = "general",
                    clave = "general",
                    promedio = curso.promedios.general
                )
            )
            porSemana + porPeriodo + general
        }
        dao.reemplazarPromedios(promedios)
    }

    private suspend fun cargarDesdeCache(): Result<List<EstudianteMisNotasDto>>? {
        val allEvals = dao.getAll()
        if (allEvals.isEmpty()) return null

        val allPromedios = dao.getAllPromedios()
        val promediosPorCurso = allPromedios.groupBy { it.cursoContenidoId }

        val cursos = allEvals
            .groupBy { Triple(it.cursoContenidoId, it.cursoNombre, it.salonDescripcion) }
            .map { (key, evals) ->
                val (contenidoId, nombre, salon) = key
                val promediosEntities = promediosPorCurso[contenidoId] ?: emptyList()

                EstudianteMisNotasDto(
                    cursoContenidoId = contenidoId,
                    cursoNombre = nombre,
                    salonDescripcion = salon,
                    evaluaciones = evals.map { it.toDto() },
                    promedios = PromediosDto(
                        porSemana = promediosEntities
                            .filter { it.tipoPeriodo == "semana" }
                            .map { PromedioSemanaDto(it.clave.toIntOrNull() ?: 0, it.promedio) },
                        porPeriodo = promediosEntities
                            .filter { it.tipoPeriodo == "periodo" }
                            .map { PromedioPeriodoDto(it.clave, it.promedio) },
                        general = promediosEntities
                            .firstOrNull { it.tipoPeriodo == "general" }?.promedio
                    )
                )
            }

        return Result.success(cursos)
    }

    suspend fun limpiarCache() {
        dao.limpiarTodo()
    }
}

private fun CalificacionEstudianteEntity.toDto() =
    CalificacionConMiNotaDto(
        id = evaluacionId,
        cursoContenidoId = cursoContenidoId,
        semanaId = semanaId,
        numeroSemana = numeroSemana,
        titulo = titulo,
        peso = peso,
        fechaEvaluacion = fechaEvaluacion,
        tipo = tipo,
        esGrupal = esGrupal,
        nota = nota,
        observacion = observacion,
        promedioGeneral = promedioGeneral
    )
