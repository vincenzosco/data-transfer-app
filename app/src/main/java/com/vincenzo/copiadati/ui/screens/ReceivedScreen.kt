package com.vincenzo.copiadati.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vincenzo.copiadati.data.ReceivedCallEntity
import com.vincenzo.copiadati.data.ReceivedSmsEntity
import com.vincenzo.copiadati.ui.AppViewModel
import com.vincenzo.copiadati.ui.Hairline
import com.vincenzo.copiadati.ui.LocalStrings
import com.vincenzo.copiadati.ui.MonoText
import com.vincenzo.copiadati.ui.ScreenHeader
import com.vincenzo.copiadati.ui.callTypeLabel
import com.vincenzo.copiadati.ui.formatDateTime
import com.vincenzo.copiadati.ui.formatDuration


@Composable
fun ReceivedScreen(
    vm: AppViewModel,
    sms: List<ReceivedSmsEntity>,
    calls: List<ReceivedCallEntity>,
    modifier: Modifier = Modifier,
) {
    val t = LocalStrings.current
    var tab by remember { mutableStateOf(0) }

    BackHandler { vm.goHome() }

    Column(modifier = modifier.fillMaxSize()) {
        ScreenHeader(
            title = t.receivedLog,
            subtitle = t.receivedLogSubtitle,
            onBack = { vm.goHome() },
            trailing = {
                if (tab == 0 && sms.isNotEmpty()) {
                    TextButton(onClick = { vm.clearReceivedSms() }) {
                        Text(t.clear, style = MaterialTheme.typography.labelLarge)
                    }
                } else if (tab == 1 && calls.isNotEmpty()) {
                    TextButton(onClick = { vm.clearReceivedCalls() }) {
                        Text(t.clear, style = MaterialTheme.typography.labelLarge)
                    }
                }
            },
        )

        Column(Modifier.padding(horizontal = 20.dp)) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = t.receivedLogNote,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(16.dp))

            // ----------------------------------------------------- Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(10.dp))
                    .padding(3.dp),
            ) {
                TabCell(
                    label = t.sms,
                    count = sms.size,
                    selected = tab == 0,
                    onClick = { tab = 0 },
                    modifier = Modifier.weight(1f),
                )
                TabCell(
                    label = t.callsTab,
                    count = calls.size,
                    selected = tab == 1,
                    onClick = { tab = 1 },
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(4.dp))
        }

        when (tab) {
            0 -> SmsList(sms)
            1 -> CallsList(calls)
        }
    }
}

@Composable
private fun TabCell(
    label: String,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clickable(onClick = onClick)
            .then(
                if (selected) {
                    Modifier
                        .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(8.dp))
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant,
                            RoundedCornerShape(8.dp),
                        )
                } else {
                    Modifier
                }
            )
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.6.sp),
            color = if (selected) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
        Spacer(Modifier.width(8.dp))
        MonoText(
            text = "$count",
            fontSize = 12.sp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
    }
}

// ------------------------------------------------------------------ SMS

@Composable
private fun SmsList(sms: List<ReceivedSmsEntity>) {
    val t = LocalStrings.current
    if (sms.isEmpty()) {
        EmptyState(t.noMessages, t.noMessagesHint)
        return
    }
    LazyColumn {
        items(sms, key = { it.id }) { message ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = message.address.ifBlank { t.unknownNumber },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.width(8.dp))
                    MonoText(
                        text = formatDateTime(message.date),
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (message.body.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = message.body,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Hairline(Modifier.padding(horizontal = 20.dp))
        }
    }
}

// ---------------------------------------------------------------- Calls

@Composable
private fun CallsList(calls: List<ReceivedCallEntity>) {
    val t = LocalStrings.current
    if (calls.isEmpty()) {
        EmptyState(t.noCalls, t.noCallsHint)
        return
    }
    LazyColumn {
        items(calls, key = { it.id }) { call ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = call.number.ifBlank { t.unknownNumber },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.width(8.dp))
                    MonoText(
                        text = formatDateTime(call.date),
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(4.dp))
                MonoText(
                    text = "${callTypeLabel(call.type)} · ${formatDuration(call.durationSeconds)}",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Hairline(Modifier.padding(horizontal = 20.dp))
        }
    }
}

@Composable
private fun EmptyState(title: String, hint: String) {
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(64.dp))
        MonoText(
            text = title,
            fontSize = 20.sp,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = hint,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
