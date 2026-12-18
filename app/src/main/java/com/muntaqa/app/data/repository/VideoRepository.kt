package com.muntaqa.app.data.repository

import android.content.Context
import androidx.room.withTransaction
import com.muntaqa.app.data.local.MuntaqaDatabase
import com.muntaqa.app.data.local.VideoDao
import com.muntaqa.app.data.local.VideoEntity
import com.muntaqa.app.data.media.MediaAccess
import com.muntaqa.app.data.media.MediaPermissions
import com.muntaqa.app.data.media.MediaStoreVideoSource
import com.muntaqa.app.data.media.ScannedVideo
import com.muntaqa.app.data.preferences.UserPreferencesRepository
import com.muntaqa.app.domain.Video
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

sealed interface RefreshResult {
    data class Success(
        val total: Int,
        val added: Int,
        val removed: Int,
        val partial: Boolean,
    ) : RefreshResult

    data object NoAccess : RefreshResult
    data class Error(val cause: Throwable? = null) : RefreshResult
}

/**
 * Single source of truth for the video library. Combines MediaStore discovery
 * with the app's own Room metadata and never touches the original files.
 */
class VideoRepository(
    context: Context,
    private val dao: VideoDao,
    private val database: MuntaqaDatabase,
    private val source: MediaStoreVideoSource,
    private val prefs: UserPreferencesRepository,
) {
    private val appContext = context.applicationContext
    private val syncMutex = Mutex()

    val videos: Flow<List<Video>> = combine(dao.observeAvailable(), prefs.excludedFolders) { entities, excludedFolders ->
        entities.map { it.toDomain(excludedFolders) }
    }.flowOn(Dispatchers.Default)

    /**
     * Synchronizes Room with MediaStore. Only accessible videos are kept.
     * With full access, rows that disappeared from MediaStore are removed.
     * With partial access, unscanned rows are hidden rather than deleted so
     * user state is not lost when access is widened later.
     */
    suspend fun refreshLibrary(): RefreshResult = withContext(Dispatchers.IO) {
        syncMutex.withLock {
            val access = MediaPermissions.accessLevel(appContext)
            if (access == MediaAccess.NONE) return@withLock RefreshResult.NoAccess
            try {
                val scanned = source.scan()
                val existing = dao.getAllOnce()
                val existingById = existing.associateBy { it.id }
                val now = System.currentTimeMillis()
                val upserts = scanned.map { s -> s.toEntity(existingById[s.id], now) }
                val scannedIds = scanned.mapTo(HashSet()) { it.id }
                val missingIds = existing.asSequence().map { it.id }.filter { it !in scannedIds }.toList()
                val added = scanned.count { it.id !in existingById }
                var removed = 0

                database.withTransaction {
                    if (access == MediaAccess.FULL) {
                        missingIds.chunked(400).forEach { chunk ->
                            dao.deleteByIds(chunk)
                            removed += chunk.size
                        }
                    } else {
                        dao.markAllUnavailable()
                    }
                    upserts.chunked(400).forEach { chunk -> dao.upsertAll(chunk) }
                }
                RefreshResult.Success(
                    total = scanned.size,
                    added = added,
                    removed = removed,
                    partial = access == MediaAccess.PARTIAL,
                )
            } catch (error: Exception) {
                RefreshResult.Error(error)
            }
        }
    }

    suspend fun setFavorite(id: Long, favorite: Boolean) {
        dao.setFavorite(id, favorite, if (favorite) System.currentTimeMillis() else null)
    }

    suspend fun setSaved(id: Long, saved: Boolean) {
        dao.setSaved(id, saved)
    }

    suspend fun setExcluded(id: Long, excluded: Boolean) {
        dao.setExcluded(id, excluded)
    }

    /**
     * Marks a video watched or unwatched. When [countView] is true and the video
     * is being marked watched, one viewing is added to today's count and the new
     * count is returned. Unmarking never decrements the daily count.
     */
    suspend fun setWatched(id: Long, watched: Boolean, countView: Boolean): Int? {
        val now = System.currentTimeMillis()
        dao.setWatched(id, watched, if (watched) now else null, 0L)
        return if (watched && countView) prefs.recordView() else null
    }

    suspend fun updateProgress(id: Long, progressMs: Long) {
        dao.setProgress(id, progressMs.coerceAtLeast(0L))
    }

    suspend fun resetWatchHistory() {
        database.withTransaction { dao.resetWatchHistory() }
        prefs.resetDailyViews()
        prefs.clearCycle()
    }

    suspend fun markUnavailable(id: Long) {
        dao.markUnavailable(id)
    }

    private fun ScannedVideo.toEntity(old: VideoEntity?, now: Long): VideoEntity {
        if (old != null) {
            return old.copy(
                uri = uri,
                displayName = displayName,
                folderName = folderName,
                folderPath = folderPath,
                durationMs = durationMs,
                sizeBytes = sizeBytes,
                dateAddedSeconds = dateAddedSeconds,
                dateModifiedSeconds = dateModifiedSeconds,
                width = width,
                height = height,
                mimeType = mimeType,
                isAvailable = true,
            )
        }
        return VideoEntity(
            id = id,
            uri = uri,
            displayName = displayName,
            folderName = folderName,
            folderPath = folderPath,
            durationMs = durationMs,
            sizeBytes = sizeBytes,
            dateAddedSeconds = dateAddedSeconds,
            dateModifiedSeconds = dateModifiedSeconds,
            width = width,
            height = height,
            mimeType = mimeType,
            addedAt = now,
            isAvailable = true,
        )
    }

    private fun VideoEntity.toDomain(excludedFolders: Set<String>): Video = Video(
        id = id,
        uri = uri,
        displayName = displayName,
        folderName = folderName,
        folderPath = folderPath,
        durationMs = durationMs,
        sizeBytes = sizeBytes,
        dateAddedSeconds = dateAddedSeconds,
        dateModifiedSeconds = dateModifiedSeconds,
        width = width,
        height = height,
        mimeType = mimeType,
        isFavorite = isFavorite,
        isSaved = isSaved,
        isWatched = isWatched,
        isExcluded = isExcluded,
        watchProgressMs = watchProgressMs,
        lastWatchedAt = lastWatchedAt,
        addedAt = addedAt,
        favoritedAt = favoritedAt,
        folderExcluded = folderPath in excludedFolders,
    )
}
