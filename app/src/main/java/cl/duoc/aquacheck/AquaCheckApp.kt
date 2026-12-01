package cl.duoc.aquacheck

import android.app.Application
import androidx.room.Room
import cl.duoc.aquacheck.data.AppDatabase
import cl.duoc.aquacheck.data.PreChequeoRepository
import cl.duoc.aquacheck.data.PreferenciasSesion
import cl.duoc.aquacheck.data.migracion1a3
import cl.duoc.aquacheck.data.migracion2a3
import cl.duoc.aquacheck.data.migracion3a4
import cl.duoc.aquacheck.data.sync.AquaApi
import cl.duoc.aquacheck.data.sync.AquaApiFactory
import cl.duoc.aquacheck.data.sync.PlanificadorSincronizacion
import cl.duoc.aquacheck.model.Rol
import kotlinx.coroutines.flow.first

class AquaCheckApp : Application() {
    private val planificador by lazy { PlanificadorSincronizacion(this) }

    val preferencias by lazy { PreferenciasSesion(this) }

    val repositorio by lazy {
        val db = Room.databaseBuilder(this, AppDatabase::class.java, "aquacheck.db")
            .addMigrations(migracion1a3, migracion2a3, migracion3a4)
            .build()
        val api = AquaApiFactory.retrofit().create(AquaApi::class.java)
        PreChequeoRepository(db, api, this, planificador::iniciar)
    }

    override fun onCreate() {
        super.onCreate()
        planificador.iniciar()
        planificador.mantener()
    }

    internal suspend fun rolParaSincronizar(): Rol? = preferencias.usuario.first()?.rol
}
