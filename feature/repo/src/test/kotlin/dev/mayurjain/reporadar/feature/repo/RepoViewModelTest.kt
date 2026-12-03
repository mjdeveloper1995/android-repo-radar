package dev.mayurjain.reporadar.feature.repo

import app.cash.turbine.test
import dev.mayurjain.reporadar.core.model.RadarError
import dev.mayurjain.reporadar.core.model.WatchedRepo
import dev.mayurjain.reporadar.core.testing.FakeRadarRepository
import dev.mayurjain.reporadar.core.testing.FakeRepoDetailsRepository
import dev.mayurjain.reporadar.core.testing.MainDispatcherRule
import dev.mayurjain.reporadar.core.testing.SampleData
import dev.mayurjain.reporadar.core.testing.TestNow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class RepoViewModelTest {

    @get:Rule val main = MainDispatcherRule()

    private val coil = SampleData.coil
    private val details = FakeRepoDetailsRepository()
    private val radar = FakeRadarRepository(listOf(WatchedRepo(coil, TestNow, SampleData.coilReleases[0], true, TestNow)))

    private fun viewModel(name: String = coil.fullName) = RepoViewModel(name, details, radar)

    @Test fun `shows cached repo and releases, then refreshes`() = runTest {
        val vm = viewModel()
        vm.uiState.test {
            val state = expectMostRecentItem()
            assertEquals(coil, state.repo)
            assertEquals(4, state.releases.size)
            assertTrue(state.isFollowed)
            assertFalse(state.isRefreshing)
        }
        assertEquals(listOf(coil.fullName), details.refreshed)
    }

    @Test fun `opening the repo marks its release as seen`() = runTest {
        viewModel()
        assertEquals(listOf(coil.fullName), radar.seen)
    }

    @Test fun `a failed refresh keeps cached data and explains why`() = runTest {
        details.refreshResult = Result.failure(RadarError.Offline())
        val vm = viewModel()
        vm.uiState.test {
            val state = expectMostRecentItem()
            assertEquals(coil, state.repo)
            assertTrue(state.error is RadarError.Offline)
        }
        details.refreshResult = Result.success(Unit)
        vm.refresh()
        vm.uiState.test { assertNull(expectMostRecentItem().error) }
    }

    @Test fun `follow button toggles`() = runTest {
        val repo = SampleData.searchResults.first()
        val vm = viewModel(repo.fullName)
        vm.uiState.test {
            assertFalse(expectMostRecentItem().isFollowed)
            vm.toggleFollow()
            assertTrue(awaitItem().isFollowed)
            vm.toggleFollow()
            assertFalse(awaitItem().isFollowed)
        }
    }
}
