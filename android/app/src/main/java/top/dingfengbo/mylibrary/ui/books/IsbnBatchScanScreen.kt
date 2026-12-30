package top.dingfengbo.mylibrary.ui.books

import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import top.dingfengbo.mylibrary.R
import top.dingfengbo.mylibrary.data.AppContainer
import top.dingfengbo.mylibrary.theme.Spacing
import top.dingfengbo.mylibrary.ui.common.AppBackButton
import top.dingfengbo.mylibrary.ui.common.AppTopBar
import top.dingfengbo.mylibrary.ui.common.EmptyState
import top.dingfengbo.mylibrary.ui.common.GlassAlertDialog
import top.dingfengbo.mylibrary.ui.common.GlassButton
import top.dingfengbo.mylibrary.ui.common.GlassNotice
import top.dingfengbo.mylibrary.ui.common.GlassSpinner
import top.dingfengbo.mylibrary.ui.common.errorMessage
import top.dingfengbo.mylibrary.ui.common.rememberHaptics

private const val ReScanAfterAbsentMillis = 1_200L

@Composable
fun IsbnBatchScanScreen(
    container: AppContainer,
    onManualEntry: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: IsbnBatchScanViewModel = viewModel {
        IsbnBatchScanViewModel(
            assistant = container.assistantRepository,
            libraryEvents = container.libraryEvents,
        )
    },
) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val granted by rememberCameraPermission()
    var manual by remember { mutableStateOf("") }
    var manualError by remember { mutableStateOf(false) }
    val gate = remember { ScanGate() }
    val haptics = rememberHaptics()

    val onDetected: (String) -> Unit = { code ->
        val now = SystemClock.elapsedRealtime()
        val wasLocked = gate.lockedCode == code
        val awayLongEnough = wasLocked && now - gate.lastSeenAt >= ReScanAfterAbsentMillis
        if (wasLocked) gate.lastSeenAt = now
        if (ui.scanningEnabled && (!wasLocked || awayLongEnough)) {
            gate.lockedCode = code
            gate.lastSeenAt = now
            haptics.confirm()
            viewModel.onCode(code)
        }
    }

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        topBar = {
            AppTopBar(
                title = { Text(stringResource(R.string.scan_batch_title)) },
                navigationIcon = {
                    AppBackButton(onClick = onBack)
                },
                actions = {
                    TextButton(onClick = onManualEntry, enabled = ui.scanningEnabled) {
                        Text(stringResource(R.string.scan_batch_manual_form))
                    }
                },
            )
        },
        modifier = modifier,
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                if (granted) {
                    BarcodePreview(onBarcode = onDetected)
                    ScanOverlay()
                    androidx.compose.animation.AnimatedVisibility(
                        visible = ui.feedback != null,
                        enter = fadeIn(tween(180)) + slideInVertically(tween(180)) { -it / 4 },
                        exit = fadeOut(tween(180)),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(horizontal = Spacing.lg, vertical = Spacing.md),
                    ) {
                        ui.feedback?.let { feedback -> BatchFeedbackBanner(feedback) }
                    }
                    ScanHintPill(
                        text = stringResource(
                            if (ui.busy) R.string.scan_batch_processing
                            else R.string.scan_batch_hint
                        ),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = Spacing.lg, vertical = Spacing.xl),
                    ) {
                        if (ui.busy) {
                            GlassSpinner(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                } else {
                    EmptyState(
                        icon = Icons.Default.Lock,
                        title = stringResource(R.string.scan_permission_title),
                        hint = stringResource(R.string.scan_permission_denied),
                        actionLabel = stringResource(R.string.scan_permission_settings),
                        onAction = { context.startActivity(appSettingsIntent(context)) },
                    )
                }
            }

            ManualEntry(
                value = manual,
                onValueChange = { value ->
                    manual = value.filter(Char::isDigit).take(13)
                    manualError = false
                },
                invalid = manualError,
                enabled = ui.scanningEnabled,
                onConfirm = {
                    if (manual.length == 10 || manual.length == 13) {
                        if (ui.scanningEnabled) {
                            val code = manual
                            manual = ""
                            manualError = false
                            gate.lockedCode = code
                            gate.lastSeenAt = SystemClock.elapsedRealtime()
                            haptics.confirm()
                            viewModel.onCode(code)
                        }
                    } else {
                        manualError = true
                        haptics.reject()
                    }
                },
            )
        }
    }

    ui.duplicate?.let { duplicate ->
        DuplicateIsbnDialog(
            duplicate = duplicate,
            onSkip = viewModel::skipDuplicate,
            onUpdate = viewModel::updateDuplicate,
            onAdd = viewModel::addDuplicate,
        )
    }
}

private class ScanGate {
    var lockedCode: String? = null
    var lastSeenAt: Long = 0L
}

@Composable
private fun BatchFeedbackBanner(
    feedback: BatchScanFeedback,
    modifier: Modifier = Modifier,
) {
    val errorText =
        (feedback as? BatchScanFeedback.Failed)?.error?.let { errorMessage(it) }
    val (color, icon, text) =
        when (feedback) {
            is BatchScanFeedback.Saved ->
                Triple(
                    MaterialTheme.colorScheme.primary,
                    Icons.Default.CheckCircle,
                    stringResource(R.string.scan_batch_saved, feedback.title),
                )
            is BatchScanFeedback.Updated ->
                Triple(
                    MaterialTheme.colorScheme.primary,
                    Icons.Default.CheckCircle,
                    stringResource(R.string.scan_batch_updated, feedback.title),
                )
            is BatchScanFeedback.Added ->
                Triple(
                    MaterialTheme.colorScheme.primary,
                    Icons.Default.CheckCircle,
                    stringResource(R.string.scan_batch_added, feedback.title),
                )
            is BatchScanFeedback.Skipped ->
                Triple(
                    MaterialTheme.colorScheme.onSurfaceVariant,
                    Icons.Default.Info,
                    stringResource(R.string.scan_batch_skipped, feedback.title),
                )
            is BatchScanFeedback.Failed ->
                Triple(
                    MaterialTheme.colorScheme.error,
                    Icons.Default.Warning,
                    errorText ?: feedback.detail ?: stringResource(feedback.fallbackRes),
                )
        }
    GlassNotice(modifier = modifier, color = color) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color =
                    if (feedback is BatchScanFeedback.Failed) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun DuplicateIsbnDialog(
    duplicate: BatchDuplicate,
    onSkip: () -> Unit,
    onUpdate: () -> Unit,
    onAdd: () -> Unit,
) {
    GlassAlertDialog(
        onDismissRequest = onSkip,
        title = { Text(stringResource(R.string.scan_batch_duplicate_title)) },
        text = {
            Text(
                stringResource(
                    R.string.scan_batch_duplicate_message,
                    duplicate.existingTitle,
                    duplicate.isbn,
                )
            )
        },
        confirmButton = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                TextButton(onClick = onSkip) {
                    Text(stringResource(R.string.scan_batch_skip))
                }
                TextButton(onClick = onUpdate) {
                    Text(stringResource(R.string.scan_batch_update))
                }
                GlassButton(onClick = onAdd) {
                    Text(stringResource(R.string.scan_batch_add))
                }
            }
        },
    )
}
