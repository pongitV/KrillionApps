package com.krillion.manager.data

import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.ComponentName
import android.content.Context

/**
 * Agendador nativo via JobScheduler para verificação periódica de releases sem dependências externas.
 */
object UpdateScheduler {
    const val JOB_ID = 9410
    private const val MIN_INTERVAL_MS = 15L * 60L * 1000L

    fun computeIntervalMillis(hours: Int): Long =
        (hours.coerceAtLeast(1) * 60L * 60L * 1000L).coerceAtLeast(MIN_INTERVAL_MS)

    fun schedulePeriodicCheck(context: Context, intervalHours: Int = 24): Boolean {
        val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return false
        val component = ComponentName(context, UpdateCheckJobService::class.java)
        val info = JobInfo.Builder(JOB_ID, component)
            .setPeriodic(computeIntervalMillis(intervalHours))
            .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
            .setPersisted(false)
            .build()
        return scheduler.schedule(info) == JobScheduler.RESULT_SUCCESS
    }

    fun cancelPeriodicCheck(context: Context) {
        val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return
        scheduler.cancel(JOB_ID)
    }

    fun isScheduled(context: Context): Boolean {
        val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return false
        return scheduler.allPendingJobs.any { it.id == JOB_ID }
    }
}
