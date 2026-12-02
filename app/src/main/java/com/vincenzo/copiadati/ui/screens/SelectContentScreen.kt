package com.vincenzo.copiadati.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vincenzo.copiadati.data.CategoryStat
import com.vincenzo.copiadati.data.MediaItem
import com.vincenzo.copiadati.data.TransferCategory
import com.vincenzo.copiadati.ui.AppViewModel
import com.vincenzo.copiadati.ui.BrowseScope
import com.vincenzo.copiadati.ui.CategoryCard
import com.vincenzo.copiadati.ui.LocalStrings
import com.vincenzo.copiadati.ui.EmptyState
import com.vincenzo.copiadati.ui.Hairline
import com.vincenzo.copiadati.ui.MonoText
import com.vincenzo.copiadati.ui.PrimaryButton
import com.vincenzo.copiadati.ui.ScreenHeader
import com.vincenzo.copiadati.ui.SectionLabel
import com.vincenzo.copiadati.ui.SkeletonBox
import com.vincenzo.copiadati.ui.ThumbnailLoader
import com.vincenzo.copiadati.ui.TonalIcon
import com.vincenzo.copiadati.ui.SortOrder
import com.vincenzo.copiadati.ui.categoryInfo
import com.vincenzo.copiadati.ui.formatBytes
import com.vincenzo.copiadati.ui.formatCount
import com.vincenzo.copiadati.ui.formatDate
import com.vincenzo.copiadati.ui.scopeIcon
import com.vincenzo.copiadati.ui.sortLabel

import kotlinx.coroutines.launch

@Composable
fun SelectContentScreen(
    vm: AppViewModel,
    onRequestAllFilesAccess: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val t = LocalStrings.current
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val thumbnails = remember { ThumbnailLoader(context) }

    BackHandler {
        if (drawerState.isOpen) {
            scope.launch { drawerState.close() }
        } else {
            vm.goHome()
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        modifier = modifier,
        drawerContent = {
            ModalDrawerSheet {
                DrawerContent(
                    vm = vm,
                    onSelect = { target ->
                        scope.launch { drawerState.close() }
                        vm.selectScope(target)
                    },
                )
            }
        },
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScreenHeader(
                title = t.send,
                onBack = vm::goHome,
                subtitle = vm.peerName,
                trailing = {
                    IconButton(
                        onClick = { scope.launch { drawerState.open() } },
                        modifier = Modifier
                            .size(40.dp)
                            .background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(50)),
                    ) {
                        Icon(
                            Icons.Rounded.Menu,
                            contentDescription = t.exploreContent,
                            modifier = Modifier.size(20.dp),
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                },
            )

            vm.selectError?.let { error ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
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

            when (val current = vm.currentScope) {
                BrowseScope.Data -> DataScope(vm, Modifier.weight(1f))
                else -> MediaScope(vm, current, onRequestAllFilesAccess, thumbnails, Modifier.weight(1f))
            }

            SummaryBar(vm)
        }
    }
}

// ------------------------------------------------------------ Drawer


@Composable
private fun DrawerContent(
    vm: AppViewModel,
    onSelect: (BrowseScope) -> Unit,
) {
    val t = LocalStrings.current
    val sdVolumes = vm.volumes.filter { it != android.provider.MediaStore.VOLUME_EXTERNAL_PRIMARY }
    val internalAlbums = vm.albums.filter { !it.isSd }
    val sdAlbums = vm.albums.filter { it.isSd }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        Row(
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TonalIcon(
                icon = Icons.Rounded.PhotoLibrary,
                contentDescription = null,
                container = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                tint = MaterialTheme.colorScheme.primary,
                size = 44.dp,
                iconSize = 22.dp,
                shape = RoundedCornerShape(14.dp),
            )
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = t.appName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(2.dp))
                MonoText(text = vm.peerName ?: "", fontSize = 11.sp)
            }
        }
        Hairline()

        DrawerSection(t.sectionPhotosVideos)
        DrawerEntry(
            scope = BrowseScope.AllMedia,
            label = t.all,
            vm = vm,
            onSelect = onSelect,
        )
        DrawerEntry(
            scope = BrowseScope.Internal,
            label = t.internalStorage,
            vm = vm,
            onSelect = onSelect,
        )
        sdVolumes.forEach { volume ->
            DrawerEntry(
                scope = BrowseScope.Sd(volume),
                label = t.sdCard,
                vm = vm,
                onSelect = onSelect,
            )
        }

        if (internalAlbums.isNotEmpty() || sdAlbums.isNotEmpty()) {
            DrawerSection(t.collections)
            internalAlbums.forEach { album ->
                DrawerEntry(
                    scope = BrowseScope.Album(album.volume, album.bucketId, album.name),
                    label = album.name,
                    vm = vm,
                    onSelect = onSelect,
                )
            }
            if (sdAlbums.isNotEmpty() && internalAlbums.isNotEmpty()) {
                SectionLabel(
                    text = t.onSdCard,
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 2.dp),
                )
            }
            sdAlbums.forEach { album ->
                DrawerEntry(
                    scope = BrowseScope.Album(album.volume, album.bucketId, album.name),
                    label = album.name,
                    vm = vm,
                    onSelect = onSelect,
                )
            }
        }

        DrawerSection(t.otherContent)
        DrawerEntry(scope = BrowseScope.Music, label = t.music, vm = vm, onSelect = onSelect)
        DrawerEntry(scope = BrowseScope.Documents, label = t.documents, vm = vm, onSelect = onSelect)

        DrawerSection(t.data)
        DrawerEntry(scope = BrowseScope.Data, label = t.dataEntry, vm = vm, onSelect = onSelect)
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun DrawerSection(text: String) {
    SectionLabel(
        text = text,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 2.dp),
    )
}

@Composable
private fun DrawerEntry(
    scope: BrowseScope,
    label: String,
    vm: AppViewModel,
    onSelect: (BrowseScope) -> Unit,
) {
    val selected = vm.currentScope == scope
    val stat = vm.drawerStats[scope]

    Surface(
        onClick = { onSelect(scope) },
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        } else {
            Color.Transparent
        },
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = scopeIcon(scope),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (stat != null && stat.count > 0) {
                    MonoText(
                        text = "${formatCount(stat.count)} · ${formatBytes(stat.sizeBytes)}",
                        fontSize = 11.sp,
                        color = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(width = 3.dp, height = 22.dp)
                        .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(2.dp)),
                )
            }
        }
    }
}

// ------------------------------------------------------------- Content

@Composable
private fun MediaScope(
    vm: AppViewModel,
    scope: BrowseScope,
    onRequestAllFilesAccess: () -> Unit,
    thumbnails: ThumbnailLoader,
    modifier: Modifier = Modifier,
) {
    val t = LocalStrings.current
    Column(modifier.fillMaxSize()) {
        val title = when (scope) {
            BrowseScope.AllMedia -> t.scopeAll
            BrowseScope.Internal -> t.internalStorage
            is BrowseScope.Sd -> t.sdCard
            is BrowseScope.Album -> scope.name
            BrowseScope.Music -> t.music
            BrowseScope.Documents -> t.documents
            BrowseScope.Data -> ""
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                SectionLabel(title)
                if (vm.scopeItems.isNotEmpty() && !vm.scopeLoading) {
                    Spacer(Modifier.height(2.dp))
                    val total = vm.scopeItems.sumOf { it.sizeBytes }
                    MonoText(
                        text = "${t.itemsCount(vm.scopeItems.size.toLong())} · ${formatBytes(total)}",
                        fontSize = 11.sp,
                    )
                }
            }
            if (vm.scopeItems.isNotEmpty() && !vm.scopeLoading) {
                var sortMenuOpen by remember { mutableStateOf(false) }
                Box {
                    IconButton(
                        onClick = { sortMenuOpen = true },
                        modifier = Modifier
                            .size(34.dp)
                            .background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(50)),
                    ) {
                        Icon(
                            Icons.Rounded.Sort,
                            contentDescription = t.sort,
                            modifier = Modifier.size(17.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    DropdownMenu(
                        expanded = sortMenuOpen,
                        onDismissRequest = { sortMenuOpen = false },
                    ) {
                        SortOrder.entries.forEach { order ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = t.sortLabel(order),
                                        color = if (order == vm.sortOrder) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                    )
                                },
                                onClick = {
                                    sortMenuOpen = false
                                    vm.changeSortOrder(order)
                                },
                                trailingIcon = if (order == vm.sortOrder) {
                                    {
                                        Icon(
                                            Icons.Rounded.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                } else {
                                    null
                                },
                            )
                        }
                    }
                }
                val allSelected = vm.scopeItems.all { it.uri.toString() in vm.selectedUris }
                TextButton(onClick = vm::toggleAllInScope) {
                    Text(
                        text = if (allSelected) t.deselectAll else t.selectAll,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }

        when {
            scope == BrowseScope.Documents && !vm.allFilesAccess -> {
                EmptyState(
                    icon = Icons.Rounded.Description,
                    title = t.filesAccessRequired,
                    hint = t.filesAccessHint,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 32.dp)
                        .padding(top = 40.dp),
                    action = {
                        PrimaryButton(text = t.grantFilesAccess, onClick = onRequestAllFilesAccess)
                    },
                )
            }

            vm.scopeLoading -> {
                LazyColumn(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp),
                ) {
                    items(8) {
                        SkeletonBox(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(64.dp),
                            shape = RoundedCornerShape(16.dp),
                        )
                    }
                }
            }

            vm.scopeItems.isEmpty() -> {
                EmptyState(
                    icon = Icons.Rounded.PhotoLibrary,
                    title = t.noElements,
                    hint = t.noElementsHint,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 32.dp)
                        .padding(top = 40.dp),
                )
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
                ) {
                    items(vm.scopeItems, key = { it.uri.toString() }) { item ->
                        MediaItemRow(
                            item = item,
                            checked = item.uri.toString() in vm.selectedUris,
                            onToggle = { vm.toggleMediaItem(item) },
                            thumbnails = thumbnails,
                        )
                    }
                    item { Spacer(Modifier.height(8.dp)) }
                }
            }
        }
    }
}

@Composable
private fun MediaItemRow(
    item: MediaItem,
    checked: Boolean,
    onToggle: () -> Unit,
    thumbnails: ThumbnailLoader,
) {
    val info = categoryInfo(item.category)
    Surface(
        onClick = onToggle,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = if (checked) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            1.dp,
            if (checked) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            },
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (item.category == TransferCategory.IMAGE || item.category == TransferCategory.VIDEO) {
                MediaThumb(item = item, loader = thumbnails, checked = checked)
            } else {
                TonalIcon(
                    icon = info.icon,
                    contentDescription = null,
                    container = if (checked) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainer
                },
                    tint = if (checked) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                    size = 44.dp,
                    iconSize = 20.dp,
                    shape = RoundedCornerShape(12.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = item.displayName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                MonoText(
                    text = "${formatBytes(item.sizeBytes)} · ${formatDate(item.dateAdded)}",
                    fontSize = 11.sp,
                    color = if (checked) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
            Spacer(Modifier.width(12.dp))
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .background(
                        if (checked) MaterialTheme.colorScheme.primary else Color.Transparent,
                        RoundedCornerShape(7.dp),
                    )
                    .border(
                        1.5.dp,
                        if (checked) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        },
                        RoundedCornerShape(7.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (checked) {
                    Icon(
                        Icons.Rounded.Check,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onPrimary,
                    )
                }
            }
        }
    }
}

@Composable
private fun DataScope(vm: AppViewModel, modifier: Modifier = Modifier) {
    val t = LocalStrings.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp),
    ) {
        Spacer(Modifier.height(8.dp))
        SectionLabel(t.dataSection)
        Spacer(Modifier.height(4.dp))
        listOf(
            TransferCategory.CONTACTS,
            TransferCategory.SMS,
            TransferCategory.CALLS,
        ).forEach { category ->
            CategoryCard(
                category = category,
                stat = vm.dataStats[category] ?: CategoryStat(0),
                selected = category in vm.selected,
                onToggle = { enabled -> vm.toggleCategory(category, enabled) },
            )
        }
        Text(
            text = t.dataNote,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp),
        )
        Spacer(Modifier.height(8.dp))
    }
}

/** Thumbnail of the photo/video with placeholder while loading and icon fallback. */
@Composable
private fun MediaThumb(
    item: MediaItem,
    loader: ThumbnailLoader,
    checked: Boolean,
) {
    val info = categoryInfo(item.category)
    val bitmap by produceState<Bitmap?>(
        initialValue = null,
        key1 = item.uri,
    ) {
        value = loader.load(item.uri)
    }
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (checked) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainer
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        val bmp = bitmap
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = item.displayName,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        } else {
            Icon(
                info.icon,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = if (checked) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
    }
}

// ------------------------------------------------------------ Summary

/** Destination folders on the receiver, per file category. */
private val DESTINATION_FOLDERS = listOf(
    TransferCategory.IMAGE to "Pictures/CopiaDati",
    TransferCategory.VIDEO to "Movies/CopiaDati",
    TransferCategory.AUDIO to "Music/CopiaDati",
    TransferCategory.DOCUMENTS to "Documents/CopiaDati",
)

@Composable
private fun SummaryBar(vm: AppViewModel) {
    val t = LocalStrings.current
    val mediaBytes = vm.selectedMedia.sumOf { it.sizeBytes }
    // One packet per data category is what actually travels over the wire (see
    // buildItems), so the headline counts each data set as one item and the
    // breakdown keeps the record counts. The number here then matches the Done
    // screen instead of promising records and reporting packets.
    val dataSets = vm.selected.count { (vm.dataStats[it]?.count ?: 0) > 0 }
    val totalItems = vm.selectedMedia.size + dataSets

    // Count of selected files per destination folder.
    val mediaCounts = vm.selectedMedia.groupingBy { it.category }.eachCount()
    val breakdown = buildList {
        DESTINATION_FOLDERS.forEach { (category, folder) ->
            mediaCounts[category]?.let { count -> add("$folder $count") }
        }
        vm.selected.forEach { category ->
            val stat = vm.dataStats[category] ?: return@forEach
            if (stat.count > 0) {
                val label = when (category) {
                    TransferCategory.CONTACTS -> t.logbook
                    TransferCategory.SMS -> t.smsLog
                    TransferCategory.CALLS -> t.callsLog
                    else -> null
                }
                if (label != null) add("$label ${stat.count}")
            }
        }
    }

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
                        buildString {
                            append(t.itemsCount(totalItems.toLong()))
                            if (mediaBytes > 0) append(" · ${formatBytes(mediaBytes)}")
                        }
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
                if (breakdown.isNotEmpty()) {
                    Spacer(Modifier.height(3.dp))
                    MonoText(
                        text = breakdown.joinToString("  ·  "),
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = t.sendDirect,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            PrimaryButton(
                text = t.send,
                onClick = vm::startTransfer,
                enabled = totalItems > 0,
            )
        }
    }
}
