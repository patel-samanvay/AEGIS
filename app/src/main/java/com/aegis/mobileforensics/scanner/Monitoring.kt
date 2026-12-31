package com.aegis.mobileforensics

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.net.toUri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.*
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.*

object Monitoring {
    const val JOB="aegis.daily"
    private const val CHANNEL="local_reviews"
    fun configure(context:Context,enable:Boolean) {
        val manager=WorkManager.getInstance(context)
        if(!enable) {
            manager.cancelUniqueWork(JOB)
            return
        }
        val constraints=Constraints.Builder().setRequiresBatteryNotLow(true)
            .setRequiresStorageNotLow(true).setRequiresCharging(true).build()
        val request=PeriodicWorkRequestBuilder<DailyScan>(24,TimeUnit.HOURS)
            .setConstraints(constraints).build()
        manager.enqueueUniquePeriodicWork(JOB,ExistingPeriodicWorkPolicy.KEEP,request)
    }
    fun alert(context:Context) {
        if(Build.VERSION.SDK_INT>=33 && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED) return
        val nm=context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CHANNEL,"Scan reviews",NotificationManager.IMPORTANCE_DEFAULT))
        val intent=PendingIntent.getActivity(context,10,Intent(context,MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP),PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        nm.notify(100,NotificationCompat.Builder(context,CHANNEL).setSmallIcon(R.drawable.alert)
            .setContentTitle("AEGIS • Review available").setContentText("Open the workspace to review the scheduled scan.")
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE).setContentIntent(intent).setAutoCancel(true).build())
    }
    suspend fun run(context:Context,repo:Repository) {
        val controls=repo.controls()
        if(!controls.monitoring || !repo.prefs().consent) return
        if(controls.document.isNotEmpty()) {
            try {
                repo.install(context.readPack(controls.document.toUri()),controls.document,true)
            } catch(e:Exception) {
                currentCoroutineContext().ensureActive()
                repo.configure { if(it.monitoring && it.document==controls.document)
                    it.copy(lastCheck=now(),status="Update rejected or unavailable. Previous pack retained.") else it }
            }
        }
        val (_,apps)=DeviceRun.collect(Scanner(context),"Full",repo,true)
        val latest=repo.controls()
        if(latest.monitoring && latest.notifications && apps.any { it.risk() in setOf("High",levels.last()) }) alert(context)
    }
}

class DailyScan(context:Context,params:WorkerParameters):CoroutineWorker(context,params) {
    override suspend fun doWork():Result=withContext(Dispatchers.IO) {
        try {
            Repository(applicationContext).use { Monitoring.run(applicationContext,it) }
            Result.success()
        } catch(e:CancellationException) {throw e}
        catch(e:Exception) { if(runAttemptCount<2) Result.retry() else Result.failure() }
    }
}
