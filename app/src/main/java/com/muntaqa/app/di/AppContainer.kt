package com.muntaqa.app.di

import android.content.Context
import androidx.room.Room
import com.muntaqa.app.data.local.MuntaqaDatabase
import com.muntaqa.app.data.media.MediaStoreVideoSource
import com.muntaqa.app.data.preferences.UserPreferencesRepository
import com.muntaqa.app.data.repository.ThumbnailRepository
import com.muntaqa.app.data.repository.VideoRepository

/**
 * Manual dependency container. Keeping this explicit keeps startup cheap and
 * avoids annotation processors beyond Room.
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val database = Room.databaseBuilder(appContext, MuntaqaDatabase::class.java, MuntaqaDatabase.NAME).build()
    private val mediaSource = MediaStoreVideoSource(appContext)

    val preferences = UserPreferencesRepository(appContext)
    val thumbnails = ThumbnailRepository(appContext)
    val repository = VideoRepository(appContext, database.videoDao(), database, mediaSource, preferences)
}
