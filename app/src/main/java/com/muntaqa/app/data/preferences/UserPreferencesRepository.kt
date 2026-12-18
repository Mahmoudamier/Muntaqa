package com.muntaqa.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.muntaqa.app.domain.FeedCycle
import com.muntaqa.app.domain.FeedMode
import com.muntaqa.app.domain.PlaybackPlanner
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.time.LocalDate

private val Context.muntaqaDataStore: DataStore<Preferences> by preferencesDataStore(name = "muntaqa_prefs")

/**
 * All user preferences and lightweight feed state, stored locally with DataStore.
 * Nothing here is ever synchronized to a server.
 */
class UserPreferencesRepository(
    context: Context,
    private val todayProvider: () -> String = { LocalDate.now().toString() },
) {
    private val dataStore = context.applicationContext.muntaqaDataStore
    private val bootPreferences = context.applicationContext.getSharedPreferences(BOOT_PREFERENCES, Context.MODE_PRIVATE)

    private object Keys {
        val language = stringPreferencesKey("language")
        val theme = stringPreferencesKey("theme")
        val feedMode = stringPreferencesKey("feed_mode")
        val playbackSpeed = floatPreferencesKey("playback_speed")
        val startMuted = booleanPreferencesKey("start_muted")
        val lastVolume = floatPreferencesKey("last_volume")
        val dailyLimitEnabled = booleanPreferencesKey("daily_limit_enabled")
        val dailyLimit = intPreferencesKey("daily_limit")
        val dailyViewDate = stringPreferencesKey("daily_view_date")
        val dailyViewCount = intPreferencesKey("daily_view_count")
        val excludedFolders = stringSetPreferencesKey("excluded_folders")
        val librarySort = stringPreferencesKey("library_sort")
        val libraryView = stringPreferencesKey("library_view")
        val favoritesView = stringPreferencesKey("favorites_view")
        val cycleMode = stringPreferencesKey("cycle_mode")
        val cycleCurrent = longPreferencesKey("cycle_current")
        val cycleRemaining = stringPreferencesKey("cycle_remaining")
        val cycleLastShown = longPreferencesKey("cycle_last_shown")
    }

    private val safeData: Flow<Preferences> = dataStore.data.catch { error ->
        if (error is IOException) emit(emptyPreferences()) else throw error
    }

    val preferences: Flow<AppPreferences> = safeData.map { raw -> raw.toAppPreferences() }.distinctUntilChanged()

    /** Used by the video repository; changing volume or feed state must not remap the library. */
    val excludedFolders: Flow<Set<String>> = safeData
        .map { it[Keys.excludedFolders] ?: emptySet() }
        .distinctUntilChanged()

    suspend fun snapshot(): AppPreferences = preferences.first()

    /**
     * Language that was saved for the next process/activity start. Reading it is
     * synchronous so [android.app.Activity.attachBaseContext] can apply the right
     * locale before any screen or dialog is created.
     */
    fun bootLanguage(): AppLanguage = AppLanguage.fromTag(
        bootPreferences.getString(KEY_BOOT_LANGUAGE, null),
    )

    suspend fun setLanguage(language: AppLanguage) {
        edit { it[Keys.language] = language.tag }
        // Mirror synchronously so an immediate activity recreation sees the new locale.
        bootPreferences.edit().putString(KEY_BOOT_LANGUAGE, language.tag).commit()
    }

    suspend fun setTheme(theme: AppTheme) = edit { it[Keys.theme] = theme.key }

    suspend fun setFeedMode(mode: FeedMode) = edit { it[Keys.feedMode] = mode.key }

    suspend fun setPlaybackSpeed(speed: Float) = edit {
        it[Keys.playbackSpeed] = PlaybackPlanner.normalizeSpeed(speed)
    }

    suspend fun setStartMuted(muted: Boolean) = edit { it[Keys.startMuted] = muted }

    suspend fun setLastVolume(volume: Float) = edit {
        it[Keys.lastVolume] = volume.coerceIn(0f, 1f)
    }

    suspend fun setDailyLimitConfig(enabled: Boolean, limit: Int) = edit {
        it[Keys.dailyLimitEnabled] = enabled
        if (limit > 0) it[Keys.dailyLimit] = limit
    }

    /**
     * Records one completed viewing for today. Returns the new count for today.
     */
    suspend fun recordView(): Int {
        var newCount = 0
        dataStore.edit { prefs ->
            val today = todayProvider()
            newCount = if (prefs[Keys.dailyViewDate] == today) {
                (prefs[Keys.dailyViewCount] ?: 0) + 1
            } else {
                1
            }
            prefs[Keys.dailyViewDate] = today
            prefs[Keys.dailyViewCount] = newCount
        }
        return newCount
    }

    suspend fun resetDailyViews() = edit {
        it[Keys.dailyViewDate] = ""
        it[Keys.dailyViewCount] = 0
    }

    suspend fun setExcludedFolders(folders: Set<String>) = edit { it[Keys.excludedFolders] = folders }

    suspend fun setFolderExcluded(folderPath: String, excluded: Boolean) = edit { prefs ->
        val current = prefs[Keys.excludedFolders] ?: emptySet()
        prefs[Keys.excludedFolders] = if (excluded) current + folderPath else current - folderPath
    }

    suspend fun toggleFolderExcluded(folderPath: String) = edit { prefs ->
        val current = prefs[Keys.excludedFolders] ?: emptySet()
        prefs[Keys.excludedFolders] = if (folderPath in current) current - folderPath else current + folderPath
    }

    suspend fun setLibrarySort(sort: LibrarySort) = edit { it[Keys.librarySort] = sort.key }

    suspend fun setLibraryView(view: LibraryView) = edit { it[Keys.libraryView] = view.key }

    suspend fun setFavoritesView(view: LibraryView) = edit { it[Keys.favoritesView] = view.key }

    suspend fun saveCycle(cycle: FeedCycle) = edit { prefs ->
        prefs[Keys.cycleMode] = cycle.mode.key
        val current = cycle.currentId
        if (current != null) prefs[Keys.cycleCurrent] = current else prefs.remove(Keys.cycleCurrent)
        prefs[Keys.cycleRemaining] = cycle.remaining.joinToString(",")
        val lastShown = cycle.lastShownId
        if (lastShown != null) prefs[Keys.cycleLastShown] = lastShown else prefs.remove(Keys.cycleLastShown)
    }

    suspend fun clearCycle() = edit { prefs ->
        prefs.remove(Keys.cycleMode)
        prefs.remove(Keys.cycleCurrent)
        prefs.remove(Keys.cycleRemaining)
        prefs.remove(Keys.cycleLastShown)
    }

    private suspend fun edit(block: (MutablePreferences) -> Unit) {
        dataStore.edit(block)
    }

    private fun Preferences.toAppPreferences(): AppPreferences {
        val today = todayProvider()
        val storedDate = this[Keys.dailyViewDate] ?: ""
        val storedCount = this[Keys.dailyViewCount] ?: 0
        val cycleMode = this[Keys.cycleMode]
        val cycle = if (cycleMode == null) {
            null
        } else {
            val remaining = (this[Keys.cycleRemaining] ?: "")
                .split(',')
                .mapNotNull { it.trim().toLongOrNull() }
            FeedCycle(
                mode = FeedMode.fromKey(cycleMode),
                currentId = this[Keys.cycleCurrent],
                remaining = remaining,
                lastShownId = this[Keys.cycleLastShown],
            )
        }
        return AppPreferences(
            language = AppLanguage.fromTag(this[Keys.language]),
            theme = AppTheme.fromKey(this[Keys.theme]),
            feedMode = FeedMode.fromKey(this[Keys.feedMode]),
            playbackSpeed = PlaybackPlanner.normalizeSpeed(this[Keys.playbackSpeed] ?: 1f),
            startMuted = this[Keys.startMuted] ?: false,
            lastVolume = (this[Keys.lastVolume] ?: 0.8f).coerceIn(0f, 1f),
            dailyLimitEnabled = this[Keys.dailyLimitEnabled] ?: false,
            dailyLimit = this[Keys.dailyLimit] ?: 10,
            dailyViewDate = storedDate,
            dailyViewCount = storedCount,
            todayViewCount = if (storedDate == today) storedCount else 0,
            excludedFolders = this[Keys.excludedFolders] ?: emptySet(),
            librarySort = LibrarySort.fromKey(this[Keys.librarySort]),
            libraryView = LibraryView.fromKey(this[Keys.libraryView]),
            favoritesView = LibraryView.fromKey(this[Keys.favoritesView]),
            cycle = cycle,
        )
    }

    companion object {
        private const val BOOT_PREFERENCES = "muntaqa_boot"
        private const val KEY_BOOT_LANGUAGE = "language"

        /** Reads the persisted language before the dependency container exists. */
        fun readBootLanguage(context: Context): AppLanguage {
            val raw = context.getSharedPreferences(BOOT_PREFERENCES, Context.MODE_PRIVATE)
                .getString(KEY_BOOT_LANGUAGE, null)
            return AppLanguage.fromTag(raw)
        }
    }
}
