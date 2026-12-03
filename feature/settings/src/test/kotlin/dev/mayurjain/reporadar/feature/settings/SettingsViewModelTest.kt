package dev.mayurjain.reporadar.feature.settings

import app.cash.turbine.test
import dev.mayurjain.reporadar.core.model.CheckInterval
import dev.mayurjain.reporadar.core.model.ThemePreference
import dev.mayurjain.reporadar.core.model.UserPreferences
import dev.mayurjain.reporadar.core.testing.FakePreferencesRepository
import dev.mayurjain.reporadar.core.testing.MainDispatcherRule
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SettingsViewModelTest {

    @get:Rule val main = MainDispatcherRule()

    @Test fun `every setting is saved`() = runTest {
        val vm = SettingsViewModel(FakePreferencesRepository())
        vm.uiState.test {
            assertEquals(UserPreferences(), awaitItem())
            vm.setTheme(ThemePreference.DARK)
            vm.setCheckInterval(CheckInterval.DAILY)
            vm.setNotify(false)
            vm.setWifiOnly(true)
            assertEquals(
                UserPreferences(ThemePreference.DARK, CheckInterval.DAILY, notifyOnRelease = false, wifiOnly = true),
                expectMostRecentItem(),
            )
        }
    }
}
