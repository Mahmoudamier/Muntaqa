package com.muntaqa.app.ui.feed

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.muntaqa.app.data.preferences.AppPreferences
import com.muntaqa.app.data.preferences.UserPreferencesRepository
import com.muntaqa.app.data.repository.VideoRepository
import com.muntaqa.app.domain.FeedCycle
import com.muntaqa.app.domain.FeedMode
import com.muntaqa.app.domain.FeedPage
import com.muntaqa.app.domain.PlaybackPlanner
import com.muntaqa.app.domain.Video
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Random

/**
 * Drives both the Home short-video feed ([isHome] = true) and the direct player
 * opened from the library/favorites. A single instance owns one feed session:
 * the pager's page plan, the persisted random cycle, daily-limit state, volume,
 * playback speed, and all per-video actions.
 */
class PlayerViewModel(
    private val repository: VideoRepository,
    private val prefs: UserPreferencesRepository,
    private val isHome: Boolean,
    private val startId: Long = -1L,
    private val source: String = "library",
    private val queueToken: String? = null,
    private val random: Random = Random(),
) : ViewModel(), FeedController {

    private val _state = MutableStateFlow(FeedUiState(isHome = isHome))
    override val state: StateFlow<FeedUiState> = _state.asStateFlow()

    private var videosLoaded = false
    private var prefsLoaded = false
    private var initialized = false

    private var videos: List<Video> = emptyList()
    private var videosById: Map<Long, Video> = emptyMap()
    private var pages: List<FeedPage> = emptyList()
    private var currentIndex = 0
    private var generation = 0
    private var uidCounter = 0L

    private var mode: FeedMode = FeedMode.RANDOM
    private var cycle: FeedCycle = FeedCycle()
    private var lastSavedCycle: FeedCycle? = null
    private var atQueueEnd = false

    private var countedForCurrentActivation = false
    private var bypassId: Long? = null
    private var latestPositionMs = 0L
    private var lastProgressSaveAt = 0L

    private var previousPrefs: AppPreferences? = null
    private var playbackSpeed = 1f
    private var dailyLimitEnabled = false
    private var dailyLimit = 10
    private var todayCount = 0
    private var startMuted = false
    private var lastVolume = 0.8f
    private var effectiveVolume = 0.8f
    private var isMuted = false
    private var lastNonZeroVolume = 0.8f
    private var volumeInitialized = false
    private var volumeSaveJob: Job? = null

    init {
        viewModelScope.launch {
            prefs.preferences.collect { onPrefs(it) }
        }
        viewModelScope.launch {
            repository.videos.collect { onVideos(it) }
        }
    }

    // ---------------------------------------------------------------------
    // Flows from storage
    // ---------------------------------------------------------------------

    private fun onPrefs(p: AppPreferences) {
        val old = previousPrefs
        previousPrefs = p
        prefsLoaded = true
        playbackSpeed = p.playbackSpeed
        dailyLimitEnabled = p.dailyLimitEnabled
        dailyLimit = p.dailyLimit
        todayCount = p.todayViewCount

        if (!volumeInitialized) {
            startMuted = p.startMuted
            lastVolume = p.lastVolume
            effectiveVolume = if (p.startMuted) 0f else p.lastVolume.coerceIn(0f, 1f)
            isMuted = effectiveVolume <= MUTE_EPSILON
            if (p.lastVolume > 0.01f) lastNonZeroVolume = p.lastVolume
            volumeInitialized = true
        } else if (old != null && old.startMuted != p.startMuted) {
            startMuted = p.startMuted
            if (p.startMuted) {
                if (effectiveVolume > 0.01f) lastNonZeroVolume = effectiveVolume
                effectiveVolume = 0f
                isMuted = true
            } else {
                effectiveVolume = p.lastVolume.coerceIn(0f, 1f)
                isMuted = effectiveVolume <= MUTE_EPSILON
                if (effectiveVolume > 0.01f) lastNonZeroVolume = effectiveVolume
            }
        } else if (old != null && old.lastVolume != p.lastVolume && volumeSaveJob?.isActive != true) {
            lastVolume = p.lastVolume
            if (p.lastVolume > 0.01f) {
                effectiveVolume = p.lastVolume
                isMuted = false
                lastNonZeroVolume = p.lastVolume
            } else if (!p.startMuted) {
                effectiveVolume = 0f
                isMuted = true
            }
        }

        if (!initialized) {
            if (isHome) {
                mode = p.feedMode
                cycle = p.cycle ?: FeedCycle(mode = mode)
                lastSavedCycle = p.cycle
            } else {
                mode = p.feedMode
            }
            tryInitialize()
        } else if (isHome) {
            if (p.feedMode != mode) {
                mode = p.feedMode
                rebuildForMode()
            } else if (p.cycle == null && cycle.currentId != null) {
                // Watch history was reset: clear the cycle and start a fresh one.
                cycle = FeedCycle(mode = mode)
                lastSavedCycle = null
                rebuildForMode()
            }
        }
        publishState()
    }

    private fun onVideos(list: List<Video>) {
        videos = list
        videosById = list.associateBy { it.id }
        videosLoaded = true
        if (!initialized) {
            tryInitialize()
        } else if (isHome) {
            reconcileHome()
        } else {
            reconcileDirect()
        }
        publishState()
    }

    private fun tryInitialize() {
        if (initialized || !prefsLoaded || !videosLoaded) return
        initialized = true
        if (isHome) {
            val eligible = videos.filter { it.isEligibleForFeed }
            val restored = cycle.takeIf {
                it.currentId != null || it.remaining.isNotEmpty() || it.mode != mode
            }
            val resolved = PlaybackPlanner.resolve(restored, mode, eligible, random)
            applyResolvedCycle(resolved, save = resolved != lastSavedCycle)
        } else {
            initializeDirect()
        }
        publishState()
    }

    private fun initializeDirect() {
        val fromStore = PlayerQueueStore.get(queueToken, startId)?.takeIf { it.isNotEmpty() }
        val ids = fromStore ?: fallbackDirectIds()
        if (ids.isEmpty()) {
            pages = emptyList()
            currentIndex = 0
            atQueueEnd = false
            generation = 0
            return
        }
        val startIndex = ids.indexOf(startId).takeIf { it >= 0 } ?: 0
        pages = ids.drop(startIndex).map { FeedPage(uid = nextUid(), videoId = it) }
        currentIndex = 0
        atQueueEnd = false
        generation = 0
    }

    private fun fallbackDirectIds(): List<Long> {
        val pool = if (source == "favorites") videos.filter { it.isFavorite } else videos
        val sorted = if (source == "favorites") {
            pool.sortedWith(compareByDescending<Video> { it.favoritedAt ?: 0L }.thenByDescending { it.id })
        } else {
            pool.sortedWith(compareByDescending<Video> { it.dateAddedSeconds }.thenByDescending { it.id })
        }
        val ids = sorted.map { it.id }
        return if (startId in ids) ids else emptyList()
    }

    private fun rebuildForMode() {
        val eligible = videos.filter { it.isEligibleForFeed }
        val resolved = PlaybackPlanner.resolve(cycle, mode, eligible, random)
        applyResolvedCycle(resolved, save = true)
    }

    private fun applyResolvedCycle(resolved: FeedCycle, save: Boolean) {
        cycle = resolved
        pages = buildPages(resolved)
        currentIndex = 0
        countedForCurrentActivation = false
        bypassId = null
        atQueueEnd = false
        latestPositionMs = 0L
        generation += 1
        if (save) persistCycle()
        if (isHome && pages.isNotEmpty() && currentIndex == pages.lastIndex) {
            extendIfAtEnd()
        }
    }

    private fun buildPages(cycle: FeedCycle): List<FeedPage> {
        val current = cycle.currentId ?: return emptyList()
        val result = ArrayList<FeedPage>(1 + cycle.remaining.size)
        result.add(FeedPage(uid = nextUid(), videoId = current))
        cycle.remaining.forEach { id -> result.add(FeedPage(uid = nextUid(), videoId = id)) }
        return result
    }

    private fun persistCycle() {
        if (cycle == lastSavedCycle) return
        lastSavedCycle = cycle
        viewModelScope.launch { prefs.saveCycle(cycle) }
    }

    private fun syncCycleToPages() {
        val current = pages.getOrNull(currentIndex)?.videoId
        cycle = cycle.copy(
            mode = mode,
            currentId = current,
            remaining = if (current == null) emptyList() else pages.drop(currentIndex + 1).map { it.videoId },
            lastShownId = current ?: cycle.lastShownId,
        )
    }

    private fun extendIfAtEnd() {
        if (!isHome || pages.isEmpty() || currentIndex != pages.lastIndex) return
        val eligible = videos.filter { it.isEligibleForFeed }
        val (newCycle, appended) = PlaybackPlanner.extend(cycle, eligible, random)
        if (appended.isEmpty()) {
            cycle = newCycle
            atQueueEnd = true
            return
        }
        cycle = newCycle
        pages = pages + appended.map { FeedPage(uid = nextUid(), videoId = it) }
        atQueueEnd = false
        persistCycle()
    }

    private fun reconcileHome() {
        val eligible = videos.filter { it.isEligibleForFeed }
        val eligibleIds = eligible.mapTo(HashSet()) { it.id }

        if (pages.isEmpty()) {
            if (eligible.isNotEmpty() || cycle.currentId != null || cycle.remaining.isNotEmpty()) {
                val resolved = PlaybackPlanner.resolve(cycle, mode, eligible, random)
                applyResolvedCycle(resolved, save = resolved != lastSavedCycle)
            }
            return
        }

        val currentPage = pages.getOrNull(currentIndex)
        if (currentPage == null || currentPage.videoId !in eligibleIds) {
            val remainingAfter = pages.drop(currentIndex + 1)
                .map { it.videoId }
                .filter { it in eligibleIds }
            val base = cycle.copy(mode = mode, currentId = null, remaining = remainingAfter)
            val resolved = PlaybackPlanner.resolve(base, mode, eligible, random)
            applyResolvedCycle(resolved, save = true)
            return
        }

        val validPages = pages.filter { it.videoId in eligibleIds }
        if (validPages.size != pages.size) {
            val newIndex = validPages.indexOfFirst { it.uid == currentPage.uid }.coerceAtLeast(0)
            pages = validPages
            currentIndex = newIndex.coerceIn(0, pages.lastIndex)
            syncCycleToPages()
            persistCycle()
            if (currentIndex == pages.lastIndex) extendIfAtEnd()
        }
    }

    private fun reconcileDirect() {
        if (pages.isEmpty()) return
        val availableIds = videos.mapTo(HashSet()) { it.id }
        val validPages = pages.filter { it.videoId in availableIds }
        if (validPages.size == pages.size) return
        val currentPage = pages.getOrNull(currentIndex)
        pages = validPages
        if (pages.isEmpty()) {
            currentIndex = 0
            countedForCurrentActivation = false
            bypassId = null
            return
        }
        val newIndex = currentPage?.let { cp -> validPages.indexOfFirst { it.uid == cp.uid } } ?: -1
        if (newIndex >= 0) {
            currentIndex = newIndex
        } else {
            currentIndex = currentIndex.coerceIn(0, pages.lastIndex)
            countedForCurrentActivation = false
            bypassId = null
            latestPositionMs = 0L
        }
    }

    // ---------------------------------------------------------------------
    // State publication
    // ---------------------------------------------------------------------

    private fun publishState() {
        val safeIndex = if (pages.isEmpty()) 0 else currentIndex.coerceIn(0, pages.lastIndex)
        val currentPage = pages.getOrNull(safeIndex)
        val currentVideo = currentPage?.let { videosById[it.videoId] }
        val limitReached = dailyLimitEnabled && dailyLimit > 0 && todayCount >= dailyLimit
        val blocked = limitReached && currentPage != null && bypassId != currentPage.videoId
        val atEnd = when {
            pages.isEmpty() -> false
            isHome -> atQueueEnd && safeIndex == pages.lastIndex
            else -> safeIndex == pages.lastIndex
        }
        _state.value = FeedUiState(
            pages = pages,
            currentIndex = safeIndex,
            videosById = videosById,
            currentVideo = currentVideo,
            mode = mode,
            isHome = isHome,
            loading = !initialized,
            playbackSpeed = playbackSpeed,
            volume = effectiveVolume,
            isMuted = isMuted,
            dailyLimitEnabled = dailyLimitEnabled,
            dailyLimit = dailyLimit,
            todayCount = todayCount,
            limitReached = limitReached,
            isLimitBlocked = blocked,
            atQueueEnd = atEnd,
            libraryCount = videos.size,
            eligibleCount = videos.count { it.isEligibleForFeed },
            generation = generation,
        )
    }

    private fun nextUid(): Long {
        uidCounter += 1
        return uidCounter
    }

    private fun currentVideoId(): Long? = pages.getOrNull(currentIndex)?.videoId

    // ---------------------------------------------------------------------
    // FeedController: navigation & playback state
    // ---------------------------------------------------------------------

    override fun onPageChanged(index: Int) {
        if (index == currentIndex || index !in pages.indices) return
        persistProgress()
        currentIndex = index
        countedForCurrentActivation = false
        bypassId = null
        latestPositionMs = 0L
        atQueueEnd = false
        if (isHome) {
            syncCycleToPages()
            persistCycle()
            extendIfAtEnd()
        }
        publishState()
    }

    override fun setMode(mode: FeedMode) {
        if (!isHome || mode == this.mode) return
        viewModelScope.launch { prefs.setFeedMode(mode) }
    }

    override fun setPlaybackSpeed(speed: Float) {
        val normalized = PlaybackPlanner.normalizeSpeed(speed)
        playbackSpeed = normalized
        _state.value = _state.value.copy(playbackSpeed = normalized)
        viewModelScope.launch { prefs.setPlaybackSpeed(normalized) }
    }

    override fun setVolume(value: Float) {
        val clamped = value.coerceIn(0f, 1f)
        effectiveVolume = clamped
        isMuted = clamped <= MUTE_EPSILON
        if (clamped > 0.01f) lastNonZeroVolume = clamped
        _state.value = _state.value.copy(volume = effectiveVolume, isMuted = isMuted)
        scheduleVolumeSave()
    }

    override fun toggleMute() {
        if (isMuted || effectiveVolume <= 0.01f) {
            effectiveVolume = if (lastNonZeroVolume > 0.01f) lastNonZeroVolume else 0.8f
            isMuted = false
        } else {
            lastNonZeroVolume = effectiveVolume
            effectiveVolume = 0f
            isMuted = true
        }
        _state.value = _state.value.copy(volume = effectiveVolume, isMuted = isMuted)
        scheduleVolumeSave()
    }

    private fun scheduleVolumeSave() {
        volumeSaveJob?.cancel()
        volumeSaveJob = viewModelScope.launch {
            delay(220)
            prefs.setLastVolume(if (isMuted) 0f else effectiveVolume)
        }
    }

    override fun setDailyLimit(enabled: Boolean, limit: Int) {
        viewModelScope.launch { prefs.setDailyLimitConfig(enabled, limit) }
    }

    // ---------------------------------------------------------------------
    // FeedController: per-video actions
    // ---------------------------------------------------------------------

    override fun toggleFavorite(id: Long) {
        val video = videosById[id] ?: return
        val target = !video.isFavorite
        val favoritedAt = if (target) System.currentTimeMillis() else null
        applyLocalVideo(id) { it.copy(isFavorite = target, favoritedAt = favoritedAt) }
        publishState()
        viewModelScope.launch { repository.setFavorite(id, target) }
    }

    override fun setSaved(id: Long, saved: Boolean) {
        if (videosById[id] == null) return
        applyLocalVideo(id) { it.copy(isSaved = saved) }
        publishState()
        viewModelScope.launch { repository.setSaved(id, saved) }
    }

    override fun setExcluded(id: Long, excluded: Boolean) {
        if (videosById[id] == null) return
        applyLocalVideo(id) { it.copy(isExcluded = excluded) }
        if (isHome) reconcileHome() else reconcileDirect()
        publishState()
        viewModelScope.launch { repository.setExcluded(id, excluded) }
    }

    override fun setWatched(id: Long, watched: Boolean) {
        if (videosById[id] == null) return
        if (watched) {
            val isCurrent = id == currentVideoId()
            val shouldCount = isCurrent && !countedForCurrentActivation
            if (isCurrent) countedForCurrentActivation = true
            markWatchedInternal(id, countView = shouldCount)
        } else {
            applyLocalVideo(id) { it.copy(isWatched = false, lastWatchedAt = null, watchProgressMs = 0L) }
            if (id == currentVideoId()) latestPositionMs = 0L
            publishState()
            viewModelScope.launch { repository.setWatched(id, false, countView = false) }
        }
    }

    override fun onVideoCompleted(id: Long) {
        if (id != currentVideoId() || countedForCurrentActivation) return
        countedForCurrentActivation = true
        markWatchedInternal(id, countView = true)
    }

    private fun markWatchedInternal(id: Long, countView: Boolean) {
        val now = System.currentTimeMillis()
        applyLocalVideo(id) { it.copy(isWatched = true, lastWatchedAt = now, watchProgressMs = 0L) }
        val isCurrent = id == currentVideoId()
        if (isCurrent) latestPositionMs = 0L
        if (countView && isCurrent && dailyLimitEnabled && dailyLimit > 0 && todayCount + 1 >= dailyLimit) {
            // Let the current video finish; the wall appears on the next page.
            bypassId = id
        }
        publishState()
        viewModelScope.launch {
            val newCount = repository.setWatched(id, true, countView = countView)
            if (newCount != null) {
                todayCount = newCount
                if (isCurrent && dailyLimitEnabled && dailyLimit > 0 && newCount >= dailyLimit) {
                    bypassId = id
                }
                publishState()
            }
        }
    }

    override fun resetProgress(id: Long) {
        if (videosById[id] == null) return
        applyLocalVideo(id) { it.copy(watchProgressMs = 0L) }
        if (id == currentVideoId()) latestPositionMs = 0L
        publishState()
        viewModelScope.launch { repository.updateProgress(id, 0L) }
    }

    override fun onProgress(id: Long, positionMs: Long) {
        if (id != currentVideoId()) return
        latestPositionMs = positionMs
        val now = SystemClock.elapsedRealtime()
        if (now - lastProgressSaveAt >= PROGRESS_SAVE_INTERVAL_MS) {
            lastProgressSaveAt = now
            persistProgress()
        }
    }

    override fun flushProgress(id: Long, positionMs: Long) {
        if (id != currentVideoId()) return
        latestPositionMs = positionMs
        persistProgress()
    }

    private fun persistProgress() {
        val page = pages.getOrNull(currentIndex) ?: return
        val video = videosById[page.videoId] ?: return
        if (video.isWatched) return
        val duration = video.durationMs
        if (duration <= 0L) return
        val position = latestPositionMs
        if (position < Video.MIN_RESUME_MS || position >= duration * 9 / 10) return
        viewModelScope.launch { repository.updateProgress(video.id, position) }
    }

    private fun applyLocalVideo(id: Long, transform: (Video) -> Video) {
        val existing = videosById[id] ?: return
        val updated = transform(existing)
        videosById = videosById + (id to updated)
        videos = videos.map { if (it.id == id) updated else it }
    }

    private companion object {
        const val MUTE_EPSILON = 0.001f
        const val PROGRESS_SAVE_INTERVAL_MS = 5_000L
    }
}
