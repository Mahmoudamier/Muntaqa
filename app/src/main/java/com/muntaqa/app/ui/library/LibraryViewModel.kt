package com.muntaqa.app.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.muntaqa.app.data.preferences.LibrarySort
import com.muntaqa.app.data.preferences.LibraryView
import com.muntaqa.app.data.preferences.UserPreferencesRepository
import com.muntaqa.app.data.repository.VideoRepository
import com.muntaqa.app.domain.LibraryFilter
import com.muntaqa.app.domain.Video
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CollectionUiState(
    val items: List<Video> = emptyList(),
    val loading: Boolean = true,
    val favoritesOnly: Boolean = false,
    val query: String = "",
    val filter: LibraryFilter = LibraryFilter.ALL,
    val sort: LibrarySort = LibrarySort.DATE_NEWEST,
    val view: LibraryView = LibraryView.GRID,
    val filterCounts: Map<LibraryFilter, Int> = emptyMap(),
    val totalCount: Int = 0,
    val unwatchedCount: Int = 0,
    val favoritesCount: Int = 0,
    val allById: Map<Long, Video> = emptyMap(),
)

/**
 * Backs both My Library and Favorites. Filtering and sorting run off the main
 * thread, and all mutations go straight to the repository so every screen
 * stays in sync.
 */
class LibraryViewModel(
    private val repository: VideoRepository,
    private val prefs: UserPreferencesRepository,
    val favoritesOnly: Boolean,
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val filter = MutableStateFlow(LibraryFilter.ALL)

    val uiState: StateFlow<CollectionUiState> = combine(
        repository.videos,
        prefs.preferences,
        query,
        filter,
    ) { videos, preferences, currentQuery, currentFilter ->
        val base = if (favoritesOnly) videos.filter { it.isFavorite } else videos
        val counts = mapOf(
            LibraryFilter.ALL to videos.size,
            LibraryFilter.UNWATCHED to videos.count { !it.isWatched },
            LibraryFilter.WATCHED to videos.count { it.isWatched },
            LibraryFilter.SAVED to videos.count { it.isSaved },
            LibraryFilter.EXCLUDED to videos.count { it.isExcluded || it.folderExcluded },
        )
        val filtered = if (favoritesOnly) {
            base
        } else {
            when (currentFilter) {
                LibraryFilter.ALL -> base
                LibraryFilter.UNWATCHED -> base.filter { !it.isWatched }
                LibraryFilter.WATCHED -> base.filter { it.isWatched }
                LibraryFilter.SAVED -> base.filter { it.isSaved }
                LibraryFilter.EXCLUDED -> base.filter { it.isExcluded || it.folderExcluded }
            }
        }
        val needle = currentQuery.trim()
        val searched = if (needle.isEmpty()) {
            filtered
        } else {
            filtered.filter { video ->
                video.title.contains(needle, ignoreCase = true) ||
                    video.displayName.contains(needle, ignoreCase = true)
            }
        }
        val sorted = if (favoritesOnly) {
            searched.sortedWith(
                compareByDescending<Video> { it.favoritedAt ?: 0L }.thenByDescending { it.id },
            )
        } else {
            sortVideos(searched, preferences.librarySort)
        }
        CollectionUiState(
            items = sorted,
            loading = false,
            favoritesOnly = favoritesOnly,
            query = currentQuery,
            filter = currentFilter,
            sort = preferences.librarySort,
            view = if (favoritesOnly) preferences.favoritesView else preferences.libraryView,
            filterCounts = counts,
            totalCount = if (favoritesOnly) base.size else videos.size,
            unwatchedCount = videos.count { !it.isWatched },
            favoritesCount = videos.count { it.isFavorite },
            allById = videos.associateBy { it.id },
        )
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CollectionUiState(favoritesOnly = favoritesOnly, loading = true),
    )

    fun setQuery(value: String) {
        query.value = value
    }

    fun setFilter(value: LibraryFilter) {
        filter.value = value
    }

    fun setSort(sort: LibrarySort) {
        viewModelScope.launch { prefs.setLibrarySort(sort) }
    }

    fun toggleView() {
        val next = if (uiState.value.view == LibraryView.GRID) LibraryView.LIST else LibraryView.GRID
        viewModelScope.launch {
            if (favoritesOnly) prefs.setFavoritesView(next) else prefs.setLibraryView(next)
        }
    }

    fun setFavorite(id: Long, favorite: Boolean) {
        viewModelScope.launch { repository.setFavorite(id, favorite) }
    }

    fun setSaved(id: Long, saved: Boolean) {
        viewModelScope.launch { repository.setSaved(id, saved) }
    }

    fun setWatched(id: Long, watched: Boolean) {
        // Marking from a list is housekeeping, not a viewing session, so it does
        // not consume the daily feed limit.
        viewModelScope.launch { repository.setWatched(id, watched, countView = false) }
    }

    fun setExcluded(id: Long, excluded: Boolean) {
        viewModelScope.launch { repository.setExcluded(id, excluded) }
    }

    fun clearProgress(id: Long) {
        viewModelScope.launch { repository.updateProgress(id, 0L) }
    }

    fun clearSearchAndFilter() {
        query.value = ""
        filter.value = LibraryFilter.ALL
    }

    private fun sortVideos(list: List<Video>, sort: LibrarySort): List<Video> = when (sort) {
        LibrarySort.DATE_NEWEST -> list.sortedWith(
            compareByDescending<Video> { it.dateAddedSeconds }.thenByDescending { it.id },
        )
        LibrarySort.DATE_OLDEST -> list.sortedWith(
            compareBy<Video> { it.dateAddedSeconds }.thenBy { it.id },
        )
        LibrarySort.DURATION_LONGEST -> list.sortedWith(
            compareByDescending<Video> { it.durationMs }.thenBy { it.title.lowercase() },
        )
        LibrarySort.DURATION_SHORTEST -> list.sortedWith(
            compareBy<Video> { it.durationMs }.thenBy { it.title.lowercase() },
        )
        LibrarySort.NAME_ASC -> list.sortedWith(
            compareBy<Video> { it.title.lowercase() }.thenBy { it.id },
        )
        LibrarySort.NAME_DESC -> list.sortedWith(
            compareByDescending<Video> { it.title.lowercase() }.thenByDescending { it.id },
        )
    }
}
