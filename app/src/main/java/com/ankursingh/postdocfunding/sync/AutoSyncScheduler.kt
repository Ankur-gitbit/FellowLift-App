package com.ankursingh.postdocfunding.sync

import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.ComponentName
import android.content.Context
import com.ankursingh.postdocfunding.data.AutoSyncConfig
import com.ankursingh.postdocfunding.data.SyncFrequency

/**
 * OS-managed persisted background scheduler using Android's native `JobScheduler`
 * (zero external Gradle deps, survives device reboots via `RECEIVE_BOOT_COMPLETED`).
 */
object AutoSyncScheduler {
    const val JOB_ID = 4104

    fun schedule(context: Context, config: AutoSyncConfig): Boolean {
        val js = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return false
        if (!config.enabled || config.frequency == SyncFrequency.MANUAL_ONLY) {
            js.cancel(JOB_ID)
            return true
        }
        val periodMs = (config.frequency.intervalMinutes * 60_000L).coerceAtLeast(15L * 60_000L)
        val networkType = if (config.wifiOnly) JobInfo.NETWORK_TYPE_UNMETERED else JobInfo.NETWORK_TYPE_ANY
        val component = ComponentName(context, AutoSyncJobService::class.java)

        val job = JobInfo.Builder(JOB_ID, component)
            .setPeriodic(periodMs)
            .setRequiredNetworkType(networkType)
            .setPersisted(true)
            .build()

        return runCatching { js.schedule(job) == JobScheduler.RESULT_SUCCESS }.getOrDefault(false)
    }

    fun nextCueDescription(config: AutoSyncConfig): String {
        if (!config.enabled || config.frequency == SyncFrequency.MANUAL_ONLY) {
            return "Manual sync only"
        }
        val net = if (config.wifiOnly) " • Wi-Fi Only" else " • Any Network"
        return "${config.frequency.label} ~${config.formattedCueTime()}$net"
    }
}
