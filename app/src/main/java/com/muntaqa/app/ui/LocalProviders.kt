package com.muntaqa.app.ui

import androidx.compose.runtime.staticCompositionLocalOf
import com.muntaqa.app.data.preferences.AppLanguage
import com.muntaqa.app.data.repository.ThumbnailRepository

val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.ARABIC }

val LocalThumbnailRepository = staticCompositionLocalOf<ThumbnailRepository> {
    error("ThumbnailRepository was not provided")
}

/**
 * Shows a transient message. When [actionLabel] and [onAction] are provided, the
 * snackbar includes an undo-style action.
 */
typealias ShowSnackbar = (message: String, actionLabel: String?, onAction: (() -> Unit)?) -> Unit
