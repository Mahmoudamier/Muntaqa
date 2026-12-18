package com.muntaqa.app.ui.library

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items as listItems
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.muntaqa.app.R
import com.muntaqa.app.data.media.MediaAccess
import com.muntaqa.app.data.preferences.LibrarySort
import com.muntaqa.app.data.preferences.LibraryView
import com.muntaqa.app.di.AppContainer
import com.muntaqa.app.domain.LibraryFilter
import com.muntaqa.app.domain.Video
import com.muntaqa.app.ui.ShowSnackbar
import com.muntaqa.app.ui.components.CompactPermissionPrompt
import com.muntaqa.app.ui.components.EmptyState
import com.muntaqa.app.ui.components.PartialAccessBanner
import com.muntaqa.app.ui.components.PillChip
import com.muntaqa.app.ui.components.VideoActionsSheet
import com.muntaqa.app.ui.components.VideoGridCard
import com.muntaqa.app.ui.components.VideoListCard
import com.muntaqa.app.ui.feed.PlayerQueueStore
import com.muntaqa.app.ui.label
import com.muntaqa.app.util.formatCount

@Composable
fun LibraryScreen(
    container: AppContainer,
    access: MediaAccess,
    isRefreshing: Boolean,
    permissionRequested: Boolean,
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenManage: () -> Unit,
    onRefreshLibrary: () -> Unit,
    onPlay: (videoId: Long, source: String, token: String) -> Unit,
    onShowSnackbar: ShowSnackbar,
    modifier: Modifier = Modifier,
) {
    val viewModel: LibraryViewModel = viewModel(
        key = "library_view_model",
        factory = viewModelFactory {
            initializer {
                LibraryViewModel(container.repository, container.preferences, favoritesOnly = false)
            }
        },
    )
    CollectionScreen(
        viewModel = viewModel,
        favoritesOnly = false,
        access = access,
        isRefreshing = isRefreshing,
        permissionRequested = permissionRequested,
        onRequestPermission = onRequestPermission,
        onOpenSettings = onOpenSettings,
        onOpenManage = onOpenManage,
        onRefreshLibrary = onRefreshLibrary,
        onBrowseLibrary = {},
        onPlay = onPlay,
        onShowSnackbar = onShowSnackbar,
        modifier = modifier,
    )
}

@Composable
fun FavoritesScreen(
    container: AppContainer,
    access: MediaAccess,
    isRefreshing: Boolean,
    permissionRequested: Boolean,
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenManage: () -> Unit,
    onRefreshLibrary: () -> Unit,
    onBrowseLibrary: () -> Unit,
    onPlay: (videoId: Long, source: String, token: String) -> Unit,
    onShowSnackbar: ShowSnackbar,
    modifier: Modifier = Modifier,
) {
    val viewModel: LibraryViewModel = viewModel(
        key = "favorites_view_model",
        factory = viewModelFactory {
            initializer {
                LibraryViewModel(container.repository, container.preferences, favoritesOnly = true)
            }
        },
    )
    CollectionScreen(
        viewModel = viewModel,
        favoritesOnly = true,
        access = access,
        isRefreshing = isRefreshing,
        permissionRequested = permissionRequested,
        onRequestPermission = onRequestPermission,
        onOpenSettings = onOpenSettings,
        onOpenManage = onOpenManage,
        onRefreshLibrary = onRefreshLibrary,
        onBrowseLibrary = onBrowseLibrary,
        onPlay = onPlay,
        onShowSnackbar = onShowSnackbar,
        modifier = modifier,
    )
}

@Composable
private fun CollectionScreen(
    viewModel: LibraryViewModel,
    favoritesOnly: Boolean,
    access: MediaAccess,
    isRefreshing: Boolean,
    permissionRequested: Boolean,
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenManage: () -> Unit,
    onRefreshLibrary: () -> Unit,
    onBrowseLibrary: () -> Unit,
    onPlay: (videoId: Long, source: String, token: String) -> Unit,
    onShowSnackbar: ShowSnackbar,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val keyboard = LocalSoftwareKeyboardController.current
    val context = LocalContext.current
    var sheetVideoId by remember { mutableStateOf<Long?>(null) }

    val favoriteRemovedMessage = stringResource(R.string.action_favorite_removed)
    val undoLabel = stringResource(R.string.undo)
    val source = if (favoritesOnly) "favorites" else "library"

    val quickUnfavorite: (Video) -> Unit = { video ->
        viewModel.setFavorite(video.id, false)
        onShowSnackbar(favoriteRemovedMessage, undoLabel) {
            viewModel.setFavorite(video.id, true)
        }
    }

    val playVideo: (Video) -> Unit = { video ->
        val ids = state.items.map { it.id }
        val token = PlayerQueueStore.put(ids, video.id)
        onPlay(video.id, source, token)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 12.dp, top = 8.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(if (favoritesOnly) R.string.favorites_title else R.string.library_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (favoritesOnly) {
                        stringResource(R.string.favorites_subtitle, formatCount(state.totalCount))
                    } else {
                        stringResource(
                            R.string.library_subtitle,
                            formatCount(state.totalCount),
                            formatCount(state.unwatchedCount),
                        )
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (!favoritesOnly) {
                HeaderIconButton(
                    icon = Icons.Rounded.FolderOpen,
                    contentDescription = stringResource(R.string.cd_manage_folders),
                    onClick = onOpenManage,
                )
                Spacer(Modifier.width(8.dp))
            }
            HeaderIconButton(
                icon = Icons.Rounded.Refresh,
                contentDescription = stringResource(R.string.cd_refresh_library),
                onClick = onRefreshLibrary,
                loading = isRefreshing,
            )
        }

        if (access == MediaAccess.PARTIAL) {
            PartialAccessBanner(onAllowAll = onRequestPermission)
            Spacer(Modifier.height(10.dp))
        }

        // Search
        TextField(
            value = state.query,
            onValueChange = viewModel::setQuery,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            placeholder = {
                Text(
                    text = stringResource(if (favoritesOnly) R.string.search_favorites else R.string.search_videos),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(21.dp),
                )
            },
            trailingIcon = if (state.query.isNotEmpty()) {
                {
                    IconButton(onClick = { viewModel.setQuery("") }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_clear_search),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            } else {
                null
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                disabledIndicatorColor = Color.Transparent,
                cursorColor = MaterialTheme.colorScheme.primary,
                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
            ),
        )

        if (!favoritesOnly) {
            Spacer(Modifier.height(10.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listItems(LibraryFilter.entries) { filter ->
                    PillChip(
                        label = "${filter.label()} · ${formatCount(state.filterCounts[filter] ?: 0)}",
                        selected = state.filter == filter,
                        onClick = { viewModel.setFilter(filter) },
                    )
                }
            }
        }

        // Result count, sort, and view toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 16.dp, top = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.results_label, formatCount(state.items.size)),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            if (!favoritesOnly) {
                SortMenu(
                    sort = state.sort,
                    onSelect = viewModel::setSort,
                )
                Spacer(Modifier.width(8.dp))
            }
            ViewToggleButton(
                view = state.view,
                onToggle = viewModel::toggleView,
            )
        }

        // Body
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            when {
                access == MediaAccess.NONE -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = 12.dp),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        CompactPermissionPrompt(
                            title = stringResource(R.string.library_permission_title),
                            body = stringResource(R.string.library_permission_body),
                            primaryLabel = stringResource(R.string.permission_gate_cta),
                            onPrimary = onRequestPermission,
                            secondaryLabel = if (permissionRequested) stringResource(R.string.open_settings) else null,
                            onSecondary = if (permissionRequested) onOpenSettings else null,
                        )
                    }
                }

                state.loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.primary,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(30.dp),
                        )
                    }
                }

                state.totalCount == 0 -> {
                    if (favoritesOnly) {
                        EmptyState(
                            icon = Icons.Rounded.FavoriteBorder,
                            title = stringResource(R.string.favorites_empty_title),
                            body = stringResource(R.string.favorites_empty_body),
                            primaryLabel = stringResource(R.string.favorites_empty_cta),
                            onPrimary = onBrowseLibrary,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        EmptyState(
                            icon = Icons.Rounded.VideoLibrary,
                            title = stringResource(R.string.library_empty_title),
                            body = stringResource(R.string.library_empty_body),
                            primaryLabel = stringResource(R.string.library_empty_cta),
                            onPrimary = onRefreshLibrary,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }

                state.items.isEmpty() -> {
                    EmptyState(
                        icon = Icons.Rounded.SearchOff,
                        title = stringResource(
                            if (favoritesOnly) R.string.favorites_no_results_title else R.string.library_no_results_title,
                        ),
                        body = stringResource(
                            if (favoritesOnly) R.string.favorites_no_results_body else R.string.library_no_results_body,
                        ),
                        primaryLabel = stringResource(
                            if (favoritesOnly) R.string.favorites_no_results_cta else R.string.library_no_results_cta,
                        ),
                        onPrimary = {
                            if (favoritesOnly) viewModel.setQuery("") else viewModel.clearSearchAndFilter()
                        },
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                state.view == LibraryView.GRID -> {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 148.dp),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        gridItems(items = state.items, key = { it.id }) { video ->
                            VideoGridCard(
                                video = video,
                                onClick = { playVideo(video) },
                                onMore = { sheetVideoId = video.id },
                                showQuickUnfavorite = favoritesOnly,
                                onQuickUnfavorite = if (favoritesOnly) {
                                    { quickUnfavorite(video) }
                                } else {
                                    null
                                },
                            )
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        listItems(items = state.items, key = { it.id }) { video ->
                            VideoListCard(
                                video = video,
                                onClick = { playVideo(video) },
                                onMore = { sheetVideoId = video.id },
                                showQuickUnfavorite = favoritesOnly,
                                onQuickUnfavorite = if (favoritesOnly) {
                                    { quickUnfavorite(video) }
                                } else {
                                    null
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    val sheetVideo = sheetVideoId?.let { state.allById[it] }
    if (sheetVideo != null) {
        VideoActionsSheet(
            video = sheetVideo,
            onDismiss = { sheetVideoId = null },
            onToggleFavorite = { video -> viewModel.setFavorite(video.id, !video.isFavorite) },
            onToggleSaved = { video -> viewModel.setSaved(video.id, !video.isSaved) },
            onSetWatched = { video, watched -> viewModel.setWatched(video.id, watched) },
            onRestart = { video -> viewModel.clearProgress(video.id) },
            onToggleExcluded = { video, excluded -> viewModel.setExcluded(video.id, excluded) },
            onManageFolders = {
                sheetVideoId = null
                onOpenManage()
            },
            onShowSnackbar = onShowSnackbar,
        )
    }
}

@Composable
private fun HeaderIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    loading: Boolean = false,
) {
    Surface(
        onClick = onClick,
        enabled = !loading,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        modifier = Modifier
            .size(44.dp)
            .semantics {
                this.contentDescription = contentDescription
                role = Role.Button
            },
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            if (loading) {
                CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.primary,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp),
                )
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(21.dp),
                )
            }
        }
    }
}

@Composable
private fun SortMenu(
    sort: LibrarySort,
    onSelect: (LibrarySort) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val description = stringResource(R.string.cd_sort)
    Box {
        Surface(
            onClick = { expanded = true },
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
            modifier = Modifier
                .height(40.dp)
                .semantics { contentDescription = description },
        ) {
            Row(
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(start = 10.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Sort,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = sort.label(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
                Icon(
                    imageVector = Icons.Rounded.ArrowDropDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            shape = RoundedCornerShape(18.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            LibrarySort.entries.forEach { option ->
                val selected = option == sort
                DropdownMenuItem(
                    text = {
                        Text(
                            text = option.label(),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        )
                    },
                    trailingIcon = if (selected) {
                        {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    } else {
                        null
                    },
                    onClick = {
                        expanded = false
                        onSelect(option)
                    },
                )
            }
        }
    }
}

@Composable
private fun ViewToggleButton(
    view: LibraryView,
    onToggle: () -> Unit,
) {
    val description = stringResource(R.string.cd_toggle_view)
    Surface(
        onClick = onToggle,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        modifier = Modifier
            .size(40.dp)
            .semantics {
                contentDescription = description
                role = Role.Button
            },
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(
                imageVector = if (view == LibraryView.GRID) Icons.Rounded.ViewList else Icons.Rounded.GridView,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
