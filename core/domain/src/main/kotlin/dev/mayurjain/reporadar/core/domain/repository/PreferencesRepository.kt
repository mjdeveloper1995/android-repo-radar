package dev.mayurjain.reporadar.core.domain.repository

import dev.mayurjain.reporadar.core.model.CheckInterval
import dev.mayurjain.reporadar.core.model.ThemePreference
import dev.mayurjain.reporadar.core.model.UserPreferences
import kotlinx.coroutines.flow.Flow

interface PreferencesRepository {
    val preferences: Flow<UserPreferences>
    suspend fun setTheme(theme: ThemePreference)
    suspend fun setCheckInterval(interval: CheckInterval)
    suspend fun setNotifyOnRelease(enabled: Boolean)
    suspend fun setWifiOnly(enabled: Boolean)
}
