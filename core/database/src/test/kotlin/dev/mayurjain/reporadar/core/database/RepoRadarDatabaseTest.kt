package dev.mayurjain.reporadar.core.database

import androidx.paging.PagingSource
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import dev.mayurjain.reporadar.core.database.entity.ReleaseEntity
import dev.mayurjain.reporadar.core.database.entity.RepoEntity
import dev.mayurjain.reporadar.core.database.entity.SearchResultEntity
import dev.mayurjain.reporadar.core.database.entity.WatchedRepoEntity
import dev.mayurjain.reporadar.core.database.entity.toModel
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RepoRadarDatabaseTest {

    private lateinit var db: RepoRadarDatabase

    @Before fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), RepoRadarDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After fun tearDown() = db.close()

    private fun repo(id: Long, name: String = "owner/repo$id", fetchedAt: Long = 1_000) = RepoEntity(
        id = id, fullName = name, ownerLogin = name.substringBefore('/'), ownerAvatarUrl = "a", description = null,
        language = "Kotlin", stars = id.toInt(), forks = 0, openIssues = 0, license = null, topics = "android,kotlin",
        htmlUrl = "https://github.com/$name", pushedAtMillis = null, fetchedAtMillis = fetchedAt,
    )

    @Test fun `paging source returns repos in search position order`() = runTest {
        db.repoDao().upsertAll(listOf(repo(1), repo(2), repo(3)))
        db.searchDao().insertResults(
            listOf(SearchResultEntity("q", 0, 3), SearchResultEntity("q", 1, 1), SearchResultEntity("q", 2, 2), SearchResultEntity("other", 0, 2)),
        )

        val result = db.repoDao().pagingSource("q").load(PagingSource.LoadParams.Refresh(null, 10, false))

        assertEquals(listOf(3L, 1L, 2L), (result as PagingSource.LoadResult.Page).data.map { it.id })
    }

    @Test fun `next position continues after the last cached result`() = runTest {
        assertEquals(0, db.searchDao().nextPosition("q"))
        db.searchDao().insertResults(listOf(SearchResultEntity("q", 0, 1), SearchResultEntity("q", 1, 2)))
        assertEquals(2, db.searchDao().nextPosition("q"))
    }

    @Test fun `orphan cleanup keeps repos that are searched or watched`() = runTest {
        db.repoDao().upsertAll(listOf(repo(1), repo(2), repo(3), repo(4, fetchedAt = 9_999)))
        db.searchDao().insertResults(listOf(SearchResultEntity("q", 0, 1)))
        db.watchDao().upsert(WatchedRepoEntity("owner/repo2", 2, 0, null, null, false, null))

        val deleted = db.repoDao().deleteOrphans(olderThanMillis = 5_000)

        assertEquals("only repo 3 is old and unreferenced", 1, deleted)
        assertNotNull(db.repoDao().get("owner/repo4"))
    }

    @Test fun `repo lookups ignore case`() = runTest {
        db.repoDao().upsertAll(listOf(repo(1, "JetBrains/kotlin")))
        assertNotNull(db.repoDao().get("jetbrains/KOTLIN"))
        db.watchDao().observeIsWatched("jetbrains/kotlin").test {
            assertFalse(awaitItem())
            db.watchDao().upsert(WatchedRepoEntity("JetBrains/kotlin", 1, 0, null, null, false, null))
            assertTrue(awaitItem())
        }
    }

    @Test fun `watched repos come with their repo and latest release`() = runTest {
        db.repoDao().upsertAll(listOf(repo(1, "coil-kt/coil")))
        db.releaseDao().upsertAll(listOf(ReleaseEntity(9, "coil-kt/coil", "3.6.3", null, null, 5_000, "h", false)))
        db.watchDao().upsert(WatchedRepoEntity("coil-kt/coil", 1, 0, latestReleaseId = 9, etag = "e", hasUnseenRelease = true, lastCheckedAtMillis = 6_000))

        db.watchDao().observeAll().test {
            val item = awaitItem().single().toModel()!!
            assertEquals("coil-kt/coil", item.repo.fullName)
            assertEquals(listOf("android", "kotlin"), item.repo.topics)
            assertEquals("3.6.3", item.latestRelease?.tagName)
            assertTrue(item.hasUnseenRelease)
        }
    }

    @Test fun `releases are newest first`() = runTest {
        db.releaseDao().upsertAll(
            listOf(
                ReleaseEntity(1, "a/b", "v1", null, null, 1_000, "h", false),
                ReleaseEntity(3, "a/b", "v3", null, null, 3_000, "h", false),
                ReleaseEntity(2, "a/b", "v2", null, null, 2_000, "h", false),
            ),
        )
        db.releaseDao().observeForRepo("a/b").test {
            assertEquals(listOf("v3", "v2", "v1"), awaitItem().map { it.tagName })
        }
    }
}
