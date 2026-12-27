package com.calmread.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.calmread.app.domain.model.Article
import com.calmread.app.domain.model.ReaderFont
import com.calmread.app.domain.model.ReaderThemeMode
import com.calmread.app.domain.model.TranslationDirection
import com.calmread.app.domain.model.UserPreferences
import com.calmread.app.ui.components.CalmDivider
import com.calmread.app.ui.components.ReaderSettingsSheet
import com.calmread.app.ui.components.TagPill
import com.calmread.app.ui.components.calmCardBorder
import com.calmread.app.ui.components.formatTimelineDate
import com.calmread.app.ui.theme.LocalCalmReadExtras
import com.calmread.app.ui.theme.toFontFamily
import kotlinx.coroutines.launch

/**
 * Distraction-free reading canvas modeled after Hushread:
 * - Zero ads, popups, or audio TTS buttons
 * - Tap ANY paragraph to reveal/hide inline English <-> Hindi translation
 * - Light / Sepia / Dark / ultra-crisp E-Ink monochrome theme switcher
 * - One-tap EPUB export formatted for Kindle, Kobo & e-readers
 */
@Composable
fun ReaderScreen(
    article: Article?,
    prefs: UserPreferences,
    onBack: () -> Unit,
    onToggleSave: (Article) -> Unit,
    onMarkRead: (String) -> Unit,
    onQuickTake: (Article) -> Unit,
    onLoadFullArticle: (Article) -> Unit,
    onTranslateParagraph: suspend (String, Int, String, TranslationDirection) -> Result<String>,
    onExportEpub: (Article, Boolean) -> Unit,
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
    val listState = rememberLazyListState()

    var showSettingsSheet by remember { mutableStateOf(false) }
    var bilingualAllMode by remember { mutableStateOf(false) }

    val revealedIndices = remember(article?.id) { mutableStateMapOf<Int, Boolean>() }
    val liveTranslations = remember(article?.id, prefs.translationDirection) { mutableStateMapOf<Int, String>() }
    val loadingIndices = remember(article?.id) { mutableStateMapOf<Int, Boolean>() }
    val errorIndices = remember(article?.id) { mutableStateMapOf<Int, String>() }

    LaunchedEffect(article?.id) {
        if (article != null) {
            onMarkRead(article.id)
            if (article.paragraphs.size <= 1) {
                onLoadFullArticle(article)
            }
        }
    }

    val progress by remember {
        derivedStateOf {
            val total = (article?.paragraphs?.size ?: 1) + 2
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            ((lastVisible + 1).toFloat() / total.toFloat()).coerceIn(0f, 1f)
        }
    }

    val bodyFont = prefs.readerFont.toFontFamily()
    val bodyLineHeight = (prefs.fontSizeSp * prefs.lineHeightMultiplier).sp

    fun toggleParagraphTranslation(idx: Int, text: String, cachedHi: String?) {
        if (article == null) return
        val currentlyShown = revealedIndices[idx] == true || bilingualAllMode
        if (currentlyShown && !bilingualAllMode) {
            revealedIndices[idx] = false
            return
        }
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
                errorIndices[idx] = err.message ?: "Connect to internet to translate live articles"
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
            // Minimal top progress bar
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (extras.isEInk) 2.dp else 2.5.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = extras.hairline.copy(alpha = 0.35f)
            )

            // Calm subtle header bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                }
                Text(
                    text = article.sourceName,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = {
                        bilingualAllMode = !bilingualAllMode
                        if (bilingualAllMode) {
                            article.paragraphs.forEach { p ->
                                toggleParagraphTranslation(p.index, p.text, p.cachedTranslationHi)
                            }
                        } else {
                            revealedIndices.clear()
                        }
                    }
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Translate,
                        contentDescription = "Bilingual mode",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(if (bilingualAllMode) "Hide HI" else "EN ↔ HI")
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(
                    start = prefs.marginHorizontalDp.dp,
                    end = prefs.marginHorizontalDp.dp,
                    top = 12.dp,
                    bottom = 110.dp
                ),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                item(key = "article_header") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            article.tags.take(3).forEach { TagPill(it) }
                            if (extras.isEInk) {
                                TagPill("E-INK", emphasized = true)
                            }
                        }

                        Text(
                            text = article.title,
                            fontFamily = bodyFont,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = (prefs.fontSizeSp + 9f).sp,
                            lineHeight = (prefs.fontSizeSp + 16f).sp,
                            color = MaterialTheme.colorScheme.onBackground
                        )

                        if (bilingualAllMode && !article.titleHi.isNullOrBlank()) {
                            Text(
                                text = article.titleHi,
                                fontSize = (prefs.fontSizeSp + 1f).sp,
                                lineHeight = (prefs.fontSizeSp + 9f).sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Text(
                            text = article.subtitle,
                            fontFamily = bodyFont,
                            fontStyle = FontStyle.Italic,
                            fontSize = (prefs.fontSizeSp - 0.5f).sp,
                            lineHeight = (prefs.fontSizeSp * 1.45f).sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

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

                        // Subtle bilingual affordance chip
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = extras.translationBg,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Translate,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Tap any paragraph to reveal inline ${prefs.translationDirection.label} translation.",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                items(article.paragraphs, key = { it.index }) { block ->
                    val isShown = bilingualAllMode || revealedIndices[block.index] == true
                    val translationText = if (prefs.translationDirection == TranslationDirection.EN_TO_HI) {
                        block.cachedTranslationHi ?: liveTranslations[block.index]
                    } else {
                        liveTranslations[block.index]
                    }
                    val isLoading = loadingIndices[block.index] == true
                    val errorMsg = errorIndices[block.index]

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                toggleParagraphTranslation(block.index, block.text, block.cachedTranslationHi)
                            }
                            .padding(vertical = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = block.text,
                            fontFamily = bodyFont,
                            fontSize = prefs.fontSizeSp.sp,
                            lineHeight = bodyLineHeight,
                            color = MaterialTheme.colorScheme.onBackground
                        )

                        AnimatedVisibility(
                            visible = isShown,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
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
                                        .height(22.dp)
                                        .background(extras.translationBorder)
                                )
                                when {
                                    isLoading -> {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(14.dp),
                                                strokeWidth = 2.dp
                                            )
                                            Text(
                                                text = "Translating…",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    !translationText.isNullOrBlank() -> {
                                        Text(
                                            text = translationText,
                                            fontSize = (prefs.fontSizeSp - 1f).sp,
                                            lineHeight = (prefs.fontSizeSp * 1.6f).sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }

                                    errorMsg != null -> {
                                        Text(
                                            text = errorMsg,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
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
                            text = "END OF ARTICLE",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.clickable {
                                    onExportEpub(article, true)
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Outlined.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text("Export EPUB (Kindle)", style = MaterialTheme.typography.titleSmall)
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.clickable {
                                    runCatching {
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(article.url))
                                        context.startActivity(intent)
                                    }
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Outlined.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text("Original", style = MaterialTheme.typography.titleSmall)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Calm floating reader toolbar (NO audio Listen / TTS button!)
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 14.dp, start = 20.dp, end = 20.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = calmCardBorder(),
            shadowElevation = if (extras.isEInk) 0.dp else 6.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(onClick = { showSettingsSheet = true }) {
                    Icon(Icons.Outlined.TextFields, contentDescription = "Typography & theme")
                }
                IconButton(onClick = { onQuickTake(article) }) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = "Quick Take")
                }
                IconButton(onClick = {
                    val nextDir = if (prefs.translationDirection == TranslationDirection.EN_TO_HI) {
                        TranslationDirection.HI_TO_EN
                    } else {
                        TranslationDirection.EN_TO_HI
                    }
                    onTranslationDirChange(nextDir)
                }) {
                    Icon(Icons.Outlined.Translate, contentDescription = "Toggle EN/HI direction")
                }
                IconButton(onClick = { onExportEpub(article, bilingualAllMode) }) {
                    Icon(Icons.Outlined.FileDownload, contentDescription = "Export EPUB")
                }
                IconButton(onClick = { onToggleSave(article) }) {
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

    if (showSettingsSheet) {
        ReaderSettingsSheet(
            prefs = prefs,
            onDismiss = { showSettingsSheet = false },
            onThemeChange = onThemeChange,
            onFontChange = onFontChange,
            onFontSizeChange = onFontSizeChange,
            onLineHeightChange = onLineHeightChange,
            onMarginChange = onMarginChange,
            onTranslationDirChange = onTranslationDirChange
        )
    }
}
