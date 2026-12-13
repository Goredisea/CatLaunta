package com.catlaunta.ui

import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.SideEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalView
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.ViewModelProvider
import com.catlaunta.data.AppRepository
import com.catlaunta.data.MediaRepository
import com.catlaunta.data.ShortcutRepository
import com.catlaunta.data.PackageChangedReceiver
import com.catlaunta.data.SettingsRepository
import com.catlaunta.ui.theme.CatLauntaTheme

/**
 * HOME entry point. Owns the dynamically registered package receiver and hands
 * a single ViewModel to the Compose tree.
 */
class MainActivity : ComponentActivity() {

    private lateinit var viewModel: LauncherViewModel
    private lateinit var packageReceiver: PackageChangedReceiver
    private var receiverRegistered = false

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
        viewModel = ViewModelProvider(this, factory)[LauncherViewModel::class.java]

        packageReceiver = PackageChangedReceiver { packageName ->
            viewModel.onPackageChanged(packageName)
        }

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val view = LocalView.current
            SideEffect {
                // Grace/Niagara mechanism: with the lock on, the launcher
                // itself stays portrait (requestedOrientation), so the
                // system wallpaper is never asked to rotate or re-crop for
                // landscape — it remains fixed in its vertical position.
                val orientation = if (settings.lockWallpaperOrientation) {
                    ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                } else {
                    ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                }
                if (requestedOrientation != orientation) {
                    requestedOrientation = orientation
                }
                val controller = WindowCompat.getInsetsController(window, view)
                if (settings.hideStatusBar) {
                    controller.systemBarsBehavior =
                        androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    controller.hide(WindowInsetsCompat.Type.statusBars())
                } else {
                    controller.show(WindowInsetsCompat.Type.statusBars())
                }
            }
            CatLauntaTheme(settings = settings) {
                LauncherScreen(viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action == Intent.ACTION_MAIN &&
            intent.categories?.contains(Intent.CATEGORY_HOME) == true
        ) {
            viewModel.resetToHome()
        }
    }

    override fun onStart() {
        super.onStart()
        registerPackageReceiver()
    }

    override fun onStop() {
        unregisterPackageReceiver()
        super.onStop()
    }

    private fun registerPackageReceiver() {
        if (receiverRegistered) return
        val filter = PackageChangedReceiver.intentFilter()
        runCatching {
            ContextCompat.registerReceiver(
                this,
                packageReceiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
            receiverRegistered = true
        }
    }

    private fun unregisterPackageReceiver() {
        if (!receiverRegistered) return
        runCatching { unregisterReceiver(packageReceiver) }
        receiverRegistered = false
    }
}
