package dev.mayurjain.reporadar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.mayurjain.reporadar.core.domain.repository.PreferencesRepository
import dev.mayurjain.reporadar.core.domain.repository.RadarRepository
import dev.mayurjain.reporadar.core.model.ThemePreference
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    preferences: PreferencesRepository,
    radar: RadarRepository,
) : ViewModel() {
    /** Null until DataStore has been read, so the first frame uses the right theme. */
    val theme: StateFlow<ThemePreference?> = preferences.preferences
        .map { it.theme }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Drives the badge on the Radar tab. */
    val unseenReleases: StateFlow<Int> = radar.observeWatched()
        .map { list -> list.count { it.hasUnseenRelease } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)
}
