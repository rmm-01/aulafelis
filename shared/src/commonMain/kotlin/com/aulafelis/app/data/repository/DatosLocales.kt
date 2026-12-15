package com.aulafelis.app.data.repository

import com.aulafelis.app.core.logging.Log
import com.aulafelis.app.data.local.dao.RespuestaCacheDao
import com.aulafelis.app.data.local.entity.RespuestaCacheEntity

/**
 * Lo que la app guarda en el teléfono (Room) de un usuario: asistencia, notas, horarios,
 * notificaciones y las respuestas de [CacheRespuestas].
 *
 * Hasta 2026-11-12 ningún camino lo borraba: `limpiarCache()` existía en cada repositorio pero
 * nadie la llamaba, así que en un teléfono compartido el siguiente en entrar podía ver, sin
 * conexión, las notas del anterior. Ahora se borra:
 * - al **cerrar sesión a mano** (el usuario dice "terminé");
 * - al **entrar con otro usuario** ([prepararPara]). No al volver a entrar el mismo tras la
 *   expiración del JWT (cada 3 h): ahí lo guardado es justo lo que se quiere conservar.
 */
class DatosLocales(
    private val asistencia: AsistenciaOfflineRepository,
    private val calificaciones: CalificacionOfflineRepository,
    private val horarios: HorarioOfflineRepository,
    private val notificaciones: NotificacionOfflineRepository,
    private val respuestas: RespuestaCacheDao
) {
    suspend fun borrarTodo() {
        try {
            asistencia.limpiarCache()
            calificaciones.limpiarCache()
            horarios.limpiarCache()
            notificaciones.limpiarCache()
            respuestas.borrarTodo()
        } catch (e: Exception) {
            Log.w("DatosLocales", "No se pudieron borrar los datos locales", e)
        }
    }

    /** Llamar tras un login correcto. [usuario] identifica a la persona (`rol:dni`). */
    suspend fun prepararPara(usuario: String) {
        val dueno = respuestas.get(CLAVE_DUENO)?.json
        if (dueno != usuario) {
            borrarTodo()
            respuestas.guardar(RespuestaCacheEntity(CLAVE_DUENO, usuario, 0))
        }
    }

    private companion object {
        const val CLAVE_DUENO = "__dueno__"
    }
}
