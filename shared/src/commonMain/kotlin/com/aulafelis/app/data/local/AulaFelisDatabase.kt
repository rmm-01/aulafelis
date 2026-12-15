package com.aulafelis.app.data.local

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import com.aulafelis.app.data.local.dao.AsistenciaDao
import com.aulafelis.app.data.local.dao.CalificacionDao
import com.aulafelis.app.data.local.dao.HorarioDao
import com.aulafelis.app.data.local.dao.NotificacionDao
import com.aulafelis.app.data.local.dao.RespuestaCacheDao
import com.aulafelis.app.data.local.entity.RespuestaCacheEntity
import com.aulafelis.app.data.local.entity.AsistenciaDetalleEntity
import com.aulafelis.app.data.local.entity.AsistenciaResumenEntity
import com.aulafelis.app.data.local.entity.CalificacionEstudianteEntity
import com.aulafelis.app.data.local.entity.CalificacionPromedioEntity
import com.aulafelis.app.data.local.entity.HijoApoderadoEntity
import com.aulafelis.app.data.local.entity.HorarioEntity
import com.aulafelis.app.data.local.entity.NotificacionEntity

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
@ConstructedBy(AulaFelisDatabaseConstructor::class)
abstract class AulaFelisDatabase : RoomDatabase() {
    abstract fun asistenciaDao(): AsistenciaDao
    abstract fun horarioDao(): HorarioDao
    abstract fun notificacionDao(): NotificacionDao
    abstract fun calificacionDao(): CalificacionDao
    abstract fun respuestaCacheDao(): RespuestaCacheDao
}

/**
 * Fábrica de la implementación generada. La escribe KSP, un `actual` por target.
 *
 * En Android sobraba: Room encontraba `AulaFelisDatabase_Impl` por reflexión desde el nombre de la
 * clase. En Kotlin/Native no hay reflexión de ese tipo, así que la referencia tiene que existir en
 * el binario en tiempo de compilación — de ahí este `expect`.
 *
 * El `@Suppress` es la línea que la propia documentación de Room indica: el `actual` no está en el
 * código fuente y el compilador, que solo mira las fuentes, lo daría por ausente.
 */
@Suppress("NO_ACTUAL_FOR_EXPECT", "KotlinNoActualForExpect")
expect object AulaFelisDatabaseConstructor : RoomDatabaseConstructor<AulaFelisDatabase> {
    override fun initialize(): AulaFelisDatabase
}
