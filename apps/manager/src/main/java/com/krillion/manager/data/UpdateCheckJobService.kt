package com.krillion.manager.data

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.job.JobParameters
import android.app.job.JobService
import android.content.Context
import android.os.Build
import com.krillion.manager.R
import com.krillion.manager.model.KrillionAppCatalog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Serviço em segundo plano via JobScheduler para checar releases do GitHub e notificar sobre atualizações.
 */
class UpdateCheckJobService : JobService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onStartJob(params: JobParameters?): Boolean {
        serviceScope.launch {
            runCatching {
                val repo = ManagerPreferencesRepository(applicationContext).githubRepo.first()
                val res = GitHubUpdateChecker.checkReleases(repo)
                if (res is UpdateCheckResult.Success) {
                    val installed = InstalledAppsInspector.inspectAll(applicationContext, KrillionAppCatalog.allApps)
                    val updates = ReleaseUpdateMatcher.computeMatchedUpdates(KrillionAppCatalog.allApps, installed, res.releases)
                    val count = updates.values.count { it.status == AppUpdateStatus.UPDATE_AVAILABLE }
                    if (count > 0) {
                        postUpdateNotification(count)
                    }
                }
            }
            jobFinished(params, false)
        }
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean = false

    private fun postUpdateNotification(count: Int) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val channelId = "krillion_updates"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(
                channelId,
                getString(R.string.notif_updates_channel),
                NotificationManager.IMPORTANCE_DEFAULT,
            )
            nm.createNotificationChannel(ch)
        }
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            android.app.Notification.Builder(this, channelId)
        } else {
            @Suppress("DEPRECATION")
            android.app.Notification.Builder(this)
        }
        val notif = builder
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle(getString(R.string.notif_updates_title))
            .setContentText(getString(R.string.notif_updates_body_fmt, count))
            .setAutoCancel(true)
            .build()
        nm.notify(UpdateScheduler.JOB_ID, notif)
    }
}
