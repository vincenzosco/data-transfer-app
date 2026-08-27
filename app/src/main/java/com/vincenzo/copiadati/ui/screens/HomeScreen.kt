package com.vincenzo.copiadati.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Cable
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vincenzo.copiadati.ui.AppViewModel
import com.vincenzo.copiadati.ui.Banner
import com.vincenzo.copiadati.ui.Hairline
import com.vincenzo.copiadati.ui.Language
import com.vincenzo.copiadati.ui.LocalStrings
import com.vincenzo.copiadati.ui.MonoText
import com.vincenzo.copiadati.ui.SectionLabel
import com.vincenzo.copiadati.ui.StatusPill
import com.vincenzo.copiadati.ui.TonalIcon
import com.vincenzo.copiadati.ui.theme.Accent
import com.vincenzo.copiadati.ui.theme.Ok

@Composable
fun HomeScreen(
    vm: AppViewModel,
    smsCount: Int,
    callsCount: Int,
    onRequestPermissions: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val t = LocalStrings.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        Spacer(Modifier.height(12.dp))

        // --------------------------------------------------- Top label
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SectionLabel(t.homeTag)
            Spacer(Modifier.weight(1f))
            StatusPill(text = t.ready, color = Ok)
        }
        Spacer(Modifier.height(12.dp))

        // --------------------------------------------------- Hero card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = Color.Transparent,
        ) {
            Column(
                modifier = Modifier
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFF4F46E5),
                                Color(0xFF312E81),
                            ),
                        ),
                    )
                    .padding(22.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White.copy(alpha = 0.16f),
                        modifier = Modifier.size(46.dp),
                    ) {
                        Icon(
                            Icons.Rounded.SwapHoriz,
                            contentDescription = null,
                            modifier = Modifier.padding(11.dp),
                            tint = Color.White,
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(
                            text = t.appName,
                            style = MaterialTheme.typography.headlineLarge,
                            color = Color.White,
                        )
                        Text(
                            text = t.transfersBetween,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.8f),
                        )
                    }
                }
                Spacer(Modifier.height(18.dp))
                Text(
                    text = t.heroDescription,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.92f),
                )
                Spacer(Modifier.height(18.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HeroTag("Wi-Fi Direct")
                    HeroTag("USB · MTP")
                }
            }
        }
        Spacer(Modifier.height(16.dp))

        // --------------------------------------------------- Actions
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ActionCard(
                title = t.sendData,
                subtitle = t.sendDataSubtitle,
                icon = Icons.Rounded.Upload,
                primary = true,
                onClick = { vm.startSend() },
            )
            ActionCard(
                title = t.receiveData,
                subtitle = t.receiveDataSubtitle,
                icon = Icons.Rounded.Download,
                primary = false,
                onClick = { vm.startReceive() },
            )
            ActionCard(
                title = t.usbCable,
                subtitle = t.usbCableSubtitle,
                icon = Icons.Rounded.Cable,
                primary = false,
                onClick = { vm.openUsbMode() },
            )
        }

        // --------------------------------------------------- Permissions
        if (vm.missingPermissions.isNotEmpty()) {
            Spacer(Modifier.height(20.dp))
            Banner(
                icon = Icons.Rounded.Info,
                message = t.permissionsBanner(vm.missingPermissions.size),
                container = MaterialTheme.colorScheme.surfaceContainer,
                contentColor = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.clickable(onClick = onRequestPermissions),
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = t.allowAccess,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .align(Alignment.End)
                    .clickable(onClick = onRequestPermissions)
                    .padding(8.dp),
            )
        }

        // --------------------------------------------------- Received log
        Spacer(Modifier.height(24.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = { vm.openReceived() })
                .padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                SectionLabel(t.receivedLog)
                Spacer(Modifier.height(6.dp))
                if (smsCount + callsCount == 0) {
                    MonoText(
                        text = t.noItems,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = t.receivedLogEmpty,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        MonoText(
                            text = t.smsCountText(smsCount),
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.width(12.dp))
                        MonoText(
                            text = t.callsCountText(callsCount),
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = t.receivedLogSaved,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Text(
                text = t.open,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.width(4.dp))
            Icon(
                Icons.Rounded.ArrowForward,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
        }
        Spacer(Modifier.height(8.dp))
        Hairline()
        Spacer(Modifier.height(20.dp))

        // --------------------------------------------------- Language
        SectionLabel(t.languageLabel)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LanguagePill(
                text = "EN",
                selected = vm.language == Language.ENGLISH,
                onClick = { vm.changeLanguage(Language.ENGLISH) },
            )
            LanguagePill(
                text = "IT",
                selected = vm.language == Language.ITALIAN,
                onClick = { vm.changeLanguage(Language.ITALIAN) },
            )
        }
        Spacer(Modifier.height(32.dp))
    }
}

@Composable
private fun HeroTag(text: String) {
    Surface(
        shape = RoundedCornerShape(50),
        color = Color.White.copy(alpha = 0.14f),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
        )
    }
}

@Composable
private fun LanguagePill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) Accent else MaterialTheme.colorScheme.surfaceContainer,
    ) {
        MonoText(
            text = text,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
        )
    }
}

@Composable
private fun ActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    primary: Boolean,
    onClick: () -> Unit,
) {
    val container = if (primary) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
    val contentColor = if (primary) Color.White else MaterialTheme.colorScheme.onSurface
    val subColor = if (primary) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
    val iconContainer = if (primary) Color.White.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainer

    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = container,
        border = if (primary) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TonalIcon(
                icon = icon,
                contentDescription = null,
                container = iconContainer,
                tint = contentColor,
                size = 46.dp,
                iconSize = 23.dp,
                shape = RoundedCornerShape(14.dp),
            )
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = contentColor,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = subColor,
                )
            }
            Icon(
                Icons.Rounded.ArrowForward,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = contentColor.copy(alpha = 0.7f),
            )
        }
    }
}
