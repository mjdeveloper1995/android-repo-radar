package dev.mayurjain.reporadar.feature.radar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.mayurjain.reporadar.core.domain.repository.PreferencesRepository
import dev.mayurjain.reporadar.core.domain.repository.RadarRepository
import dev.mayurjain.reporadar.core.domain.repository.SyncScheduler
import dev.mayurjain.reporadar.core.model.CheckInterval
import dev.mayurjain.reporadar.core.model.WatchedRepo
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import javax.inject.Inject

data class RadarUiState(
    val isLoading: Boolean = true,
    val items: List<WatchedRepo> = emptyList(),
    val isChecking: Boolean = false,
    val checkInterval: CheckInterval = CheckInterval.EVERY_6_HOURS,
) {
    val newCount: Int get() = items.count { it.hasUnseenRelease }
    val lastCheckedAt: Instant? get() = items.mapNotNull { it.lastCheckedAt }.maxOrNull()
}

sealed interface RadarEvent {
    data class Unfollowed(val item: WatchedRepo) : RadarEvent
}

@HiltViewModel
class RadarViewModel @Inject constructor(
    private val radar: RadarRepository,
    private val scheduler: SyncScheduler,
    preferences: PreferencesRepository,
) : ViewModel() {

    val uiState: StateFlow<RadarUiState> = combine(
        radar.observeWatched(),
        scheduler.isChecking,
        preferences.preferences,
    ) { items, checking, prefs ->
        RadarUiState(isLoading = false, items = items, isChecking = checking, checkInterval = prefs.checkInterval)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RadarUiState())

    private val events = Channel<RadarEvent>(Channel.BUFFERED)
    val eventFlow: Flow<RadarEvent> = events.receiveAsFlow()

    fun checkNow() = scheduler.checkNow()

    fun unfollow(item: WatchedRepo) {
        viewModelScope.launch {
            radar.unfollow(item.repo.fullName)
            events.send(RadarEvent.Unfollowed(item))
        }
    }

    fun undoUnfollow(item: WatchedRepo) {
        viewModelScope.launch { radar.follow(item.repo) }
    }
}
