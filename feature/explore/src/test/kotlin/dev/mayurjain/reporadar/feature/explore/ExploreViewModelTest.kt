package dev.mayurjain.reporadar.feature.explore

import dev.mayurjain.reporadar.core.model.LanguageFilter
import dev.mayurjain.reporadar.core.model.SortOrder
import dev.mayurjain.reporadar.core.testing.FakeRadarRepository
import dev.mayurjain.reporadar.core.testing.FakeSearchRepository
import dev.mayurjain.reporadar.core.testing.MainDispatcherRule
import dev.mayurjain.reporadar.core.testing.SampleData
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ExploreViewModelTest {

    @get:Rule val main = MainDispatcherRule(StandardTestDispatcher())

    private val search = FakeSearchRepository()
    private val radar = FakeRadarRepository()

    private fun TestScopeHelper(block: suspend kotlinx.coroutines.test.TestScope.(ExploreViewModel) -> Unit) =
        runTest(main.dispatcher) {
            val vm = ExploreViewModel(search, radar)
            backgroundScope.launch { vm.results.collect {} }
            backgroundScope.launch { vm.followed.collect {} }
            runCurrent()
            block(vm)
        }

    @Test fun `opens with popular repos sorted by stars`() = TestScopeHelper {
        assertEquals("", search.requests.single().query)
        assertEquals(SortOrder.STARS, search.requests.single().sort)
    }

    @Test fun `typing only searches once the user pauses`() = TestScopeHelper { vm ->
        listOf("c", "co", "com", "compose").forEach {
            vm.onQueryChange(it)
            advanceTimeBy(100)
        }
        assertEquals("still typing: nothing new yet", 1, search.requests.size)
        assertEquals("compose", vm.query.value)

        advanceTimeBy(ExploreViewModel.DEBOUNCE_MS + 1)
        runCurrent()

        assertEquals(listOf("", "compose"), search.requests.map { it.query })
    }

    @Test fun `extra spaces don't trigger a new search`() = TestScopeHelper { vm ->
        vm.onQueryChange("compose")
        advanceUntilIdle()
        vm.onQueryChange("compose  ")
        advanceUntilIdle()
        assertEquals(listOf("", "compose"), search.requests.map { it.query })
    }

    @Test fun `filters apply immediately`() = TestScopeHelper { vm ->
        vm.onLanguageChange(LanguageFilter.KOTLIN)
        runCurrent()
        vm.onSortChange(SortOrder.RECENTLY_UPDATED)
        runCurrent()

        val last = search.requests.last()
        assertEquals(LanguageFilter.KOTLIN, last.language)
        assertEquals(SortOrder.RECENTLY_UPDATED, last.sort)
    }

    @Test fun `bell toggles following`() = TestScopeHelper { vm ->
        val repo = SampleData.searchResults.first()
        vm.toggleFollow(repo)
        runCurrent()
        assertTrue(repo.fullName in vm.followed.value)

        vm.toggleFollow(repo)
        runCurrent()
        assertFalse(repo.fullName in vm.followed.value)
    }
}
