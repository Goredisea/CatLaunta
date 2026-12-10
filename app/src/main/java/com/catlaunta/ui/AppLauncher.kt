package com.catlaunta.ui

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import com.catlaunta.model.AppInfo

/**
 * Launches an app the launcher way (Paso 3): explicit component +
 * NEW_TASK | RESET_TASK_IF_NEEDED, so the app comes to the front in its
 * existing task, like any other home-screen tap.
 */
fun launchApp(context: Context, app: AppInfo) {
    val intent = Intent(Intent.ACTION_MAIN).apply {
        component = ComponentName(app.packageName, app.activityName)
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
    }
    runCatching { context.startActivity(intent) }
}
