package com.calmread.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material.icons.outlined.ViewQuilt
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.calmread.app.domain.model.Article
import com.calmread.app.domain.model.FeedItem
import com.calmread.app.domain.model.FeedLayout
import com.calmread.app.domain.model.Folder
import com.calmread.app.domain.model.SortRule
import com.calmread.app.domain.model.UserPreferences
import com.calmread.app.ui.components.ArticleCardView
import com.calmread.app.ui.components.ArticleListRow
import com.calmread.app.ui.components.ArticleMagazineLeadCard
import com.calmread.app.ui.components.CalmDivider
import com.calmread.app.ui.components.StoryClusterCard
import com.calmread.app.ui.components.SwipeableArticleContainer
import com.calmread.app.ui.theme.LocalCalmReadExtras
import com.calmread.app.ui.viewmodel.FeedFilterState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    title: String,
    subtitle: String,
    items: List<FeedItem>,
    folders: List<Folder>,
    tags: List<String>,
    filter: FeedFilterState,
    prefs: UserPreferences,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onOpenArticle: (Article) -> Unit,
    onOpenStory: (String) -> Unit,
    onQuickTake: (Article) -> Unit,
    onToggleSave: (Article) -> Unit,
    onSelectFolder: (String?) -> Unit,
    onSelectTag: (String?) -> Unit,
    onToggleUnread: () -> Unit,
    onSearchChange: (String) -> Unit,
    onLayoutChange: (FeedLayout) -> Unit,
    onSortChange: (SortRule) -> Unit,
    modifier: Modifier = Modifier
) {
    val extras = LocalCalmReadExtras.current
    var showSearch by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showLayoutMenu by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        // Calm Editorial Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 10.dp, top = 14.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { showSearch = !showSearch }) {
                    Icon(
                        imageVector = if (showSearch) Icons.Outlined.Close else Icons.Outlined.Search,
                        contentDescription = "Search"
                    )
                }

                Box {
                    IconButton(onClick = { showLayoutMenu = true }) {
                        Icon(
                            imageVector = when (prefs.feedLayout) {
                                FeedLayout.CARD -> Icons.Outlined.ViewAgenda
                                FeedLayout.MAGAZINE -> Icons.Outlined.ViewQuilt
                                FeedLayout.LIST -> Icons.AutoMirrored.Outlined.FormatListBulleted
                            },
                            contentDescription = "Layout"
                        )
                    }
                    DropdownMenu(expanded = showLayoutMenu, onDismissRequest = { showLayoutMenu = false }) {
                        FeedLayout.entries.forEach { layout ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = if (prefs.feedLayout == layout) "✓  ${layout.label} view"
                                        else layout.label
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = when (layout) {
                                            FeedLayout.CARD -> Icons.Outlined.ViewAgenda
                                            FeedLayout.MAGAZINE -> Icons.Outlined.GridView
                                            FeedLayout.LIST -> Icons.AutoMirrored.Outlined.FormatListBulleted
                                        },
                                        contentDescription = null
                                    )
                                },
                                onClick = {
                                    onLayoutChange(layout)
                                    showLayoutMenu = false
                                }
                            )
                        }
                    }
                }

                Box {
                    IconButton(onClick = { showSortMenu = true }) {
                        Icon(Icons.Outlined.SwapVert, contentDescription = "Sort")
                    }
                    DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                        SortRule.entries.forEach { rule ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (prefs.sortRule == rule) "✓  ${rule.label}" else rule.label
                                    )
                                },
                                onClick = {
                                    onSortChange(rule)
                                    showSortMenu = false
                                }
                            )
                        }
                    }
                }
            }
        }

        AnimatedVisibility(visible = showSearch) {
            OutlinedTextField(
                value = filter.query,
                onValueChange = onSearchChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 6.dp),
                placeholder = { Text("Filter headlines, sources, or topics…") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                trailingIcon = {
                    if (filter.query.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                        }
                    }
                }
            )
        }

        if (isRefreshing) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        // Folder & Filter chip rail
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = filter.folderId == null && !filter.unreadOnly && filter.tag == null,
                onClick = {
                    onSelectFolder(null)
                    if (filter.unreadOnly) onToggleUnread()
                    if (filter.tag != null) onSelectTag(null)
                },
                label = { Text("All") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.primary
                )
            )
            FilterChip(
                selected = filter.unreadOnly,
                onClick = onToggleUnread,
                label = { Text("Unread") }
            )
            folders.forEach { folder ->
                FilterChip(
                    selected = filter.folderId == folder.id,
                    onClick = {
                        onSelectFolder(if (filter.folderId == folder.id) null else folder.id)
                    },
                    label = { Text("${folder.iconEmoji} ${folder.name}") }
                )
            }
            tags.take(5).forEach { tag ->
                FilterChip(
                    selected = filter.tag == tag,
                    onClick = { onSelectTag(tag) },
                    label = { Text("#$tag") }
                )
            }
        }

        CalmDivider(modifier = Modifier.padding(top = 4.dp))

        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize()
        ) {
            if (items.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "A quiet desk.",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "No articles match your current filter. Pull to refresh feeds or clear filters.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.clickable { onRefresh() }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text("Refresh feeds", style = MaterialTheme.typography.titleSmall)
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 12.dp,
                        bottom = 100.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(
                        if (prefs.feedLayout == FeedLayout.LIST) 0.dp else 14.dp
                    )
                ) {
                    if (prefs.showQuickTakeHints && prefs.feedLayout != FeedLayout.LIST) {
                        item(key = "swipe_hint") {
                            Text(
                                text = "Swipe left on any article for a Quick Take · Swipe right to save",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }
                    }

                    itemsIndexed(
                        items = items,
                        key = { _, item -> item.stableKey }
                    ) { index, item ->
                        when (item) {
                            is FeedItem.StoryCard -> {
                                StoryClusterCard(
                                    cluster = item.cluster,
                                    onOpenTimeline = { onOpenStory(item.cluster.id) },
                                    onOpenLatestArticle = { onOpenArticle(it) },
                                    compact = prefs.feedLayout == FeedLayout.LIST
                                )
                                if (prefs.feedLayout == FeedLayout.LIST) {
                                    Spacer(Modifier.height(6.dp))
                                    CalmDivider()
                                }
                            }

                            is FeedItem.SingleArticle -> {
                                val article = item.article
                                SwipeableArticleContainer(
                                    isSaved = article.isSaved,
                                    onSwipeQuickTake = { onQuickTake(article) },
                                    onSwipeToggleSave = { onToggleSave(article) }
                                ) {
                                    when (prefs.feedLayout) {
                                        FeedLayout.CARD -> ArticleCardView(
                                            article = article,
                                            onClick = { onOpenArticle(article) },
                                            onQuickTake = { onQuickTake(article) },
                                            onToggleSave = { onToggleSave(article) }
                                        )

                                        FeedLayout.MAGAZINE -> if (index <= 1) {
                                            ArticleMagazineLeadCard(
                                                article = article,
                                                onClick = { onOpenArticle(article) },
                                                onQuickTake = { onQuickTake(article) },
                                                onToggleSave = { onToggleSave(article) }
                                            )
                                        } else {
                                            ArticleCardView(
                                                article = article,
                                                onClick = { onOpenArticle(article) },
                                                onQuickTake = { onQuickTake(article) },
                                                onToggleSave = { onToggleSave(article) }
                                            )
                                        }

                                        FeedLayout.LIST -> Column {
                                            ArticleListRow(
                                                article = article,
                                                onClick = { onOpenArticle(article) },
                                                onToggleSave = { onToggleSave(article) }
                                            )
                                            if (!extras.isEInk) CalmDivider() else CalmDivider()
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item(key = "end_cap") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "You're all caught up.",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Finite edition · No infinite scroll",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
