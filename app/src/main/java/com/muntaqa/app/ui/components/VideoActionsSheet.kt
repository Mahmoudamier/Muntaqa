package com.muntaqa.app.ui.components

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.muntaqa.app.R
import com.muntaqa.app.domain.Video
import com.muntaqa.app.ui.LocalAppLanguage
import com.muntaqa.app.ui.ShowSnackbar
import com.muntaqa.app.ui.stringRes
import com.muntaqa.app.util.findActivity
import com.muntaqa.app.util.formatDate
import com.muntaqa.app.util.formatDuration
import com.muntaqa.app.util.formatFileSize

/**
 * Shared action sheet for a video. It is used by the feed and by library /
 * favorites cards, so every surface offers the same set of actions.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoActionsSheet(
    video: Video,
    onDismiss: () -> Unit,
    onToggleFavorite: (Video) -> Unit,
    onToggleSaved: (Video) -> Unit,
    onSetWatched: (Video, Boolean) -> Unit,
    onRestart: ((Video) -> Unit)? = null,
    onToggleExcluded: ((Video, Boolean) -> Unit)? = null,
    onManageFolders: (() -> Unit)? = null,
    onShowSnackbar: ShowSnackbar,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showDetails by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val language = LocalAppLanguage.current
    val hostContext = LocalView.current.context
    val activity = hostContext.findActivity() ?: context
    val shareTitle = stringResource(R.string.action_share)
    val shareError = stringResource(R.string.action_share_error)
    val folderLabel = video.folderName.ifBlank { stringResource(R.string.folder_other) }

    val share: () -> Unit = {
        val uri = Uri.parse(video.uri)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = video.mimeType.takeIf { it.isNotBlank() && it != "video/*" } ?: "video/*"
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newRawUri(video.title, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(send, shareTitle)
        try {
            if (activity !== context) {
                activity.startActivity(chooser)
            } else {
                chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(chooser)
            }
        } catch (_: ActivityNotFoundException) {
            onShowSnackbar(shareError, null, null)
        } catch (_: SecurityException) {
            onShowSnackbar(shareError, null, null)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        dragHandle = { BottomSheetDefaults.DragHandle(color = MaterialTheme.colorScheme.outlineVariant) },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                VideoThumbnail(
                    video = video,
                    modifier = Modifier
                        .size(76.dp)
                        .clip(RoundedCornerShape(18.dp)),
                    contentScale = ContentScale.Crop,
                    width = 320,
                    height = 320,
                )
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = video.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "$folderLabel • ${formatDuration(video.durationMs)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            // Primary toggles
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                QuickActionButton(
                    icon = if (video.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    label = stringRes(R.string.action_favorite),
                    selected = video.isFavorite,
                    onClick = { onToggleFavorite(video) },
                    modifier = Modifier.weight(1f),
                )
                QuickActionButton(
                    icon = if (video.isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                    label = stringRes(R.string.action_save),
                    selected = video.isSaved,
                    onClick = { onToggleSaved(video) },
                    modifier = Modifier.weight(1f),
                )
                QuickActionButton(
                    icon = if (video.isWatched) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    label = stringRes(R.string.action_watch),
                    selected = video.isWatched,
                    onClick = { onSetWatched(video, !video.isWatched) },
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(Modifier.height(14.dp))
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 20.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
            )

            // Share
            SheetActionRow(
                icon = Icons.Rounded.Share,
                title = stringRes(R.string.action_share),
                onClick = {
                    onDismiss()
                    share()
                },
            )

            // Details
            SheetActionRow(
                icon = Icons.Rounded.Info,
                title = stringRes(R.string.action_details),
                onClick = { showDetails = true },
            )

            // Start from beginning (only when there is a saved position)
            if (onRestart != null && video.isPartiallyWatched) {
                SheetActionRow(
                    icon = Icons.Rounded.RestartAlt,
                    title = stringRes(R.string.action_restart),
                    onClick = {
                        onDismiss()
                        onRestart(video)
                    },
                )
            }

            // Exclusion / folder management
            if (video.folderExcluded && onManageFolders != null) {
                SheetActionRow(
                    icon = Icons.Rounded.FolderOff,
                    title = stringRes(R.string.action_manage_folders),
                    supporting = stringRes(R.string.action_folder_excluded),
                    onClick = {
                        onDismiss()
                        onManageFolders()
                    },
                )
            } else if (onToggleExcluded != null) {
                SheetActionRow(
                    icon = if (video.isExcluded) Icons.Rounded.PlayCircleOutline else Icons.Rounded.Block,
                    title = stringResource(
                        if (video.isExcluded) R.string.action_include else R.string.action_exclude,
                    ),
                    onClick = {
                        val target = !video.isExcluded
                        onDismiss()
                        onToggleExcluded(video, target)
                        onShowSnackbar(
                            context.resources.getString(
                                if (target) R.string.action_excluded_msg else R.string.action_included_msg,
                            ),
                            null,
                            null,
                        )
                    },
                )
            }
        }
    }

    if (showDetails) {
        VideoDetailsDialog(video = video, onDismiss = { showDetails = false })
    }
}

@Composable
private fun QuickActionButton(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(72.dp),
        shape = RoundedCornerShape(18.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        contentColor = if (selected) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        border = if (selected) {
            BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
        } else {
            null
        },
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(23.dp),
            )
            Spacer(Modifier.height(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }
}

@Composable
private fun SheetActionRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    supporting: String? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconBadge(icon = icon, contentDescription = null, size = 40.dp, iconSize = 20.dp)
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (supporting != null) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = supporting,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun VideoDetailsDialog(
    video: Video,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val language = LocalAppLanguage.current
    val status = buildList {
        add(
            stringResource(
                when {
                    video.isWatched -> R.string.status_watched
                    video.isPartiallyWatched -> R.string.status_in_progress
                    else -> R.string.status_unwatched
                },
            ),
        )
        if (video.isFavorite) add(stringResource(R.string.status_favorite))
        if (video.isSaved) add(stringResource(R.string.status_saved))
        if (video.isExcluded) add(stringResource(R.string.status_excluded))
        if (video.folderExcluded) add(stringResource(R.string.status_folder_excluded))
    }.joinToString(" • ")
    val folder = video.folderPath.trim('/').ifBlank { stringResource(R.string.folder_other) }
    val unknown = stringResource(R.string.unknown)

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Text(
                text = stringResource(R.string.action_details),
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                DetailRow(stringResource(R.string.detail_name), video.displayName)
                DetailRow(stringResource(R.string.detail_folder), folder)
                DetailRow(stringResource(R.string.detail_duration), formatDuration(video.durationMs))
                DetailRow(
                    stringResource(R.string.detail_resolution),
                    video.resolutionLabel.ifBlank { unknown },
                )
                DetailRow(stringResource(R.string.detail_size), formatFileSize(context, video.sizeBytes))
                DetailRow(
                    stringResource(R.string.detail_added),
                    formatDate(video.dateAddedSeconds, language.tag).ifBlank { unknown },
                )
                DetailRow(
                    stringResource(R.string.detail_format),
                    video.mimeType.ifBlank { unknown },
                )
                if (video.isPartiallyWatched) {
                    DetailRow(
                        stringResource(R.string.detail_progress),
                        "${formatDuration(video.watchProgressMs)} / ${formatDuration(video.durationMs)}",
                    )
                }
                DetailRow(stringResource(R.string.detail_status), status)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.close), style = MaterialTheme.typography.labelLarge)
            }
        },
    )
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(98.dp),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
    }
}
