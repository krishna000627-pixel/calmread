package com.calmread.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.lazy.rememberLazyListState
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
import com.calmread.app.ui.components.FeedSkeletonList
import com.calmread.app.ui.components.LocalCalmHaptics
import com.calmread.app.ui.components.StoryClusterCard
import com.calmread.app.ui.components.SwipeableArticleContainer
import com.calmread.app.ui.components.formatEditionDate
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
    hasSyncedOnce: Boolean,
    showDateMasthead: Boolean = true,
    showTodayExtraChips: Boolean = true,
    onRefresh: () -> Unit,
    onOpenArticle: (Article) -> Unit,
    onOpenStory: (String) -> Unit,
    onQuickTake: (Article) -> Unit,
    onToggleSave: (Article) -> Unit,
    onSelectFolder: (String?) -> Unit,
    onSelectTag: (String?) -> Unit,
    onToggleUnread: () -> Unit,
    onTogglePapers: () -> Unit,
    onToggleToday: () -> Unit,
    onClearQuickFilters: () -> Unit,
    onSearchChange: (String) -> Unit,
    onLayoutChange: (FeedLayout) -> Unit,
    onSortChange: (SortRule) -> Unit,
    modifier: Modifier = Modifier
) {
    val extras = LocalCalmReadExtras.current
    val haptics = LocalCalmHaptics.current
    var showSearch by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showLayoutMenu by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        // Calm Editorial Masthead
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 10.dp, top = 12.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                if (showDateMasthead) {
                    Text(
                        text = formatEditionDate().uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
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
                IconButton(onClick = { haptics?.tick(); showSearch = !showSearch }) {
                    Icon(
                        imageVector = if (showSearch) Icons.Outlined.Close else Icons.Outlined.Search,
                        contentDescription = "Search",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }

                Box {
                    IconButton(onClick = { haptics?.tick(); showLayoutMenu = true }) {
                        Icon(
                            imageVector = when (prefs.feedLayout) {
                                FeedLayout.CARD -> Icons.Outlined.ViewAgenda
                                FeedLayout.MAGAZINE -> Icons.Outlined.ViewQuilt
                                FeedLayout.LIST -> Icons.AutoMirrored.Outlined.FormatListBulleted
                            },
                            contentDescription = "Layout",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    DropdownMenu(expanded = showLayoutMenu, onDismissRequest = { showLayoutMenu = false }) {
                        FeedLayout.entries.forEach { layout ->
                            DropdownMenuItem(
                                text = {
                                    Text(if (prefs.feedLayout == layout) "✓  ${layout.label} view" else layout.label)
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
                                    haptics?.tick()
                                    onLayoutChange(layout)
                                    showLayoutMenu = false
                                }
                            )
                        }
                    }
                }

                Box {
                    IconButton(onClick = { haptics?.tick(); showSortMenu = true }) {
                        Icon(
                            Icons.Outlined.SwapVert,
                            contentDescription = "Sort",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                        SortRule.entries.forEach { rule ->
                            DropdownMenuItem(
                                text = { Text(if (prefs.sortRule == rule) "✓  ${rule.label}" else rule.label) },
                                onClick = {
                                    haptics?.tick()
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
                placeholder = { Text("Filter business, tech, or research papers…") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                trailingIcon = {
                    if (filter.query.isNotEmpty()) {
                        IconButton(onClick = { haptics?.tick(); onSearchChange("") }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                        }
                    }
                }
            )
        }

        // Minimal focused chip rail (no conflict with Folders tab!)
        // - Today page:   All · Unread · Papers · Last 24h (4 chips)
        // - Stories page: All · Unread (2 chips)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val isAllSelected = filter.folderId == null &&
                !filter.unreadOnly &&
                !filter.papersOnly &&
                !filter.todayOnly &&
                filter.tag == null

            FilterChip(
                selected = isAllSelected,
                onClick = {
                    haptics?.tick()
                    onClearQuickFilters()
                },
                label = { Text("All") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.primary
                )
            )
            FilterChip(
                selected = filter.unreadOnly,
                onClick = { haptics?.tick(); onToggleUnread() },
                label = { Text("Unread") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.primary
                )
            )
            if (showTodayExtraChips) {
                FilterChip(
                    selected = filter.papersOnly,
                    onClick = { haptics?.tick(); onTogglePapers() },
                    label = { Text("Papers") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.primary
                    )
                )
                FilterChip(
                    selected = filter.todayOnly,
                    onClick = { haptics?.tick(); onToggleToday() },
                    label = { Text("Last 24h") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.primary
                    )
                )
            }
            // Only show a dismissible chip if user jumped here from a specific Folder
            filter.folderId?.let { activeId ->
                val folderName = folders.firstOrNull { it.id == activeId }?.name ?: activeId
                FilterChip(
                    selected = true,
                    onClick = { haptics?.tick(); onSelectFolder(null) },
                    label = { Text("✕ $folderName") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                )
            }
        }

        CalmDivider(modifier = Modifier.padding(top = 2.dp))

        PullToRefreshBox(
            isRefreshing = isRefreshing && items.isNotEmpty(),
            onRefresh = {
                haptics?.tick()
                onRefresh()
            },
            modifier = Modifier.fillMaxSize()
        ) {
            when {
                items.isEmpty() && (isRefreshing || !hasSyncedOnce) -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Fetching live Business, Tech & Research feeds…",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        FeedSkeletonList(layout = prefs.feedLayout, count = 4)
                    }
                }

                items.isEmpty() -> {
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
                                text = "No articles match your filter. Pull to refresh live feeds or enable more sources in Settings.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.clickable { haptics?.tap(); onRefresh() }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text("Sync feeds", style = MaterialTheme.typography.titleSmall)
                                }
                            }
                        }
                    }
                }

                else -> {
                    // Single calm cross-fade on layout OR filter chip change (no per-item animateItem churn!)
                    val filterKey = remember(
                        prefs.feedLayout,
                        filter.folderId,
                        filter.unreadOnly,
                        filter.papersOnly,
                        filter.todayOnly,
                        filter.tag
                    ) {
                        "${prefs.feedLayout.name}|${filter.folderId}|${filter.unreadOnly}|${filter.papersOnly}|${filter.todayOnly}|${filter.tag}"
                    }
                    AnimatedContent(
                        targetState = filterKey,
                        transitionSpec = {
                            if (extras.isEInk) {
                                fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                            } else {
                                fadeIn(tween(150)) togetherWith fadeOut(tween(100))
                            }
                        },
                        label = "feed_filter_swap"
                    ) { _ ->
                        val currentLayout = prefs.feedLayout
                        val listState = rememberLazyListState()
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 12.dp,
                                bottom = 112.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(
                                if (currentLayout == FeedLayout.LIST) 0.dp else 14.dp
                            )
                        ) {
                            if (prefs.showQuickTakeHints && currentLayout != FeedLayout.LIST) {
                                item(key = "swipe_hint") {
                                    Text(
                                        text = "Swipe left for Quick Take · Swipe right to save",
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
                                        Column {
                                            StoryClusterCard(
                                                cluster = item.cluster,
                                                onOpenTimeline = { onOpenStory(item.cluster.id) },
                                                onOpenLatestArticle = { onOpenArticle(it) },
                                                compact = currentLayout == FeedLayout.LIST
                                            )
                                            if (currentLayout == FeedLayout.LIST) {
                                                Spacer(Modifier.height(6.dp))
                                                CalmDivider()
                                            }
                                        }
                                    }

                                    is FeedItem.SingleArticle -> {
                                        val article = item.article
                                        SwipeableArticleContainer(
                                            isSaved = article.isSaved,
                                            onSwipeQuickTake = { onQuickTake(article) },
                                            onSwipeToggleSave = { onToggleSave(article) }
                                        ) {
                                            when (currentLayout) {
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
                                                    CalmDivider()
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
                                        text = "Finite edition · Zero clickbait",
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
    }
}
