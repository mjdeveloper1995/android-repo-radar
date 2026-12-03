package dev.mayurjain.reporadar.core.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.mayurjain.reporadar.core.data.repository.DefaultRadarRepository
import dev.mayurjain.reporadar.core.database.RepoRadarDatabase
import dev.mayurjain.reporadar.core.model.RadarError
import dev.mayurjain.reporadar.core.network.LatestReleaseResult
import dev.mayurjain.reporadar.core.testing.SampleData
import dev.mayurjain.reporadar.core.testing.TestNow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Clock
import java.time.ZoneOffset

@RunWith(AndroidJUnit4::class)
class DefaultRadarRepositoryTest {

    private lateinit var db: RepoRadarDatabase
    private lateinit var radar: DefaultRadarRepository
    private val network = FakeGitHubDataSource()

    private val coil = SampleData.coil
    private val old = SampleData.coilReleases[1]
    private val new = SampleData.coilReleases[0]

    @Before fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), RepoRadarDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        radar = DefaultRadarRepository(network, db, Clock.fixed(TestNow, ZoneOffset.UTC))
    }

    @After fun tearDown() = db.close()

    @Test fun `following records the current release as a baseline, not as new`() = runTest {
        network.latest[coil.fullName] = LatestReleaseResult.Updated(old, "\"e1\"")

        radar.follow(coil)

        val item = radar.observeWatched().first().single()
        assertEquals(old.tagName, item.latestRelease?.tagName)
        assertFalse(item.hasUnseenRelease)
        assertEquals(TestNow, item.lastCheckedAt)
    }

    @Test fun `a newer release is reported once and marked unseen`() = runTest {
        network.latest[coil.fullName] = LatestReleaseResult.Updated(old, "\"e1\"")
        radar.follow(coil)
        network.latest[coil.fullName] = LatestReleaseResult.Updated(new, "\"e2\"")

        val found = radar.checkForNewReleases().getOrThrow()

        assertEquals(listOf(new.tagName), found.map { it.tagName })
        assertEquals("the stored ETag is sent back", "\"e1\"", network.latestEtagsSent.last())
        val item = radar.observeWatched().first().single()
        assertTrue(item.hasUnseenRelease)
        assertEquals(new.tagName, item.latestRelease?.tagName)

        // Same answer again: nothing new to report.
        assertEquals(emptyList<Any>(), radar.checkForNewReleases().getOrThrow())
    }

    @Test fun `304 Not Modified only updates the check time`() = runTest {
        network.latest[coil.fullName] = LatestReleaseResult.Updated(old, "\"e1\"")
        radar.follow(coil)
        network.latest[coil.fullName] = LatestReleaseResult.NotModified

        assertEquals(emptyList<Any>(), radar.checkForNewReleases().getOrThrow())
        assertEquals(old.tagName, radar.observeWatched().first().single().latestRelease?.tagName)
    }

    @Test fun `following works offline and the next check sets the baseline`() = runTest {
        network.error = RadarError.Offline()
        radar.follow(coil)
        assertTrue(radar.observeIsWatched(coil.fullName).first())

        network.error = null
        network.latest[coil.fullName] = LatestReleaseResult.Updated(new, "\"e\"")
        assertEquals("first successful check is only the baseline", emptyList<Any>(), radar.checkForNewReleases().getOrThrow())
    }

    @Test fun `offline check fails so the worker can retry`() = runTest {
        radar.follow(coil)
        network.error = RadarError.Offline()

        assertTrue(radar.checkForNewReleases().exceptionOrNull() is RadarError.Offline)
    }

    @Test fun `opening a repo clears its NEW badge`() = runTest {
        network.latest[coil.fullName] = LatestReleaseResult.Updated(old, null)
        radar.follow(coil)
        network.latest[coil.fullName] = LatestReleaseResult.Updated(new, null)
        radar.checkForNewReleases()

        radar.markSeen(coil.fullName)

        assertFalse(radar.observeWatched().first().single().hasUnseenRelease)
    }

    @Test fun `unseen releases are listed first`() = runTest {
        radar.follow(SampleData.koin)
        network.latest[coil.fullName] = LatestReleaseResult.Updated(old, null)
        radar.follow(coil)
        network.latest[coil.fullName] = LatestReleaseResult.Updated(new, null)
        radar.checkForNewReleases()

        assertEquals(listOf(coil.fullName, SampleData.koin.fullName), radar.observeWatched().first().map { it.repo.fullName })
    }

    @Test fun `unfollow removes the repo`() = runTest {
        radar.follow(coil)
        radar.unfollow(coil.fullName)
        assertFalse(radar.observeIsWatched(coil.fullName).first())
    }
}
