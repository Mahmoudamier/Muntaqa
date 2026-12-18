package com.muntaqa.app

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.muntaqa.app.data.preferences.UserPreferencesRepository
import com.muntaqa.app.ui.MuntaqaRoot
import java.util.Locale

class MainActivity : ComponentActivity() {

    /**
     * Applies the saved app language to the Activity itself, so every window
     * (including dialogs and pop-up menus) uses the same localized resources.
     */
    override fun attachBaseContext(newBase: Context) {
        val language = UserPreferencesRepository.readBootLanguage(newBase)
        val locale = Locale.forLanguageTag(language.tag)
        val configuration = Configuration(newBase.resources.configuration).apply {
            setLocale(locale)
            setLayoutDirection(locale)
        }
        super.attachBaseContext(newBase.createConfigurationContext(configuration))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as MuntaqaApplication).container
        setContent {
            MuntaqaRoot(container)
        }
    }

    companion object {
        const val EXTRA_START_ROUTE = "com.muntaqa.app.extra.START_ROUTE"

        /**
         * Opens a fresh instance of the activity (which reads the saved language in
         * [attachBaseContext]) and closes the current one. A clean launch keeps the
         * window edge-to-edge on Android 15, which `recreate()` does not guarantee.
         */
        fun restart(activity: Activity, startRoute: String? = null) {
            val intent = Intent(activity, MainActivity::class.java).apply {
                if (startRoute != null) putExtra(EXTRA_START_ROUTE, startRoute)
            }
            activity.startActivity(intent)
            activity.overridePendingTransition(0, 0)
            activity.finish()
        }
    }
}
