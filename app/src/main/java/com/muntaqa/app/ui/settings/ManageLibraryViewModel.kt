package com.muntaqa.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.muntaqa.app.data.preferences.UserPreferencesRepository
import com.muntaqa.app.data.repository.VideoRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class FolderInfo(
    val path: String,
    val name: String,
    val count: Int,
    val excluded: Boolean,
)

class ManageLibraryViewModel(
    private val prefs: UserPreferencesRepository,
    repository: VideoRepository,
) : ViewModel() {

    val folders: StateFlow<List<FolderInfo>> = combine(
        repository.videos,
        prefs.excludedFolders,
    ) { videos, excludedFolders ->
        videos.groupBy { it.folderPath }
            .map { (path, items) ->
                FolderInfo(
                    path = path,
                    name = items.first().folderName,
                    count = items.size,
                    excluded = path in excludedFolders,
                )
            }
            .sortedWith(
                compareBy<FolderInfo> { it.name.ifBlank { "\uFFFF" }.lowercase() }
                    .thenBy { it.path },
            )
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    fun setFolderExcluded(path: String, excluded: Boolean) {
        viewModelScope.launch { prefs.setFolderExcluded(path, excluded) }
    }

    fun includeAll() {
        viewModelScope.launch { prefs.setExcludedFolders(emptySet()) }
    }
}
