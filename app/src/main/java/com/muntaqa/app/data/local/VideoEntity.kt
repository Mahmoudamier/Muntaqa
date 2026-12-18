package com.muntaqa.app.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Local metadata for a MediaStore video. The MediaStore row remains the source
 * of truth for the file itself; this table only stores the app's own state.
 */
@Entity(
    tableName = "videos",
    indices = [
        Index("isAvailable"),
        Index("folderPath"),
        Index("isFavorite"),
    ],
)
data class VideoEntity(
    @PrimaryKey val id: Long,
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
    val isAvailable: Boolean = true,
)
