package dev.mayurjain.reporadar.feature.radar

import app.cash.turbine.test
import dev.mayurjain.reporadar.core.model.CheckInterval
import dev.mayurjain.reporadar.core.model.UserPreferences
import dev.mayurjain.reporadar.core.testing.FakePreferencesRepository
import dev.mayurjain.reporadar.core.testing.FakeRadarRepository
import dev.mayurjain.reporadar.core.testing.FakeSyncScheduler
import dev.mayurjain.reporadar.core.testing.MainDispatcherRule
import dev.mayurjain.reporadar.core.testing.SampleData
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Instant

class RadarViewModelTest {

    @get:Rule val main = MainDispatcherRule()

    private val radar = FakeRadarRepository(SampleData.watched)
    private val scheduler = FakeSyncScheduler()
    private val prefs = FakePreferencesRepository(UserPreferences(checkInterval = CheckInterval.EVERY_12_HOURS))
    private val vm by lazy { RadarViewModel(radar, scheduler, prefs) }

    @Test fun `summarises followed repos`() = runTest {
        vm.uiState.test {
            val state = expectMostRecentItem()
            assertEquals(5, state.items.size)
            assertEquals(2, state.newCount)
            assertEquals(CheckInterval.EVERY_12_HOURS, state.checkInterval)
            assertEquals(Instant.parse("2026-12-03T15:48:00Z"), state.lastCheckedAt)
        }
    }

    @Test fun `shows progress while a check runs`() = runTest {
        vm.uiState.test {
            vm.checkNow()
            assertEquals(1, scheduler.checkNowCalls)
            scheduler.isChecking.value = true
            assertTrue(expectMostRecentItem().isChecking)
        }
    }

    @Test fun `unfollow can be undone`() = runTest {
        val item = SampleData.watched.first()
        vm.eventFlow.test {
            vm.unfollow(item)
            assertEquals(RadarEvent.Unfollowed(item), awaitItem())
        }
        assertEquals(4, radar.watched.value.size)

        vm.undoUnfollow(item)
        assertEquals(5, radar.watched.value.size)
    }
}
