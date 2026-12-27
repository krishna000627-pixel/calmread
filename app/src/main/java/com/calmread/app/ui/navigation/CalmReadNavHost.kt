package com.calmread.app.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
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
import com.calmread.app.ui.components.CalmFeedbackBanner
import com.calmread.app.ui.components.LocalCalmHaptics
import com.calmread.app.ui.components.QuickTakeSheet
import com.calmread.app.ui.components.calmCardBorder
import com.calmread.app.ui.components.rememberCalmHaptics
import com.calmread.app.ui.screens.FoldersScreen
import com.calmread.app.ui.screens.HomeScreen
import com.calmread.app.ui.screens.ManageFeedsScreen
import com.calmread.app.ui.screens.ReaderScreen
import com.calmread.app.ui.screens.SavedScreen
import com.calmread.app.ui.screens.SettingsScreen
import com.calmread.app.ui.screens.StoryTimelineScreen
import com.calmread.app.ui.screens.WebViewerScreen
import com.calmread.app.ui.theme.LocalCalmReadExtras
import com.calmread.app.ui.viewmodel.CalmReadViewModel
import com.calmread.app.ui.viewmodel.FeedbackToast
import java.net.URLDecoder
import java.net.URLEncoder

private enum class TopTab(
    val route: String,
    val label: String,
    val iconOutlined: ImageVector,
    val iconSelected: ImageVector
) {
    TODAY("home", "Today", Icons.Outlined.Newspaper, Icons.Rounded.Newspaper),
    STORIES("stories", "Stories", Icons.Outlined.Timeline, Icons.Rounded.Timeline),
    FOLDERS("folders", "Folders", Icons.Outlined.Folder, Icons.Rounded.Folder),
    SAVED("saved", "Saved", Icons.Outlined.BookmarkBorder, Icons.Rounded.Bookmark),
    SETTINGS("settings", "Settings", Icons.Outlined.Settings, Icons.Rounded.Settings)
}

@Composable
fun CalmReadNavHost(viewModel: CalmReadViewModel) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val extras = LocalCalmReadExtras.current

    val prefs by viewModel.prefs.collectAsStateWithLifecycle()
    val haptics = rememberCalmHaptics(enabled = prefs.hapticsEnabled)

    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val feeds by viewModel.feeds.collectAsStateWithLifecycle()
    val clusters by viewModel.clusters.collectAsStateWithLifecycle()
    val feedItems by viewModel.feedItems.collectAsStateWithLifecycle()
    val tags by viewModel.availableTags.collectAsStateWithLifecycle()
    val savedArticles by viewModel.savedArticles.collectAsStateWithLifecycle()
    val highlights by viewModel.highlights.collectAsStateWithLifecycle()
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val hasSyncedOnce by viewModel.hasSyncedOnce.collectAsStateWithLifecycle()
    val quickTakeArticle by viewModel.quickTakeArticle.collectAsStateWithLifecycle()

    var activeToast by remember { mutableStateOf<FeedbackToast?>(null) }

    LaunchedEffect(Unit) {
        viewModel.feedback.collect { toast ->
            activeToast = toast
        }
    }

    val navBackStack by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStack?.destination?.route
    val showBottomBar = TopTab.entries.any { it.route == currentRoute }
    val startDestination = remember { prefs.startScreen.route }

    val animDuration = if (extras.isEInk) 0 else 240
    // Switch root background atomically on the exact same frame as cards/text/icons
    // so there is never a lagging white-cards-on-dark-background frame.
    val rootBgColor = MaterialTheme.colorScheme.background

    CompositionLocalProvider(
        LocalCalmHaptics provides haptics,
        LocalContentColor provides MaterialTheme.colorScheme.onBackground
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(rootBgColor)
        ) {
            NavHost(
                navController = navController,
                startDestination = startDestination,
                enterTransition = { fadeIn(tween(if (extras.isEInk) 0 else 180, easing = FastOutSlowInEasing)) },
                exitTransition = { fadeOut(tween(if (extras.isEInk) 0 else 140)) }
            ) {
                composable(TopTab.TODAY.route) {
                    HomeScreen(
                        title = "Today",
                        subtitle = "${feedItems.count { it.hasUnread }} unread · Business, Tech & Research",
                        items = feedItems,
                        folders = folders,
                        tags = tags,
                        filter = filter,
                        prefs = prefs,
                        isRefreshing = isRefreshing,
                        hasSyncedOnce = hasSyncedOnce,
                        showDateMasthead = true,
                        showTodayExtraChips = true,
                        onRefresh = { viewModel.refreshFeeds(silent = false) },
                        onOpenArticle = { navController.navigate("reader/${it.id}") },
                        onOpenStory = { navController.navigate("story/$it") },
                        onQuickTake = viewModel::openQuickTake,
                        onToggleSave = viewModel::toggleSaved,
                        onSelectFolder = viewModel::selectFolder,
                        onSelectTag = viewModel::selectTag,
                        onToggleUnread = viewModel::toggleUnreadOnly,
                        onTogglePapers = viewModel::togglePapersOnly,
                        onToggleToday = viewModel::toggleTodayOnly,
                        onClearQuickFilters = viewModel::clearQuickFilters,
                        onSearchChange = viewModel::setSearchQuery,
                        onLayoutChange = viewModel::setFeedLayout,
                        onSortChange = viewModel::setSortRule,
                        modifier = Modifier.statusBarsPadding()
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
                        subtitle = "${storyOnly.size} live grouped timelines",
                        items = storyOnly,
                        folders = folders,
                        tags = tags,
                        filter = filter,
                        prefs = prefs,
                        isRefreshing = isRefreshing,
                        hasSyncedOnce = hasSyncedOnce,
                        showDateMasthead = false,
                        showTodayExtraChips = false,
                        onRefresh = { viewModel.refreshFeeds(silent = false) },
                        onOpenArticle = { navController.navigate("reader/${it.id}") },
                        onOpenStory = { navController.navigate("story/$it") },
                        onQuickTake = viewModel::openQuickTake,
                        onToggleSave = viewModel::toggleSaved,
                        onSelectFolder = viewModel::selectFolder,
                        onSelectTag = viewModel::selectTag,
                        onToggleUnread = viewModel::toggleUnreadOnly,
                        onTogglePapers = viewModel::togglePapersOnly,
                        onToggleToday = viewModel::toggleTodayOnly,
                        onClearQuickFilters = viewModel::clearQuickFilters,
                        onSearchChange = viewModel::setSearchQuery,
                        onLayoutChange = viewModel::setFeedLayout,
                        onSortChange = viewModel::setSortRule,
                        modifier = Modifier.statusBarsPadding()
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
                        onRefreshAll = { viewModel.refreshFeeds(silent = false) },
                        modifier = Modifier.statusBarsPadding()
                    )
                }

                composable(TopTab.SAVED.route) {
                    SavedScreen(
                        articles = savedArticles,
                        highlights = highlights,
                        onOpenArticle = { navController.navigate("reader/${it.id}") },
                        onOpenHighlightArticle = { articleId -> navController.navigate("reader/$articleId") },
                        onDeleteHighlight = viewModel::deleteHighlight,
                        onQuickTake = viewModel::openQuickTake,
                        onToggleSave = viewModel::toggleSaved,
                        modifier = Modifier.statusBarsPadding()
                    )
                }

                composable(TopTab.SETTINGS.route) {
                    SettingsScreen(
                        prefs = prefs,
                        activeFeedCount = feeds.count { it.isEnabled },
                        totalFeedCount = feeds.size,
                        onOpenManageFeeds = { navController.navigate("settings/feeds") },
                        onStartScreenChange = viewModel::setStartScreen,
                        onLayoutChange = viewModel::setFeedLayout,
                        onSortChange = viewModel::setSortRule,
                        onThemeChange = viewModel::setReaderTheme,
                        onFontChange = viewModel::setReaderFont,
                        onTapTranslateChange = viewModel::setTapToTranslateEnabled,
                        onTranslationDirChange = viewModel::setTranslationDirection,
                        onQuickTakeHintChange = viewModel::setShowQuickTakeHints,
                        onHapticsChange = viewModel::setHapticsEnabled,
                        onPruneDaysChange = viewModel::setAutoPruneDays,
                        modifier = Modifier.statusBarsPadding()
                    )
                }

                composable(
                    route = "settings/feeds",
                    enterTransition = {
                        slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Left, tween(animDuration)) + fadeIn(tween(animDuration))
                    },
                    popExitTransition = {
                        slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Right, tween(animDuration)) + fadeOut(tween(animDuration))
                    }
                ) {
                    ManageFeedsScreen(
                        folders = folders,
                        feeds = feeds,
                        isRefreshing = isRefreshing,
                        onBack = { navController.popBackStack() },
                        onToggleFeed = viewModel::setFeedEnabled,
                        onToggleFolder = viewModel::setFolderFeedsEnabled,
                        onAddFeed = viewModel::addFeed,
                        onDeleteFeed = viewModel::deleteFeed,
                        onRefreshAll = { viewModel.refreshFeeds(silent = false) }
                    )
                }

                composable(
                    route = "story/{clusterId}",
                    arguments = listOf(navArgument("clusterId") { type = NavType.StringType }),
                    enterTransition = {
                        slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Left, tween(animDuration)) + fadeIn(tween(animDuration))
                    },
                    popExitTransition = {
                        slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Right, tween(animDuration)) + fadeOut(tween(animDuration))
                    }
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
                    arguments = listOf(navArgument("articleId") { type = NavType.StringType }),
                    enterTransition = {
                        slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Left, tween(animDuration)) + fadeIn(tween(animDuration))
                    },
                    popExitTransition = {
                        slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Right, tween(animDuration)) + fadeOut(tween(animDuration))
                    }
                ) { backStackEntry ->
                    val articleId = backStackEntry.arguments?.getString("articleId").orEmpty()
                    val article by viewModel.observeArticle(articleId).collectAsStateWithLifecycle(initialValue = null)
                    val artHighlights by viewModel.observeHighlightsForArticle(articleId).collectAsStateWithLifecycle(initialValue = emptyList())
                    ReaderScreen(
                        article = article,
                        highlights = artHighlights,
                        prefs = prefs,
                        onBack = { navController.popBackStack() },
                        onToggleSave = viewModel::toggleSaved,
                        onMarkRead = { viewModel.markRead(it, true) },
                        onSaveProgress = viewModel::saveScrollProgress,
                        onQuickTake = viewModel::openQuickTake,
                        onLoadFullArticle = viewModel::loadFullArticle,
                        onTranslateParagraph = viewModel::translateParagraph,
                        onSaveHighlight = viewModel::saveHighlight,
                        onDeleteHighlight = viewModel::deleteHighlight,
                        onExportEpub = { art, includeHi -> viewModel.exportEpub(context, art, includeHi) },
                        onOpenInViewer = { rawUrl, title ->
                            val encUrl = URLEncoder.encode(rawUrl, Charsets.UTF_8.name())
                            val encTitle = URLEncoder.encode(title.take(60), Charsets.UTF_8.name())
                            navController.navigate("viewer?url=$encUrl&title=$encTitle")
                        },
                        onThemeChange = viewModel::setReaderTheme,
                        onFontChange = viewModel::setReaderFont,
                        onFontSizeChange = viewModel::setFontSize,
                        onLineHeightChange = viewModel::setLineHeight,
                        onMarginChange = viewModel::setHorizontalMargin,
                        onTranslationDirChange = viewModel::setTranslationDirection
                    )
                }

                composable(
                    route = "viewer?url={url}&title={title}",
                    arguments = listOf(
                        navArgument("url") { type = NavType.StringType; defaultValue = "" },
                        navArgument("title") { type = NavType.StringType; defaultValue = "" }
                    ),
                    enterTransition = {
                        slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Left, tween(animDuration)) + fadeIn(tween(animDuration))
                    },
                    popExitTransition = {
                        slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Right, tween(animDuration)) + fadeOut(tween(animDuration))
                    }
                ) { backStackEntry ->
                    val rawUrl = URLDecoder.decode(backStackEntry.arguments?.getString("url").orEmpty(), Charsets.UTF_8.name())
                    val rawTitle = URLDecoder.decode(backStackEntry.arguments?.getString("title").orEmpty(), Charsets.UTF_8.name())
                    WebViewerScreen(
                        url = rawUrl,
                        title = rawTitle,
                        themeMode = prefs.readerTheme,
                        onBack = { navController.popBackStack() }
                    )
                }
            }

            // Calm floating capsule feedback banner
            CalmFeedbackBanner(
                toast = activeToast,
                onDismiss = { activeToast = null },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = if (showBottomBar) 88.dp else 78.dp, start = 20.dp, end = 20.dp)
            )

            // Soft fade scrim behind floating pill nav so scrolled cards dissolve cleanly
            if (showBottomBar) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(104.dp)
                        .background(
                            if (extras.isEInk) {
                                Brush.verticalGradient(listOf(Color.Transparent, rootBgColor))
                            } else {
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        rootBgColor.copy(alpha = 0.82f),
                                        rootBgColor
                                    )
                                )
                            }
                        )
                )
            }

            // Floating Pill Bottom Navigation Bar
            if (showBottomBar) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    shape = RoundedCornerShape(26.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = calmCardBorder(),
                    shadowElevation = if (extras.isEInk) 0.dp else 10.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TopTab.entries.forEach { tab ->
                            val selected = currentRoute == tab.route
                            Column(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        if (!selected) {
                                            haptics.tick()
                                            navController.navigate(tab.route) {
                                                popUpTo(navController.graph.findStartDestination().id) {
                                                    saveState = true
                                                }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(
                                    imageVector = if (selected) tab.iconSelected else tab.iconOutlined,
                                    contentDescription = tab.label,
                                    modifier = Modifier.size(22.dp),
                                    tint = if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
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
