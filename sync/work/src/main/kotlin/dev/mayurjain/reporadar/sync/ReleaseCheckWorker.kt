package dev.mayurjain.reporadar.sync

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import dev.mayurjain.reporadar.core.domain.repository.PreferencesRepository
import dev.mayurjain.reporadar.core.domain.repository.RadarRepository
import dev.mayurjain.reporadar.core.model.RadarError
import kotlinx.coroutines.flow.first

/** Checks every followed repo for a new release and notifies about the ones it finds. */
@HiltWorker
class ReleaseCheckWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val radar: RadarRepository,
    private val preferences: PreferencesRepository,
    private val notifier: ReleaseNotifier,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = radar.checkForNewReleases().fold(
        onSuccess = { newReleases ->
            if (newReleases.isNotEmpty() && preferences.preferences.first().notifyOnRelease) {
                notifier.notify(newReleases)
            }
            Result.success()
        },
        onFailure = { error ->
            val transient = error is RadarError.Offline || error is RadarError.RateLimited
            when {
                transient && runAttemptCount < MAX_RETRIES -> Result.retry()
                // The next periodic run will try again; don't burn battery on a lost cause.
                else -> Result.success()
            }
        },
    )

    private companion object {
        const val MAX_RETRIES = 3
    }
}
