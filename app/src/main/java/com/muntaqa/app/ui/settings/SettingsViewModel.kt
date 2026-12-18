package com.muntaqa.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.muntaqa.app.data.preferences.AppLanguage
import com.muntaqa.app.data.preferences.AppTheme
import com.muntaqa.app.data.preferences.UserPreferencesRepository
import com.muntaqa.app.data.repository.ThumbnailRepository
import com.muntaqa.app.data.repository.VideoRepository
import com.muntaqa.app.domain.FeedMode
import com.muntaqa.app.domain.Video
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val repository: VideoRepository,
    private val prefs: UserPreferencesRepository,
    private val thumbnails: ThumbnailRepository,
) : ViewModel() {

    val preferences = prefs.preferences.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = com.muntaqa.app.data.preferences.AppPreferences(),
    )

    val videos = repository.videos.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList<Video>(),
    )

    /**
     * Persists the language, then invokes [onApplied] so the Activity can be
     * recreated with the new locale before any new frame is drawn.
     */
    fun setLanguage(language: AppLanguage, onApplied: () -> Unit = {}) {
        viewModelScope.launch {
            prefs.setLanguage(language)
            onApplied()
        }
    }

    fun setTheme(theme: AppTheme) {
        viewModelScope.launch { prefs.setTheme(theme) }
    }

    fun setFeedMode(mode: FeedMode) {
        viewModelScope.launch { prefs.setFeedMode(mode) }
    }

    fun setPlaybackSpeed(speed: Float) {
        viewModelScope.launch { prefs.setPlaybackSpeed(speed) }
    }

    fun setStartMuted(muted: Boolean) {
        viewModelScope.launch { prefs.setStartMuted(muted) }
    }

    fun setDailyLimitConfig(enabled: Boolean, limit: Int) {
        viewModelScope.launch { prefs.setDailyLimitConfig(enabled, limit) }
    }

    fun resetWatchHistory() {
        viewModelScope.launch { repository.resetWatchHistory() }
    }

    fun clearCache(onResult: (Long) -> Unit) {
        viewModelScope.launch {
            val freed = thumbnails.clearDiskCache()
            onResult(freed)
        }
    }
}
