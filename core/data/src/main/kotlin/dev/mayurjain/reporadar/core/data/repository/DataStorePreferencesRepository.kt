package dev.mayurjain.reporadar.core.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import dev.mayurjain.reporadar.core.domain.repository.PreferencesRepository
import dev.mayurjain.reporadar.core.model.CheckInterval
import dev.mayurjain.reporadar.core.model.ThemePreference
import dev.mayurjain.reporadar.core.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

internal class DataStorePreferencesRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) : PreferencesRepository {

    override val preferences: Flow<UserPreferences> = dataStore.data.map { p ->
        val defaults = UserPreferences()
        UserPreferences(
            theme = p[THEME].toEnum(defaults.theme),
            checkInterval = p[INTERVAL].toEnum(defaults.checkInterval),
            notifyOnRelease = p[NOTIFY] ?: defaults.notifyOnRelease,
            wifiOnly = p[WIFI_ONLY] ?: defaults.wifiOnly,
        )
    }

    override suspend fun setTheme(theme: ThemePreference) { dataStore.edit { it[THEME] = theme.name } }
    override suspend fun setCheckInterval(interval: CheckInterval) { dataStore.edit { it[INTERVAL] = interval.name } }
    override suspend fun setNotifyOnRelease(enabled: Boolean) { dataStore.edit { it[NOTIFY] = enabled } }
    override suspend fun setWifiOnly(enabled: Boolean) { dataStore.edit { it[WIFI_ONLY] = enabled } }

    private companion object {
        val THEME = stringPreferencesKey("theme")
        val INTERVAL = stringPreferencesKey("check_interval")
        val NOTIFY = booleanPreferencesKey("notify_on_release")
        val WIFI_ONLY = booleanPreferencesKey("wifi_only")
    }
}

/** Unknown values (e.g. from a newer app version) fall back to the default instead of crashing. */
private inline fun <reified T : Enum<T>> String?.toEnum(default: T): T =
    this?.let { name -> enumValues<T>().firstOrNull { it.name == name } } ?: default
