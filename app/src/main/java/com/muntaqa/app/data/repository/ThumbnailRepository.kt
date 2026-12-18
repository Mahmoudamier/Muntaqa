package com.muntaqa.app.data.repository

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.os.Build
import android.provider.MediaStore
import android.util.LruCache
import android.util.Size
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap

/**
 * Two-level thumbnail cache:
 *  - a memory LRU sized from the heap limit;
 *  - a disk cache under cacheDir/thumbnails, which can be cleared safely.
 *
 * Thumbnails come from MediaStore's own thumbnail store first, with a
 * MediaMetadataRetriever fallback for files MediaStore cannot thumbnail.
 */
class ThumbnailRepository(context: Context) {

    private val appContext = context.applicationContext
    private val diskDir = File(appContext.cacheDir, "thumbnails")
    private val loaderScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val inFlight = ConcurrentHashMap<String, Deferred<Bitmap?>>()

    private val memory = object : LruCache<String, Bitmap>(memoryCacheSizeKb()) {
        override fun sizeOf(key: String, value: Bitmap): Int = (value.byteCount / 1024).coerceAtLeast(1)
    }

    @Volatile
    private var diskWriteCount = 0

    fun peek(videoId: Long, lastModifiedSeconds: Long, width: Int, height: Int): Bitmap? {
        return memory.get(cacheKey(videoId, lastModifiedSeconds, width, height))
    }

    suspend fun load(
        videoId: Long,
        lastModifiedSeconds: Long,
        width: Int = 480,
        height: Int = 480,
    ): Bitmap? {
        val key = cacheKey(videoId, lastModifiedSeconds, width, height)
        memory.get(key)?.let { return it }

        val newTask = loaderScope.async {
            memory.get(key)?.let { return@async it }
            val file = File(diskDir, "$key.jpg")
            val fromDisk = decodeFile(file)
            if (fromDisk != null) {
                memory.put(key, fromDisk)
                return@async fromDisk
            }
            val loaded = loadFromMediaStore(videoId, width, height)
            if (loaded != null) {
                memory.put(key, loaded)
                writeToDisk(file, loaded)
            }
            loaded
        }
        val existing = inFlight.putIfAbsent(key, newTask)
        val task = existing ?: newTask
        return try {
            task.await()
        } finally {
            if (existing == null) inFlight.remove(key, newTask)
        }
    }

    suspend fun clearDiskCache(): Long = withContext(Dispatchers.IO) {
        val files = diskDir.listFiles() ?: return@withContext 0L
        var freed = 0L
        for (file in files) {
            if (!file.isFile) continue
            val length = file.length()
            if (file.delete()) freed += length
        }
        freed
    }

    private suspend fun loadFromMediaStore(videoId: Long, width: Int, height: Int): Bitmap? {
        val uri = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, videoId)
        val fromMediaStore = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                appContext.contentResolver.loadThumbnail(uri, Size(width, height), null)
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
        if (fromMediaStore != null) return fromMediaStore

        return try {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(appContext, uri)
                retriever.getFrameAtTime(1_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            } finally {
                runCatching { retriever.release() }
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun decodeFile(file: File): Bitmap? {
        if (!file.isFile) return null
        return try {
            val bitmap = BitmapFactory.decodeFile(file.absolutePath)
            if (bitmap == null) file.delete()
            bitmap
        } catch (_: Exception) {
            file.delete()
            null
        }
    }

    private fun writeToDisk(file: File, bitmap: Bitmap) {
        try {
            if (!diskDir.exists()) diskDir.mkdirs()
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 86, out)
            }
            diskWriteCount += 1
            if (diskWriteCount % 40 == 0) trimDiskCache()
        } catch (_: Throwable) {
            // Hardware bitmaps cannot be compressed; the memory cache is still useful.
            runCatching { file.delete() }
        }
    }

    private fun trimDiskCache() {
        val files = diskDir.listFiles()?.filter { it.isFile } ?: return
        var total = files.sumOf { it.length() }
        if (total <= MAX_DISK_CACHE_BYTES) return
        val sorted = files.sortedBy { it.lastModified() }
        for (file in sorted) {
            if (total <= TARGET_DISK_CACHE_BYTES) break
            val length = file.length()
            if (file.delete()) total -= length
        }
    }

    private fun cacheKey(videoId: Long, lastModifiedSeconds: Long, width: Int, height: Int): String =
        "${videoId}_${lastModifiedSeconds}_${width}x${height}"

    private companion object {
        const val MAX_DISK_CACHE_BYTES = 120L * 1024 * 1024
        const val TARGET_DISK_CACHE_BYTES = 80L * 1024 * 1024

        fun memoryCacheSizeKb(): Int {
            val maxKb = (Runtime.getRuntime().maxMemory() / 1024L).toInt()
            return (maxKb / 10).coerceIn(8 * 1024, 40 * 1024)
        }
    }
}
