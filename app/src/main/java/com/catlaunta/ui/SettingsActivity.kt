package com.catlaunta.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.catlaunta.ui.theme.CatLauntaTheme

/**
 * Launchable settings entry (Fase 3 Paso 8): MAIN + LAUNCHER in the manifest,
 * so "CatLaunta" appears in other launchers' app drawers and system settings.
 * It is NOT a home activity. Provisional screen for now (Paso 12 completes it);
 * it shares the single DataStore through SettingsRepository when that lands.
 */
class SettingsActivity : ComponentActivity() {

    private var isDefaultHome by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            CatLauntaTheme {
                SettingsScreen(
                    isDefaultHome = isDefaultHome,
                    onSetAsDefault = {
                        runCatching { startActivity(DefaultLauncher.createSetDefaultIntent()) }
                    },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Recompute on every resume so returning from the system settings
        // screen (or having been set from elsewhere) shows the fresh state.
        isDefaultHome = DefaultLauncher.isDefaultHome(this)
    }
}
