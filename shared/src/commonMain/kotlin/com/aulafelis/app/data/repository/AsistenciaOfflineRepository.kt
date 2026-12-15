package com.aulafelis.app.data.repository

import com.aulafelis.app.data.local.dao.AsistenciaDao
import com.aulafelis.app.data.local.entity.AsistenciaDetalleEntity
import com.aulafelis.app.data.local.entity.AsistenciaResumenEntity
import com.aulafelis.app.data.local.entity.HijoApoderadoEntity
import com.aulafelis.app.data.network.api.AsistenciaApi
import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.dto.asistencia.AsistenciaDetalleDto
import com.aulafelis.app.data.network.dto.asistencia.ConteoEstadosDto
import com.aulafelis.app.data.network.dto.asistencia.HijoApoderadoDto
import com.aulafelis.app.data.network.dto.asistencia.ResumenAsistenciaDto
import com.aulafelis.app.data.network.dto.asistencia.ConteoEstadosMensualDto
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.extensions.errorMessage
import kotlinx.coroutines.delay

class AsistenciaOfflineRepository(
    private val api: AsistenciaApi,
    private val dao: AsistenciaDao
) {
    companion object {
        const val TIPO_ESTUDIANTE = "estudiante"
        const val TIPO_HIJO = "hijo"
        private const val RETRY_DELAY_MS = 1000L
        private val RETRY_CODES = setOf(403, 408, 429, 500, 502, 503, 504)
    }

    suspend fun getMisAsistenciasEstudiante(estudianteId: Int, mes: Int, anio: Int): Result<ResumenAsistenciaDto> {
        return fetchConRetry(
            call = { api.getMisAsistenciasEstudiante(mes = mes, anio = anio) },
            onSuccess = { data -> guardarEnCache(estudianteId, TIPO_ESTUDIANTE, mes, anio, data) },
            fromCache = { cargarDesdeCache(estudianteId, TIPO_ESTUDIANTE, mes, anio) }
        )
    }

    suspend fun getAsistenciaHijo(estudianteId: Int, mes: Int, anio: Int): Result<ResumenAsistenciaDto> {
        return fetchConRetry(
            call = { api.getAsistenciaHijo(estudianteId, mes, anio) },
            onSuccess = { data -> guardarEnCache(estudianteId, TIPO_HIJO, mes, anio, data) },
            fromCache = { cargarDesdeCache(estudianteId, TIPO_HIJO, mes, anio) }
        )
    }

    suspend fun getHijosApoderado(): Result<List<HijoApoderadoDto>> {
        return fetchConRetry(
            call = { api.getHijosApoderado() },
            onSuccess = { hijos -> dao.reemplazarHijos(hijos.map { it.toEntity() }) },
            fromCache = {
                val cached = dao.getHijos()
                if (cached.isNotEmpty()) Result.success(cached.map { it.toDto() }) else null
            }
        )
    }

    private suspend fun <T> fetchConRetry(
        call: suspend () -> RespuestaApi<ApiResponse<T>>,
        onSuccess: suspend (T) -> Unit,
        fromCache: suspend () -> Result<T>?,
        maxRetries: Int = 1,
        retryDelayMs: Long = RETRY_DELAY_MS
    ): Result<T> {
        var lastError: Exception? = null
        repeat(maxRetries + 1) { attempt ->
            try {
                val response = call()
                if (response.isSuccessful) {
                    val data = response.body()?.data
                    if (data != null) onSuccess(data)
                    @Suppress("UNCHECKED_CAST")
                    return Result.success(data ?: (Unit as T))
                }
                lastError = Exception(response.errorMessage())
                if (response.code() in RETRY_CODES && attempt < maxRetries) {
                    delay(retryDelayMs)
                    return@repeat
                }
            } catch (e: Exception) {
                lastError = e
                if (attempt < maxRetries) {
                    delay(retryDelayMs)
                    return@repeat
                }
            }
            return fromCache() ?: Result.failure(lastError!!)
        }
        return fromCache() ?: Result.failure(lastError!!)
    }

    private suspend fun guardarEnCache(propietarioId: Int, tipo: String, mes: Int, anio: Int, data: ResumenAsistenciaDto) {
        val entities = data.detalle.map { it.toEntity(propietarioId, tipo, mes, anio) }
        dao.reemplazarDetalle(propietarioId, tipo, mes, anio, entities)
        dao.insertResumen(data.toResumenEntity(propietarioId, tipo, mes, anio))
    }

    private suspend fun cargarDesdeCache(propietarioId: Int, tipo: String, mes: Int, anio: Int): Result<ResumenAsistenciaDto>? {
        val detalle = dao.getDetalle(propietarioId, tipo, mes, anio)
        val resumen = dao.getResumen(propietarioId, tipo, mes, anio)
        if (detalle.isEmpty() && resumen == null) return null
        return Result.success(
            ResumenAsistenciaDto(
                totalDias = resumen?.totalDias ?: 0,
                diasAsistidos = resumen?.diasAsistidos ?: 0,
                faltas = resumen?.faltas ?: 0,
                tardanzas = resumen?.tardanzas ?: 0,
                porcentajeAsistencia = resumen?.porcentajeAsistencia ?: 0.0,
                detalle = detalle.map { it.toDto() },
                conteoEstados = ConteoEstadosMensualDto(
                    ingresos = ConteoEstadosDto(
                        asistio = resumen?.conteoAsistio ?: 0,
                        tardanza = resumen?.conteoTardanza ?: 0,
                        falta = resumen?.conteoFalta ?: 0,
                        justificado = resumen?.conteoJustificado ?: 0,
                        pendiente = resumen?.conteoPendiente ?: 0
                    )
                ),
                graOrden = resumen?.graOrden
            )
        )
    }

    suspend fun limpiarCache() {
        dao.borrarTodoDetalle()
        dao.borrarTodoResumen()
        dao.borrarTodoHijos()
    }
}

// --- Mappers ---

private fun AsistenciaDetalleDto.toEntity(propietarioId: Int, tipo: String, mes: Int, anio: Int) =
    AsistenciaDetalleEntity(
        propietarioId = propietarioId,
        tipoConsulta = tipo,
        mes = mes,
        anio = anio,
        asistenciaId = asistenciaId,
        fecha = fecha,
        horaEntrada = horaEntrada,
        horaSalida = horaSalida,
        estado = estado,
        estadoCodigo = estadoCodigo,
        estadoDescripcion = estadoDescripcion,
        estadoIngreso = estadoIngreso,
        estadoSalida = estadoSalida,
        observacion = observacion,
        puedeJustificar = puedeJustificar,
        esJustificado = esJustificado,
        tipoPersona = tipoPersona
    )

private fun AsistenciaDetalleEntity.toDto() =
    AsistenciaDetalleDto(
        asistenciaId = asistenciaId,
        fecha = fecha,
        horaEntrada = horaEntrada,
        horaSalida = horaSalida,
        estado = estado,
        estadoCodigo = estadoCodigo,
        estadoDescripcion = estadoDescripcion,
        estadoIngreso = estadoIngreso,
        estadoSalida = estadoSalida,
        observacion = observacion,
        puedeJustificar = puedeJustificar,
        esJustificado = esJustificado,
        tipoPersona = tipoPersona
    )

private fun ResumenAsistenciaDto.toResumenEntity(propietarioId: Int, tipo: String, mes: Int, anio: Int) =
    AsistenciaResumenEntity(
        propietarioId = propietarioId,
        tipoConsulta = tipo,
        mes = mes,
        anio = anio,
        totalDias = totalDias,
        diasAsistidos = diasAsistidos,
        faltas = faltas,
        tardanzas = tardanzas,
        porcentajeAsistencia = porcentajeAsistencia,
        conteoAsistio = conteoEstados.ingresos.asistio,
        conteoTardanza = conteoEstados.ingresos.tardanza,
        conteoFalta = conteoEstados.ingresos.falta,
        conteoJustificado = conteoEstados.ingresos.justificado,
        conteoPendiente = conteoEstados.ingresos.pendiente,
        graOrden = graOrden
    )

private fun HijoApoderadoDto.toEntity() =
    HijoApoderadoEntity(
        estudianteId = estudianteId,
        nombreCompleto = nombreCompleto,
        grado = grado,
        seccion = seccion
    )

private fun HijoApoderadoEntity.toDto() =
    HijoApoderadoDto(
        estudianteId = estudianteId,
        nombreCompleto = nombreCompleto,
        grado = grado,
        seccion = seccion
    )
