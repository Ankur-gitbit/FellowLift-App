package com.ankursingh.postdocfunding.sync

import android.app.job.JobParameters
import android.app.job.JobService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Background `JobService` invoked by Android `JobScheduler` on daily / custom interval cues.
 */
class AutoSyncJobService : JobService() {
    private val serviceJob = SupervisorJob()
    private val scope = CoroutineScope(serviceJob + Dispatchers.IO)
    private var runningJob: Job? = null

    override fun onStartJob(params: JobParameters?): Boolean {
        runningJob = scope.launch {
            runCatching {
                SyncEngine.runFullSync(applicationContext, triggerLabel = "Daily Scheduled Cue")
            }
            jobFinished(params, false)
        }
        return true // work continues asynchronously
    }

    override fun onStopJob(params: JobParameters?): Boolean {
        runningJob?.cancel()
        return true // reschedule if interrupted
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceJob.cancel()
    }
}
