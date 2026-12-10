package com.catlaunta.ui

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.ViewModelProvider
import com.catlaunta.data.AppRepository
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
        val factory = LauncherViewModelFactory(repository, preferences)
        val viewModel = ViewModelProvider(this, factory)[LauncherViewModel::class.java]

        setContent {
            val settings by viewModel.settings.collectAsState()
            val view = LocalView.current
            SideEffect {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = settings.lightTheme
                controller.isAppearanceLightNavigationBars = settings.lightTheme
            }
            CatLauntaTheme(light = settings.lightTheme) {
                SettingsScreen(
                    viewModel = viewModel,
                    onBack = { finish() },
                )
            }
        }
    }
}
