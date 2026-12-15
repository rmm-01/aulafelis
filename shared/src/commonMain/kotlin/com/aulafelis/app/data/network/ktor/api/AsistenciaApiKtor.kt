package com.aulafelis.app.data.network.ktor.api

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.api.AsistenciaApi
import com.aulafelis.app.data.network.dto.asistencia.AsistenciaDiaAsistentesAdminDto
import com.aulafelis.app.data.network.dto.asistencia.AsistenciaDiaDto
import com.aulafelis.app.data.network.dto.asistencia.AsistenciaDiaProfesoresDto
import com.aulafelis.app.data.network.dto.asistencia.AsistenciaDiaStaffDto
import com.aulafelis.app.data.network.dto.asistencia.EstadisticasDiaDto
import com.aulafelis.app.data.network.dto.asistencia.EstudianteAsistenciaDto
import com.aulafelis.app.data.network.dto.asistencia.HijoApoderadoDto
import com.aulafelis.app.data.network.dto.asistencia.ProfesorSedeDto
import com.aulafelis.app.data.network.dto.asistencia.ReporteFiltradoAsistenciaDto
import com.aulafelis.app.data.network.dto.asistencia.ResumenAsistenciaDto
import com.aulafelis.app.data.network.dto.asistencia.SalonDto
import com.aulafelis.app.data.network.dto.asistencia.BimestreAsistenciaDto
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.ktor.aRespuesta
import com.aulafelis.app.data.network.ktor.cuerpo
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post

/** Implementación Ktor de [AsistenciaApi]. Rutas verificadas por `ContratoKtorTest`. */
class AsistenciaApiKtor(
    private val cliente: HttpClient,
) : AsistenciaApi {

    override suspend fun getMisAsistenciasEstudiante(
        mes: Int?,
        anio: Int?,
    ): RespuestaApi<ApiResponse<ResumenAsistenciaDto>> =
        cliente.get("api/consultaasistencia/estudiante/mis-asistencias") {
            parameter("mes", mes)
            parameter("anio", anio)
        }.aRespuesta()

    override suspend fun getHijosApoderado(): RespuestaApi<ApiResponse<List<HijoApoderadoDto>>> =
        cliente.get("api/consultaasistencia/apoderado/hijos").aRespuesta()

    override suspend fun getAsistenciaHijo(
        estudianteId: Int,
        mes: Int?,
        anio: Int?,
    ): RespuestaApi<ApiResponse<ResumenAsistenciaDto>> =
        cliente.get("api/consultaasistencia/apoderado/hijo/$estudianteId/asistencias") {
            parameter("mes", mes)
            parameter("anio", anio)
        }.aRespuesta()

    override suspend fun getSalonesProfesor(): RespuestaApi<ApiResponse<List<SalonDto>>> =
        cliente.get("api/consultaasistencia/profesor/salones").aRespuesta()

    override suspend fun getAsistenciaGradoProfesor(
        grado: String,
        seccion: String,
        mes: Int?,
        anio: Int?,
    ): RespuestaApi<ApiResponse<List<EstudianteAsistenciaDto>>> =
        cliente.get("api/consultaasistencia/profesor/grado") {
            parameter("grado", grado)
            parameter("seccion", seccion)
            parameter("mes", mes)
            parameter("anio", anio)
        }.aRespuesta()

    override suspend fun getSalonesDirector(): RespuestaApi<ApiResponse<List<SalonDto>>> =
        cliente.get("api/consultaasistencia/director/salones").aRespuesta()

    override suspend fun getAsistenciaGradoDirector(
        grado: String,
        seccion: String,
        mes: Int?,
        anio: Int?,
        page: Int?,
        pageSize: Int?,
    ): RespuestaApi<ApiResponse<List<EstudianteAsistenciaDto>>> =
        cliente.get("api/consultaasistencia/director/grado") {
            parameter("grado", grado)
            parameter("seccion", seccion)
            parameter("mes", mes)
            parameter("anio", anio)
            parameter("page", page)
            parameter("pageSize", pageSize)
        }.aRespuesta()

    override suspend fun getEstadisticasDia(
        fecha: String?,
    ): RespuestaApi<ApiResponse<EstadisticasDiaDto>> =
        cliente.get("api/consultaasistencia/director/estadisticas") {
            parameter("fecha", fecha)
        }.aRespuesta()

    override suspend fun getEstadisticasMultiRol(
        fecha: String?,
        incluirSalones: Boolean,
    ): RespuestaApi<ApiResponse<com.aulafelis.app.data.network.dto.asistencia.EstadisticasMultiRolDiaDto>> =
        cliente.get("api/consultaasistencia/director/estadisticas-multi-rol") {
            parameter("fecha", fecha)
            parameter("incluirSalones", incluirSalones)
        }.aRespuesta()

    override suspend fun getAsistenciaDiaProfesor(
        grado: String,
        seccion: String,
        fecha: String,
    ): RespuestaApi<ApiResponse<AsistenciaDiaDto>> =
        cliente.get("api/consultaasistencia/profesor/asistencia-dia") {
            parameter("grado", grado)
            parameter("seccion", seccion)
            parameter("fecha", fecha)
        }.aRespuesta()

    override suspend fun getAsistenciaDiaSalon(
        grado: String,
        seccion: String,
        fecha: String,
    ): RespuestaApi<ApiResponse<AsistenciaDiaDto>> =
        cliente.get("api/consultaasistencia/director/asistencia-dia") {
            parameter("grado", grado)
            parameter("seccion", seccion)
            parameter("fecha", fecha)
        }.aRespuesta()

    override suspend fun getProfesoresDirector(): RespuestaApi<ApiResponse<List<ProfesorSedeDto>>> =
        cliente.get("api/consultaasistencia/director/profesores").aRespuesta()

    override suspend fun getAsistenciaDiaProfesores(
        fecha: String,
    ): RespuestaApi<ApiResponse<AsistenciaDiaProfesoresDto>> =
        cliente.get("api/consultaasistencia/director/profesores-asistencia-dia") {
            parameter("fecha", fecha)
        }.aRespuesta()

    override suspend fun getAsistenciaDiaAsistentesAdmin(
        fecha: String,
    ): RespuestaApi<ApiResponse<AsistenciaDiaAsistentesAdminDto>> =
        cliente.get("api/consultaasistencia/director/asistentes-admin-asistencia-dia") {
            parameter("fecha", fecha)
        }.aRespuesta()

    override suspend fun getAsistenciaDiaStaff(
        tipoPersona: String,
        fecha: String,
    ): RespuestaApi<ApiResponse<AsistenciaDiaStaffDto>> =
        cliente.get("api/consultaasistencia/director/staff-asistencia-dia") {
            parameter("tipoPersona", tipoPersona)
            parameter("fecha", fecha)
        }.aRespuesta()

    override suspend fun getMiAsistenciaProfesorDia(
        fecha: String,
    ): RespuestaApi<ApiResponse<com.aulafelis.app.data.network.dto.asistencia.AsistenciaProfesorDto>> =
        cliente.get("api/consultaasistencia/profesor/me/dia") {
            parameter("fecha", fecha)
        }.aRespuesta()

    override suspend fun getMiAsistenciaProfesorMes(
        mes: Int?,
        anio: Int?,
    ): RespuestaApi<ApiResponse<com.aulafelis.app.data.network.dto.asistencia.AsistenciaProfesorDto>> =
        cliente.get("api/consultaasistencia/profesor/me/mes") {
            parameter("mes", mes)
            parameter("anio", anio)
        }.aRespuesta()

    override suspend fun justificarAsistencia(
        body: com.aulafelis.app.data.network.dto.asistencia.JustificarAsistenciaRequest,
    ): RespuestaApi<ApiResponse<String>> =
        cliente.post("api/consultaasistencia/justificar") {
            cuerpo(body)
        }.aRespuesta()

    override suspend fun getReporteAsistencia(
        filtro: String,
        rango: String,
        fecha: String,
        salones: String?,
        tipoPersona: String,
        bimestreId: Int?,
    ): RespuestaApi<ApiResponse<ReporteFiltradoAsistenciaDto>> =
        cliente.get("api/ReportesAsistencia/datos") {
            parameter("filtro", filtro)
            parameter("rango", rango)
            parameter("fecha", fecha)
            parameter("salones", salones)
            parameter("tipoPersona", tipoPersona)
            parameter("bimestreId", bimestreId)
        }.aRespuesta()

    override suspend fun descargarReportePdf(
        filtro: String,
        rango: String,
        fecha: String,
        salones: String?,
        tipoPersona: String,
        bimestreId: Int?,
    ): RespuestaApi<ByteArray> =
        cliente.get("api/ReportesAsistencia/pdf") {
            parameter("filtro", filtro)
            parameter("rango", rango)
            parameter("fecha", fecha)
            parameter("salones", salones)
            parameter("tipoPersona", tipoPersona)
            parameter("bimestreId", bimestreId)
        }.aRespuesta()

    override suspend fun descargarReporteExcel(
        filtro: String,
        rango: String,
        fecha: String,
        salones: String?,
        tipoPersona: String,
        bimestreId: Int?,
    ): RespuestaApi<ByteArray> =
        cliente.get("api/ReportesAsistencia/excel") {
            parameter("filtro", filtro)
            parameter("rango", rango)
            parameter("fecha", fecha)
            parameter("salones", salones)
            parameter("tipoPersona", tipoPersona)
            parameter("bimestreId", bimestreId)
        }.aRespuesta()

    override suspend fun getBimestres(
        anio: Int,
    ): RespuestaApi<ApiResponse<List<BimestreAsistenciaDto>>> =
        cliente.get("api/BimestresAsistencia") {
            parameter("anio", anio)
        }.aRespuesta()

    override suspend fun descargarReporteUsuarioPdf(
        personaCodId: Int,
        tipoPersona: String,
        nombreCompleto: String,
        fechaInicio: String,
        fechaFin: String,
    ): RespuestaApi<ByteArray> =
        cliente.get("api/ReportesAsistencia/usuario/pdf") {
            parametrosReporteUsuario(personaCodId, tipoPersona, nombreCompleto, fechaInicio, fechaFin)
        }.aRespuesta()

    override suspend fun descargarReporteUsuarioExcel(
        personaCodId: Int,
        tipoPersona: String,
        nombreCompleto: String,
        fechaInicio: String,
        fechaFin: String,
    ): RespuestaApi<ByteArray> =
        cliente.get("api/ReportesAsistencia/usuario/excel") {
            parametrosReporteUsuario(personaCodId, tipoPersona, nombreCompleto, fechaInicio, fechaFin)
        }.aRespuesta()
}

private fun io.ktor.client.request.HttpRequestBuilder.parametrosReporteUsuario(
    personaCodId: Int,
    tipoPersona: String,
    nombreCompleto: String,
    fechaInicio: String,
    fechaFin: String,
) {
    parameter("personaCodId", personaCodId)
    parameter("tipoPersona", tipoPersona)
    parameter("nombreCompleto", nombreCompleto)
    parameter("fechaInicio", fechaInicio)
    parameter("fechaFin", fechaFin)
}
