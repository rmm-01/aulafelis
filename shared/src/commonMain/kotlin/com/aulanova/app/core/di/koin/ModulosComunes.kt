package com.aulanova.app.core.di.koin

import com.aulanova.app.core.informativo.ModoInformativoController
import com.aulanova.app.data.local.AulaNovaDatabase
import com.aulanova.app.data.network.api.*
import com.aulanova.app.data.network.ktor.api.*
import com.aulanova.app.data.repository.AsistenciaOfflineRepository
import com.aulanova.app.data.repository.AuthRepositoryImpl
import com.aulanova.app.data.repository.CalificacionOfflineRepository
import com.aulanova.app.data.repository.HorarioOfflineRepository
import com.aulanova.app.data.repository.NotificacionOfflineRepository
import com.aulanova.app.data.repository.PermisosRepositoryImpl
import com.aulanova.app.data.repository.RolRepositoryImpl
import com.aulanova.app.domain.repository.AuthRepository
import com.aulanova.app.domain.repository.PermisosRepository
import com.aulanova.app.domain.repository.RolRepository
import org.koin.dsl.module

/**
 * La parte del grafo que no es de ninguna plataforma: los 40 `Api`, los repositorios y los DAO.
 *
 * Estaban en `:app` por herencia de Hilt, no porque dependieran de Android — ninguna de estas
 * declaraciones nombra un `Context`. El costo de dejarlas ahí solo se ve al añadir la segunda
 * plataforma: iOS tendría que repetir 49 líneas y mantenerlas sincronizadas a mano.
 *
 * Lo que **sí** se queda en cada plataforma es lo que de verdad cambia: el `HttpClient` (engine y
 * `BASE_URL`), la construcción de la base de Room, los almacenes de disco y los servicios nativos.
 * Esa es la línea de corte, y es la misma que ya usaba `:shared` para todo lo demás.
 *
 * Los tres módulos se declaran por separado en vez de en uno solo porque `moduloDaos` y
 * `moduloRepositorios` dependen de cosas que aporta la plataforma (`AulaNovaDatabase`, `HttpClient`),
 * y tenerlos partidos deja ver de un vistazo qué necesita cada uno.
 */

/**
 * Las 40 `Api`, todas `single<XApi> { XApiKtor(get()) }`.
 *
 * El `get()` es el `HttpClient`, que **no** se declara aquí: lo pone la plataforma, porque el
 * engine (OkHttp / Darwin) y la URL base son lo único distinto entre las dos. Los `XApiKtor` solo
 * saben de rutas y DTOs.
 */
val moduloApis = module {
    single<AdministracionApi> { AdministracionApiKtor(get()) }
    single<AprobacionApi> { AprobacionApiKtor(get()) }
    single<AsistenciaAdminApi> { AsistenciaAdminApiKtor(get()) }
    single<AsistenciaApi> { AsistenciaApiKtor(get()) }
    single<AsistenciaCursoApi> { AsistenciaCursoApiKtor(get()) }
    single<AuthApi> { AuthApiKtor(get()) }
    single<AyudaAdminApi> { AyudaAdminApiKtor(get()) }
    single<AyudaApi> { AyudaApiKtor(get()) }
    single<BlobStorageApi> { BlobStorageApiKtor(get()) }
    single<CalificacionesApi> { CalificacionesApiKtor(get()) }
    single<CapabilitiesCatalogApi> { CapabilitiesCatalogApiKtor(get()) }
    single<CierreAsistenciaApi> { CierreAsistenciaApiKtor(get()) }
    single<ConfiguracionApi> { ConfiguracionApiKtor(get()) }
    single<ConfiguracionCalificacionApi> { ConfiguracionCalificacionApiKtor(get()) }
    single<ContenidoCursoApi> { ContenidoCursoApiKtor(get()) }
    single<CursosApi> { CursosApiKtor(get()) }
    single<EmailOutboxApi> { EmailOutboxApiKtor(get()) }
    single<EstudianteContenidoApi> { EstudianteContenidoApiKtor(get()) }
    single<EstudianteCursoApi> { EstudianteCursoApiKtor(get()) }
    single<EventosCalendarioApi> { EventosCalendarioApiKtor(get()) }
    single<ExplicacionAdminApi> { ExplicacionAdminApiKtor(get()) }
    single<ExplicacionesApi> { ExplicacionesApiKtor(get()) }
    single<GrupoContenidoApi> { GrupoContenidoApiKtor(get()) }
    single<HorarioApi> { HorarioApiKtor(get()) }
    single<JustificacionAsistenciaApi> { JustificacionAsistenciaApiKtor(get()) }
    single<MensajeriaApi> { MensajeriaApiKtor(get()) }
    single<NotificacionesAdminApi> { NotificacionesAdminApiKtor(get()) }
    single<NotificacionesApi> { NotificacionesApiKtor(get()) }
    single<PasswordRecoveryApi> { PasswordRecoveryApiKtor(get()) }
    single<PeriodoAcademicoApi> { PeriodoAcademicoApiKtor(get()) }
    single<PermisosGestionApi> { PermisosGestionApiKtor(get()) }
    single<PermisosSaludApi> { PermisosSaludApiKtor(get()) }
    single<ProfesorApi> { ProfesorApiKtor(get()) }
    single<ProfesorCursoApi> { ProfesorCursoApiKtor(get()) }
    single<ProfesorSalonApi> { ProfesorSalonApiKtor(get()) }
    single<ReportesRendimientoApi> { ReportesRendimientoApiKtor(get()) }
    single<ReportesUsuarioApi> { ReportesUsuarioApiKtor(get()) }
    single<RolesApi> { RolesApiKtor(get()) }
    single<SalonesApi> { SalonesApiKtor(get()) }
    single<UsuariosApi> { UsuariosApiKtor(get()) }
    single<VideoconferenciaApi> { VideoconferenciaApiKtor(get()) }
}

/**
 * Los DAO de Room, sacados de la [AulaNovaDatabase] ya construida.
 *
 * La base sí la construye cada plataforma (`crearBaseDatos`), porque el driver y la ruta del
 * archivo son distintos; los DAO son código generado por KSP a partir de las mismas interfaces.
 */
val moduloDaos = module {
    single { get<AulaNovaDatabase>().asistenciaDao() }
    single { get<AulaNovaDatabase>().horarioDao() }
    single { get<AulaNovaDatabase>().notificacionDao() }
    single { get<AulaNovaDatabase>().calificacionDao() }
    single { get<AulaNovaDatabase>().respuestaCacheDao() }
}

/**
 * Repositorios. Los tres primeros eran `@Binds` (interfaz → impl); los cuatro offline son clases
 * concretas que los ViewModels inyectan directamente.
 */
val moduloRepositorios = module {
    single<AuthRepository> { AuthRepositoryImpl(get(), get(), get(), get(), get()) }
    single<PermisosRepository> { PermisosRepositoryImpl(get(), get(), get()) }
    single { com.aulanova.app.ui.home.MenuDelUsuario(get(), get()) }
    single { com.aulanova.app.ui.navegacion.NoLeidosMensajes(get()) }
    single<RolRepository> { RolRepositoryImpl(get()) }
    single { com.aulanova.app.data.repository.CacheRespuestas(get()) }
    single { com.aulanova.app.data.repository.DatosLocales(get(), get(), get(), get(), get()) }
    single { AsistenciaOfflineRepository(get(), get()) }
    single { CalificacionOfflineRepository(get(), get()) }
    single { HorarioOfflineRepository(get(), get()) }
    single { NotificacionOfflineRepository(get(), get()) }
    single { ModoInformativoController(get()) }
}
