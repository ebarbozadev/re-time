package com.ebarbozadev.retime

import android.content.Context
import androidx.work.*
import com.ebarbozadev.retime.shared.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

/** Deferrable local persistence; never uses network, exact alarms or a foreground service. */
class MonitoringWorker(context: Context, parameters: WorkerParameters) : CoroutineWorker(context,parameters) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            val dao=AndroidDatabase.dao(applicationContext)
            if(dao.meta("backgroundMonitoring")!="true" || DeviceCapabilities.access(applicationContext)!=UsageAccess.Authorized)
                return@withContext Result.success()
            AndroidUsageImporter(applicationContext,dao).import()
            Result.success()
        } catch(e: CancellationException) { throw e }
        catch(_: Exception) { if(runAttemptCount<3) Result.retry() else Result.success() }
    }
}

internal object MonitoringSchedule {
    private const val NAME="retime-local-history"
    fun sync(context: Context, enabled: Boolean) {
        val manager=WorkManager.getInstance(context)
        if(!enabled) {
            manager.cancelUniqueWork(NAME)
            return
        }
        val request=PeriodicWorkRequestBuilder<MonitoringWorker>(30,TimeUnit.MINUTES)
            .setConstraints(Constraints.Builder().setRequiresBatteryNotLow(true).build())
            .build()
        manager.enqueueUniquePeriodicWork(NAME,ExistingPeriodicWorkPolicy.KEEP,request)
    }
}
