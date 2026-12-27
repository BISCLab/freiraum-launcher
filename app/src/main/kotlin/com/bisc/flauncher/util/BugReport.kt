package com.bisc.flauncher.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.widget.Toast
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** What a bug report needs to know about the phone, to paste into a report. Nothing leaves the phone by itself. */
object BugReport {
    const val ISSUES_URL = "https://github.com/BISCLab/freiraum-launcher/issues"

    fun deviceInfo(context: Context, design: String? = null): String {
        val pm = context.packageManager
        val info = runCatching { pm.getPackageInfo(context.packageName, 0) }.getOrNull()
        val code = info?.let { if (Build.VERSION.SDK_INT >= 28) it.longVersionCode else @Suppress("DEPRECATION") it.versionCode.toLong() }
        return buildString {
            appendLine("Freiraum ${info?.versionName.orEmpty()} ($code)")
            appendLine("Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL}")
            appendLine("Language: ${Locale.getDefault().toLanguageTag()}")
            if (design != null) appendLine("Design: $design")
            appendLine("Accessibility mode: ${if (com.bisc.flauncher.ui.AccessibilityMode.on) "on" else "off"}")
            append("Default launcher: ${if (DefaultLauncherUtil.isDefaultLauncher(context)) "yes" else "no"}")
        }
    }

    fun copy(context: Context, text: String, done: Int) {
        val clipboard = context.getSystemService(ClipboardManager::class.java) ?: return
        clipboard.setPrimaryClip(ClipData.newPlainText("Freiraum", text))
        Toast.makeText(context, context.getString(done), Toast.LENGTH_SHORT).show()
    }
}

/**
 * The last crashes, kept on the phone in a small file: when, which version, and the stack trace.
 * Shown under Info to copy into a bug report; never sent anywhere.
 */
object CrashLog {
    private const val FILE = "crash_log.txt"
    private const val MAX_CHARS = 48_000

    fun install(context: Context) {
        val app = context.applicationContext
        val before = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching { write(app, thread, error) }
            before?.uncaughtException(thread, error)
        }
    }

    private fun write(context: Context, thread: Thread, error: Throwable) {
        val file = File(context.filesDir, FILE)
        val time = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.ROOT).format(Date())
        val entry = buildString {
            appendLine("=== $time · thread ${thread.name}")
            appendLine(BugReport.deviceInfo(context))
            appendLine(error.stackTraceToString().take(12_000))
        }
        // Newest first; the oldest fall off the end.
        val kept = runCatching { file.readText() }.getOrDefault("")
        file.writeText((entry + "\n" + kept).take(MAX_CHARS))
    }

    fun read(context: Context): String? = File(context.filesDir, FILE).takeIf { it.exists() }?.readText()?.takeIf { it.isNotBlank() }

    fun clear(context: Context) {
        File(context.filesDir, FILE).delete()
    }
}
