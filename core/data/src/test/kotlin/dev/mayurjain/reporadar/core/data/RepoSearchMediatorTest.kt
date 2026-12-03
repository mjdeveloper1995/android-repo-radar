package dev.mayurjain.reporadar.core.data

import androidx.paging.ExperimentalPagingApi
import androidx.paging.LoadType
import androidx.paging.PagingConfig
import androidx.paging.PagingSource
import androidx.paging.PagingState
import androidx.paging.RemoteMediator
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.mayurjain.reporadar.core.data.search.RepoSearchMediator
import dev.mayurjain.reporadar.core.database.RepoRadarDatabase
import dev.mayurjain.reporadar.core.database.entity.RepoEntity
import dev.mayurjain.reporadar.core.domain.search.SearchQuery
import dev.mayurjain.reporadar.core.model.RadarError
import dev.mayurjain.reporadar.core.model.Repo
import dev.mayurjain.reporadar.core.model.SearchFilters
import dev.mayurjain.reporadar.core.network.SearchPage
import dev.mayurjain.reporadar.core.testing.SampleData
import dev.mayurjain.reporadar.core.testing.TestNow
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Clock
import java.time.Duration
import java.time.ZoneOffset

@OptIn(ExperimentalPagingApi::class)
@RunWith(AndroidJUnit4::class)
class RepoSearchMediatorTest {

    private lateinit var db: RepoRadarDatabase
    private val network = FakeGitHubDataSource()
    private var clock = Clock.fixed(TestNow, ZoneOffset.UTC)
    private val filters = SearchFilters("compose")
    private val key = SearchQuery.cacheKey(filters)
    private val emptyState = PagingState<Int, RepoEntity>(emptyList(), null, PagingConfig(RepoSearchMediator.PAGE_SIZE), 0)

    @Before fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), RepoRadarDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After fun tearDown() = db.close()

    private fun mediator() = RepoSearchMediator(filters, network, db, clock)

    private fun repos(range: IntRange): List<Repo> = range.map { SampleData.kotlin.copy(id = it.toLong(), fullName = "owner/r$it") }

    private suspend fun cachedIds(): List<Long> {
        val page = db.repoDao().pagingSource(key).load(PagingSource.LoadParams.Refresh(null, 500, false))
        return (page as PagingSource.LoadResult.Page).data.map { it.id }
    }

    @Test fun `refresh then append fills the cache in order`() = runTest {
        network.searchPages = mapOf(
            1 to SearchPage(45, repos(1..30)),
            2 to SearchPage(45, repos(31..45)),
        )

        val first = mediator().load(LoadType.REFRESH, emptyState) as RemoteMediator.MediatorResult.Success
        assertFalse(first.endOfPaginationReached)
        val second = mediator().load(LoadType.APPEND, emptyState) as RemoteMediator.MediatorResult.Success
        assertTrue("short page means no more", second.endOfPaginationReached)

        assertEquals((1L..45L).toList(), cachedIds())
        assertEquals(listOf("compose" to 1, "compose" to 2), network.searchCalls)
    }

    @Test fun `append after the last page does not call GitHub`() = runTest {
        network.searchPages = mapOf(1 to SearchPage(3, repos(1..3)))
        mediator().load(LoadType.REFRESH, emptyState)

        val result = mediator().load(LoadType.APPEND, emptyState) as RemoteMediator.MediatorResult.Success

        assertTrue(result.endOfPaginationReached)
        assertEquals(1, network.searchCalls.size)
    }

    @Test fun `stops at GitHub's 1000 result cap`() = runTest {
        network.searchPages = mapOf(34 to SearchPage(250_000, repos(1..30)))
        db.searchDao().upsertMeta(dev.mayurjain.reporadar.core.database.entity.SearchMetaEntity(key, 34, 250_000, TestNow.toEpochMilli()))

        val result = mediator().load(LoadType.APPEND, emptyState) as RemoteMediator.MediatorResult.Success

        assertTrue("page 34 x 30 >= 1000", result.endOfPaginationReached)
    }

    @Test fun `a repo that shifts onto the next page is not shown twice`() = runTest {
        network.searchPages = mapOf(
            1 to SearchPage(60, repos(1..30)),
            2 to SearchPage(60, repos(30..59)),
        )
        mediator().load(LoadType.REFRESH, emptyState)
        mediator().load(LoadType.APPEND, emptyState)

        val ids = cachedIds()
        assertEquals(ids.distinct(), ids)
        assertEquals(59, ids.size)
    }

    @Test fun `refresh replaces the old results`() = runTest {
        network.searchPages = mapOf(1 to SearchPage(3, repos(1..3)))
        mediator().load(LoadType.REFRESH, emptyState)
        network.searchPages = mapOf(1 to SearchPage(2, repos(7..8)))
        mediator().load(LoadType.REFRESH, emptyState)

        assertEquals(listOf(7L, 8L), cachedIds())
    }

    @Test fun `errors keep the cache and are reported`() = runTest {
        network.searchPages = mapOf(1 to SearchPage(3, repos(1..3)))
        mediator().load(LoadType.REFRESH, emptyState)
        network.error = RadarError.Offline()

        val result = mediator().load(LoadType.REFRESH, emptyState)

        assertTrue((result as RemoteMediator.MediatorResult.Error).throwable is RadarError.Offline)
        assertEquals(listOf(1L, 2L, 3L), cachedIds())
    }

    @Test fun `fresh cache skips the network on open, stale cache refreshes`() = runTest {
        assertEquals(RemoteMediator.InitializeAction.LAUNCH_INITIAL_REFRESH, mediator().initialize())
        network.searchPages = mapOf(1 to SearchPage(3, repos(1..3)))
        mediator().load(LoadType.REFRESH, emptyState)

        assertEquals(RemoteMediator.InitializeAction.SKIP_INITIAL_REFRESH, mediator().initialize())
        clock = Clock.fixed(TestNow.plus(Duration.ofMinutes(61)), ZoneOffset.UTC)
        assertEquals(RemoteMediator.InitializeAction.LAUNCH_INITIAL_REFRESH, mediator().initialize())
    }
}
