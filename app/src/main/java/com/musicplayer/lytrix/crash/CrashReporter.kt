package com.musicplayer.lytrix.crash

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Process
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.musicplayer.lytrix.BuildConfig
import com.musicplayer.lytrix.data.preferences.PrivacyPreferencesManager
import com.musicplayer.lytrix.ui.crash.CrashActivity
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors
import kotlin.random.Random

@Serializable
data class CrashReport(
    val id: String,
    val timestamp: Long,
    val kind: String = KIND_APP_CRASH,
    val version: String,
    val platform: String,
    val summary: String,
    val stackTrace: String,
) {
    val formattedText: String
        get() {
            val dateStr = SimpleDateFormat("yyyy-MM-dd HH:mm:ss z", Locale.US).format(Date(timestamp))
            return buildString {
                appendLine("=== Lytrix Player Diagnostic Report ===")
                appendLine("Type: $kind")
                appendLine("Time: $dateStr")
                appendLine("Version: $version")
                appendLine("Device: $platform")
                if (summary.isNotBlank()) appendLine("Summary: $summary")
                appendLine()
                append(stackTrace)
            }
        }

    fun redacted(): CrashReport = copy(
        version = redactCrashReport(version),
        platform = redactCrashReport(platform),
        summary = redactCrashReport(summary).take(1024),
        stackTrace = redactCrashReport(stackTrace).take(256 * 1024),
    )

    companion object {
        const val KIND_APP_CRASH = "APP_CRASH"
        const val KIND_PLAYBACK_ERROR = "PLAYBACK_ERROR"

        fun createCrash(
            version: String,
            platform: String,
            error: Throwable,
        ): CrashReport {
            val now = System.currentTimeMillis()
            val summary = "${error::class.java.simpleName}: ${error.message.orEmpty().ifBlank { "Uncaught exception" }}"
            return CrashReport(
                id = "$now-${Random.nextLong().toULong()}",
                timestamp = now,
                kind = KIND_APP_CRASH,
                version = version,
                platform = platform,
                summary = summary,
                stackTrace = error.stackTraceToString(),
            ).redacted()
        }

        fun createPlaybackError(
            version: String,
            platform: String,
            stage: String,
            title: String?,
            trackId: String?,
            source: String?,
            detail: String,
            error: Throwable?,
        ): CrashReport {
            val now = System.currentTimeMillis()
            val header = buildString {
                append("stage=").append(stage)
                if (!source.isNullOrBlank()) append(" | source=").append(source)
                if (!trackId.isNullOrBlank()) append(" | id=").append(trackId)
                if (!title.isNullOrBlank()) append(" | title=").append(title)
            }
            val body = buildString {
                appendLine(header)
                appendLine("detail=$detail")
                if (error != null) {
                    appendLine()
                    append(error.stackTraceToString())
                }
            }
            return CrashReport(
                id = "$now-${Random.nextLong().toULong()}",
                timestamp = now,
                kind = KIND_PLAYBACK_ERROR,
                version = version,
                platform = platform,
                summary = listOfNotNull(stage, title?.takeIf { it.isNotBlank() }, detail.take(120)).joinToString(" • "),
                stackTrace = body,
            ).redacted()
        }
    }
}

private val headerSecretRegex = Regex(
    """(?im)(\b(?:authorization|cookie|set-cookie|x-csrf-token|sp_dc|sp_key|sapisid|__secure-3psid)[\s"']*[:=]\s*).*$"""
)
private val bearerRegex = Regex("""(?i)\bBearer\s+[A-Za-z0-9\-._~+/]+=*""")
private val signedParamRegex = Regex("""([?&](?:sig|lsig|signature|key|token|auth|expire|cookie)=)[^&\s]+""", RegexOption.IGNORE_CASE)

fun redactCrashReport(value: String): String =
    value
        .replace(headerSecretRegex, "$1<redacted>")
        .replace(bearerRegex, "Bearer <redacted>")
        .replace(signedParamRegex, "$1<redacted>")

class FileCrashStore(private val dir: File) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private fun ensureDir(): File {
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun pendingFile(): File = File(ensureDir(), "pending_id.txt")

    @Synchronized
    fun save(report: CrashReport, markPending: Boolean = false) {
        runCatching {
            val root = ensureDir()
            val sanitized = report.redacted()
            val tmp = File(root, "${sanitized.id}.json.tmp")
            val dest = File(root, "${sanitized.id}.json")
            tmp.writeText(json.encodeToString(CrashReport.serializer(), sanitized))
            if (!tmp.renameTo(dest)) {
                dest.writeText(tmp.readText())
                tmp.delete()
            }
            if (markPending) {
                pendingFile().writeText(sanitized.id)
            }
            pruneOldReports(root)
        }
    }

    private fun pruneOldReports(root: File, maxKeep: Int = 50) {
        val reports = root.listFiles { f -> f.isFile && f.name.endsWith(".json") }
            ?.sortedByDescending { it.lastModified() }
            ?: return
        reports.drop(maxKeep).forEach { runCatching { it.delete() } }
    }

    @Synchronized
    fun list(): List<CrashReport> {
        val root = ensureDir()
        val files = root.listFiles { f -> f.isFile && f.name.endsWith(".json") } ?: return emptyList()
        return files.mapNotNull { file ->
            runCatching { json.decodeFromString(CrashReport.serializer(), file.readText()) }.getOrNull()
        }.sortedByDescending { it.timestamp }
    }

    @Synchronized
    fun findById(id: String?): CrashReport? {
        if (id.isNullOrBlank()) return null
        val file = File(ensureDir(), "$id.json")
        if (!file.isFile) return list().firstOrNull { it.id == id }
        return runCatching { json.decodeFromString(CrashReport.serializer(), file.readText()) }.getOrNull()
    }

    @Synchronized
    fun pendingReportId(): String? {
        val pf = pendingFile()
        if (!pf.isFile) return null
        return runCatching { pf.readText().trim().takeIf { it.isNotBlank() } }.getOrNull()
    }

    @Synchronized
    fun acknowledge(id: String?) {
        val pf = pendingFile()
        if (!pf.isFile) return
        val current = runCatching { pf.readText().trim() }.getOrNull()
        if (id == null || current == id) {
            runCatching { pf.delete() }
        }
    }

    @Synchronized
    fun clear() {
        val root = ensureDir()
        root.listFiles()?.forEach { runCatching { it.delete() } }
    }
}

object CrashHandler {
    const val EXTRA_CRASH_ID = "crash_id"
    const val EXTRA_FAILED_PROCESS = "failed_process"
    const val ACTION_LOGS = "com.musicplayer.lytrix.action.CRASH_LOGS"

    private val ioExecutor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "LytrixErrorLogWriter").apply { isDaemon = true }
    }

    fun store(context: Context): FileCrashStore = FileCrashStore(File(context.filesDir, "crashes"))

    /**
     * Enables or disables Firebase Crashlytics collection immediately based on the user's privacy setting.
     * Wrapped in runCatching so local Robolectric tests without FirebaseApp never throw.
     */
    fun syncCrashlyticsCollection(enabled: Boolean) {
        runCatching {
            FirebaseCrashlytics.getInstance().isCrashlyticsCollectionEnabled = enabled
        }
    }

    private fun reportToCrashlytics(
        context: Context,
        report: CrashReport,
        error: Throwable?,
        isFatal: Boolean,
        recordExceptionInCrashlytics: Boolean = true,
    ) {
        if (!PrivacyPreferencesManager.isCrashReportingEnabled(context)) return
        runCatching {
            val crashlytics = FirebaseCrashlytics.getInstance()
            crashlytics.setCustomKey("report_kind", report.kind)
            crashlytics.setCustomKey("report_version", report.version.take(100))
            crashlytics.setCustomKey("report_summary", report.summary.take(256))
            crashlytics.log("[${report.kind}] ${report.summary}")
            if (recordExceptionInCrashlytics && error != null) {
                crashlytics.recordException(error)
                if (isFatal) crashlytics.sendUnsentReports()
            }
        }
    }

    private fun appVersionLabel(): String = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"

    private fun platformLabel(thread: Thread = Thread.currentThread()): String =
        "Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT}) / ${Build.MANUFACTURER} ${Build.MODEL} / ${thread.name}"

    fun recordFatal(
        context: Context,
        error: Throwable,
        thread: Thread = Thread.currentThread(),
        recordExceptionInCrashlytics: Boolean = true,
    ): String {
        val report = CrashReport.createCrash(
            version = appVersionLabel(),
            platform = platformLabel(thread),
            error = error,
        )
        store(context).save(report, markPending = true)
        reportToCrashlytics(context, report, error, isFatal = true, recordExceptionInCrashlytics = recordExceptionInCrashlytics)
        return report.id
    }

    /**
     * Records a non-fatal song/video playback failure so remote users can copy and send diagnostics
     * without interrupting active UI with a full-screen crash dialog.
     */
    fun recordPlaybackError(
        context: Context,
        stage: String,
        title: String? = null,
        trackId: String? = null,
        source: String? = null,
        detail: String,
        error: Throwable? = null,
    ) {
        val appCtx = context.applicationContext
        val threadName = Thread.currentThread().name
        ioExecutor.execute {
            val report = CrashReport.createPlaybackError(
                version = appVersionLabel(),
                platform = "Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT}) / ${Build.MANUFACTURER} ${Build.MODEL} / $threadName",
                stage = stage,
                title = title,
                trackId = trackId,
                source = source,
                detail = detail,
                error = error,
            )
            store(appCtx).save(report, markPending = false)
            reportToCrashlytics(appCtx, report, error, isFatal = false)
        }
    }

    fun launchRecovery(
        context: Context,
        crashId: String,
        terminateAfterHandoff: Boolean = true,
    ) {
        val intent = Intent(context, CrashActivity::class.java).apply {
            putExtra(EXTRA_CRASH_ID, crashId)
            if (terminateAfterHandoff) putExtra(EXTRA_FAILED_PROCESS, Process.myPid())
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        }
        context.startActivity(intent)
    }

    fun openLogs(context: Context) {
        val intent = Intent(context, CrashActivity::class.java).apply {
            action = ACTION_LOGS
            if (context !is android.app.Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        context.startActivity(intent)
    }

    fun pendingReportId(context: Context): String? = store(context).pendingReportId()

    fun install(context: Context) {
        val appCtx = context.applicationContext
        val fallback = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            var launched = false
            val reportEnabled = PrivacyPreferencesManager.isCrashReportingEnabled(appCtx)
            val forwardFatalToHandler = reportEnabled && fallback != null
            runCatching {
                val id = recordFatal(
                    appCtx,
                    throwable,
                    thread,
                    recordExceptionInCrashlytics = !forwardFatalToHandler,
                )
                launchRecovery(appCtx, id, terminateAfterHandoff = !forwardFatalToHandler)
                launched = true
            }
            if (forwardFatalToHandler) {
                // Give the :crash activity intent a moment before Crashlytics records a true FATAL crash
                // and terminates the crashed process via the chained handler.
                runCatching { Thread.sleep(200) }
                fallback.uncaughtException(thread, throwable)
            } else if (!launched) {
                fallback?.uncaughtException(thread, throwable)
            } else {
                // Give the :crash activity intent a short window before terminating the broken process.
                runCatching { Thread.sleep(250) }
                Process.killProcess(Process.myPid())
                kotlin.system.exitProcess(10)
            }
        }
    }
}
