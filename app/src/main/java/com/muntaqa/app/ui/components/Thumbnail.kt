package com.muntaqa.app.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.muntaqa.app.domain.Video
import com.muntaqa.app.ui.LocalThumbnailRepository

/**
 * Displays a cached MediaStore thumbnail. The placeholder is intentionally quiet
 * so a missing or corrupted file never looks like an error in lists.
 */
@Composable
fun VideoThumbnail(
    video: Video,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    width: Int = 480,
    height: Int = 480,
    placeholderColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    fallbackIconTint: Color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.32f),
) {
    val repository = LocalThumbnailRepository.current
    key(video.id, video.dateModifiedSeconds, width, height) {
        val bitmap by produceState<Bitmap?>(
            initialValue = repository.peek(video.id, video.dateModifiedSeconds, width, height),
            video.id,
            video.dateModifiedSeconds,
            width,
            height,
        ) {
            value = repository.peek(video.id, video.dateModifiedSeconds, width, height)
                ?: repository.load(video.id, video.dateModifiedSeconds, width, height)
        }
        Box(
            modifier = modifier.background(placeholderColor),
            contentAlignment = Alignment.Center,
        ) {
            val current = bitmap
            if (current != null) {
                Image(
                    bitmap = current.asImageBitmap(),
                    contentDescription = null,
                    contentScale = contentScale,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Movie,
                    contentDescription = null,
                    tint = fallbackIconTint,
                    modifier = Modifier.size(30.dp),
                )
            }
        }
    }
}
