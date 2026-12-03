package dev.mayurjain.reporadar.sync

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.ListenableWorker
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import androidx.work.testing.TestListenableWorkerBuilder
import dev.mayurjain.reporadar.core.model.RadarError
import dev.mayurjain.reporadar.core.model.UserPreferences
import dev.mayurjain.reporadar.core.testing.FakePreferencesRepository
import dev.mayurjain.reporadar.core.testing.FakeRadarRepository
import dev.mayurjain.reporadar.core.testing.SampleData
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf

@RunWith(AndroidJUnit4::class)
class ReleaseCheckWorkerTest {

    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val radar = FakeRadarRepository()
    private var prefs = FakePreferencesRepository()
    private val notifications get() = shadowOf(context.getSystemService(NotificationManager::class.java)).allNotifications

    @Before fun grant() = shadowOf(context).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)

    private suspend fun run(attempt: Int = 0): ListenableWorker.Result {
        val worker = TestListenableWorkerBuilder<ReleaseCheckWorker>(context)
            .setRunAttemptCount(attempt)
            .setWorkerFactory(object : WorkerFactory() {
                override fun createWorker(appContext: Context, workerClassName: String, params: WorkerParameters) =
                    ReleaseCheckWorker(appContext, params, radar, prefs, ReleaseNotifier(appContext))
            })
            .build()
        return worker.doWork()
    }

    @Test fun `new releases become notifications`() = runTest {
        val releases = SampleData.watched.take(2).mapNotNull { it.latestRelease }
        radar.checkResult = Result.success(releases)

        assertEquals(ListenableWorker.Result.success(), run())

        // One per release plus a group summary.
        assertEquals(3, notifications.size)
        assertTrue(notifications.any { shadowOf(it).contentTitle == "New release in JetBrains/kotlin" })
    }

    @Test fun `nothing new, no notification`() = runTest {
        assertEquals(ListenableWorker.Result.success(), run())
        assertEquals(0, notifications.size)
    }

    @Test fun `respects the notifications setting`() = runTest {
        prefs = FakePreferencesRepository(UserPreferences(notifyOnRelease = false))
        radar.checkResult = Result.success(listOfNotNull(SampleData.watched.first().latestRelease))

        run()

        assertEquals(1, radar.checks)
        assertEquals(0, notifications.size)
    }

    @Test fun `offline retries a few times, then waits for the next period`() = runTest {
        radar.checkResult = Result.failure(RadarError.Offline())
        assertEquals(ListenableWorker.Result.retry(), run(attempt = 0))
        assertEquals(ListenableWorker.Result.success(), run(attempt = 3))
    }
}
