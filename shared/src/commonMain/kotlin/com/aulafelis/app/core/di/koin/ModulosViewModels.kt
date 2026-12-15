package com.aulafelis.app.core.di.koin

import com.aulafelis.app.ui.administracion.*
import com.aulafelis.app.ui.aprobacion.*
import com.aulafelis.app.ui.asistencia.*
import com.aulafelis.app.ui.asistenciaadmin.*
import com.aulafelis.app.ui.auth.*
import com.aulafelis.app.ui.ayuda.*
import com.aulafelis.app.ui.calendario.*
import com.aulafelis.app.ui.calificaciones.*
import com.aulafelis.app.ui.cierre.*
import com.aulafelis.app.ui.common.*
import com.aulafelis.app.ui.configuracion.*
import com.aulafelis.app.ui.contenido.*
import com.aulafelis.app.ui.cursos.*
import com.aulafelis.app.ui.eventos.*
import com.aulafelis.app.ui.explicaciones.*
import com.aulafelis.app.ui.foro.*
import com.aulafelis.app.ui.gap.*
import com.aulafelis.app.ui.home.*
import com.aulafelis.app.ui.horario.*
import com.aulafelis.app.ui.mensajeria.*
import com.aulafelis.app.ui.notificaciones.*
import com.aulafelis.app.ui.periodo.*
import com.aulafelis.app.ui.permisos.*
import com.aulafelis.app.ui.permisosgestion.*
import com.aulafelis.app.ui.profesor.*
import com.aulafelis.app.ui.rendimiento.*
import com.aulafelis.app.ui.reportes.*
import com.aulafelis.app.ui.salones.*
import com.aulafelis.app.ui.settings.*
import com.aulafelis.app.ui.usuarios.*
import com.aulafelis.app.ui.vercomo.*
import com.aulafelis.app.ui.videoconferencias.*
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
