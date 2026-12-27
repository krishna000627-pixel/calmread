package com.calmread.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.calmread.app.domain.model.FeedLayout
import com.calmread.app.ui.theme.LocalCalmReadExtras

@Composable
fun rememberSkeletonBrush(): Brush {
    val extras = LocalCalmReadExtras.current
    val base = MaterialTheme.colorScheme.surfaceVariant
    if (extras.isEInk) {
        return Brush.linearGradient(listOf(Color(0xFFEEEEEE), Color(0xFFEEEEEE)))
    }
    val highlight = if (extras.isDark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.80f)
    val baseTrack = if (extras.isDark) Color.White.copy(alpha = 0.08f) else base.copy(alpha = 0.78f)
    val transition = rememberInfiniteTransition(label = "skeleton_shimmer")
    val xOffset by transition.animateFloat(
        initialValue = -300f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_x"
    )
    return Brush.linearGradient(
        colors = listOf(baseTrack, highlight, baseTrack),
        start = Offset(xOffset, 0f),
        end = Offset(xOffset + 320f, 120f)
    )
}

@Composable
private fun Bone(
    modifier: Modifier,
    brush: Brush,
    radius: Dp = 6.dp
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(radius))
            .background(brush)
    )
}

@Composable
fun FeedSkeletonList(
    layout: FeedLayout,
    count: Int = 4,
    modifier: Modifier = Modifier
) {
    val brush = rememberSkeletonBrush()
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (layout == FeedLayout.LIST) 2.dp else 14.dp)
    ) {
        repeat(count) { idx ->
            when (layout) {
                FeedLayout.CARD -> ArticleCardSkeleton(brush)
                FeedLayout.MAGAZINE -> if (idx == 0) MagazineLeadSkeleton(brush) else ArticleCardSkeleton(brush)
                FeedLayout.LIST -> {
                    ArticleListRowSkeleton(brush)
                    CalmDivider()
                }
            }
        }
    }
}

@Composable
private fun ArticleCardSkeleton(brush: Brush) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = calmCardBorder()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Bone(Modifier.width(128.dp).height(12.dp), brush)
                Bone(Modifier.width(42.dp).height(12.dp), brush)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Bone(Modifier.fillMaxWidth().height(18.dp), brush)
                    Bone(Modifier.fillMaxWidth(0.82f).height(18.dp), brush)
                    Spacer(Modifier.height(2.dp))
                    Bone(Modifier.fillMaxWidth(0.95f).height(12.dp), brush)
                    Bone(Modifier.fillMaxWidth(0.65f).height(12.dp), brush)
                }
                Bone(Modifier.size(76.dp), brush, radius = 12.dp)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Bone(Modifier.width(60.dp).height(20.dp), brush)
                Bone(Modifier.width(48.dp).height(20.dp), brush)
            }
        }
    }
}

@Composable
private fun MagazineLeadSkeleton(brush: Brush) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = calmCardBorder()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Bone(Modifier.fillMaxWidth().height(160.dp), brush, radius = 12.dp)
            Bone(Modifier.width(130.dp).height(12.dp), brush)
            Bone(Modifier.fillMaxWidth().height(22.dp), brush)
            Bone(Modifier.fillMaxWidth(0.75f).height(22.dp), brush)
            Bone(Modifier.fillMaxWidth().height(13.dp), brush)
        }
    }
}

@Composable
private fun ArticleListRowSkeleton(brush: Brush) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp, horizontal = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Bone(Modifier.width(120.dp).height(10.dp), brush)
            Bone(Modifier.fillMaxWidth().height(15.dp), brush)
            Bone(Modifier.fillMaxWidth(0.7f).height(15.dp), brush)
        }
        Bone(Modifier.size(54.dp), brush, radius = 9.dp)
    }
}

@Composable
fun ReaderBodySkeleton(modifier: Modifier = Modifier) {
    val brush = rememberSkeletonBrush()
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Bone(Modifier.fillMaxWidth().height(14.dp), brush)
        Bone(Modifier.fillMaxWidth(0.96f).height(14.dp), brush)
        Bone(Modifier.fillMaxWidth(0.88f).height(14.dp), brush)
        Bone(Modifier.fillMaxWidth(0.62f).height(14.dp), brush)
    }
}

@Composable
fun InlineTranslationSkeleton(modifier: Modifier = Modifier) {
    val brush = rememberSkeletonBrush()
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Bone(Modifier.fillMaxWidth(0.94f).height(12.dp), brush)
        Bone(Modifier.fillMaxWidth(0.68f).height(12.dp), brush)
    }
}
