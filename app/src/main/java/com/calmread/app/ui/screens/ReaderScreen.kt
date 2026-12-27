package com.calmread.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.calmread.app.domain.model.Article
import com.calmread.app.domain.model.Highlight
import com.calmread.app.domain.model.ParagraphBlock
import com.calmread.app.domain.model.ReaderFont
import com.calmread.app.domain.model.ReaderThemeMode
import com.calmread.app.domain.model.TranslationDirection
import com.calmread.app.domain.model.UserPreferences
import com.calmread.app.ui.components.ArticleCoverImage
import com.calmread.app.ui.components.CalmDivider
import com.calmread.app.ui.components.InlineTranslationSkeleton
import com.calmread.app.ui.components.LocalCalmHaptics
import com.calmread.app.ui.components.ReaderBodySkeleton
import com.calmread.app.ui.components.ReaderSettingsSheet
import com.calmread.app.ui.components.TagPill
import com.calmread.app.ui.components.calmCardBorder
import com.calmread.app.ui.components.formatTimelineDate
import com.calmread.app.ui.theme.LocalCalmReadExtras
import com.calmread.app.ui.theme.toFontFamily
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/**
 * CalmRead v1.1 Distraction-Free Reader:
 * - NO header EN/HI button: simply TAP any paragraph for inline Hindi translation (ON by default, toggle in Settings)
 * - LONG-PRESS any paragraph to Highlight & attach a personal note (Bonus #1)
 * - Exact scroll position & reading progress resume (Bonus #2)
 * - Auto-hiding floating bottom toolbar on scroll
 * - Skeleton shimmer while fetching full readable article / live Hindi translation
 * - Strictly NO audio Listen / TTS
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ReaderScreen(
    article: Article?,
    highlights: List<Highlight>,
    prefs: UserPreferences,
    onBack: () -> Unit,
    onToggleSave: (Article) -> Unit,
    onMarkRead: (String) -> Unit,
    onSaveProgress: (String, Int, Int, Float) -> Unit,
    onQuickTake: (Article) -> Unit,
    onLoadFullArticle: (Article, () -> Unit) -> Unit,
    onTranslateParagraph: suspend (String, Int, String, TranslationDirection) -> Result<String>,
    onSaveHighlight: (Article, Int, String, String) -> Unit,
    onDeleteHighlight: (String) -> Unit,
    onExportEpub: (Article, Boolean) -> Unit,
    onOpenInViewer: (String, String) -> Unit,
    onThemeChange: (ReaderThemeMode) -> Unit,
    onFontChange: (ReaderFont) -> Unit,
    onFontSizeChange: (Float) -> Unit,
    onLineHeightChange: (Float) -> Unit,
    onMarginChange: (Float) -> Unit,
    onTranslationDirChange: (TranslationDirection) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val extras = LocalCalmReadExtras.current
    val haptics = LocalCalmHaptics.current
    val listState = rememberLazyListState()

    var showSettingsSheet by remember { mutableStateOf(false) }
    var isFetchingBody by remember { mutableStateOf(false) }
    var restoredScroll by remember(article?.id) { mutableStateOf(false) }
    var toolbarVisible by remember { mutableStateOf(true) }
    var lastScrollIndex by remember { mutableIntStateOf(0) }
    var highlightTarget by remember { mutableStateOf<ParagraphBlock?>(null) }

    val revealedIndices = remember(article?.id) { mutableStateMapOf<Int, Boolean>() }
    val liveTranslations = remember(article?.id, prefs.translationDirection) { mutableStateMapOf<Int, String>() }
    val loadingIndices = remember(article?.id) { mutableStateMapOf<Int, Boolean>() }
    val errorIndices = remember(article?.id) { mutableStateMapOf<Int, String>() }

    val highlightMap = remember(highlights) { highlights.associateBy { it.paragraphIndex } }

    // Fetch full readable HTML when article only has a short RSS snippet or HN URL stub
    val looksLikeUrlStub = remember(article?.id, article?.paragraphs) {
        val text = article?.paragraphs?.joinToString(" ") { it.text }.orEmpty()
        text.contains("Article URL:", ignoreCase = true) ||
            text.contains("Comments URL:", ignoreCase = true) ||
            (article != null && article.paragraphs.size <= 2 && !article.isResearchPaper)
    }

    LaunchedEffect(article?.id) {
        if (article != null) {
            onMarkRead(article.id)
            if (looksLikeUrlStub) {
                isFetchingBody = true
                onLoadFullArticle(article) { isFetchingBody = false }
            }
        }
    }

    // Bonus #2: Restore exact saved scroll position for long reads / papers
    LaunchedEffect(article?.id, article?.paragraphs?.size) {
        if (article != null && !restoredScroll && article.scrollIndex > 0) {
            runCatching {
                listState.scrollToItem(article.scrollIndex, article.scrollOffset)
            }
            restoredScroll = true
        }
    }

    // Auto-hide bottom toolbar on scroll down, show on scroll up
    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
            .distinctUntilChanged()
            .collect { (idx, _) ->
                if (idx > lastScrollIndex && idx > 0) {
                    toolbarVisible = false
                } else if (idx < lastScrollIndex || idx == 0) {
                    toolbarVisible = true
                }
                lastScrollIndex = idx
            }
    }

    val rawProgress by remember {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val totalItems = layoutInfo.totalItemsCount
            if (totalItems <= 0) {
                0f
            } else if (!listState.canScrollForward && listState.canScrollBackward) {
                // Reached the very bottom of a scrollable article
                1f
            } else if (!listState.canScrollForward && !listState.canScrollBackward) {
                // Entire short summary fits on screen without scrolling
                1f
            } else {
                val visible = layoutInfo.visibleItemsInfo
                val first = visible.firstOrNull()
                if (first == null || first.size <= 0) {
                    0f
                } else {
                    val avgItemSize = visible.sumOf { it.size }.toFloat() / visible.size.coerceAtLeast(1)
                    val estimatedContentPx = (avgItemSize * totalItems).coerceAtLeast(1f)
                    val viewportPx = layoutInfo.viewportSize.height.toFloat().coerceAtLeast(1f)
                    val maxScrollPx = (estimatedContentPx - viewportPx).coerceAtLeast(1f)
                    val currentScrollPx = (first.index * avgItemSize) + listState.firstVisibleItemScrollOffset
                    (currentScrollPx / maxScrollPx).coerceIn(0f, 0.99f)
                }
            }
        }
    }

    val progress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = if (extras.isEInk) tween(0)
        else spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioNoBouncy),
        label = "reader_progress"
    )

    val pctInt = (progress * 100f).toInt().coerceIn(0, 100)
    val isFinished = pctInt >= 100
    var celebratedFinish by remember(article?.id) { mutableStateOf(false) }
    LaunchedEffect(isFinished, listState.canScrollBackward) {
        if (isFinished && listState.canScrollBackward && !celebratedFinish) {
            celebratedFinish = true
            haptics?.confirm()
        }
    }

    // Persist scroll progress smoothly on exit
    DisposableEffect(article?.id) {
        onDispose {
            if (article != null) {
                onSaveProgress(
                    article.id,
                    listState.firstVisibleItemIndex,
                    listState.firstVisibleItemScrollOffset,
                    progress
                )
            }
        }
    }

    val bodyFont = prefs.readerFont.toFontFamily()
    val bodyLineHeight = (prefs.fontSizeSp * prefs.lineHeightMultiplier).sp

    fun toggleParagraphTranslation(idx: Int, text: String, cachedHi: String?) {
        if (article == null || !prefs.tapToTranslateEnabled) return
        val currentlyShown = revealedIndices[idx] == true
        if (currentlyShown) {
            haptics?.tick()
            revealedIndices[idx] = false
            return
        }
        haptics?.tap()
        revealedIndices[idx] = true
        val existing = if (prefs.translationDirection == TranslationDirection.EN_TO_HI) {
            cachedHi ?: liveTranslations[idx]
        } else {
            liveTranslations[idx]
        }
        if (!existing.isNullOrBlank()) return

        loadingIndices[idx] = true
        errorIndices.remove(idx)
        scope.launch {
            val result = onTranslateParagraph(article.id, idx, text, prefs.translationDirection)
            result.onSuccess { translated ->
                liveTranslations[idx] = translated
            }.onFailure { err ->
                errorIndices[idx] = err.message ?: "Connect to internet to translate this paragraph"
            }
            loadingIndices[idx] = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        if (article == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Article not found.")
            }
            return@Box
        }

        Column(modifier = Modifier.fillMaxSize()) {
            // Silky live reading progress line (works together with header % badge)
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (extras.isEInk) 2.5.dp else 3.5.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = if (extras.isEInk) extras.hairline.copy(alpha = 0.25f)
                else MaterialTheme.colorScheme.surfaceVariant,
                strokeCap = StrokeCap.Round
            )

            // Clean minimal header bar (NO EN/HI toggle button!)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(onClick = { haptics?.tick(); onBack() }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Text(
                    text = article.sourceName,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                if (article.isResearchPaper) {
                    TagPill("PAPER", emphasized = true)
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (isFinished) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (extras.isEInk) 1f else 0.85f),
                    modifier = Modifier.padding(end = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        if (isFinished) {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = "Completed",
                                modifier = Modifier.size(13.dp),
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                        Text(
                            text = "$pctInt%",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (isFinished) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(
                    start = prefs.marginHorizontalDp.dp,
                    end = prefs.marginHorizontalDp.dp,
                    top = 10.dp,
                    bottom = 112.dp
                ),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                item(key = "article_header") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (!article.imageUrl.isNullOrBlank()) {
                            ArticleCoverImage(
                                imageUrl = article.imageUrl,
                                sourceName = article.sourceName,
                                paletteHex = article.coverPaletteHex,
                                width = 400.dp,
                                height = 190.dp,
                                cornerRadius = 14.dp,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            article.tags.take(3).forEach { TagPill(it) }
                            if (extras.isEInk) TagPill("E-INK", emphasized = true)
                        }

                        Text(
                            text = article.title,
                            fontFamily = bodyFont,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = (prefs.fontSizeSp + 9f).sp,
                            lineHeight = (prefs.fontSizeSp + 16f).sp,
                            color = MaterialTheme.colorScheme.onBackground
                        )

                        if (article.subtitle.contains("Article URL:", ignoreCase = true)) {
                            val cleanUrl = Regex("https?://\\S+").find(article.subtitle)?.value ?: article.url
                            val domain = runCatching { java.net.URI(cleanUrl).host?.removePrefix("www.") }.getOrNull() ?: "source"
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (extras.isEInk) 1f else 0.7f),
                                border = calmCardBorder(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        haptics?.tap()
                                        onOpenInViewer(cleanUrl, article.title)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.OpenInBrowser,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Open full source in viewer",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = domain,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        } else {
                            Text(
                                text = article.subtitle,
                                fontFamily = bodyFont,
                                fontStyle = FontStyle.Italic,
                                fontSize = (prefs.fontSizeSp - 0.5f).sp,
                                lineHeight = (prefs.fontSizeSp * 1.48f).sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "By ${article.author}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${article.readingMinutes} min · ${formatTimelineDate(article.publishedAt)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        CalmDivider()

                        if (prefs.showQuickTakeHints) {
                            Text(
                                text = buildString {
                                    if (prefs.tapToTranslateEnabled) {
                                        append("Tap any paragraph for Hindi · ")
                                    }
                                    append("Long-press to highlight & note")
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                items(article.paragraphs, key = { it.index }) { block ->
                    val isShown = revealedIndices[block.index] == true
                    val highlight = highlightMap[block.index]
                    val translationText = if (prefs.translationDirection == TranslationDirection.EN_TO_HI) {
                        block.cachedTranslationHi ?: liveTranslations[block.index]
                    } else {
                        liveTranslations[block.index]
                    }
                    val isLoading = loadingIndices[block.index] == true
                    val errorMsg = errorIndices[block.index]

                    val bgColor = when {
                        highlight != null && extras.isEInk -> Color(0xFFEDEDED)
                        highlight != null -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                        else -> Color.Transparent
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(bgColor)
                            .combinedClickable(
                                onClick = {
                                    if (prefs.tapToTranslateEnabled) {
                                        toggleParagraphTranslation(block.index, block.text, block.cachedTranslationHi)
                                    }
                                },
                                onLongClick = {
                                    haptics?.longPress()
                                    highlightTarget = block
                                }
                            )
                            .padding(horizontal = if (highlight != null) 10.dp else 0.dp, vertical = if (highlight != null) 6.dp else 2.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                            val isRawLinkBlock = block.text.contains("Article URL:", ignoreCase = true) ||
                                block.text.contains("Comments URL:", ignoreCase = true) ||
                                block.text.startsWith("Discussion: http", ignoreCase = true)

                            if (isRawLinkBlock) {
                                val extractedUrl = Regex("https?://\\S+").find(block.text)?.value ?: article.url
                                val label = if (block.text.contains("Comments", ignoreCase = true) ||
                                    block.text.startsWith("Discussion:", ignoreCase = true)
                                ) "Open discussion in viewer" else "Open article link in viewer"
                                val host = runCatching { java.net.URI(extractedUrl).host?.removePrefix("www.") }.getOrNull() ?: extractedUrl

                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    border = calmCardBorder(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            haptics?.tap()
                                            onOpenInViewer(extractedUrl, article.title)
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.OpenInBrowser,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = host,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            } else {
                                Text(
                                    text = block.text,
                                    fontFamily = bodyFont,
                                    fontSize = prefs.fontSizeSp.sp,
                                    lineHeight = bodyLineHeight,
                                    textDecoration = if (highlight != null && extras.isEInk) TextDecoration.Underline else TextDecoration.None,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            }

                        if (highlight != null && highlight.note.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.EditNote,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = highlight.note,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        AnimatedVisibility(
                            visible = isShown && prefs.tapToTranslateEnabled,
                            enter = if (extras.isEInk) fadeIn(tween(0)) else expandVertically() + fadeIn(),
                            exit = if (extras.isEInk) fadeOut(tween(0)) else shrinkVertically() + fadeOut()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(extras.translationBg)
                                    .border(
                                        width = if (extras.isEInk) 1.dp else 0.dp,
                                        color = if (extras.isEInk) Color.Black else Color.Transparent,
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(2.5.dp)
                                        .fillMaxHeight()
                                        .heightIn(min = 24.dp)
                                        .background(extras.translationBorder)
                                )
                                when {
                                    isLoading -> InlineTranslationSkeleton()
                                    !translationText.isNullOrBlank() -> Text(
                                        text = translationText,
                                        fontSize = (prefs.fontSizeSp - 0.5f).sp,
                                        lineHeight = (prefs.fontSizeSp * 1.75f).sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    errorMsg != null -> Text(
                                        text = errorMsg,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                if (isFetchingBody) {
                    item(key = "body_skeleton") {
                        ReaderBodySkeleton(modifier = Modifier.padding(vertical = 8.dp))
                    }
                }

                item(key = "article_footer") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CalmDivider()
                        Text(
                            text = if (article.isResearchPaper) "END OF PAPER SUMMARY" else "END OF ARTICLE",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.clickable {
                                    haptics?.confirm()
                                    onExportEpub(article, true)
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Outlined.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text("Export EPUB", style = MaterialTheme.typography.titleSmall)
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.clickable {
                                    haptics?.tap()
                                    onOpenInViewer(article.url, article.title)
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        Icons.Outlined.OpenInBrowser,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (article.isResearchPaper) "Open Paper" else "In-App Viewer",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Soft bottom fade scrim behind floating reader toolbar
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(92.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Transparent,
                            MaterialTheme.colorScheme.background.copy(alpha = if (extras.isEInk) 1f else 0.85f),
                            MaterialTheme.colorScheme.background
                        )
                    )
                )
        )

        // Auto-hiding calm floating reader toolbar (NO audio TTS, NO clutter!)
        AnimatedVisibility(
            visible = toolbarVisible,
            enter = if (extras.isEInk) fadeIn(tween(0)) else slideInVertically { it } + fadeIn(),
            exit = if (extras.isEInk) fadeOut(tween(0)) else slideOutVertically { it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 14.dp, start = 20.dp, end = 20.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surface,
                border = calmCardBorder(),
                shadowElevation = if (extras.isEInk) 0.dp else 8.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(onClick = { haptics?.tick(); showSettingsSheet = true }) {
                        Icon(
                            Icons.Outlined.TextFields,
                            contentDescription = "Typography & theme",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(onClick = { haptics?.tick(); onQuickTake(article) }) {
                        Icon(
                            Icons.Outlined.AutoAwesome,
                            contentDescription = "Quick Take",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(onClick = {
                        haptics?.tap()
                        article.paragraphs.firstOrNull()?.let { highlightTarget = it }
                    }) {
                        Icon(
                            Icons.Outlined.EditNote,
                            contentDescription = "Highlight & Note",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(onClick = { haptics?.confirm(); onExportEpub(article, true) }) {
                        Icon(
                            Icons.Outlined.FileDownload,
                            contentDescription = "Export EPUB",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(onClick = { haptics?.confirm(); onToggleSave(article) }) {
                        Icon(
                            imageVector = if (article.isSaved) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = "Save article",
                            tint = if (article.isSaved) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }

    if (showSettingsSheet) {
        ReaderSettingsSheet(
            prefs = prefs,
            onDismiss = { showSettingsSheet = false },
            onThemeChange = { haptics?.tick(); onThemeChange(it) },
            onFontChange = { haptics?.tick(); onFontChange(it) },
            onFontSizeChange = onFontSizeChange,
            onLineHeightChange = onLineHeightChange,
            onMarginChange = onMarginChange,
            onTranslationDirChange = { haptics?.tick(); onTranslationDirChange(it) }
        )
    }

    val currentArticle = article
    if (currentArticle != null) {
        highlightTarget?.let { block ->
            val existing = highlightMap[block.index]
            var noteText by remember(block.index) { mutableStateOf(existing?.note.orEmpty()) }
            AlertDialog(
                onDismissRequest = { highlightTarget = null },
                title = { Text(if (existing == null) "Highlight & Note" else "Edit Highlight") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "\"${block.text.take(180)}${if (block.text.length > 180) "…" else ""}\"",
                            style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = noteText,
                            onValueChange = { noteText = it },
                            label = { Text("Personal note (optional)") },
                            placeholder = { Text("Key takeaway or citation thought…") },
                            minLines = 2,
                            maxLines = 4
                        )
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        haptics?.confirm()
                        onSaveHighlight(currentArticle, block.index, block.text, noteText)
                        highlightTarget = null
                    }) {
                        Text("Save")
                    }
                },
                dismissButton = {
                    Row {
                        if (existing != null) {
                            TextButton(onClick = {
                                haptics?.reject()
                                onDeleteHighlight(existing.id)
                                highlightTarget = null
                            }) {
                                Text("Remove")
                            }
                        }
                        TextButton(onClick = { highlightTarget = null }) {
                            Text("Cancel")
                        }
                    }
                }
            )
        }
    }
}
