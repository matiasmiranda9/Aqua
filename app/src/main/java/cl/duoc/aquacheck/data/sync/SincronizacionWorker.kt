package cl.duoc.aquacheck.data.sync

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import cl.duoc.aquacheck.AquaCheckApp
import java.util.concurrent.TimeUnit

internal class PlanificadorSincronizacion(context: Context) {
    private val workManager = WorkManager.getInstance(context)
    private val conexion = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

    fun iniciar() {
        val tarea = OneTimeWorkRequestBuilder<SincronizacionWorker>()
            .setConstraints(conexion)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.SECONDS)
            .build()
        workManager.enqueueUniqueWork("aquacheck-sync", ExistingWorkPolicy.APPEND_OR_REPLACE, tarea)
    }

    fun mantener() {
        val tarea = PeriodicWorkRequestBuilder<PlanificacionPeriodicaWorker>(15, TimeUnit.MINUTES)
            .setConstraints(conexion)
            .build()
        workManager.enqueueUniquePeriodicWork("aquacheck-sync-periodica", ExistingPeriodicWorkPolicy.KEEP, tarea)
    }
}

class SincronizacionWorker(context: Context, parametros: WorkerParameters) :
    CoroutineWorker(context, parametros) {
    override suspend fun doWork(): Result {
        val app = applicationContext as AquaCheckApp
        val rol = app.rolParaSincronizar()
        return if (app.repositorio.sincronizar(rol)) Result.success() else Result.retry()
    }
}

class PlanificacionPeriodicaWorker(context: Context, parametros: WorkerParameters) :
    CoroutineWorker(context, parametros) {
    override suspend fun doWork(): Result {
        PlanificadorSincronizacion(applicationContext).iniciar()
        return Result.success()
    }
}
