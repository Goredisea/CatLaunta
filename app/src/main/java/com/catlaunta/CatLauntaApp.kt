package com.catlaunta

import android.app.Application
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Installs a lightweight last-resort crash recorder: the stack trace of an
 * uncaught exception is written to `filesDir/last_crash.txt` (no network, no
 * permissions) so Settings -> Advanced -> "Ver último error" can show it.
 * The previous handler still runs afterwards, so behaviour is unchanged.
 */
class CatLauntaApp : Application() {

    override fun onCreate() {
        super.onCreate()
        installCrashHandler()
    }

    private fun installCrashHandler() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching { writeCrashReport(thread, error) }
            previous?.uncaughtException(thread, error)
                ?: run {
                    android.os.Process.killProcess(android.os.Process.myPid())
                    kotlin.system.exitProcess(10)
                }
        }
    }

    private fun writeCrashReport(thread: Thread, error: Throwable) {
        val trace = StringWriter()
        PrintWriter(trace).use { writer -> error.printStackTrace(writer) }
        val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
        val header = "CatLaunta crash\n$timestamp\nThread: ${thread.name}\n\n"
        val report = (header + trace.toString()).take(MAX_REPORT_CHARS)
        File(filesDir, CRASH_FILE).writeText(report)
    }

    companion object {
        const val CRASH_FILE = "last_crash.txt"
        private const val MAX_REPORT_CHARS = 32_000
    }
}
