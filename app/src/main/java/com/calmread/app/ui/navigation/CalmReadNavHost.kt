package com.calmread.app.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.calmread.app.domain.model.FeedItem
import com.calmread.app.ui.components.QuickTakeSheet
import com.calmread.app.ui.screens.FoldersScreen
import com.calmread.app.ui.screens.HomeScreen
import com.calmread.app.ui.screens.ReaderScreen
import com.calmread.app.ui.screens.SavedScreen
import com.calmread.app.ui.screens.SettingsScreen
import com.calmread.app.ui.screens.StoryTimelineScreen
import com.calmread.app.ui.theme.LocalCalmReadExtras
import com.calmread.app.ui.viewmodel.CalmReadViewModel

private enum class TopTab(val route: String, val label: String, val icon: ImageVector) {
    TODAY("home", "Today", Icons.Outlined.Newspaper),
    STORIES("stories", "Stories", Icons.Outlined.Timeline),
    FOLDERS("folders", "Folders", Icons.Outlined.Folder),
    SAVED("saved", "Saved", Icons.Outlined.BookmarkBorder),
    SETTINGS("settings", "Settings", Icons.Outlined.Settings)
}

@Composable
fun CalmReadNavHost(viewModel: CalmReadViewModel) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val extras = LocalCalmReadExtras.current

    val prefs by viewModel.prefs.collectAsStateWithLifecycle()
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val feeds by viewModel.feeds.collectAsStateWithLifecycle()
    val clusters by viewModel.clusters.collectAsStateWithLifecycle()
    val feedItems by viewModel.feedItems.collectAsStateWithLifecycle()
    val tags by viewModel.availableTags.collectAsStateWithLifecycle()
    val savedArticles by viewModel.savedArticles.collectAsStateWithLifecycle()
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val quickTakeArticle by viewModel.quickTakeArticle.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val navBackStack by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStack?.destination?.route
    val showBottomBar = TopTab.entries.any { it.route == currentRoute }

    val startDestination = remember { prefs.startScreen.route }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = if (extras.isEInk) 0.dp else 2.dp
                ) {
                    TopTab.entries.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.label,
                                    modifier = Modifier.size(21.dp)
                                )
                            },
                            label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier
        ) {
            composable(TopTab.TODAY.route) {
                HomeScreen(
                    title = "Today",
                    subtitle = "${feedItems.count { it.hasUnread }} unread · Calm edition",
                    items = feedItems,
                    folders = folders,
                    tags = tags,
                    filter = filter,
                    prefs = prefs,
                    isRefreshing = isRefreshing,
                    onRefresh = viewModel::refreshFeeds,
                    onOpenArticle = { navController.navigate("reader/${it.id}") },
                    onOpenStory = { navController.navigate("story/$it") },
                    onQuickTake = viewModel::openQuickTake,
                    onToggleSave = viewModel::toggleSaved,
                    onSelectFolder = viewModel::selectFolder,
                    onSelectTag = viewModel::selectTag,
                    onToggleUnread = viewModel::toggleUnreadOnly,
                    onSearchChange = viewModel::setSearchQuery,
                    onLayoutChange = viewModel::setFeedLayout,
                    onSortChange = viewModel::setSortRule,
                    modifier = Modifier.padding(innerPadding)
                )
            }

            composable(TopTab.STORIES.route) {
                val storyOnly = clusters
                    .filter { c ->
                        val okFolder = filter.folderId == null || c.folderId == filter.folderId
                        val okUnread = !filter.unreadOnly || c.unreadCount > 0
                        val okTag = filter.tag == null || c.categoryTag.equals(filter.tag, ignoreCase = true)
                        val okQuery = filter.query.isBlank() ||
                            c.title.contains(filter.query, ignoreCase = true) ||
                            c.summary.contains(filter.query, ignoreCase = true)
                        okFolder && okUnread && okTag && okQuery
                    }
                    .map { FeedItem.StoryCard(it) }
                HomeScreen(
                    title = "Stories",
                    subtitle = "${storyOnly.size} grouped timelines",
                    items = storyOnly,
                    folders = folders,
                    tags = tags,
                    filter = filter,
                    prefs = prefs,
                    isRefreshing = isRefreshing,
                    onRefresh = viewModel::refreshFeeds,
                    onOpenArticle = { navController.navigate("reader/${it.id}") },
                    onOpenStory = { navController.navigate("story/$it") },
                    onQuickTake = viewModel::openQuickTake,
                    onToggleSave = viewModel::toggleSaved,
                    onSelectFolder = viewModel::selectFolder,
                    onSelectTag = viewModel::selectTag,
                    onToggleUnread = viewModel::toggleUnreadOnly,
                    onSearchChange = viewModel::setSearchQuery,
                    onLayoutChange = viewModel::setFeedLayout,
                    onSortChange = viewModel::setSortRule,
                    modifier = Modifier.padding(innerPadding)
                )
            }

            composable(TopTab.FOLDERS.route) {
                FoldersScreen(
                    folders = folders,
                    feeds = feeds,
                    isRefreshing = isRefreshing,
                    onOpenFolder = { folderId ->
                        viewModel.selectFolder(folderId)
                        navController.navigate(TopTab.TODAY.route) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                        }
                    },
                    onMarkFolderRead = viewModel::markFolderRead,
                    onAddFolder = viewModel::addFolder,
                    onAddFeed = viewModel::addFeed,
                    onDeleteFeed = viewModel::deleteFeed,
                    onRefreshAll = viewModel::refreshFeeds,
                    modifier = Modifier.padding(innerPadding)
                )
            }

            composable(TopTab.SAVED.route) {
                SavedScreen(
                    articles = savedArticles,
                    onOpenArticle = { navController.navigate("reader/${it.id}") },
                    onQuickTake = viewModel::openQuickTake,
                    onToggleSave = viewModel::toggleSaved,
                    modifier = Modifier.padding(innerPadding)
                )
            }

            composable(TopTab.SETTINGS.route) {
                SettingsScreen(
                    prefs = prefs,
                    onStartScreenChange = viewModel::setStartScreen,
                    onLayoutChange = viewModel::setFeedLayout,
                    onSortChange = viewModel::setSortRule,
                    onThemeChange = viewModel::setReaderTheme,
                    onFontChange = viewModel::setReaderFont,
                    onTranslationDirChange = viewModel::setTranslationDirection,
                    onQuickTakeHintChange = viewModel::setShowQuickTakeHints,
                    modifier = Modifier.padding(innerPadding)
                )
            }

            composable(
                route = "story/{clusterId}",
                arguments = listOf(navArgument("clusterId") { type = NavType.StringType })
            ) { backStackEntry ->
                val clusterId = backStackEntry.arguments?.getString("clusterId").orEmpty()
                val cluster = clusters.firstOrNull { it.id == clusterId }
                StoryTimelineScreen(
                    cluster = cluster,
                    onBack = { navController.popBackStack() },
                    onOpenArticle = { navController.navigate("reader/${it.id}") },
                    onQuickTake = viewModel::openQuickTake,
                    onMarkAllRead = { if (cluster != null) viewModel.markClusterRead(cluster.id) }
                )
            }

            composable(
                route = "reader/{articleId}",
                arguments = listOf(navArgument("articleId") { type = NavType.StringType })
            ) { backStackEntry ->
                val articleId = backStackEntry.arguments?.getString("articleId").orEmpty()
                val article by viewModel.observeArticle(articleId).collectAsStateWithLifecycle(initialValue = null)
                ReaderScreen(
                    article = article,
                    prefs = prefs,
                    onBack = { navController.popBackStack() },
                    onToggleSave = viewModel::toggleSaved,
                    onMarkRead = { viewModel.markRead(it, true) },
                    onQuickTake = viewModel::openQuickTake,
                    onLoadFullArticle = viewModel::loadFullArticle,
                    onTranslateParagraph = viewModel::translateParagraph,
                    onExportEpub = { art, includeHi -> viewModel.exportEpub(context, art, includeHi) },
                    onThemeChange = viewModel::setReaderTheme,
                    onFontChange = viewModel::setReaderFont,
                    onFontSizeChange = viewModel::setFontSize,
                    onLineHeightChange = viewModel::setLineHeight,
                    onMarginChange = viewModel::setHorizontalMargin,
                    onTranslationDirChange = viewModel::setTranslationDirection
                )
            }
        }
    }

    quickTakeArticle?.let { article ->
        QuickTakeSheet(
            article = article,
            onDismiss = viewModel::dismissQuickTake,
            onReadFull = {
                viewModel.dismissQuickTake()
                navController.navigate("reader/${article.id}")
            },
            onToggleSave = { viewModel.toggleSaved(article) }
        )
    }
}
