package com.krillion.email.data

import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.ComponentName
import android.content.Context

/**
 * Agendador local via `JobScheduler` para sincronizar contas IMAP em segundo plano sem GMS/FCM.
 */
object EmailSyncScheduler {
    private const val JOB_ID = 7102

    fun isScheduled(context: Context): Boolean {
        val js = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return false
        return js.allPendingJobs.any { it.id == JOB_ID }
    }

    fun schedulePeriodicSync(context: Context, intervalMinutes: Long = 15L): Boolean {
        val js = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return false
        val periodMs = intervalMinutes.coerceAtLeast(15L) * 60_000L
        val info = JobInfo.Builder(
            JOB_ID,
            ComponentName(context.applicationContext, EmailSyncJobService::class.java),
        )
            .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
            .setPeriodic(periodMs)
            .setPersisted(true)
            .build()
        return js.schedule(info) == JobScheduler.RESULT_SUCCESS
    }

    fun ensureScheduledIfHasAccounts(context: Context, hasAccounts: Boolean) {
        if (hasAccounts && !isScheduled(context)) {
            schedulePeriodicSync(context, 15L)
        }
    }

    fun cancelPeriodicSync(context: Context) {
        val js = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return
        js.cancel(JOB_ID)
    }
}
