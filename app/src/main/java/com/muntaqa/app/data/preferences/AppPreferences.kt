package com.muntaqa.app.data.preferences

import com.muntaqa.app.domain.FeedCycle
import com.muntaqa.app.domain.FeedMode

enum class AppLanguage(val tag: String) {
    ARABIC("ar"),
    ENGLISH("en");

    companion object {
        fun fromTag(tag: String?): AppLanguage = entries.firstOrNull { it.tag == tag } ?: ARABIC
    }
}

enum class AppTheme(val key: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromKey(key: String?): AppTheme = entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

enum class LibrarySort(val key: String) {
    DATE_NEWEST("date_newest"),
    DATE_OLDEST("date_oldest"),
    DURATION_LONGEST("duration_longest"),
    DURATION_SHORTEST("duration_shortest"),
    NAME_ASC("name_asc"),
    NAME_DESC("name_desc");

    companion object {
        fun fromKey(key: String?): LibrarySort = entries.firstOrNull { it.key == key } ?: DATE_NEWEST
    }
}

enum class LibraryView(val key: String) {
    GRID("grid"),
    LIST("list");

    companion object {
        fun fromKey(key: String?): LibraryView = entries.firstOrNull { it.key == key } ?: GRID
    }
}

data class AppPreferences(
    val language: AppLanguage = AppLanguage.ARABIC,
    val theme: AppTheme = AppTheme.SYSTEM,
    val feedMode: FeedMode = FeedMode.RANDOM,
    val playbackSpeed: Float = 1f,
    val startMuted: Boolean = false,
    val lastVolume: Float = 0.8f,
    val dailyLimitEnabled: Boolean = false,
    val dailyLimit: Int = 10,
    val dailyViewDate: String = "",
    val dailyViewCount: Int = 0,
    /** Today's view count, already reset to zero when the stored date is not today. */
    val todayViewCount: Int = 0,
    val excludedFolders: Set<String> = emptySet(),
    val librarySort: LibrarySort = LibrarySort.DATE_NEWEST,
    val libraryView: LibraryView = LibraryView.GRID,
    val favoritesView: LibraryView = LibraryView.GRID,
    val cycle: FeedCycle? = null,
)
