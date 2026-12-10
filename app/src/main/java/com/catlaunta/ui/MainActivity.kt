package com.catlaunta.ui

import android.appwidget.AppWidgetHost
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.catlaunta.data.AppRepository
import com.catlaunta.data.MusicRepository
import com.catlaunta.data.SettingsRepository
import com.catlaunta.data.PackageChangedReceiver
import com.catlaunta.ui.theme.CatLauntaTheme
import kotlinx.coroutines.launch

/**
 * Launcher entry point: declared as HOME in the manifest (singleTask,
 * clearTaskOnLaunch) so it appears in the system "Home app" picker.
 *
 * Owns the dynamically registered package receiver (onStart/onStop) and the
 * AppWidgetHost (startListening/stopListening with the same lifecycle).
 * Manual wiring only: repositories are built here and handed to the
 * ViewModel through its factory (no DI framework).
 */
class MainActivity : ComponentActivity() {

    private lateinit var viewModel: LauncherViewModel
    private lateinit var packageReceiver: PackageChangedReceiver
    private lateinit var widgetHost: AppWidgetHost
    private var receiverRegistered = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val preferences = SettingsRepository(applicationContext)
        val repository = AppRepository(
            context = applicationContext,
            categoryOverridesProvider = { preferences.currentCategoryOverrides() },
        )
        val musicRepository = MusicRepository(applicationContext)
        val factory = LauncherViewModelFactory(repository, preferences, musicRepository)
        viewModel = ViewModelProvider(this, factory)[LauncherViewModel::class.java]

        packageReceiver = PackageChangedReceiver { packageName ->
            viewModel.onPackageChanged(packageName)
        }

        widgetHost = AppWidgetHost(applicationContext, WIDGET_HOST_ID)

        // Paso 6: ask for notification-listener access once, not on every launch.
        lifecycleScope.launch {
            if (preferences.consumeNotificationAccessRequest()) {
                runCatching {
                    startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                }
            }
        }

        setContent {
            CatLauntaTheme {
                // No opaque background here: the system wallpaper shows through.
                LauncherScreen(viewModel, widgetHost)
            }
        }
    }

    /**
     * Fase 3 Paso 8: singleTask means pressing Home while CatLaunta is running
     * redelivers here instead of recreating. A HOME intent closes everything
     * (drawer/search/overlays) and returns to Home.
     */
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
        runCatching { widgetHost.startListening() }
        viewModel.refreshMusicSessions()
    }

    override fun onStop() {
        unregisterPackageReceiver()
        runCatching { widgetHost.stopListening() }
        super.onStop()
    }

    private fun registerPackageReceiver() {
        if (receiverRegistered) return
        val filter = PackageChangedReceiver.intentFilter()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // API 33+: RECEIVER_NOT_EXPORTED still allows system broadcasts
            // (PACKAGE_ADDED/REMOVED/CHANGED are sent by the system itself).
            registerReceiver(packageReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(packageReceiver, filter)
        }
        receiverRegistered = true
    }

    private fun unregisterPackageReceiver() {
        if (!receiverRegistered) return
        runCatching { unregisterReceiver(packageReceiver) }
        receiverRegistered = false
    }

    private companion object {
        const val WIDGET_HOST_ID = 1024
    }
}
