package com.ankursingh.postdocfunding.sync

import android.app.AlarmManager
import android.app.PendingIntent
import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import com.ankursingh.postdocfunding.data.StorageScheduleConfig

/**
 * Schedules both automated on-device storage pipelines:
 * 1. Weekly CSV storage update (`JobScheduler`, persisted across reboots, ID 4207)
 * 2. Daily 12:00 AM IST (`Asia/Kolkata`) color-coded Excel `.xlsx` update (`AlarmManager.setAndAllowWhileIdle`)
 *    - Zero `SCHEDULE_EXACT_ALARM` permission needed on Android 12+
 *    - Re-arms on device boot (`BOOT_COMPLETED`) and performs catch-up on app open if past midnight IST.
 */
object StorageSyncScheduler {
    const val WEEKLY_CSV_JOB_ID = 4207
    private const val DAILY_IST_REQ_CODE = 4208

    fun scheduleAll(context: Context, config: StorageScheduleConfig) {
        scheduleWeeklyCsv(context, config)
        scheduleDailyIstExcel(context, config)
    }

    fun scheduleWeeklyCsv(context: Context, config: StorageScheduleConfig): Boolean {
        val js = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return false
        if (!config.csvWeeklyEnabled) {
            js.cancel(WEEKLY_CSV_JOB_ID)
            return true
        }
        val component = ComponentName(context, WeeklyCsvJobService::class.java)
        val job = JobInfo.Builder(WEEKLY_CSV_JOB_ID, component)
            .setPeriodic(StorageScheduleConfig.WEEKLY_CSV_MS)
            .setRequiredNetworkType(JobInfo.NETWORK_TYPE_NONE)
            .setPersisted(true)
            .build()
        return runCatching { js.schedule(job) == JobScheduler.RESULT_SUCCESS }.getOrDefault(false)
    }

    fun scheduleDailyIstExcel(context: Context, config: StorageScheduleConfig): Boolean {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
        val intent = Intent(context, DailyIstExcelReceiver::class.java).apply {
            action = DailyIstExcelReceiver.ACTION_DAILY_IST_EXCEL
        }
        val pi = PendingIntent.getBroadcast(
            context,
            DAILY_IST_REQ_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        if (!config.excelDailyIstEnabled) {
            am.cancel(pi)
            return true
        }
        val triggerMs = StorageScheduleConfig.nextMidnightIst().toInstant().toEpochMilli()
        return runCatching {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMs, pi)
            true
        }.getOrDefault(false)
    }
}
