package com.calmread.app.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.calmread.app.domain.model.Article
import com.calmread.app.domain.model.StoryCluster
import com.calmread.app.ui.theme.LocalCalmReadExtras

@Composable
fun StoryClusterCard(
    cluster: StoryCluster,
    onOpenTimeline: () -> Unit,
    onOpenLatestArticle: (Article) -> Unit,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val extras = LocalCalmReadExtras.current
    val haptics = LocalCalmHaptics.current
    val shape = RoundedCornerShape(16.dp)
    val uniqueSources = cluster.articles.distinctBy { it.sourceName }.take(4)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable {
                haptics?.tap()
                onOpenTimeline()
            },
        shape = shape,
        color = MaterialTheme.colorScheme.surface,
        border = calmCardBorder(),
        tonalElevation = if (extras.isEInk) 0.dp else 1.dp
    ) {
        Column(
            modifier = Modifier.padding(if (compact) 14.dp else 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TagPill(label = "${cluster.sourceCount} sources · Timeline", emphasized = true)
                    TagPill(label = cluster.categoryTag)
                }
                Text(
                    text = formatRelativeTime(cluster.updatedAt),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = cluster.title,
                style = if (compact) MaterialTheme.typography.titleMedium
                else MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (!compact) {
                Text(
                    text = cluster.summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (extras.isEInk) 1f else 0.55f))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    cluster.chronologicalArticles.takeLast(2).reversed().forEachIndexed { idx, article ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    haptics?.tap()
                                    onOpenLatestArticle(article)
                                },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (extras.isEInk) Color.Black
                                        else if (idx == 0) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                    )
                            )
                            Text(
                                text = article.sourceName,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                            Text(
                                text = "· ${article.title}",
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.width((uniqueSources.size * 14 + 8).dp).height(20.dp)) {
                        uniqueSources.forEachIndexed { index, art ->
                            Box(
                                modifier = Modifier
                                    .offset(x = (index * 13).dp)
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(if (extras.isEInk) Color.Black else Color(art.sourceAccentHex))
                                    .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = art.sourceName.take(1),
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (cluster.unreadCount > 0) "${cluster.unreadCount} unread updates" else "Caught up",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Timeline,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "View timeline",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Icon(
                        imageVector = Icons.Outlined.ChevronRight,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
fun ArticleCardView(
    article: Article,
    onClick: () -> Unit,
    onQuickTake: () -> Unit,
    onToggleSave: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extras = LocalCalmReadExtras.current
    val haptics = LocalCalmHaptics.current
    val saveScale by animateFloatAsState(
        targetValue = if (article.isSaved) 1.12f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "save_bounce"
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable {
                haptics?.tap()
                onClick()
            },
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = calmCardBorder(),
        tonalElevation = if (extras.isEInk) 0.dp else 1.dp
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    if (!article.isRead) {
                        SourceBadge(article.sourceName, article.sourceAccentHex)
                    }
                    Text(
                        text = article.sourceName,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = if (article.isRead) MaterialTheme.colorScheme.onSurfaceVariant
                        else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "· ${formatRelativeTime(article.publishedAt)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = "${article.readingMinutes} min",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = article.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = if (article.isRead) MaterialTheme.colorScheme.onSurfaceVariant
                        else MaterialTheme.colorScheme.onSurface,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    val cleanSubtitle = if (article.subtitle.contains("Article URL:", ignoreCase = true)) {
                        val url = Regex("https?://\\S+").find(article.subtitle)?.value
                        val host = url?.let { runCatching { java.net.URI(it).host?.removePrefix("www.") }.getOrNull() }
                        val pts = Regex("Points:\\s*(\\d+)", RegexOption.IGNORE_CASE).find(article.subtitle)?.groupValues?.getOrNull(1)
                        val cmts = Regex("Comments:\\s*(\\d+)", RegexOption.IGNORE_CASE).find(article.subtitle)?.groupValues?.getOrNull(1)
                        listOfNotNull(host, pts?.let { "$it pts" }, cmts?.let { "$it comments" })
                            .joinToString(" · ")
                            .ifBlank { "Tap to open in built-in viewer" }
                    } else {
                        article.subtitle
                    }
                    Text(
                        text = cleanSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                ArticleCoverImage(
                    imageUrl = article.imageUrl,
                    sourceName = article.sourceName,
                    paletteHex = article.coverPaletteHex,
                    width = 76.dp,
                    height = 76.dp
                )
            }

            if (article.readProgress in 0.08f..0.95f) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LinearProgressIndicator(
                        progress = { article.readProgress },
                        modifier = Modifier
                            .weight(1f)
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = extras.hairline.copy(alpha = 0.5f)
                    )
                    Text(
                        text = "${(article.readProgress * 100).toInt()}% read",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (article.isResearchPaper) {
                        TagPill("PAPER", emphasized = true)
                    }
                    article.tags.take(if (article.isResearchPaper) 1 else 2).forEach { TagPill(it) }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            haptics?.tick()
                            onQuickTake()
                        },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = "Quick Take",
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = {
                            haptics?.confirm()
                            onToggleSave()
                        },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = if (article.isSaved) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = "Save article",
                            modifier = Modifier.size(18.dp).scale(saveScale),
                            tint = if (article.isSaved) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ArticleMagazineLeadCard(
    article: Article,
    onClick: () -> Unit,
    onQuickTake: () -> Unit,
    onToggleSave: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extras = LocalCalmReadExtras.current
    val haptics = LocalCalmHaptics.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable {
                haptics?.tap()
                onClick()
            },
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = calmCardBorder()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            ArticleCoverImage(
                imageUrl = article.imageUrl,
                sourceName = article.sourceName,
                paletteHex = article.coverPaletteHex,
                width = 400.dp,
                height = 170.dp,
                cornerRadius = 12.dp,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SourceBadge(article.sourceName, article.sourceAccentHex)
                Text(
                    text = "${article.sourceName} · ${formatRelativeTime(article.publishedAt)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (article.isResearchPaper) TagPill("PAPER", emphasized = true)
            }
            Text(
                text = article.title,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = article.subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${article.readingMinutes} min read · ${article.author}",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (extras.isEInk) Color.Black else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row {
                    IconButton(onClick = { haptics?.tick(); onQuickTake() }, modifier = Modifier.size(34.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = "Quick Take",
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = { haptics?.confirm(); onToggleSave() }, modifier = Modifier.size(34.dp)) {
                        Icon(
                            imageVector = if (article.isSaved) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = "Save",
                            modifier = Modifier.size(18.dp),
                            tint = if (article.isSaved) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ArticleListRow(
    article: Article,
    onClick: () -> Unit,
    onToggleSave: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalCalmHaptics.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable {
                haptics?.tap()
                onClick()
            }
            .padding(vertical = 12.dp, horizontal = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (!article.isRead) {
                    SourceBadge(article.sourceName, article.sourceAccentHex)
                }
                Text(
                    text = "${article.sourceName} · ${formatRelativeTime(article.publishedAt)} · ${article.readingMinutes}m",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (article.isResearchPaper) TagPill("PAPER", emphasized = true)
            }
            Text(
                text = article.title,
                style = MaterialTheme.typography.titleMedium,
                color = if (article.isRead) MaterialTheme.colorScheme.onSurfaceVariant
                else MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        ArticleCoverImage(
            imageUrl = article.imageUrl,
            sourceName = article.sourceName,
            paletteHex = article.coverPaletteHex,
            width = 52.dp,
            height = 52.dp,
            cornerRadius = 9.dp
        )
        IconButton(onClick = { haptics?.confirm(); onToggleSave() }, modifier = Modifier.size(30.dp)) {
            Icon(
                imageVector = if (article.isSaved) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                contentDescription = "Save",
                modifier = Modifier.size(18.dp),
                tint = if (article.isSaved) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
