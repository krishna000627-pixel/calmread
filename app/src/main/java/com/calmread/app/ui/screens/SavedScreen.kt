package com.calmread.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.calmread.app.domain.model.Article
import com.calmread.app.ui.components.ArticleCardView
import com.calmread.app.ui.components.CalmDivider
import com.calmread.app.ui.components.SwipeableArticleContainer

@Composable
fun SavedScreen(
    articles: List<Article>,
    onOpenArticle: (Article) -> Unit,
    onQuickTake: (Article) -> Unit,
    onToggleSave: (Article) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            Text(
                text = "Saved",
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "${articles.size} articles ready offline & EPUB export",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        CalmDivider()

        if (articles.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Nothing tucked away yet.",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Swipe right on any story in your feed to save it here for calm evening reading or Kindle export.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 100.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(articles, key = { it.id }) { article ->
                    SwipeableArticleContainer(
                        isSaved = article.isSaved,
                        onSwipeQuickTake = { onQuickTake(article) },
                        onSwipeToggleSave = { onToggleSave(article) }
                    ) {
                        ArticleCardView(
                            article = article,
                            onClick = { onOpenArticle(article) },
                            onQuickTake = { onQuickTake(article) },
                            onToggleSave = { onToggleSave(article) }
                        )
                    }
                }
            }
        }
    }
}
