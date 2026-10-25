package cl.duoc.aquacheck.data

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import cl.duoc.aquacheck.model.PreChequeo

@Database(entities = [PreChequeo::class], version = 2, exportSchema = false) // Versión actualizada
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dao(): PreChequeoDao
}