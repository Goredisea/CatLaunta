package com.catlaunta.ui

import android.content.Context
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.ViewModelProvider
import com.catlaunta.data.AppRepository
import com.catlaunta.data.PackageChangedReceiver
import com.catlaunta.ui.theme.CatLauntaTheme

/**
 * Launcher entry point: declared as HOME in the manifest (singleTask,
 * clearTaskOnLaunch) so it appears in the system "Home app" picker.
 *
 * Owns the dynamic package receiver: registered in onStart and unregistered
 * in onStop, so package installs/removals refresh the list while we are
 * visible and no receiver leaks while stopped.
 */
class MainActivity : ComponentActivity() {

    private lateinit var viewModel: LauncherViewModel
    private lateinit var packageReceiver: PackageChangedReceiver
    private var receiverRegistered = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Manual wiring (no DI framework, per AGENTS.md).
        val repository = AppRepository(applicationContext)
        val factory = LauncherViewModelFactory(repository)
        viewModel = ViewModelProvider(this, factory)[LauncherViewModel::class.java]

        packageReceiver = PackageChangedReceiver { packageName ->
            viewModel.onPackageChanged(packageName)
        }

        setContent {
            CatLauntaTheme {
                // No opaque background here: the system wallpaper shows through.
                LauncherScreen(viewModel)
            }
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
}
