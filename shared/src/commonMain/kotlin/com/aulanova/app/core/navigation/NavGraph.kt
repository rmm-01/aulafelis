package com.aulanova.app.core.navigation

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import androidx.savedstate.read
import com.aulanova.app.ui.asistencia.AsistenciaCursoEstudianteScreen
import com.aulanova.app.ui.asistencia.AsistenciaCursoScreen
import com.aulanova.app.ui.asistencia.AsistenciaScreen
import com.aulanova.app.ui.asistencia.DirectorAsistenciaScreen
import com.aulanova.app.ui.auth.LoginScreen
import com.aulanova.app.ui.auth.CambiarContrasenaScreen
import com.aulanova.app.ui.settings.SettingsScreen
import com.aulanova.app.ui.auth.RecuperarContrasenaScreen
import com.aulanova.app.ui.calificaciones.CalificacionesScreen
import com.aulanova.app.ui.mensajeria.MensajeriaScreen
import com.aulanova.app.ui.foro.ForoScreen
import com.aulanova.app.ui.permisos.PermisosSaludScreen
import com.aulanova.app.ui.cursos.CursosScreen
import com.aulanova.app.ui.home.HomeScreen
import com.aulanova.app.ui.horario.HorarioScreen
import com.aulanova.app.ui.notificaciones.NotificacionesScreen
import com.aulanova.app.ui.contenido.ContenidoCursoScreen
import com.aulanova.app.ui.cierre.CierreAsistenciaScreen
import com.aulanova.app.ui.settings.SesionesScreen
import com.aulanova.app.ui.gap.GapAsistenciaScreen
import com.aulanova.app.ui.salones.SalonesScreen
import com.aulanova.app.ui.usuarios.UsuariosScreen
import com.aulanova.app.ui.onboarding.OnboardingScreen
import com.aulanova.app.ui.vercomo.ViewAsPickerScreen
import com.aulanova.app.ui.vercomo.ViewAsMenuScreen
import com.aulanova.app.ui.common.ViewAsAware

private val slideIn  = slideInHorizontally(tween(300)) { it }
private val slideOut = slideOutHorizontally(tween(300)) { -it }
private val slideInBack  = slideInHorizontally(tween(300)) { -it }
private val slideOutBack = slideOutHorizontally(tween(300)) { it }
private val fadeIn  = fadeIn(tween(250))
private val fadeOut = fadeOut(tween(200))

@Composable
fun NavGraph(navController: NavHostController, startDestination: String, onOnboardingComplete: () -> Unit = {}, modifier: androidx.compose.ui.Modifier = androidx.compose.ui.Modifier) {
    NavHost(
        navController    = navController,
        startDestination = startDestination,
        modifier         = modifier,
        enterTransition  = { slideIn + fadeIn },
        exitTransition   = { slideOut + fadeOut },
        popEnterTransition  = { slideInBack + fadeIn },
        popExitTransition   = { slideOutBack + fadeOut }
    ) {
        composable(NavRoutes.ONBOARDING) {
            OnboardingScreen(onFinish = {
                onOnboardingComplete()
                navController.navigate(NavRoutes.LOGIN) {
                    popUpTo(NavRoutes.ONBOARDING) { inclusive = true }
                }
            })
        }
        composable(NavRoutes.LOGIN) {
            LoginScreen(
                onLoginSuccess = {
                    navController.navigate(NavRoutes.HOME) {
                        popUpTo(NavRoutes.LOGIN) { inclusive = true }
                    }
                },
                onForgotPassword = {
                    navController.navigate(NavRoutes.RECUPERAR_CONTRASENA)
                }
            )
        }
        composable(NavRoutes.RECUPERAR_CONTRASENA) {
            RecuperarContrasenaScreen(onBack = { navController.popBackStack() })
        }
        composable(NavRoutes.SETTINGS) {
            SettingsScreen(
                onBack = { navController.popBackStack() },
                onCambiarContrasena = { navController.navigate(NavRoutes.CAMBIAR_CONTRASENA) },
                onSeguridad = { navController.navigate(NavRoutes.SESIONES) },
                onReportarProblema = { navController.navigate(NavRoutes.REPORTAR_PROBLEMA) },
                onLogout = {
                    navController.navigate(NavRoutes.LOGIN) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }
        composable(NavRoutes.SESIONES) {
            SesionesScreen(onBack = { navController.popBackStack() })
        }
        composable(NavRoutes.REPORTAR_PROBLEMA) {
            com.aulanova.app.ui.reportes.ReportesUsuarioScreen(
                onBack = { navController.popBackStack() }
            )
        }
        composable(NavRoutes.ASISTENCIA_SALONES_PROFESOR) {
            com.aulanova.app.ui.asistencia.ProfesorAsistenciaSalonesScreen(
                onBack = { navController.popBackStack() }
            )
        }
        composable(NavRoutes.MI_ASISTENCIA_PROFESOR) {
            com.aulanova.app.ui.asistencia.MiAsistenciaProfesorScreen(
                onBack = { navController.popBackStack() }
            )
        }
        composable(NavRoutes.MIS_ESTUDIANTES) {
            ViewAsAware(onSalir = { navController.navigate(NavRoutes.HOME) { popUpTo(NavRoutes.HOME) { inclusive = true } } }) {
                com.aulanova.app.ui.profesor.MisEstudiantesScreen(
                    onBack = { navController.popBackStack() }
                )
            }
        }
        composable(NavRoutes.APROBACION) {
            com.aulanova.app.ui.aprobacion.AprobacionScreen(
                onBack = { navController.popBackStack() },
                onNavigate = { ruta -> navController.navegarDesdeMenu(ruta) }
            )
        }
        composable(NavRoutes.JUSTIFICACION_ASISTENCIA_BANDEJA) {
            com.aulanova.app.ui.asistencia.JustificacionAsistenciaBandejaScreen(
                onBack = { navController.popBackStack() }
            )
        }
        composable(NavRoutes.VIDEOCONFERENCIAS) {
            com.aulanova.app.ui.videoconferencias.VideoconferenciasScreen(
                onBack = { navController.popBackStack() }
            )
        }
        composable(NavRoutes.PERIODOS_ACADEMICOS) {
            com.aulanova.app.ui.periodo.PeriodoAcademicoScreen(
                onBack = { navController.popBackStack() }
            )
        }
        composable(NavRoutes.EVENTOS_CALENDARIO) {
            com.aulanova.app.ui.eventos.EventosCalendarioScreen(
                onBack = { navController.popBackStack() }
            )
        }
        composable(NavRoutes.NOTIFICACIONES_ADMIN) {
            com.aulanova.app.ui.notificaciones.NotificacionesAdminScreen(
                onBack = { navController.popBackStack() }
            )
        }
        composable(NavRoutes.CAMBIAR_CONTRASENA) {
            CambiarContrasenaScreen(onBack = { navController.popBackStack() })
        }
        composable(NavRoutes.HOME) {
            HomeScreen(
                onLogout = {
                    navController.navigate(NavRoutes.LOGIN) {
                        popUpTo(NavRoutes.HOME) { inclusive = true }
                    }
                },
                onSettings = {
                    navController.navigate(NavRoutes.SETTINGS)
                },
                onNavigate = { ruta -> navController.navegarDesdeMenu(ruta) }
            )
        }
        composable(NavRoutes.MAS) {
            com.aulanova.app.ui.home.MasScreen(
                onNavigate = { ruta -> navController.navegarDesdeMenu(ruta) },
                onSettings = { navController.navigate(NavRoutes.SETTINGS) }
            )
        }
        composable(NavRoutes.ASISTENCIA) {
            AsistenciaScreen(onBack = { navController.popBackStack() })
        }
        composable(NavRoutes.ASISTENCIA_CURSO) {
            ViewAsAware(onSalir = { navController.navigate(NavRoutes.HOME) { popUpTo(NavRoutes.HOME) { inclusive = true } } }) {
                AsistenciaCursoScreen(onBack = { navController.popBackStack() })
            }
        }
        composable(NavRoutes.ASISTENCIA_CURSO_ESTUDIANTE) {
            AsistenciaCursoEstudianteScreen(onBack = { navController.popBackStack() })
        }
        composable(NavRoutes.ASISTENCIA_DIRECTOR) {
            DirectorAsistenciaScreen(onBack = { navController.popBackStack() })
        }
        composable(NavRoutes.HORARIO) {
            HorarioScreen(
                onBack = { navController.popBackStack() },
                onVerContenido = { horarioId -> navController.navigate(NavRoutes.contenidoCurso(horarioId)) },
                onEscribirProfesor = { profesorNombre -> navController.navigate(NavRoutes.mensajeria(profesorNombre)) }
            )
        }
        composable(
            route = NavRoutes.CONTENIDO_CURSO,
            arguments = listOf(navArgument("horarioId") { type = NavType.IntType })
        ) { backStack ->
            // `arguments` ya no es un `Bundle` sino un `SavedState`, que se lee dentro de un
            // bloque `read`. En Android `SavedState` es un typealias de `Bundle`, asi que en
            // tiempo de ejecucion no cambia nada.
            val horarioId = backStack.arguments?.read { getInt("horarioId") } ?: return@composable
            ViewAsAware(onSalir = { navController.navigate(NavRoutes.HOME) { popUpTo(NavRoutes.HOME) { inclusive = true } } }) {
                ContenidoCursoScreen(
                    horarioId = horarioId,
                    onBack = { navController.popBackStack() },
                    onVerRendimiento = { cursoContenidoId -> navController.navigate(NavRoutes.rendimientoCurso(cursoContenidoId)) }
                )
            }
        }
        composable(NavRoutes.NOTIFICACIONES) {
            NotificacionesScreen(onBack = { navController.popBackStack() })
        }
        composable(NavRoutes.USUARIOS) {
            UsuariosScreen(onBack = { navController.popBackStack() })
        }
        composable(NavRoutes.CURSOS) {
            CursosScreen(onBack = { navController.popBackStack() })
        }
        composable(NavRoutes.SALONES) {
            SalonesScreen(onBack = { navController.popBackStack() })
        }
        composable(NavRoutes.CALIFICACIONES) {
            ViewAsAware(onSalir = { navController.navigate(NavRoutes.HOME) { popUpTo(NavRoutes.HOME) { inclusive = true } } }) {
                CalificacionesScreen(onBack = { navController.popBackStack() })
            }
        }
        composable(
            route = NavRoutes.MENSAJERIA,
            arguments = listOf(navArgument("profesorNombre") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            })
        ) {
            MensajeriaScreen(onBack = { navController.popBackStack() })
        }
        composable(NavRoutes.PERMISOS_SALUD) {
            PermisosSaludScreen(onBack = { navController.popBackStack() })
        }
        composable(NavRoutes.FORO) {
            ForoScreen(onBack = { navController.popBackStack() })
        }
        composable(NavRoutes.GAP_ASISTENCIA) {
            GapAsistenciaScreen(onBack = { navController.popBackStack() })
        }
        composable(NavRoutes.CIERRE_ASISTENCIA) {
            CierreAsistenciaScreen(onBack = { navController.popBackStack() })
        }
        composable(NavRoutes.CALENDARIO) {
            com.aulanova.app.ui.calendario.CalendarioScreen(
                onBack = { navController.popBackStack() }
            )
        }
        composable(NavRoutes.ADMINISTRACION) {
            com.aulanova.app.ui.administracion.AdministracionScreen(
                onBack = { navController.popBackStack() },
                onAsignarSalones = { profesorId -> navController.navigate(NavRoutes.profesorSalon(profesorId)) },
                onAsignarCursos = { profesorId -> navController.navigate(NavRoutes.profesorCurso(profesorId)) }
            )
        }
        composable(NavRoutes.ASISTENCIA_ADMIN) {
            com.aulanova.app.ui.asistenciaadmin.AsistenciaAdminScreen(
                onBack = { navController.popBackStack() }
            )
        }
        composable(NavRoutes.GESTION_PERMISOS) {
            com.aulanova.app.ui.permisosgestion.PermisosGestionScreen(
                onBack = { navController.popBackStack() }
            )
        }
        composable(NavRoutes.VISTAS_PERMISOS) {
            com.aulanova.app.ui.permisosgestion.VistasScreen(
                onBack = { navController.popBackStack() }
            )
        }
        composable(NavRoutes.CONFIG_CALIFICACIONES) {
            com.aulanova.app.ui.configuracion.ConfiguracionCalificacionScreen(
                onBack = { navController.popBackStack() }
            )
        }
        composable(
            route = NavRoutes.PROFESOR_SALON,
            arguments = listOf(navArgument("profesorId") { type = NavType.IntType })
        ) {
            com.aulanova.app.ui.salones.ProfesorSalonScreen(
                onBack = { navController.popBackStack() }
            )
        }
        composable(NavRoutes.MI_RENDIMIENTO) {
            com.aulanova.app.ui.rendimiento.MiRendimientoScreen(
                onBack = { navController.popBackStack() }
            )
        }
        composable(NavRoutes.RENDIMIENTO_ADMIN) {
            com.aulanova.app.ui.rendimiento.RendimientoAdminScreen(
                onBack = { navController.popBackStack() },
                onVerCurso = { cursoContenidoId -> navController.navigate(NavRoutes.rendimientoCurso(cursoContenidoId)) }
            )
        }
        composable(NavRoutes.EXPLICACIONES_ADMIN) {
            com.aulanova.app.ui.explicaciones.ExplicacionesAdminScreen(
                onBack = { navController.popBackStack() }
            )
        }
        composable(
            route = NavRoutes.RENDIMIENTO_CURSO,
            arguments = listOf(navArgument("cursoContenidoId") { type = NavType.IntType })
        ) { backStack ->
            val cursoContenidoId = backStack.arguments?.read { getInt("cursoContenidoId") } ?: return@composable
            com.aulanova.app.ui.rendimiento.RendimientoCursoScreen(
                cursoContenidoId = cursoContenidoId,
                onBack = { navController.popBackStack() }
            )
        }
        composable(NavRoutes.AYUDA) {
            com.aulanova.app.ui.ayuda.AyudaScreen(
                onBack = { navController.popBackStack() }
            )
        }
        composable(
            route = NavRoutes.PROFESOR_CURSO,
            arguments = listOf(navArgument("profesorId") { type = NavType.IntType })
        ) {
            com.aulanova.app.ui.cursos.ProfesorCursoScreen(
                onBack = { navController.popBackStack() }
            )
        }
        composable(NavRoutes.VER_COMO_PICKER) {
            ViewAsPickerScreen(
                onBack = { navController.popBackStack() },
                onIniciado = {
                    navController.navigate(NavRoutes.VER_COMO_MENU) {
                        popUpTo(NavRoutes.VER_COMO_PICKER) { inclusive = true }
                    }
                }
            )
        }
        composable(NavRoutes.VER_COMO_MENU) {
            ViewAsMenuScreen(
                onBack = { navController.popBackStack() },
                onNavigate = { ruta ->
                    when (ruta) {
                        "calificaciones"   -> navController.navigate(NavRoutes.CALIFICACIONES)
                        "asistencia_curso" -> navController.navigate(NavRoutes.ASISTENCIA_CURSO)
                        "mis_estudiantes"  -> navController.navigate(NavRoutes.MIS_ESTUDIANTES)
                    }
                }
            )
        }
    }
}

/** Abre la pantalla de un ítem del menú (`MenuItem.ruta`). Lo usan Inicio y Más. */
fun NavHostController.navegarDesdeMenu(ruta: String) {
    val navController = this
        when (ruta) {
            "asistencia"          -> navController.navigate(NavRoutes.ASISTENCIA)
            "asistencia_director" -> navController.navigate(NavRoutes.ASISTENCIA_DIRECTOR)
            "asistencia_curso"    -> navController.navigate(NavRoutes.ASISTENCIA_CURSO)
            "asistencia_salones_profesor" -> navController.navigate(NavRoutes.ASISTENCIA_SALONES_PROFESOR)
            "asistencia_curso_est" -> navController.navigate(NavRoutes.ASISTENCIA_CURSO_ESTUDIANTE)
            "horario"             -> navController.navigate(NavRoutes.HORARIO)
            "notificaciones"      -> navController.navigate(NavRoutes.NOTIFICACIONES)
            "usuarios"            -> navController.navigate(NavRoutes.USUARIOS)
            "cursos"              -> navController.navigate(NavRoutes.CURSOS)
            "salones"             -> navController.navigate(NavRoutes.SALONES)
            "calificaciones"      -> navController.navigate(NavRoutes.CALIFICACIONES)
            "mensajeria"          -> navController.navigate(NavRoutes.mensajeria())
            "permisos-salud"      -> navController.navigate(NavRoutes.PERMISOS_SALUD)
            "foro"                -> navController.navigate(NavRoutes.FORO)
            "gap_asistencia"      -> navController.navigate(NavRoutes.GAP_ASISTENCIA)
            "cierre_asistencia"   -> navController.navigate(NavRoutes.CIERRE_ASISTENCIA)
            "mis_estudiantes"     -> navController.navigate(NavRoutes.MIS_ESTUDIANTES)
            "aprobacion"          -> navController.navigate(NavRoutes.APROBACION)
            "justificacion_asistencia_bandeja" -> navController.navigate(NavRoutes.JUSTIFICACION_ASISTENCIA_BANDEJA)
            "videoconferencias"   -> navController.navigate(NavRoutes.VIDEOCONFERENCIAS)
            "mi_asistencia_profesor" -> navController.navigate(NavRoutes.MI_ASISTENCIA_PROFESOR)
            "periodos_academicos" -> navController.navigate(NavRoutes.PERIODOS_ACADEMICOS)
            "eventos_calendario"  -> navController.navigate(NavRoutes.EVENTOS_CALENDARIO)
            "notificaciones_admin" -> navController.navigate(NavRoutes.NOTIFICACIONES_ADMIN)
            "config_calificaciones" -> navController.navigate(NavRoutes.CONFIG_CALIFICACIONES)
            "calendario"          -> navController.navigate(NavRoutes.CALENDARIO)
            "administracion"      -> navController.navigate(NavRoutes.ADMINISTRACION)
            "gestion_permisos"    -> navController.navigate(NavRoutes.GESTION_PERMISOS)
            "vistas_permisos"     -> navController.navigate(NavRoutes.VISTAS_PERMISOS)
            "asistencia_admin"    -> navController.navigate(NavRoutes.ASISTENCIA_ADMIN)
            "mi_rendimiento"      -> navController.navigate(NavRoutes.MI_RENDIMIENTO)
            "rendimiento_admin"   -> navController.navigate(NavRoutes.RENDIMIENTO_ADMIN)
            "explicaciones_admin" -> navController.navigate(NavRoutes.EXPLICACIONES_ADMIN)
            "ayuda"               -> navController.navigate(NavRoutes.AYUDA)
            "ver_como"            -> navController.navigate(NavRoutes.VER_COMO_PICKER)
            // Rutas con argumento que arma Home (p. ej. un pendiente del estudiante).
            else -> if (ruta.startsWith("contenido_curso/")) navController.navigate(ruta)
        }
}
