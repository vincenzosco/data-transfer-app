package com.vincenzo.copiadati.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.vincenzo.copiadati.ui.PulseDot
import com.vincenzo.copiadati.ui.SectionLabel
import com.vincenzo.copiadati.ui.StatusPill
import com.vincenzo.copiadati.ui.TonalIcon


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
        Spacer(Modifier.height(14.dp))

        // --------------------------------------------------- Top label
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SectionLabel(t.homeTag)
            Spacer(Modifier.weight(1f))
            StatusPill(text = t.ready, color = MaterialTheme.colorScheme.tertiary)
        }
        Spacer(Modifier.height(12.dp))

        // --------------------------------------------------- Direct-link hero
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                MonoText(
                    text = t.appName.uppercase(),
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = t.transfersBetween,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = t.heroDescription,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(20.dp))
                LinkDiagram()
                Spacer(Modifier.height(20.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HeroTag("Wi-Fi Direct")
                    HeroTag("USB · MTP")
                }
            }
        }
        Spacer(Modifier.height(16.dp))

        // --------------------------------------------------- Modes
        Column {
            ModeRow(
                title = t.sendData,
                subtitle = t.sendDataSubtitle,
                icon = Icons.Rounded.Upload,
                highlighted = true,
                onClick = { vm.startSend() },
            )
            Hairline()
            ModeRow(
                title = t.receiveData,
                subtitle = t.receiveDataSubtitle,
                icon = Icons.Rounded.Download,
                highlighted = false,
                onClick = { vm.startReceive() },
            )
            Hairline()
            ModeRow(
                title = t.usbCable,
                subtitle = t.usbCableSubtitle,
                icon = Icons.Rounded.Cable,
                highlighted = false,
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

/** Two phones joined by a tether with a signal dot: the direct link, drawn in code. */
@Composable
private fun LinkDiagram() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            PhoneGlyph()
        }
        Box(
            modifier = Modifier.weight(1.6f),
            contentAlignment = Alignment.Center,
        ) {
            Hairline()
            PulseDot(MaterialTheme.colorScheme.primary, modifier = Modifier.size(10.dp))
        }
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
            PhoneGlyph()
        }
    }
}

/** Minimal phone glyph: an outline with a teal screen bar. */
@Composable
private fun PhoneGlyph() {
    Box(
        modifier = Modifier
            .width(28.dp)
            .height(48.dp)
            .border(1.5.dp, MaterialTheme.colorScheme.onSurface, RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .fillMaxWidth(0.6f)
                .height(26.dp)
                .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(4.dp)),
        )
    }
}

@Composable
private fun HeroTag(text: String) {
    Surface(
        shape = RoundedCornerShape(50),
        color = Color.Transparent,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
        )
    }
}

/** One transfer mode as a quiet list row. */
@Composable
private fun ModeRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    highlighted: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TonalIcon(
            icon = icon,
            contentDescription = null,
            container = if (highlighted) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
            } else {
                MaterialTheme.colorScheme.surfaceContainer
            },
            tint = if (highlighted) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            size = 44.dp,
            iconSize = 21.dp,
            shape = RoundedCornerShape(12.dp),
        )
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(8.dp))
        Icon(
            Icons.Rounded.ArrowForward,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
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
        color = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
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
            // Vertical padding brings the pill to a 48dp touch target.
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 15.dp),
        )
    }
}
