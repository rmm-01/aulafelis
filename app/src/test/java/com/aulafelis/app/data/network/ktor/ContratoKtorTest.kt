package com.aulafelis.app.data.network.ktor

import com.aulafelis.app.data.network.ContratoDorado
import com.aulafelis.app.data.network.ktor.api.AdministracionApiKtor
import com.aulafelis.app.data.network.ktor.api.AprobacionApiKtor
import com.aulafelis.app.data.network.ktor.api.AsistenciaAdminApiKtor
import com.aulafelis.app.data.network.ktor.api.AsistenciaApiKtor
import com.aulafelis.app.data.network.ktor.api.AsistenciaCursoApiKtor
import com.aulafelis.app.data.network.ktor.api.AuthApiKtor
import com.aulafelis.app.data.network.ktor.api.AyudaAdminApiKtor
import com.aulafelis.app.data.network.ktor.api.AyudaApiKtor
import com.aulafelis.app.data.network.ktor.api.BlobStorageApiKtor
import com.aulafelis.app.data.network.ktor.api.CalificacionesApiKtor
import com.aulafelis.app.data.network.ktor.api.CapabilitiesCatalogApiKtor
import com.aulafelis.app.data.network.ktor.api.CierreAsistenciaApiKtor
import com.aulafelis.app.data.network.ktor.api.ConfiguracionApiKtor
import com.aulafelis.app.data.network.ktor.api.ConfiguracionCalificacionApiKtor
import com.aulafelis.app.data.network.ktor.api.ContenidoCursoApiKtor
import com.aulafelis.app.data.network.ktor.api.CursosApiKtor
import com.aulafelis.app.data.network.ktor.api.EmailOutboxApiKtor
import com.aulafelis.app.data.network.ktor.api.EstudianteContenidoApiKtor
import com.aulafelis.app.data.network.ktor.api.EstudianteCursoApiKtor
import com.aulafelis.app.data.network.ktor.api.EventosCalendarioApiKtor
import com.aulafelis.app.data.network.ktor.api.ExplicacionAdminApiKtor
import com.aulafelis.app.data.network.ktor.api.ExplicacionesApiKtor
import com.aulafelis.app.data.network.ktor.api.GrupoContenidoApiKtor
import com.aulafelis.app.data.network.ktor.api.HorarioApiKtor
import com.aulafelis.app.data.network.ktor.api.JustificacionAsistenciaApiKtor
import com.aulafelis.app.data.network.ktor.api.MensajeriaApiKtor
import com.aulafelis.app.data.network.ktor.api.NotificacionesAdminApiKtor
import com.aulafelis.app.data.network.ktor.api.NotificacionesApiKtor
import com.aulafelis.app.data.network.ktor.api.PasswordRecoveryApiKtor
import com.aulafelis.app.data.network.ktor.api.PeriodoAcademicoApiKtor
import com.aulafelis.app.data.network.ktor.api.PermisosGestionApiKtor
import com.aulafelis.app.data.network.ktor.api.PermisosSaludApiKtor
import com.aulafelis.app.data.network.ktor.api.ProfesorApiKtor
import com.aulafelis.app.data.network.ktor.api.ProfesorCursoApiKtor
import com.aulafelis.app.data.network.ktor.api.ProfesorSalonApiKtor
import com.aulafelis.app.data.network.ktor.api.ReportesRendimientoApiKtor
import com.aulafelis.app.data.network.ktor.api.ReportesUsuarioApiKtor
import com.aulafelis.app.data.network.ktor.api.RolesApiKtor
import com.aulafelis.app.data.network.ktor.api.SalonesApiKtor
import com.aulafelis.app.data.network.ktor.api.UsuariosApiKtor
import com.aulafelis.app.data.network.ktor.api.VideoconferenciaApiKtor

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.OutgoingContent
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.reflect.full.callSuspend
import kotlin.reflect.full.memberFunctions
import kotlin.reflect.jvm.isAccessible

/**
 * Verifica que las 38 implementaciones Ktor mandan exactamente las requests congeladas en
 * `test/resources/contrato-http.txt`.
 *
 * En Retrofit la ruta era un metadato y bastaba leer las anotaciones por reflexión; en Ktor es
 * código dentro del método, así que la única forma honesta de comprobarla es ejecutarlo y mirar lo
 * que sale por el cable. De ahí `MockEngine` y la invocación reflexiva: 262 endpoints son
 * demasiados para escribir una llamada a mano por cada uno, y una lista escrita a mano se
 * desincroniza en silencio en cuanto alguien añada un endpoint.
 *
 * El archivo dorado es el **mismo** que verificaba Retrofit: una conversión que cambie un path, un
 * verbo, pierda una query o pierda el body falla aquí sin reescribir ninguna expectativa.
 */
class ContratoKtorTest {

    private val enviadas = mutableListOf<HttpRequestData>()

    private val cliente: HttpClient = run {
        val engine = MockEngine { peticion ->
            enviadas += peticion
            respond("{}", HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()))
        }
        crearAulaFelisHttpClient(engine, "https://aulafelis.test/", { "jwt" }, { null })
    }

    private val implementaciones: List<Any> = listOf(
        AdministracionApiKtor(cliente),
        AprobacionApiKtor(cliente),
        AsistenciaAdminApiKtor(cliente),
        AsistenciaApiKtor(cliente),
        AsistenciaCursoApiKtor(cliente),
        AuthApiKtor(cliente),
        AyudaAdminApiKtor(cliente),
        AyudaApiKtor(cliente),
        BlobStorageApiKtor(cliente),
        CalificacionesApiKtor(cliente),
        CapabilitiesCatalogApiKtor(cliente),
        CierreAsistenciaApiKtor(cliente),
        ConfiguracionApiKtor(cliente),
        ConfiguracionCalificacionApiKtor(cliente),
        ContenidoCursoApiKtor(cliente),
        CursosApiKtor(cliente),
        EmailOutboxApiKtor(cliente),
        EstudianteContenidoApiKtor(cliente),
        EstudianteCursoApiKtor(cliente),
        EventosCalendarioApiKtor(cliente),
        ExplicacionAdminApiKtor(cliente),
        ExplicacionesApiKtor(cliente),
        GrupoContenidoApiKtor(cliente),
        HorarioApiKtor(cliente),
        JustificacionAsistenciaApiKtor(cliente),
        MensajeriaApiKtor(cliente),
        NotificacionesAdminApiKtor(cliente),
        NotificacionesApiKtor(cliente),
        PasswordRecoveryApiKtor(cliente),
        PeriodoAcademicoApiKtor(cliente),
        PermisosGestionApiKtor(cliente),
        PermisosSaludApiKtor(cliente),
        ProfesorApiKtor(cliente),
        ProfesorCursoApiKtor(cliente),
        ProfesorSalonApiKtor(cliente),
        ReportesRendimientoApiKtor(cliente),
        ReportesUsuarioApiKtor(cliente),
        RolesApiKtor(cliente),
        SalonesApiKtor(cliente),
        UsuariosApiKtor(cliente),
        VideoconferenciaApiKtor(cliente),

    )

    /** Describe la request que salió, en el mismo vocabulario que una línea del dorado. */
    private fun requestReal(r: HttpRequestData): String {
        val partes = buildList {
            r.url.parameters.names().forEach { add("QUERY:$it") }
            if (r.body !is OutgoingContent.NoContent) add("BODY")
        }
        return (listOf(r.method.value, r.url.encodedPath.removePrefix("/")) + partes).joinToString(" ")
    }

    /**
     * La línea del dorado traducida a lo mismo. Los `PATH:` desaparecen (ya están dentro de la
     * ruta) y `MULTIPART` cuenta como `BODY`: el dorado los distinguía porque Retrofit los anotaba
     * distinto, pero por el cable ambos son "hay cuerpo".
     */
    private fun requestEsperada(linea: ContratoDorado.Linea): String {
        val partes = linea.partes
            .filter { it == "BODY" || it == "MULTIPART" || it.startsWith("QUERY:") }
            .map { if (it == "MULTIPART") "BODY" else it }
        return (listOf(linea.verbo, linea.ruta) + partes).joinToString(" ")
    }

    /**
     * Compara descripciones tolerando los `{parametro}` de la ruta: el valor concreto que rellena
     * un `@Path` depende del tipo (`CENTINELA` para String, `1` para Int) y no aporta nada. Lo que
     * importa es que haya exactamente un segmento donde el dorado espera un parámetro.
     */
    private fun coinciden(esperada: String, real: String): Boolean {
        val e = esperada.split(" ")
        val r = real.split(" ")
        if (e.size != r.size) return false
        if (e.drop(2) != r.drop(2) || e[0] != r[0]) return false
        val rutaE = e[1].split("/")
        val rutaR = r[1].split("/")
        return rutaE.size == rutaR.size &&
            rutaE.zip(rutaR).all { (seg, real) -> seg.startsWith("{") || seg == real }
    }

    @Test
    fun `las implementaciones Ktor mandan las requests del contrato`() = runTest {
        val dorado = ContratoDorado.leer()
        val divergentes = mutableListOf<String>()
        val ejercitados = mutableSetOf<String>()

        implementaciones.forEach { impl ->
            val interfaz = impl::class.simpleName!!.removeSuffix("Ktor")
            impl::class.memberFunctions
                .filter { it.isSuspend }
                .forEach { metodo ->
                    val nombre = "$interfaz.${metodo.name}"
                    val esperada = dorado[nombre] ?: run {
                        divergentes += "$nombre: no está en el dorado"
                        return@forEach
                    }

                    val args = metodo.parameters.drop(1).map { ArgumentosDePrueba.para(it.type) }
                    metodo.isAccessible = true
                    // La deserialización se ignora a propósito: el MockEngine responde `{}` y
                    // muchos DTO tienen campos obligatorios. Lo que se verifica es lo que sale.
                    val antes = enviadas.size
                    runCatching { metodo.callSuspend(impl, *args.toTypedArray()) }

                    if (enviadas.size == antes) {
                        divergentes += "$nombre: no llegó a mandar ninguna request"
                        return@forEach
                    }
                    ejercitados += nombre

                    val real = requestReal(enviadas.last())
                    if (!coinciden(requestEsperada(esperada), real)) {
                        divergentes += "$nombre\n  dorado: ${requestEsperada(esperada)}\n  real  : $real"
                    }
                }
        }

        assertTrue("Contrato cambiado:\n${divergentes.joinToString("\n")}", divergentes.isEmpty())

        val sinEjercitar = dorado.keys - ejercitados
        assertTrue("Endpoints del dorado que nadie ejercitó: $sinEjercitar", sinEjercitar.isEmpty())
        assertEquals(ContratoDorado.TOTAL_ENDPOINTS, ejercitados.size)
    }

    @Test
    fun `el cuerpo JSON viaja con su Content-Type`() = runTest {
        // Sin `contentType`, ContentNegotiation no serializa y el backend responde 415.
        val impl = implementaciones.first { it::class.simpleName == "AuthApiKtor" }
        val login = impl::class.memberFunctions.first { it.name == "login" }
        runCatching { login.callSuspend(impl, ArgumentosDePrueba.para(login.parameters[1].type)) }

        val tipo = enviadas.last().body.contentType?.withoutParameters()
        assertTrue("Content-Type inesperado: $tipo", tipo == ContentType.Application.Json)
    }
}
