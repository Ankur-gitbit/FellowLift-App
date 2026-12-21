package com.ankursingh.postdocfunding.sync

import android.app.job.JobParameters
import android.app.job.JobService
import com.ankursingh.postdocfunding.util.StorageArchiveManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * OS-persisted weekly background job that records & updates FellowLift's
 * master CSV archive (`fellowlift_master_weekly.csv`) on device storage.
 */
class WeeklyCsvJobService : JobService() {
    private val serviceJob = SupervisorJob()
    private val scope = CoroutineScope(serviceJob + Dispatchers.IO)
    private var runningJob: Job? = null

    override fun onStartJob(params: JobParameters?): Boolean {
        runningJob = scope.launch {
            runCatching {
                StorageArchiveManager.updateWeeklyCsvArchive(applicationContext)
            }
            jobFinished(params, false)
        }
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean {
        runningJob?.cancel()
        return true
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceJob.cancel()
    }
}
