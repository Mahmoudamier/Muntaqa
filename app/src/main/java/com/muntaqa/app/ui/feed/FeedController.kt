package com.muntaqa.app.ui.feed

import com.muntaqa.app.domain.FeedMode
import com.muntaqa.app.domain.FeedPage
import com.muntaqa.app.domain.Video
import kotlinx.coroutines.flow.StateFlow

data class FeedUiState(
    val pages: List<FeedPage> = emptyList(),
    val currentIndex: Int = 0,
    val videosById: Map<Long, Video> = emptyMap(),
    val currentVideo: Video? = null,
    val mode: FeedMode = FeedMode.RANDOM,
    val isHome: Boolean = true,
    val loading: Boolean = true,
    val playbackSpeed: Float = 1f,
    val volume: Float = 0.8f,
    val isMuted: Boolean = false,
    val dailyLimitEnabled: Boolean = false,
    val dailyLimit: Int = 10,
    val todayCount: Int = 0,
    val limitReached: Boolean = false,
    val isLimitBlocked: Boolean = false,
    val atQueueEnd: Boolean = false,
    val libraryCount: Int = 0,
    val eligibleCount: Int = 0,
    val generation: Int = 0,
)

/**
 * Shared contract for the Home feed and the direct player opened from the
 * library or favorites. Both are driven by the same [PlayerViewModel].
 */
interface FeedController {
    val state: StateFlow<FeedUiState>

    fun onPageChanged(index: Int)
    fun setMode(mode: FeedMode)
    fun setPlaybackSpeed(speed: Float)
    fun setVolume(value: Float)
    fun toggleMute()
    fun toggleFavorite(id: Long)
    fun setSaved(id: Long, saved: Boolean)
    fun setExcluded(id: Long, excluded: Boolean)
    fun setWatched(id: Long, watched: Boolean)
    fun resetProgress(id: Long)
    fun onProgress(id: Long, positionMs: Long)
    fun flushProgress(id: Long, positionMs: Long)
    fun onVideoCompleted(id: Long)
    fun setDailyLimit(enabled: Boolean, limit: Int)
}
