package com.vincenzo.copiadati.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Cable
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vincenzo.copiadati.transfer.UsbLinkState
import com.vincenzo.copiadati.ui.AppViewModel
import com.vincenzo.copiadati.ui.Banner
import com.vincenzo.copiadati.ui.LocalStrings
import com.vincenzo.copiadati.ui.EmptyState
import com.vincenzo.copiadati.ui.MonoText
import com.vincenzo.copiadati.ui.PrimaryButton
import com.vincenzo.copiadati.ui.PulseDot
import com.vincenzo.copiadati.ui.ScreenHeader
import com.vincenzo.copiadati.ui.SecondaryButton
import com.vincenzo.copiadati.ui.SectionLabel
import com.vincenzo.copiadati.ui.TonalIcon
import com.vincenzo.copiadati.ui.UsbDirection


@Composable
fun UsbConnectScreen(vm: AppViewModel, modifier: Modifier = Modifier) {
    val t = LocalStrings.current
    BackHandler { vm.goHome() }

    Column(modifier = modifier.fillMaxSize()) {
        ScreenHeader(
            title = t.usbTitle,
            subtitle = t.mtpSubtitle,
            onBack = { vm.goHome() },
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = t.usbIntro,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(16.dp))

            when (val state = vm.usbState) {
                is UsbLinkState.NoDevice -> {
                    EmptyState(
                        icon = Icons.Rounded.Cable,
                        title = t.noDevice,
                        hint = t.noDeviceHint,
                        modifier = Modifier.fillMaxWidth(),
                        action = {
                            SecondaryButton(
                                text = t.checkAgain,
                                onClick = { vm.refreshUsb() },
                                modifier = Modifier.fillMaxWidth(0.7f),
                            )
                        },
                    )
                }

                is UsbLinkState.PermissionNeeded -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                PulseDot(MaterialTheme.colorScheme.primary, modifier = Modifier.size(8.dp))
                                Spacer(Modifier.width(10.dp))
                                SectionLabel(t.phoneConnected)
                            }
                            Spacer(Modifier.height(6.dp))
                            MonoText(
                                text = state.deviceName,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = t.usbPermissionNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    PrimaryButton(
                        text = t.allowUsbAccess,
                        onClick = { vm.requestUsbPermission() },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                is UsbLinkState.Ready -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                PulseDot(MaterialTheme.colorScheme.primary, modifier = Modifier.size(8.dp))
                                Spacer(Modifier.width(10.dp))
                                SectionLabel(t.phoneConnected)
                            }
                            Spacer(Modifier.height(6.dp))
                            MonoText(
                                text = state.deviceName,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                            )
                            Spacer(Modifier.height(4.dp))
                            MonoText(
                                text = t.mtpActive,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                    SectionLabel(t.copyDirection)
                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        UsbDirectionCard(
                            title = t.pullTitle,
                            subtitle = t.pullSubtitle,
                            icon = Icons.Rounded.Download,
                            primary = true,
                            onClick = { vm.chooseUsbDirection(UsbDirection.PULL) },
                        )
                        UsbDirectionCard(
                            title = t.pushTitle,
                            subtitle = t.pushSubtitle,
                            icon = Icons.Rounded.Upload,
                            primary = false,
                            onClick = { vm.chooseUsbDirection(UsbDirection.PUSH) },
                        )
                    }
                }

                is UsbLinkState.Error -> {
                    Banner(
                        icon = Icons.Rounded.ErrorOutline,
                        message = state.message,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(16.dp))
                    SecondaryButton(
                        text = t.retry,
                        onClick = { vm.refreshUsb() },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            Spacer(Modifier.height(28.dp))
            com.vincenzo.copiadati.ui.Hairline()
            Spacer(Modifier.height(16.dp))
            SectionLabel(t.note)
            Spacer(Modifier.height(6.dp))
            Text(
                text = t.usbNote,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun UsbDirectionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    primary: Boolean,
    onClick: () -> Unit,
) {
    val container = if (primary) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
    val contentColor = if (primary) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    val subColor = if (primary) {
        MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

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
                container = if (primary) {
                    MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainer
                },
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
