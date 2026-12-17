package cl.duoc.syncpass.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ProyectoEntity::class,
        ActividadEntity::class,
        AsignacionEntity::class,
        InscripcionEntity::class,
        AsistenciaEntity::class,
        EncuestaEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class SyncPassDatabase : RoomDatabase() {
    abstract fun catalogoDao(): CatalogoDao
    abstract fun transaccionDao(): TransaccionDao

    companion object {
        fun crear(contexto: Context): SyncPassDatabase =
            Room.databaseBuilder(contexto.applicationContext, SyncPassDatabase::class.java, "syncpass.db")
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
    }
}
