package com.muntaqa.app.data.media

import android.content.ContentUris
import android.content.Context
import android.provider.MediaStore

data class ScannedVideo(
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
)

/**
 * Reads video metadata from MediaStore. This is a single, indexed query and
 * never opens or modifies the underlying files.
 */
class MediaStoreVideoSource(context: Context) {

    private val appContext = context.applicationContext

    fun scan(): List<ScannedVideo> {
        val collection = MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.RELATIVE_PATH,
            MediaStore.Video.Media.DURATION,
            MediaStore.Video.Media.SIZE,
            MediaStore.Video.Media.DATE_ADDED,
            MediaStore.Video.Media.DATE_MODIFIED,
            MediaStore.Video.Media.WIDTH,
            MediaStore.Video.Media.HEIGHT,
            MediaStore.Video.Media.MIME_TYPE,
        )
        val sortOrder = "${MediaStore.Video.Media.DATE_ADDED} DESC, ${MediaStore.Video.Media._ID} DESC"

        val result = LinkedHashMap<Long, ScannedVideo>()
        try {
            appContext.contentResolver.query(collection, projection, null, null, sortOrder)?.use { cursor ->
                val idIndex = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val nameIndex = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
                val pathIndex = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.RELATIVE_PATH)
                val durationIndex = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
                val sizeIndex = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
                val dateAddedIndex = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
                val dateModifiedIndex = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_MODIFIED)
                val widthIndex = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.WIDTH)
                val heightIndex = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.HEIGHT)
                val mimeIndex = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.MIME_TYPE)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idIndex)
                    val size = cursor.getLong(sizeIndex)
                    if (size <= 0L) continue

                    val rawPath = cursor.getString(pathIndex) ?: ""
                    val folderPath = normalizeFolderPath(rawPath)
                    // "Movies/" -> "Movies", "DCIM/Camera/" -> "Camera".
                    val folderName = folderPath.trim('/').substringAfterLast('/')
                    val displayName = cursor.getString(nameIndex)?.takeIf { it.isNotBlank() } ?: "video_$id"
                    val mime = cursor.getString(mimeIndex)?.takeIf { it.isNotBlank() } ?: "video/*"

                    result[id] = ScannedVideo(
                        id = id,
                        uri = ContentUris.withAppendedId(collection, id).toString(),
                        displayName = displayName,
                        folderName = folderName,
                        folderPath = folderPath,
                        durationMs = cursor.getLong(durationIndex).coerceAtLeast(0L),
                        sizeBytes = size,
                        dateAddedSeconds = cursor.getLong(dateAddedIndex),
                        dateModifiedSeconds = cursor.getLong(dateModifiedIndex),
                        width = cursor.getInt(widthIndex).coerceAtLeast(0),
                        height = cursor.getInt(heightIndex).coerceAtLeast(0),
                        mimeType = mime,
                    )
                }
            }
        } catch (_: SecurityException) {
            return emptyList()
        } catch (_: RuntimeException) {
            return emptyList()
        }
        return result.values.toList()
    }

    private fun normalizeFolderPath(rawPath: String): String {
        val trimmed = rawPath.replace('\\', '/').trim('/')
        return if (trimmed.isEmpty()) "" else "$trimmed/"
    }
}
