package com.catlaunta.ui

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModelProvider
import com.catlaunta.data.AppRepository
import com.catlaunta.data.MediaRepository
import com.catlaunta.data.ShortcutRepository
import com.catlaunta.data.SettingsRepository
import com.catlaunta.ui.theme.CatLauntaTheme

class SettingsActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )

        val preferences = SettingsRepository(applicationContext)
        val repository = AppRepository(applicationContext)
        val factory = LauncherViewModelFactory(
            repository,
            preferences,
            MediaRepository(applicationContext),
            ShortcutRepository(applicationContext),
        )
        val viewModel = ViewModelProvider(this, factory)[LauncherViewModel::class.java]

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            CatLauntaTheme(settings = settings) {
                SettingsScreen(
                    viewModel = viewModel,
                    onBack = { finish() },
                )
            }
        }
    }
}
