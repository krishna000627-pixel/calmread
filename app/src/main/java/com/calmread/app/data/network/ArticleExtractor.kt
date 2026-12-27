package com.calmread.app.data.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.Jsoup
import java.util.concurrent.TimeUnit

/**
 * Strips ads, sidebars, cookie banners, and site clutter from a live web article,
 * returning clean typography-ready paragraphs for CalmRead's distraction-free mode.
 */
class ArticleExtractor(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()
) {
    suspend fun extractParagraphs(articleUrl: String): Result<List<String>> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url(articleUrl)
                .header("User-Agent", "CalmRead/1.0 (+Distraction-Free Reader)")
                .build()

            client.newCall(req).execute().use { response ->
                if (!response.isSuccessful) error("Article HTTP ${response.code}")
                val html = response.body?.string().orEmpty()
                val doc = Jsoup.parse(html, articleUrl)
                doc.select(
                    "script, style, nav, header, footer, aside, form, iframe, noscript, " +
                        ".ad, .ads, .advertisement, .newsletter, .subscribe, .social-share, " +
                        ".comments, .cookie-banner, [role=complementary], [role=banner]"
                ).remove()

                val root = doc.selectFirst("article")
                    ?: doc.selectFirst("main")
                    ?: doc.selectFirst("[role=main]")
                    ?: doc.body()

                val paragraphs = root.select("p, blockquote, h2, h3")
                    .map { it.text().trim() }
                    .filter { it.length >= 30 }
                    .distinct()

                if (paragraphs.isEmpty()) error("No readable article text found")
                paragraphs.take(60)
            }
        }
    }
}
