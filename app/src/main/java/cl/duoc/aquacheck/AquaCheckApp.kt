package cl.duoc.aquacheck

import android.app.Application
import androidx.room.Room
import cl.duoc.aquacheck.data.AppDatabase
import cl.duoc.aquacheck.data.PreChequeoRepository

// Se crea una sola vez al abrir la app. Aquí se arma la base de datos y el repositorio,
// y de aquí los ViewModels los obtienen (inyección de dependencias manual, sin librerías).
class AquaCheckApp : Application() {
    // `lazy`: se crea la primera vez que alguien lo pide, no al abrir la app
    val repositorio by lazy {
        val db = Room.databaseBuilder(this, AppDatabase::class.java, "aquacheck.db").build()
        PreChequeoRepository(db.dao())
    }
}