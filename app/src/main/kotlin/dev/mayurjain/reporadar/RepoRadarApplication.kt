package dev.mayurjain.reporadar

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.crossfade
import dagger.hilt.android.HiltAndroidApp
import dev.mayurjain.reporadar.core.domain.repository.PreferencesRepository
import dev.mayurjain.reporadar.core.domain.repository.SyncScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import javax.inject.Inject

@HiltAndroidApp
class RepoRadarApplication : Application(), Configuration.Provider, SingletonImageLoader.Factory {

    @Inject lateinit var workerFactory: HiltWorkerFactory
    @Inject lateinit var preferences: PreferencesRepository
    @Inject lateinit var scheduler: SyncScheduler
    @Inject lateinit var okHttp: dagger.Lazy<OkHttpClient>

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(workerFactory).build()

    override fun onCreate() {
        super.onCreate()
        // Keep the background check in step with Settings (interval, Wi-Fi only).
        appScope.launch {
            preferences.preferences
                .distinctUntilChangedBy { it.checkInterval to it.wifiOnly }
                .collect(scheduler::schedule)
        }
    }

    /** Avatars go through the same OkHttp client (and disk cache) as the API. */
    override fun newImageLoader(context: PlatformContext): ImageLoader = ImageLoader.Builder(context)
        .components { add(OkHttpNetworkFetcherFactory(callFactory = { okHttp.get() })) }
        .crossfade(true)
        .build()
}
