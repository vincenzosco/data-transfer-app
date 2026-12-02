package com.vincenzo.copiadati.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vincenzo.copiadati.ui.AppViewModel
import com.vincenzo.copiadati.ui.LocalStrings
import com.vincenzo.copiadati.ui.MonoText
import com.vincenzo.copiadati.ui.PrimaryButton
import com.vincenzo.copiadati.ui.PulseDot
import com.vincenzo.copiadati.ui.ScreenHeader
import com.vincenzo.copiadati.ui.SecondaryButton
import com.vincenzo.copiadati.ui.SectionLabel
import com.vincenzo.copiadati.ui.TransferUiState
import com.vincenzo.copiadati.ui.formatBytes
import com.vincenzo.copiadati.ui.formatSpeed


@Composable
fun TransferScreen(vm: AppViewModel, modifier: Modifier = Modifier) {
    val t = LocalStrings.current
    val state = vm.transferState
    var showCancelDialog by remember { mutableStateOf(false) }

    BackHandler(enabled = state is TransferUiState.Connecting || state is TransferUiState.Running) {
        showCancelDialog = true
    }

    BackHandler(enabled = state is TransferUiState.Done ||
        state is TransferUiState.Cancelled ||
        state is TransferUiState.Failed) {
        vm.goHome()
    }

    // The stop dialog must never outlive a cancellable transfer: once the
    // transfer reaches a terminal state, dismiss it so the real outcome
    // (done / failed / cancelled) is not hidden behind a stale modal.
    LaunchedEffect(state) {
        if (state !is TransferUiState.Connecting && state !is TransferUiState.Running) {
            showCancelDialog = false
        }
    }

    if (showCancelDialog) {
        AlertDialog(
            onDismissRequest = { showCancelDialog = false },
            title = { Text(t.stopTransferTitle) },
            text = { Text(t.dataKept) },
            confirmButton = {
                TextButton(onClick = {
                    showCancelDialog = false
                    vm.cancelTransfer()
                }) { Text(t.stop) }
            },
            dismissButton = {
                TextButton(onClick = { showCancelDialog = false }) { Text(t.continueAction) }
            },
        )
    }

    Column(modifier = modifier.fillMaxSize()) {
        ScreenHeader(
            title = when {
                vm.isUsb -> t.copyingTitle
                vm.isSending -> t.sendingTitle
                else -> t.receivingTitle
            },
            onBack = {
                if (state is TransferUiState.Connecting || state is TransferUiState.Running) {
                    showCancelDialog = true
                } else {
                    vm.goHome()
                }
            },
        )
        when (state) {
            is TransferUiState.Connecting -> ConnectingView(vm)
            is TransferUiState.Running -> ProgressView(state, onCancel = { showCancelDialog = true })
            is TransferUiState.Done -> DoneView(vm, state.summary)
            is TransferUiState.Cancelled -> CancelledView(vm)
            is TransferUiState.Failed -> FailedView(vm, state.message)
            TransferUiState.Idle -> ConnectingView(vm)
        }
    }
}

// -------------------------------------------------------------- Connecting

@Composable
private fun ConnectingView(vm: AppViewModel) {
    val t = LocalStrings.current
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(72.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            PulseDot(MaterialTheme.colorScheme.primary, modifier = Modifier.size(9.dp))
            Spacer(Modifier.width(10.dp))
            MonoText(
                text = if (vm.isSending) t.preparing else t.waiting,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(Modifier.height(24.dp))
        Text(
            text = when {
                vm.isUsb -> t.startingCopy
                vm.isSending -> t.preparingContent
                else -> t.waitingData
            },
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = if (vm.isUsb) {
                t.usbActiveNote
            } else if (vm.isSending) {
                t.linkEstablished(vm.peerName ?: t.theOtherPhone)
            } else {
                t.senderAboutToStart
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.weight(1f))
        SecondaryButton(
            text = t.cancel,
            onClick = { vm.cancelTransfer() },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(24.dp))
    }
}

// --------------------------------------------------------------- Progress

@Composable
private fun ProgressView(state: TransferUiState.Running, onCancel: () -> Unit) {
    val t = LocalStrings.current
    val fraction = if (state.totalBytes > 0) {
        (state.sentBytes.toFloat() / state.totalBytes.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val animatedFraction by animateFloatAsState(
        targetValue = fraction,
        animationSpec = tween(500),
        label = "progress",
    )
    val percent = (animatedFraction * 100).toInt().coerceIn(0, 100)

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(40.dp))
        if (state.totalBytes > 0) {
            MonoText(
                text = "$percent%",
                fontSize = 64.sp,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(12.dp))
            LinearProgressIndicator(
                progress = { animatedFraction },
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainer,
            )
            Spacer(Modifier.height(12.dp))
            MonoText(
                text = "${formatBytes(state.sentBytes)} / ${formatBytes(state.totalBytes)}",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth().height(4.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
            )
        }

        Spacer(Modifier.height(28.dp))
        SectionLabel(t.currentItem)
        Spacer(Modifier.height(6.dp))
        Text(
            text = state.itemName.ifBlank { "—" },
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(10.dp))
        if (state.speedBps > 0) {
            MonoText(
                text = formatSpeed(state.speedBps),
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.primary,
            )
        }

        Spacer(Modifier.weight(1f))
        SecondaryButton(
            text = t.cancel,
            onClick = onCancel,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(24.dp))
    }
}

// ---------------------------------------------------------------- Completed

@Composable
private fun DoneView(vm: AppViewModel, summary: com.vincenzo.copiadati.data.TransferSummary) {
    val t = LocalStrings.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(48.dp))
        MonoText(
            text = "\u2713",
            fontSize = 44.sp,
            color = MaterialTheme.colorScheme.tertiary,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = t.transferComplete,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        MonoText(
            text = "${t.itemsCount(summary.transferredItems.toLong())} · ${formatBytes(summary.transferredBytes)}",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(24.dp))

        if (summary.details.isNotEmpty()) {
            SectionLabel(t.log)
            Spacer(Modifier.height(10.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    summary.details.forEach { line ->
                        MonoText(
                            text = line,
                            fontSize = 12.sp,
                            color = if (line.startsWith("!")) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(36.dp))
        PrimaryButton(
            text = t.done,
            onClick = { vm.goHome() },
            modifier = Modifier.fillMaxWidth(),
        )
        if (!vm.isSending && !vm.isUsb) {
            Spacer(Modifier.height(10.dp))
            SecondaryButton(
                text = t.openReceivedLog,
                onClick = { vm.openReceived() },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Spacer(Modifier.height(24.dp))
    }
}

// --------------------------------------------------------------- Cancelled

@Composable
private fun CancelledView(vm: AppViewModel) {
    val t = LocalStrings.current
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(72.dp))
        MonoText(
            text = t.cancelled,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = t.transferCancelled,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = t.dataKeptDone,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.weight(1f))
        PrimaryButton(
            text = t.done,
            onClick = { vm.goHome() },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(24.dp))
    }
}

// ----------------------------------------------------------------- Failure

@Composable
private fun FailedView(vm: AppViewModel, message: String) {
    val t = LocalStrings.current
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(72.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.material3.Icon(
                Icons.Rounded.Close,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.error,
            )
            Spacer(Modifier.width(8.dp))
            MonoText(
                text = t.error,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.error,
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = t.transferFailed,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.weight(1f))
        PrimaryButton(
            text = t.done,
            onClick = { vm.goHome() },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(24.dp))
    }
}
