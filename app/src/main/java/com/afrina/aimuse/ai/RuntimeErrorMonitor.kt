package com.afrina.aimuse.ai

import android.content.Context
import android.os.Build
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Lightweight, privacy-safe in-app crash and handled-error monitor.
 * Captures stack traces inside app-private filesDir so Sara can inspect
 * real runtime bugs directly inside the Self-Upgrade & GitHub tab.
 */
object RuntimeErrorMonitor {
    private const val REPORT_FILE_NAME = "last_crash_report.txt"
    private const val MAX_REPORT_CHARS = 12_000

    @Volatile
    private var installed = false

    fun install(context: Context) {
        if (installed) return
        synchronized(this) {
            if (installed) return
            val appContext = context.applicationContext
            val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
            Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
                runCatching {
                    writeReport(
                        filesDir = appContext.filesDir,
                        tag = "UNCAUGHT_CRASH[${thread.name}]",
                        throwable = throwable
                    )
                }
                previousHandler?.uncaughtException(thread, throwable)
            }
            installed = true
        }
    }

    fun recordHandledError(filesDir: File, tag: String, throwable: Throwable) {
        runCatching {
            writeReport(filesDir = filesDir, tag = "HANDLED_ERROR[$tag]", throwable = throwable)
        }
    }

    fun writeReport(filesDir: File, tag: String, throwable: Throwable) {
        if (!filesDir.exists()) filesDir.mkdirs()
        val file = File(filesDir, REPORT_FILE_NAME)
        val sw = StringWriter()
        throwable.printStackTrace(PrintWriter(sw))
        val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
        val entry = buildString {
            appendLine("=== $tag @ $timestamp ===")
            appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL} (SDK ${Build.VERSION.SDK_INT})")
            appendLine("Message: ${throwable.message.orEmpty()}")
            appendLine(sw.toString().trim())
            appendLine("====================================")
        }
        val existing = if (file.exists()) file.readText(Charsets.UTF_8) else ""
        val combined = (entry + "\n" + existing).take(MAX_REPORT_CHARS)
        file.writeText(combined, Charsets.UTF_8)
    }

    fun readRecentLogs(filesDir: File): String {
        val file = File(filesDir, REPORT_FILE_NAME)
        return if (file.exists()) file.readText(Charsets.UTF_8).trim() else ""
    }

    fun clearLogs(filesDir: File) {
        val file = File(filesDir, REPORT_FILE_NAME)
        if (file.exists()) file.delete()
    }
}
