package com.calmread.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.calmread.app.domain.model.FeedSource
import com.calmread.app.domain.model.Folder
import com.calmread.app.ui.components.CalmDivider
import com.calmread.app.ui.components.LocalCalmHaptics
import com.calmread.app.ui.components.TagPill
import com.calmread.app.ui.components.calmCardBorder
import com.calmread.app.ui.components.formatRelativeTime
import com.calmread.app.ui.theme.LocalCalmReadExtras
import com.calmread.app.ui.theme.calmSwitchColors

/**
 * Dedicated Settings sub-page allowing users to turn individual RSS feeds ON or OFF
 * (keeping them subscribed cleanly without deleting them), toggle entire folders,
 * inspect sync health, and add custom RSS or website URLs with auto-discovery.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManageFeedsScreen(
    folders: List<Folder>,
    feeds: List<FeedSource>,
    isRefreshing: Boolean,
    onBack: () -> Unit,
    onToggleFeed: (FeedSource, Boolean) -> Unit,
    onToggleFolder: (String, String, Boolean) -> Unit,
    onAddFeed: (String, String, String?, (Boolean) -> Unit) -> Unit,
    onDeleteFeed: (String) -> Unit,
    onRefreshAll: () -> Unit
) {
    val haptics = LocalCalmHaptics.current
    val extras = LocalCalmReadExtras.current
    var showAddDialog by remember { mutableStateOf(false) }

    val activeCount = feeds.count { it.isEnabled }
    val grouped = remember(folders, feeds) {
        folders.mapNotNull { folder ->
            val list = feeds.filter { it.folderId == folder.id }
            if (list.isEmpty()) null else folder to list
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                navigationIcon = {
                    IconButton(onClick = { haptics?.tick(); onBack() }) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                },
                title = {
                    Column {
                        Text("Manage RSS Feeds", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "$activeCount of ${feeds.size} active · Free & non-paywalled",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { haptics?.tick(); onRefreshAll() }, enabled = !isRefreshing) {
                        Icon(Icons.Outlined.Refresh, contentDescription = "Sync enabled feeds")
                    }
                    IconButton(onClick = { haptics?.tap(); showAddDialog = true }) {
                        Icon(Icons.Outlined.Add, contentDescription = "Add RSS feed")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (isRefreshing) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                item(key = "intro") {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (extras.isEInk) 1f else 0.65f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Toggle any source off to pause syncing and hide it from Today. Saved articles and highlights stay safe forever.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp)
                        )
                    }
                }

                grouped.forEach { (folder, folderFeeds) ->
                    val allEnabled = folderFeeds.all { it.isEnabled }
                    val enabledInFolder = folderFeeds.count { it.isEnabled }

                    item(key = "folder_hdr_${folder.id}") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${folder.iconEmoji}  ${folder.name.uppercase()}  ·  $enabledInFolder/${folderFeeds.size}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            TextButton(
                                onClick = {
                                    haptics?.tick()
                                    onToggleFolder(folder.id, folder.name, !allEnabled)
                                }
                            ) {
                                Text(if (allEnabled) "Pause all" else "Enable all")
                            }
                        }
                    }

                    item(key = "folder_card_${folder.id}") {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = calmCardBorder()
                        ) {
                            Column {
                                folderFeeds.forEachIndexed { idx, feed ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    when {
                                                        extras.isEInk -> if (feed.isEnabled) Color.Black else Color.LightGray
                                                        feed.lastError != null -> Color(0xFFB33A3A)
                                                        feed.isEnabled -> Color(feed.badgeColorHex)
                                                        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                                    }
                                                )
                                        )

                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = feed.title,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = if (feed.isEnabled) MaterialTheme.colorScheme.onSurface
                                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                                if (feed.isResearchSource) {
                                                    TagPill("PAPER")
                                                }
                                            }
                                            if (feed.description.isNotBlank()) {
                                                Text(
                                                    text = feed.description,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            val statusText = when {
                                                !feed.isEnabled -> "Paused"
                                                feed.lastError != null -> "Sync issue: ${feed.lastError}"
                                                feed.lastSyncedAt > 0L -> "Synced ${formatRelativeTime(feed.lastSyncedAt)} · ${feed.articleCount} items"
                                                else -> "Ready to sync"
                                            }
                                            Text(
                                                text = statusText,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (feed.lastError != null && feed.isEnabled && !extras.isEInk) {
                                                    Color(0xFFB33A3A)
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        if (feed.description == "Custom RSS subscription") {
                                            IconButton(
                                                onClick = { haptics?.reject(); onDeleteFeed(feed.id) },
                                                modifier = Modifier.size(30.dp)
                                            ) {
                                                Icon(
                                                    Icons.Outlined.DeleteOutline,
                                                    contentDescription = "Delete feed",
                                                    modifier = Modifier.size(18.dp),
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }

                                        Switch(
                                            checked = feed.isEnabled,
                                            onCheckedChange = { enabled ->
                                                if (enabled) haptics?.confirm() else haptics?.tick()
                                                onToggleFeed(feed, enabled)
                                            },
                                            colors = calmSwitchColors()
                                        )
                                    }
                                    if (idx < folderFeeds.lastIndex) {
                                        CalmDivider(modifier = Modifier.padding(start = 36.dp))
                                    }
                                }
                            }
                        }
                    }
                }
                item(key = "bottom_pad") {
                    Spacer(Modifier.size(18.dp))
                }
            }
        }
    }

    if (showAddDialog) {
        var url by remember { mutableStateOf("") }
        var title by remember { mutableStateOf("") }
        var folderId by remember { mutableStateOf(folders.firstOrNull()?.id ?: "tech") }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Add RSS or Website URL") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Paste an RSS/Atom link or any site URL — CalmRead auto-discovers the feed.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = url,
                        onValueChange = { url = it },
                        label = { Text("Feed or site URL") },
                        placeholder = { Text("https://example.org/feed.xml") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Custom name (optional)") },
                        singleLine = true
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        folders.forEach { f ->
                            FilterChip(
                                selected = folderId == f.id,
                                onClick = { haptics?.tick(); folderId = f.id },
                                label = { Text("${f.iconEmoji} ${f.name}") }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        haptics?.confirm()
                        onAddFeed(url, folderId, title.takeIf { it.isNotBlank() }) { ok ->
                            if (ok) showAddDialog = false
                        }
                    },
                    enabled = url.isNotBlank()
                ) {
                    Text("Subscribe")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Cancel") }
            }
        )
    }
}
