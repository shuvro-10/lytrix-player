@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.musicplayer.lytrix.ui.crash

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Process
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.MusicOff
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.core.view.WindowCompat
import com.musicplayer.lytrix.MainActivity
import com.musicplayer.lytrix.crash.CrashHandler
import com.musicplayer.lytrix.crash.CrashReport
import com.musicplayer.lytrix.ui.screens.settings.segmentedGroupShape
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val SUPPORT_TELEGRAM_URL = "https://t.me/lytrixsupport"

/**
 * Isolated `:crash` process activity inspired by Metrolist's CrashActivity.
 * Keeps working even when MainActivity / Room / startup crashes, and lets users
 * copy, export/share, or send redacted crash & playback error reports to Telegram.
 */
class CrashActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val crashId = intent.getStringExtra(CrashHandler.EXTRA_CRASH_ID)
        CrashHandler.store(this).acknowledge(crashId)

        val failedProcess = intent.getIntExtra(CrashHandler.EXTRA_FAILED_PROCESS, 0)
        intent.removeExtra(CrashHandler.EXTRA_FAILED_PROCESS)
        if (failedProcess > 0 && failedProcess != Process.myPid()) {
            runCatching { Process.killProcess(failedProcess) }
        }

        WindowCompat.enableEdgeToEdge(window)

        val isLogsMode = intent.action == CrashHandler.ACTION_LOGS
        val initialReport = crashId?.let { CrashHandler.store(this).findById(it) }

        setContent {
            val darkTheme = isSystemInDarkTheme()
            val colorScheme = if (darkTheme) darkColorScheme() else lightColorScheme()
            WindowCompat.getInsetsController(window, window.decorView).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }

            MaterialTheme(colorScheme = colorScheme) {
                var showingLogs by remember { mutableStateOf(isLogsMode) }
                var reports by remember { mutableStateOf(CrashHandler.store(this).list()) }
                var activeReport by remember { mutableStateOf(initialReport) }

                if (showingLogs && activeReport == null) {
                    CrashLogsListScreen(
                        reports = reports,
                        onBack = {
                            if (isLogsMode) finish() else showingLogs = false
                        },
                        onSelect = { activeReport = it },
                        onClear = {
                            CrashHandler.store(this).clear()
                            reports = emptyList()
                            Toast.makeText(this, "Logs cleared", Toast.LENGTH_SHORT).show()
                        },
                    )
                } else {
                    val reportToShow = activeReport ?: initialReport ?: reports.firstOrNull()
                    if (reportToShow == null) {
                        EmptyLogsScreen(onBack = { finish() })
                    } else {
                        CrashReportDetailScreen(
                            report = reportToShow,
                            isRecoveryMode = !isLogsMode && activeReport == null,
                            onBack = {
                                if (activeReport != null && (showingLogs || isLogsMode)) {
                                    activeReport = null
                                } else {
                                    finish()
                                }
                            },
                            onCopy = { copyText(reportToShow.formattedText) },
                            onShare = { shareReportFile(reportToShow) },
                            onTelegram = {
                                copyText(reportToShow.formattedText)
                                openTelegramSupport()
                            },
                            onViewAllLogs = {
                                reports = CrashHandler.store(this).list()
                                activeReport = null
                                showingLogs = true
                            },
                            onRestartApp = {
                                startActivity(
                                    Intent(this, MainActivity::class.java).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                                    },
                                )
                                finishAffinity()
                            },
                        )
                    }
                }
            }
        }
    }

    private fun copyText(text: String) {
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText("Lytrix Diagnostic Log", text))
        Toast.makeText(this, "Log copied (tokens redacted)", Toast.LENGTH_SHORT).show()
    }

    private fun shareReportFile(report: CrashReport) {
        runCatching {
            val outDir = File(cacheDir, "crash_exports").apply { mkdirs() }
            val outFile = File(outDir, "lytrix-log-${report.id}.txt")
            outFile.writeText(report.formattedText)
            val uri = FileProvider.getUriForFile(this, "$packageName.FileProvider", outFile)
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "Lytrix ${report.kind} Log")
                putExtra(Intent.EXTRA_TEXT, report.summary)
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(shareIntent, "Share Diagnostic Log"))
        }.onFailure {
            val fallbackIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, report.formattedText.take(40_000))
            }
            runCatching { startActivity(Intent.createChooser(fallbackIntent, "Share Diagnostic Log")) }
        }
    }

    private fun openTelegramSupport() {
        runCatching {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(SUPPORT_TELEGRAM_URL)))
        }.onFailure {
            Toast.makeText(this, "Copied! Open Telegram: @lytrixsupport", Toast.LENGTH_LONG).show()
        }
    }
}

@Composable
private fun CrashReportDetailScreen(
    report: CrashReport,
    isRecoveryMode: Boolean,
    onBack: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onTelegram: () -> Unit,
    onViewAllLogs: () -> Unit,
    onRestartApp: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Scaffold(
        containerColor = cs.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (isRecoveryMode) "Lytrix Crashed" else "Diagnostic Report",
                        fontWeight = FontWeight.Bold,
                    )
                },
                navigationIcon = {
                    if (!isRecoveryMode) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                },
                actions = {
                    IconButton(onClick = onViewAllLogs) {
                        Icon(Icons.Outlined.BugReport, contentDescription = "All Logs")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = cs.background),
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (report.kind == CrashReport.KIND_APP_CRASH) {
                        cs.errorContainer
                    } else {
                        cs.secondaryContainer
                    },
                ),
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (report.kind == CrashReport.KIND_APP_CRASH) {
                            "Please copy or share this log instead of a screenshot (cookies & tokens are hidden automatically)."
                        } else {
                            "Playback Error Diagnostic Log (tokens & cookies redacted)."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (report.kind == CrashReport.KIND_APP_CRASH) cs.onErrorContainer else cs.onSecondaryContainer,
                    )
                    Text(
                        text = "${report.version} • ${report.platform}",
                        style = MaterialTheme.typography.bodySmall,
                        color = (if (report.kind == CrashReport.KIND_APP_CRASH) cs.onErrorContainer else cs.onSecondaryContainer).copy(alpha = 0.8f),
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = cs.surfaceContainerHigh,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            ) {
                SelectionContainer {
                    Text(
                        text = report.formattedText,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        color = cs.onSurface,
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .horizontalScroll(rememberScrollState())
                            .padding(14.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilledTonalButton(
                    onClick = onCopy,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Copy")
                }
                FilledTonalButton(
                    onClick = onShare,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share .txt")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onTelegram,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Telegram Support", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (isRecoveryMode) {
                    Button(
                        onClick = onRestartApp,
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Restart")
                    }
                }
            }
        }
    }
}

@Composable
private fun CrashLogsListScreen(
    reports: List<CrashReport>,
    onBack: () -> Unit,
    onSelect: (CrashReport) -> Unit,
    onClear: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val fmt = remember { SimpleDateFormat("MMM d, HH:mm:ss", Locale.getDefault()) }

    Scaffold(
        containerColor = cs.background,
        topBar = {
            TopAppBar(
                title = { Text("Crash & Playback Logs", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (reports.isNotEmpty()) {
                        IconButton(onClick = onClear) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Clear Logs")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = cs.background),
            )
        },
    ) { padding ->
        if (reports.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "No crash or playback failure logs recorded yet.",
                    color = cs.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                itemsIndexed(reports, key = { _, item -> item.id }) { index, report ->
                    val isCrash = report.kind == CrashReport.KIND_APP_CRASH
                    val shape = segmentedGroupShape(index == 0, index == reports.lastIndex)
                    Surface(
                        onClick = { onSelect(report) },
                        shape = shape,
                        color = cs.surfaceContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isCrash) cs.errorContainer else cs.secondaryContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = if (isCrash) Icons.Outlined.BugReport else Icons.Outlined.MusicOff,
                                    contentDescription = null,
                                    tint = if (isCrash) cs.onErrorContainer else cs.onSecondaryContainer,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isCrash) "App Crash" else "Playback Failed",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isCrash) cs.error else cs.onSurface,
                                )
                                Text(
                                    text = report.summary.ifBlank { "Tap to view details" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${fmt.format(Date(report.timestamp))} • ${report.version}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurfaceVariant.copy(alpha = 0.75f),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyLogsScreen(onBack: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Crash & Playback Logs") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
            Text("No crash log found.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
