package cl.duoc.syncpass.sync

import android.content.Context
import androidx.work.*
import cl.duoc.syncpass.SyncPassApplication
import cl.duoc.syncpass.data.ResultadoSync
import java.util.concurrent.TimeUnit

class SyncWorker(contexto: Context, params: WorkerParameters) : CoroutineWorker(contexto, params) {
    override suspend fun doWork(): Result {
        val repo = (applicationContext as SyncPassApplication).container.repositorio
        return when (val r = repo.sincronizar()) {
            is ResultadoSync.Ok, ResultadoSync.SinSesion -> Result.success()
            is ResultadoSync.Error -> if (r.sinConexion && runAttemptCount < 10) Result.retry() else Result.failure()
        }
    }
}

object SyncScheduler {
    private const val PERIODICA = "syncpass_periodica"
    private const val INMEDIATA = "syncpass_inmediata"

    private val conRed = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

    fun programarPeriodica(contexto: Context) {
        val trabajo = PeriodicWorkRequestBuilder<SyncWorker>(15, TimeUnit.MINUTES)
            .setConstraints(conRed)
            .build()
        WorkManager.getInstance(contexto)
            .enqueueUniquePeriodicWork(PERIODICA, ExistingPeriodicWorkPolicy.KEEP, trabajo)
    }

    fun sincronizarPronto(contexto: Context) {
        val trabajo = OneTimeWorkRequestBuilder<SyncWorker>()
            .setConstraints(conRed)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(contexto)
            .enqueueUniqueWork(INMEDIATA, ExistingWorkPolicy.APPEND_OR_REPLACE, trabajo)
    }

    fun cancelar(contexto: Context) {
        WorkManager.getInstance(contexto).apply {
            cancelUniqueWork(PERIODICA)
            cancelUniqueWork(INMEDIATA)
        }
    }
}
