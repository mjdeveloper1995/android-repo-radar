package dev.mayurjain.reporadar.core.domain.repository

import dev.mayurjain.reporadar.core.model.UserPreferences
import kotlinx.coroutines.flow.Flow

/** Runs release checks in the background, even when the app is closed. */
interface SyncScheduler {
    val isChecking: Flow<Boolean>

    /** (Re)schedules the periodic check to match the user's settings. */
    fun schedule(preferences: UserPreferences)

    /** One check right now, e.g. from pull-to-refresh. */
    fun checkNow()
}
