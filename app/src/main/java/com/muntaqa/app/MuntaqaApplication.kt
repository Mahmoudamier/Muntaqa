package com.muntaqa.app

import android.app.Application
import com.muntaqa.app.di.AppContainer

class MuntaqaApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
