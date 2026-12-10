package com.catlaunta.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter

/**
 * Dynamic receiver for package installs/removals/changes. Registered by
 * MainActivity in code, never in the manifest.
 */
class PackageChangedReceiver(
    private val onPackageChanged: (packageName: String?) -> Unit,
) : BroadcastReceiver() {

    override fun onReceive(context: Context?, intent: Intent?) {
        onPackageChanged(intent?.data?.schemeSpecificPart)
    }

    companion object {
        fun intentFilter(): IntentFilter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }
    }
}
