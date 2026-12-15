package com.aulafelis.app.data.network.api

import com.aulafelis.app.data.network.RespuestaApi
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

interface AsistenciaApi {

    suspend fun getMisAsistenciasEstudiante(
        mes: Int? = null,
        anio: Int? = null,
    ): RespuestaApi<ApiResponse<ResumenAsistenciaDto>>

    suspend fun getHijosApoderado(): RespuestaApi<ApiResponse<List<HijoApoderadoDto>>>

    suspend fun getAsistenciaHijo(
        estudianteId: Int,
        mes: Int? = null,
        anio: Int? = null,
    ): RespuestaApi<ApiResponse<ResumenAsistenciaDto>>

    suspend fun getSalonesProfesor(): RespuestaApi<ApiResponse<List<SalonDto>>>

    suspend fun getAsistenciaGradoProfesor(
        grado: String,
        seccion: String,
        mes: Int? = null,
        anio: Int? = null,
    ): RespuestaApi<ApiResponse<List<EstudianteAsistenciaDto>>>

    suspend fun getSalonesDirector(): RespuestaApi<ApiResponse<List<SalonDto>>>

    suspend fun getAsistenciaGradoDirector(
        grado: String,
        seccion: String,
        mes: Int? = null,
        anio: Int? = null,
        page: Int? = null,
        pageSize: Int? = null,
    ): RespuestaApi<ApiResponse<List<EstudianteAsistenciaDto>>>

    suspend fun getEstadisticasDia(
        fecha: String? = null,
    ): RespuestaApi<ApiResponse<EstadisticasDiaDto>>

    suspend fun getEstadisticasMultiRol(
        fecha: String? = null,
        incluirSalones: Boolean = true,
    ): RespuestaApi<ApiResponse<com.aulafelis.app.data.network.dto.asistencia.EstadisticasMultiRolDiaDto>>

    /** Mismo DTO que [getAsistenciaDiaSalon], pero acotado a los salones del profesor del token. */
    suspend fun getAsistenciaDiaProfesor(
        grado: String,
        seccion: String,
        fecha: String,
    ): RespuestaApi<ApiResponse<AsistenciaDiaDto>>

    suspend fun getAsistenciaDiaSalon(
        grado: String,
        seccion: String,
        fecha: String,
    ): RespuestaApi<ApiResponse<AsistenciaDiaDto>>

    suspend fun getProfesoresDirector(): RespuestaApi<ApiResponse<List<ProfesorSedeDto>>>

    suspend fun getAsistenciaDiaProfesores(
        fecha: String,
    ): RespuestaApi<ApiResponse<AsistenciaDiaProfesoresDto>>

    suspend fun getAsistenciaDiaAsistentesAdmin(
        fecha: String,
    ): RespuestaApi<ApiResponse<AsistenciaDiaAsistentesAdminDto>>

    suspend fun getAsistenciaDiaStaff(
        tipoPersona: String,
        fecha: String,
    ): RespuestaApi<ApiResponse<AsistenciaDiaStaffDto>>

    suspend fun getMiAsistenciaProfesorDia(
        fecha: String,
    ): RespuestaApi<ApiResponse<com.aulafelis.app.data.network.dto.asistencia.AsistenciaProfesorDto>>

    suspend fun getMiAsistenciaProfesorMes(
        mes: Int? = null,
        anio: Int? = null,
    ): RespuestaApi<ApiResponse<com.aulafelis.app.data.network.dto.asistencia.AsistenciaProfesorDto>>

    suspend fun justificarAsistencia(
        body: com.aulafelis.app.data.network.dto.asistencia.JustificarAsistenciaRequest,
    ): RespuestaApi<ApiResponse<String>>

    suspend fun getReporteAsistencia(
        filtro: String = "todos",
        rango: String = "mes",
        fecha: String,
        salones: String? = null,
        tipoPersona: String = "E",
        bimestreId: Int? = null,
    ): RespuestaApi<ApiResponse<ReporteFiltradoAsistenciaDto>>

    suspend fun descargarReportePdf(
        filtro: String = "todos",
        rango: String = "mes",
        fecha: String,
        salones: String? = null,
        tipoPersona: String = "E",
        bimestreId: Int? = null,
    ): RespuestaApi<ByteArray>

    suspend fun descargarReporteExcel(
        filtro: String = "todos",
        rango: String = "mes",
        fecha: String,
        salones: String? = null,
        tipoPersona: String = "E",
        bimestreId: Int? = null,
    ): RespuestaApi<ByteArray>

    /** Bimestres de asistencia del año (rango `bimestre` de los reportes, solo estudiantes). */
    suspend fun getBimestres(
        anio: Int,
    ): RespuestaApi<ApiResponse<List<BimestreAsistenciaDto>>>

    /** Reporte de una persona en un rango (máx. 366 días). [tipoPersona]: E, P, A, C o M. */
    suspend fun descargarReporteUsuarioPdf(
        personaCodId: Int,
        tipoPersona: String,
        nombreCompleto: String,
        fechaInicio: String,
        fechaFin: String,
    ): RespuestaApi<ByteArray>

    suspend fun descargarReporteUsuarioExcel(
        personaCodId: Int,
        tipoPersona: String,
        nombreCompleto: String,
        fechaInicio: String,
        fechaFin: String,
    ): RespuestaApi<ByteArray>
}
