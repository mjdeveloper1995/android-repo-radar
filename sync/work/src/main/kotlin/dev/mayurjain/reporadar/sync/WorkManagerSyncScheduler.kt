package dev.mayurjain.reporadar.sync

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.mayurjain.reporadar.core.domain.repository.SyncScheduler
import dev.mayurjain.reporadar.core.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.time.Duration
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
internal class WorkManagerSyncScheduler @Inject constructor(
    @ApplicationContext context: Context,
) : SyncScheduler {

    private val workManager = WorkManager.getInstance(context)

    override val isChecking: Flow<Boolean> = workManager.getWorkInfosForUniqueWorkFlow(CHECK_NOW)
        .map { infos -> infos.any { it.state == WorkInfo.State.RUNNING || it.state == WorkInfo.State.ENQUEUED } }
        .distinctUntilChanged()

    override fun schedule(preferences: UserPreferences) {
        val hours = preferences.checkInterval.hours
        if (hours == null) {
            workManager.cancelUniqueWork(PERIODIC)
            return
        }
        val request = PeriodicWorkRequestBuilder<ReleaseCheckWorker>(Duration.ofHours(hours))
            .setConstraints(constraints(preferences.wifiOnly))
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, Duration.ofMinutes(15))
            .build()
        workManager.enqueueUniquePeriodicWork(PERIODIC, ExistingPeriodicWorkPolicy.UPDATE, request)
    }

    override fun checkNow() {
        val request = OneTimeWorkRequestBuilder<ReleaseCheckWorker>()
            .setConstraints(constraints(wifiOnly = false))
            .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
            .build()
        workManager.enqueueUniqueWork(CHECK_NOW, ExistingWorkPolicy.KEEP, request)
    }

    private fun constraints(wifiOnly: Boolean) = Constraints.Builder()
        .setRequiredNetworkType(if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED)
        .setRequiresBatteryNotLow(true)
        .build()

    companion object {
        const val PERIODIC = "release-check"
        const val CHECK_NOW = "release-check-now"
    }
}
