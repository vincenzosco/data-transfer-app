package com.vincenzo.copiadati.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vincenzo.copiadati.data.CategoryStat
import com.vincenzo.copiadati.data.TransferCategory
import com.vincenzo.copiadati.ui.AppViewModel
import com.vincenzo.copiadati.ui.CategoryCard
import com.vincenzo.copiadati.ui.EmptyState
import com.vincenzo.copiadati.ui.LocalStrings
import com.vincenzo.copiadati.ui.MonoText
import com.vincenzo.copiadati.ui.PrimaryButton
import com.vincenzo.copiadati.ui.ScreenHeader
import com.vincenzo.copiadati.ui.SectionLabel
import com.vincenzo.copiadati.ui.SkeletonBox
import com.vincenzo.copiadati.ui.UsbDirection
import com.vincenzo.copiadati.ui.formatBytes
import com.vincenzo.copiadati.ui.formatCount

import com.vincenzo.copiadati.transfer.UsbLinkState

/** Choose the categories to copy over USB (files only: photos, videos, music, documents). */
@Composable
fun UsbSelectScreen(vm: AppViewModel, modifier: Modifier = Modifier) {
    val t = LocalStrings.current
    BackHandler { vm.goHome() }

    Column(modifier.fillMaxSize()) {
        val targetName = (vm.usbState as? UsbLinkState.Ready)?.deviceName
        val sectionTitle = when (vm.usbDirection) {
            UsbDirection.PULL -> t.pullWhat
            else -> t.pushWhat
        }
        ScreenHeader(
            title = t.usbShortTitle,
            onBack = vm::goHome,
            subtitle = targetName,
        )

        Spacer(Modifier.height(12.dp))
        vm.selectError?.let { error ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.Top,
            ) {
                MonoText(text = "!", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = error,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        val visibleCategories = listOf(
            TransferCategory.IMAGE,
            TransferCategory.VIDEO,
            TransferCategory.AUDIO,
            TransferCategory.DOCUMENTS,
        )

        if (vm.usbStatsLoading) {
            LazyColumn(modifier = Modifier.weight(1f).padding(horizontal = 16.dp)) {
                item {
                    Spacer(Modifier.height(8.dp))
                    SectionLabel(sectionTitle)
                    Spacer(Modifier.height(12.dp))
                }
                items(visibleCategories.size) {
                    SkeletonBox(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(74.dp)
                            .padding(bottom = 10.dp),
                        shape = RoundedCornerShape(18.dp),
                    )
                }
            }
        } else if (vm.stats.isEmpty() && vm.selectError == null) {
            // Enumeration finished with nothing to copy: say so instead of
            // showing loading placeholders forever.
            Column(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                EmptyState(
                    icon = Icons.Rounded.PhotoLibrary,
                    title = t.noElements,
                    hint = t.noElementsHint,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f).padding(horizontal = 16.dp),
                verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp),
            ) {
                item {
                    Spacer(Modifier.height(8.dp))
                    SectionLabel(sectionTitle)
                    Spacer(Modifier.height(4.dp))
                }
                items(visibleCategories) { category ->
                    CategoryCard(
                        category = category,
                        stat = vm.stats[category] ?: CategoryStat(0),
                        selected = category in vm.selected,
                        onToggle = { enabled -> vm.toggleCategory(category, enabled) },
                    )
                }
                item {
                    Text(
                        text = t.usbSelectNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp, bottom = 8.dp),
                    )
                }
            }
        }

        val selectedStats = vm.selected.mapNotNull { vm.stats[it] }
        val totalItems = selectedStats.sumOf { it.count }
        val totalBytes = selectedStats.sumOf { it.sizeBytes }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    MonoText(
                        text = if (totalItems > 0) {
                            "${t.itemsCount(totalItems)} · ${formatBytes(totalBytes)}"
                        } else {
                            t.nothingSelected
                        },
                        color = if (totalItems > 0) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = t.copyDirect,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                PrimaryButton(
                    text = t.copy,
                    onClick = vm::startUsbTransfer,
                    enabled = totalItems > 0,
                )
            }
        }
    }
}
