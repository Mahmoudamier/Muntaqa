package com.muntaqa.app.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface VideoDao {

    @Query("SELECT * FROM videos WHERE isAvailable = 1")
    fun observeAvailable(): Flow<List<VideoEntity>>

    @Query("SELECT * FROM videos")
    suspend fun getAllOnce(): List<VideoEntity>

    @Upsert
    suspend fun upsertAll(videos: List<VideoEntity>)

    @Query("UPDATE videos SET isAvailable = 0")
    suspend fun markAllUnavailable()

    @Query("DELETE FROM videos WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)

    @Query("UPDATE videos SET isFavorite = :favorite, favoritedAt = :favoritedAt WHERE id = :id")
    suspend fun setFavorite(id: Long, favorite: Boolean, favoritedAt: Long?)

    @Query("UPDATE videos SET isSaved = :saved WHERE id = :id")
    suspend fun setSaved(id: Long, saved: Boolean)

    @Query("UPDATE videos SET isWatched = :watched, lastWatchedAt = :watchedAt, watchProgressMs = :progress WHERE id = :id")
    suspend fun setWatched(id: Long, watched: Boolean, watchedAt: Long?, progress: Long)

    @Query("UPDATE videos SET watchProgressMs = :progress WHERE id = :id AND isWatched = 0")
    suspend fun setProgress(id: Long, progress: Long)

    @Query("UPDATE videos SET isExcluded = :excluded WHERE id = :id")
    suspend fun setExcluded(id: Long, excluded: Boolean)

    @Query("UPDATE videos SET isWatched = 0, watchProgressMs = 0, lastWatchedAt = NULL")
    suspend fun resetWatchHistory()

    @Query("UPDATE videos SET isAvailable = 0 WHERE id = :id")
    suspend fun markUnavailable(id: Long)
}
