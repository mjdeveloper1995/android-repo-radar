package dev.mayurjain.reporadar

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import dev.mayurjain.reporadar.core.designsystem.theme.RepoRadarTheme
import dev.mayurjain.reporadar.core.model.ThemePreference
import dev.mayurjain.reporadar.navigation.RepoRadarApp

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val preference by viewModel.theme.collectAsStateWithLifecycle()
            val unseen by viewModel.unseenReleases.collectAsStateWithLifecycle()
            val dark = when (preference) {
                ThemePreference.LIGHT -> false
                ThemePreference.DARK -> true
                ThemePreference.SYSTEM, null -> isSystemInDarkTheme()
            }
            DisposableEffect(dark) {
                val style = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT) { dark }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                onDispose {}
            }
            val uriHandler = remember { CustomTabsUriHandler(this) }
            RepoRadarTheme(darkTheme = dark) {
                CompositionLocalProvider(LocalUriHandler provides uriHandler) {
                    RepoRadarApp(unseenReleases = unseen)
                }
            }
        }
    }
}

/** Opens GitHub links in a Custom Tab, so the user stays in the app's task. */
private class CustomTabsUriHandler(private val context: Context) : UriHandler {
    override fun openUri(uri: String) {
        CustomTabsIntent.Builder().setShowTitle(true).build().launchUrl(context, uri.toUri())
    }
}
