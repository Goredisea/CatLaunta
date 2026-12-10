package com.catlaunta.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter

/**
 * Dynamic receiver for package installs/removals/changes (registered in code by
 * MainActivity, never in the manifest, per AGENTS.md gotchas).
 *
 * [onPackageChanged] receives the affected packageName, or null when it cannot
 * be extracted from the intent; the caller should reload the app list either way.
 */
class PackageChangedReceiver(
    private val onPackageChanged: (packageName: String?) -> Unit,
) : BroadcastReceiver() {

    override fun onReceive(context: Context?, intent: Intent?) {
        // data is "package:<packageName>", so schemeSpecificPart is the packageName.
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
