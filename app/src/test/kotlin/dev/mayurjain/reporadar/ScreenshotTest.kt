package dev.mayurjain.reporadar

import android.app.Application
import android.graphics.BitmapFactory
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.test.ext.junit.runners.AndroidJUnit4
import coil3.Image
import coil3.annotation.ExperimentalCoilApi
import coil3.asImage
import coil3.compose.AsyncImagePreviewHandler
import coil3.compose.LocalAsyncImagePreviewHandler
import com.github.takahirom.roborazzi.captureRoboImage
import dev.mayurjain.reporadar.core.designsystem.theme.RepoRadarTheme
import dev.mayurjain.reporadar.core.model.CheckInterval
import dev.mayurjain.reporadar.core.model.SearchFilters
import dev.mayurjain.reporadar.core.model.ThemePreference
import dev.mayurjain.reporadar.core.model.UserPreferences
import dev.mayurjain.reporadar.core.testing.SampleData
import dev.mayurjain.reporadar.core.testing.TestNow
import dev.mayurjain.reporadar.feature.explore.ExploreScreen
import dev.mayurjain.reporadar.feature.radar.RadarScreen
import dev.mayurjain.reporadar.feature.radar.RadarUiState
import dev.mayurjain.reporadar.feature.repo.RepoScreen
import dev.mayurjain.reporadar.feature.repo.RepoUiState
import dev.mayurjain.reporadar.feature.settings.SettingsScreen
import dev.mayurjain.reporadar.navigation.AppShell
import dev.mayurjain.reporadar.navigation.TopLevelDestination
import kotlinx.coroutines.flow.flowOf
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Renders every screen with real repo data into `docs/screenshots/`.
 *
 *     ./gradlew :app:recordRoborazziDebug
 *
 * In a normal test run they just render, which still catches crashes in every screen.
 * Avatars come from test resources, so no network is needed.
 */
@OptIn(ExperimentalCoilApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w393dp-h852dp-xxhdpi", application = Application::class)
class ScreenshotTest {

    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val avatars = AsyncImagePreviewHandler { request -> avatar(request.data.toString()) ?: placeholder }

    private val placeholder: Image = android.graphics.drawable.ColorDrawable(0xFFDDD6FE.toInt()).asImage()

    private fun avatar(url: String): Image? {
        val id = url.substringAfter("/u/").substringBefore('?')
        val stream = javaClass.getResourceAsStream("/avatars/$id.png") ?: return null
        val bitmap = stream.use(BitmapFactory::decodeStream) ?: return null
        return bitmap.asImage()
    }

    private fun capture(name: String, dark: Boolean = false, tab: TopLevelDestination? = null, unseen: Int = 2, content: @Composable () -> Unit) {
        compose.setContent {
            CompositionLocalProvider(LocalInspectionMode provides true, LocalAsyncImagePreviewHandler provides avatars) {
                RepoRadarTheme(darkTheme = dark) {
                    AppShell(current = tab, showBottomBar = tab != null, unseenReleases = unseen, onSelect = {}) { content() }
                }
            }
        }
        compose.onRoot().captureRoboImage("../docs/screenshots/$name.png")
    }

    @Composable
    private fun Explore() {
        val loaded = LoadStates(LoadState.NotLoading(false), LoadState.NotLoading(true), LoadState.NotLoading(true))
        val items = flowOf(PagingData.from(SampleData.searchResults, loaded)).collectAsLazyPagingItems()
        ExploreScreen(
            query = "jetpack compose",
            filters = SearchFilters("jetpack compose"),
            items = items,
            followed = setOf("android/nowinandroid", "google/accompanist"),
            now = TestNow,
            onQueryChange = {}, onSortChange = {}, onLanguageChange = {}, onOpenRepo = {}, onToggleFollow = {},
        )
    }

    @Composable
    private fun Repo() = RepoScreen(
        state = RepoUiState(
            fullName = SampleData.coil.fullName,
            repo = SampleData.coil,
            releases = SampleData.coilReleases,
            isFollowed = true,
            isRefreshing = false,
        ),
        now = TestNow,
        onBack = {}, onToggleFollow = {}, onRetry = {},
    )

    @Composable
    private fun Radar() = RadarScreen(
        state = RadarUiState(isLoading = false, items = SampleData.watched, checkInterval = CheckInterval.EVERY_6_HOURS),
        now = TestNow,
        onOpenRepo = {}, onUnfollow = {}, onCheckNow = {}, onExplore = {},
    )

    @Test fun explore() = capture("01_explore", tab = TopLevelDestination.EXPLORE) { Explore() }

    @Test fun repo() = capture("02_repo_details") { Repo() }

    @Test fun radar() = capture("03_radar", tab = TopLevelDestination.RADAR) { Radar() }

    @Test fun settings() = capture("04_settings", tab = TopLevelDestination.SETTINGS) {
        SettingsScreen(UserPreferences(theme = ThemePreference.SYSTEM), {}, {}, {}, {})
    }

    @Test fun exploreDark() = capture("05_explore_dark", dark = true, tab = TopLevelDestination.EXPLORE) { Explore() }

    @Test fun repoDark() = capture("06_repo_details_dark", dark = true) { Repo() }

    @Test fun radarDark() = capture("07_radar_dark", dark = true, tab = TopLevelDestination.RADAR) { Radar() }

    @Test fun radarEmpty() = capture("08_radar_empty", tab = TopLevelDestination.RADAR, unseen = 0) {
        RadarScreen(RadarUiState(isLoading = false), TestNow, {}, {}, {}, {})
    }
}
