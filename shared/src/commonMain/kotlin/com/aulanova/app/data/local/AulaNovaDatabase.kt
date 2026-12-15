package com.aulanova.app.data.local

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import com.aulanova.app.data.local.dao.AsistenciaDao
import com.aulanova.app.data.local.dao.CalificacionDao
import com.aulanova.app.data.local.dao.HorarioDao
import com.aulanova.app.data.local.dao.NotificacionDao
import com.aulanova.app.data.local.dao.RespuestaCacheDao
import com.aulanova.app.data.local.entity.RespuestaCacheEntity
import com.aulanova.app.data.local.entity.AsistenciaDetalleEntity
import com.aulanova.app.data.local.entity.AsistenciaResumenEntity
import com.aulanova.app.data.local.entity.CalificacionEstudianteEntity
import com.aulanova.app.data.local.entity.CalificacionPromedioEntity
import com.aulanova.app.data.local.entity.HijoApoderadoEntity
import com.aulanova.app.data.local.entity.HorarioEntity
import com.aulanova.app.data.local.entity.NotificacionEntity

@Database(
    entities = [
        AsistenciaDetalleEntity::class,
        AsistenciaResumenEntity::class,
        HijoApoderadoEntity::class,
        HorarioEntity::class,
        NotificacionEntity::class,
        CalificacionEstudianteEntity::class,
        CalificacionPromedioEntity::class,
        RespuestaCacheEntity::class
    ],
    version = 3,
    exportSchema = false
)
@ConstructedBy(AulaNovaDatabaseConstructor::class)
abstract class AulaNovaDatabase : RoomDatabase() {
    abstract fun asistenciaDao(): AsistenciaDao
    abstract fun horarioDao(): HorarioDao
    abstract fun notificacionDao(): NotificacionDao
    abstract fun calificacionDao(): CalificacionDao
    abstract fun respuestaCacheDao(): RespuestaCacheDao
}

/**
 * Fábrica de la implementación generada. La escribe KSP, un `actual` por target.
 *
 * En Android sobraba: Room encontraba `AulaNovaDatabase_Impl` por reflexión desde el nombre de la
 * clase. En Kotlin/Native no hay reflexión de ese tipo, así que la referencia tiene que existir en
 * el binario en tiempo de compilación — de ahí este `expect`.
 *
 * El `@Suppress` es la línea que la propia documentación de Room indica: el `actual` no está en el
 * código fuente y el compilador, que solo mira las fuentes, lo daría por ausente.
 */
@Suppress("NO_ACTUAL_FOR_EXPECT", "KotlinNoActualForExpect")
expect object AulaNovaDatabaseConstructor : RoomDatabaseConstructor<AulaNovaDatabase> {
    override fun initialize(): AulaNovaDatabase
}
