package com.muntaqa.app.domain

/**
 * A single video as presented to the UI. All fields are derived from MediaStore
 * plus the app's own local metadata. The original file is never modified.
 */
data class Video(
    val id: Long,
    val uri: String,
    val displayName: String,
    val folderName: String,
    val folderPath: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val dateAddedSeconds: Long,
    val dateModifiedSeconds: Long,
    val width: Int,
    val height: Int,
    val mimeType: String,
    val isFavorite: Boolean = false,
    val isSaved: Boolean = false,
    val isWatched: Boolean = false,
    val isExcluded: Boolean = false,
    val watchProgressMs: Long = 0L,
    val lastWatchedAt: Long? = null,
    val addedAt: Long = 0L,
    val favoritedAt: Long? = null,
    val folderExcluded: Boolean = false,
) {
    /** True when the video may appear in the short-video feed. */
    val isEligibleForFeed: Boolean get() = !isExcluded && !folderExcluded

    /** Display title without the file extension. */
    val title: String get() = displayName.substringBeforeLast('.').ifBlank { displayName }

    val isLandscape: Boolean get() = width > height

    val resolutionLabel: String
        get() = if (width > 0 && height > 0) "$width × $height" else ""

    /** Whether there is a meaningful saved position to resume from. */
    val hasResumePoint: Boolean
        get() = !isWatched && durationMs > 0 && watchProgressMs in MIN_RESUME_MS..(durationMs * 9 / 10)

    val isPartiallyWatched: Boolean
        get() = !isWatched && watchProgressMs >= MIN_RESUME_MS

    companion object {
        const val MIN_RESUME_MS = 1_500L
    }
}

enum class FeedMode(val key: String) {
    RANDOM("random"),
    UNWATCHED("unwatched"),
    RECENTLY_WATCHED("recent");

    companion object {
        fun fromKey(key: String?): FeedMode = entries.firstOrNull { it.key == key } ?: RANDOM
    }
}

/**
 * Persistent cursor for the Home feed. [remaining] is the ordered queue that
 * follows [currentId]; it can span more than one cycle when the pager has
 * prefetched the start of the next cycle.
 */
data class FeedCycle(
    val mode: FeedMode = FeedMode.RANDOM,
    val currentId: Long? = null,
    val remaining: List<Long> = emptyList(),
    val lastShownId: Long? = null,
)

/** A pager entry. [uid] stays unique even when a video repeats in a later cycle. */
data class FeedPage(
    val uid: Long,
    val videoId: Long,
)

enum class LibraryFilter {
    ALL,
    UNWATCHED,
    WATCHED,
    SAVED,
    EXCLUDED,
}
