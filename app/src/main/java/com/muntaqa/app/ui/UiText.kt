package com.muntaqa.app.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.muntaqa.app.R
import com.muntaqa.app.data.preferences.AppTheme
import com.muntaqa.app.data.preferences.LibrarySort
import com.muntaqa.app.domain.FeedMode
import com.muntaqa.app.domain.LibraryFilter

@Composable
fun FeedMode.chipLabel(): String = stringResource(
    when (this) {
        FeedMode.RANDOM -> R.string.mode_chip_random
        FeedMode.UNWATCHED -> R.string.mode_chip_unwatched
        FeedMode.RECENTLY_WATCHED -> R.string.mode_chip_recent
    },
)

@Composable
fun FeedMode.label(): String = stringResource(
    when (this) {
        FeedMode.RANDOM -> R.string.mode_random
        FeedMode.UNWATCHED -> R.string.mode_unwatched
        FeedMode.RECENTLY_WATCHED -> R.string.mode_recent
    },
)

@Composable
fun FeedMode.description(): String = stringResource(
    when (this) {
        FeedMode.RANDOM -> R.string.mode_random_desc
        FeedMode.UNWATCHED -> R.string.mode_unwatched_desc
        FeedMode.RECENTLY_WATCHED -> R.string.mode_recent_desc
    },
)

@Composable
fun LibraryFilter.label(): String = stringResource(
    when (this) {
        LibraryFilter.ALL -> R.string.filter_all
        LibraryFilter.UNWATCHED -> R.string.filter_unwatched
        LibraryFilter.WATCHED -> R.string.filter_watched
        LibraryFilter.SAVED -> R.string.filter_saved
        LibraryFilter.EXCLUDED -> R.string.filter_excluded
    },
)

@Composable
fun LibrarySort.label(): String = stringResource(
    when (this) {
        LibrarySort.DATE_NEWEST -> R.string.sort_date_newest
        LibrarySort.DATE_OLDEST -> R.string.sort_date_oldest
        LibrarySort.DURATION_LONGEST -> R.string.sort_duration_longest
        LibrarySort.DURATION_SHORTEST -> R.string.sort_duration_shortest
        LibrarySort.NAME_ASC -> R.string.sort_name_asc
        LibrarySort.NAME_DESC -> R.string.sort_name_desc
    },
)

@Composable
fun AppTheme.label(): String = stringResource(
    when (this) {
        AppTheme.SYSTEM -> R.string.theme_system
        AppTheme.LIGHT -> R.string.theme_light
        AppTheme.DARK -> R.string.theme_dark
    },
)

@Composable
fun stringRes(@StringRes id: Int): String = stringResource(id)
