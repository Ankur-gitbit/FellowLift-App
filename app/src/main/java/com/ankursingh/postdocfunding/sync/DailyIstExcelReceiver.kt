package com.ankursingh.postdocfunding.sync

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.ankursingh.postdocfunding.data.UserPrefsStore
import com.ankursingh.postdocfunding.util.StorageArchiveManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * BroadcastReceiver firing daily at 12:00 AM IST (Asia/Kolkata) to refresh FellowLift's
 * color-coded Excel (.xlsx) workbook on device storage, and re-arming after reboot.
 */
class DailyIstExcelReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: ACTION_DAILY_IST_EXCEL
        val appCtx = context.applicationContext
        val prefs = UserPrefsStore(appCtx)
        val cfg = prefs.loadStorageScheduleConfig()

        if (action == Intent.ACTION_BOOT_COMPLETED) {
            StorageSyncScheduler.scheduleAll(appCtx, cfg)
            return
        }

        if (!cfg.excelDailyIstEnabled) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                StorageArchiveManager.updateDailyIstExcelArchive(appCtx)
            } catch (_: Throwable) {
                // Swallow safely in background receiver; catch-up runs on next app open.
            } finally {
                // Always reschedule next 12:00 AM IST alarm.
                StorageSyncScheduler.scheduleDailyIstExcel(appCtx, prefs.loadStorageScheduleConfig())
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_DAILY_IST_EXCEL = "com.ankursingh.postdocfunding.ACTION_DAILY_IST_EXCEL"
    }
}
