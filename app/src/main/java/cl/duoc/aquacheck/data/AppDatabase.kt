package cl.duoc.aquacheck.data

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import cl.duoc.aquacheck.model.Bitacora
import cl.duoc.aquacheck.model.PreChequeo

@Database(
    entities = [PreChequeo::class, Bitacora::class, Sincronizacion::class, OperacionSync::class],
    version = 4,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dao(): PreChequeoDao
    internal abstract fun syncDao(): SyncDao
}
