package com.aulanova.app.core.di.koin

import com.aulanova.app.ui.administracion.*
import com.aulanova.app.ui.aprobacion.*
import com.aulanova.app.ui.asistencia.*
import com.aulanova.app.ui.asistenciaadmin.*
import com.aulanova.app.ui.auth.*
import com.aulanova.app.ui.ayuda.*
import com.aulanova.app.ui.calendario.*
import com.aulanova.app.ui.calificaciones.*
import com.aulanova.app.ui.cierre.*
import com.aulanova.app.ui.common.*
import com.aulanova.app.ui.configuracion.*
import com.aulanova.app.ui.contenido.*
import com.aulanova.app.ui.cursos.*
import com.aulanova.app.ui.eventos.*
import com.aulanova.app.ui.explicaciones.*
import com.aulanova.app.ui.foro.*
import com.aulanova.app.ui.gap.*
import com.aulanova.app.ui.home.*
import com.aulanova.app.ui.horario.*
import com.aulanova.app.ui.mensajeria.*
import com.aulanova.app.ui.notificaciones.*
import com.aulanova.app.ui.periodo.*
import com.aulanova.app.ui.permisos.*
import com.aulanova.app.ui.permisosgestion.*
import com.aulanova.app.ui.profesor.*
import com.aulanova.app.ui.rendimiento.*
import com.aulanova.app.ui.reportes.*
import com.aulanova.app.ui.salones.*
import com.aulanova.app.ui.settings.*
import com.aulanova.app.ui.usuarios.*
import com.aulanova.app.ui.vercomo.*
import com.aulanova.app.ui.videoconferencias.*
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/**
 * Los 45 ViewModels, el equivalente de `@HiltViewModel`.
 *
 * Se usa `viewModelOf(::Xxx)` en vez de `viewModel { Xxx(get(), get(), ...) }` a propósito: la
 * variante con lambda obliga a escribir un `get()` por parámetro y a mantenerlos en orden, así que
 * añadir una dependencia al constructor y olvidar el `get()` compila y revienta en runtime. La
 * referencia al constructor no puede desincronizarse, y además es la forma que mejor entiende
 * `verify()` en [ModulosKoinTest].
 *
 * `SavedStateHandle` (lo usan `ProfesorCursoViewModel`, `MensajeriaViewModel` y
 * `ProfesorSalonViewModel`) no se declara: Koin lo saca de los `CreationExtras` del propietario
 * del ViewModel, igual que hacía Hilt con `@HiltViewModel`.
 */
val moduloViewModels = module {
    viewModelOf(::ApoderadosAdminViewModel)
    viewModelOf(::AyudaAdminViewModel)
    viewModelOf(::DirectoresAdminViewModel)
    viewModelOf(::EstudiantesAdminViewModel)
    viewModelOf(::ProfesoresAdminViewModel)
    viewModelOf(::AprobacionViewModel)
    viewModelOf(::AsistenciaCursoEstudianteViewModel)
    viewModelOf(::JustificacionAsistenciaBandejaViewModel)
    viewModelOf(::AsistenciaCursoViewModel)
    viewModelOf(::AsistenciaViewModel)
    viewModelOf(::DirectorAsistenciaViewModel)
    viewModelOf(::MiAsistenciaProfesorViewModel)
    viewModelOf(::ProfesorAsistenciaSalonesViewModel)
    viewModelOf(::AsistenciaAdminViewModel)
    viewModelOf(::CambiarContrasenaViewModel)
    viewModelOf(::LoginViewModel)
    viewModelOf(::RecuperarContrasenaViewModel)
    viewModelOf(::AyudaViewModel)
    viewModelOf(::CalendarioViewModel)
    viewModelOf(::CalificacionesViewModel)
    viewModelOf(::CierreAsistenciaViewModel)
    viewModelOf(::ViewAsBannerViewModel)
    viewModelOf(::ViewAsMenuViewModel)
    viewModelOf(::ConfiguracionCalificacionViewModel)
    viewModelOf(::ContenidoCursoViewModel)
    viewModelOf(::CursosViewModel)
    viewModelOf(::ProfesorCursoViewModel)
    viewModelOf(::EventosCalendarioViewModel)
    viewModelOf(::ForoViewModel)
    viewModelOf(::GapAsistenciaViewModel)
    viewModelOf(::HomeViewModel)
    viewModelOf(::MasViewModel)
    viewModelOf(::HorarioViewModel)
    viewModelOf(::VideoconferenciasViewModel)
    viewModelOf(::MensajeriaViewModel)
    viewModelOf(::NotificacionesAdminViewModel)
    viewModelOf(::NotificacionesViewModel)
    viewModelOf(::PeriodoAcademicoViewModel)
    viewModelOf(::PermisosSaludViewModel)
    viewModelOf(::PermisosGestionViewModel)
    viewModelOf(::VistasViewModel)
    viewModelOf(::MisEstudiantesViewModel)
    viewModelOf(::MiRendimientoViewModel)
    viewModelOf(::RendimientoAdminViewModel)
    viewModelOf(::ExplicacionesAdminViewModel)
    viewModelOf(::RendimientoCursoViewModel)
    viewModelOf(::ReportesUsuarioViewModel)
    viewModelOf(::ProfesorSalonViewModel)
    viewModelOf(::SalonesViewModel)
    viewModelOf(::SesionesViewModel)
    viewModelOf(::SettingsViewModel)
    viewModelOf(::UsuariosViewModel)
    viewModelOf(::ViewAsPickerViewModel)
}
