package com.example.firebase

import android.content.Context
import android.os.Build
import android.util.Log
import com.example.BuildConfig
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val CRASH_FILE_NAME = "last_crash_report.txt"
private const val CRASH_TAG = "BaglaCrashDiagnostics"

object CrashDiagnostics {
    @Volatile
    private var installed = false

    /**
     * Records uncaught exception stack traces to app-private storage BEFORE delegating
     * to Android's default handler so crashes are never hidden or suppressed.
     */
    fun install(context: Context) {
        if (installed) return
        synchronized(this) {
            if (installed) return
            val appContext = context.applicationContext
            val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
            Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
                try {
                    val sw = StringWriter()
                    throwable.printStackTrace(PrintWriter(sw))
                    val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
                    val report = buildString {
                        appendLine("Bagla Parivar Crash Report")
                        appendLine("Time: $timestamp")
                        appendLine("App: ${BuildConfig.APPLICATION_ID} v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
                        appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE}, API ${Build.VERSION.SDK_INT})")
                        appendLine("Thread: ${thread.name}")
                        appendLine("---")
                        append(sw.toString())
                    }
                    File(appContext.filesDir, CRASH_FILE_NAME).writeText(report.take(12_000))
                    Log.e(CRASH_TAG, "Captured uncaught exception on thread ${thread.name}", throwable)
                } catch (_: Throwable) {
                    // Best-effort diagnostic persistence before delegating to system handler.
                } finally {
                    previousHandler?.uncaughtException(thread, throwable)
                }
            }
            installed = true
        }
    }

    fun readLastCrashReport(context: Context): String? = runCatching {
        val file = File(context.applicationContext.filesDir, CRASH_FILE_NAME)
        if (file.exists() && file.length() > 0L) file.readText() else null
    }.getOrNull()

    fun clearLastCrashReport(context: Context) {
        runCatching {
            File(context.applicationContext.filesDir, CRASH_FILE_NAME).delete()
        }
    }
}
