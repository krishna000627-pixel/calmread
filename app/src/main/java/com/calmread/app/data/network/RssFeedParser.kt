package com.calmread.app.data.network

import android.util.Xml
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.Jsoup
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

data class ParsedRssArticle(
    val id: String,
    val title: String,
    val subtitle: String,
    val author: String,
    val url: String,
    val imageUrl: String?,
    val publishedAt: Long,
    val paragraphs: List<String>,
    val tags: List<String>
)

data class ParsedFeedResult(
    val feedTitle: String,
    val resolvedFeedUrl: String,
    val siteUrl: String,
    val items: List<ParsedRssArticle>
)

class RssFeedParser(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()
) {
    suspend fun fetchAndParse(feedUrl: String, allowAutoDiscovery: Boolean = false): Result<ParsedFeedResult> =
        withContext(Dispatchers.IO) {
            runCatching {
                val rawBody = fetchText(feedUrl.trim())
                val looksXml = rawBody.trimStart('\uFEFF', ' ', '\n', '\r', '\t').let {
                    it.startsWith("<?xml") || it.contains("<rss", ignoreCase = true) ||
                        it.contains("<feed", ignoreCase = true) || it.contains("<rdf:RDF", ignoreCase = true)
                }

                if (!looksXml && allowAutoDiscovery) {
                    val discovered = discoverFeedUrl(rawBody, feedUrl.trim())
                        ?: error("No RSS or Atom feed found at that URL")
                    val discoveredBody = fetchText(discovered)
                    return@runCatching parseXml(discoveredBody, discovered)
                }

                if (!looksXml) error("URL did not return valid RSS/Atom XML")
                parseXml(rawBody, feedUrl.trim())
            }
        }

    private fun fetchText(url: String): String {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "CalmRead/1.1 (+Android Calm RSS Reader)")
            .header("Accept", "application/rss+xml, application/atom+xml, application/xml, text/xml, text/html;q=0.8")
            .build()

        return client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("HTTP ${response.code}")
            val body = response.body?.string().orEmpty()
            if (body.isBlank()) error("Empty response")
            body
        }
    }

    private fun discoverFeedUrl(html: String, baseUrl: String): String? {
        val doc = Jsoup.parse(html, baseUrl)
        val link = doc.selectFirst(
            "link[rel=alternate][type=application/rss+xml], " +
                "link[rel=alternate][type=application/atom+xml], " +
                "link[rel=alternate][type=application/rdf+xml]"
        ) ?: return null
        return link.absUrl("href").takeIf { it.isNotBlank() }
    }

    internal fun parseXml(xml: String, fallbackUrl: String): ParsedFeedResult {
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(StringReader(xml.trimStart('\uFEFF', ' ', '\n', '\r', '\t')))

        var feedTitle = ""
        var siteUrl = fallbackUrl
        val items = mutableListOf<ParsedRssArticle>()

        var inItem = false
        var isAtomEntry = false
        var currentTag = ""

        var itemTitle = ""
        var itemLink = ""
        var itemAuthor = ""
        var itemDateRaw = ""
        var itemSummary = ""
        var itemContent = ""
        var itemImageUrl: String? = null
        val itemTags = mutableListOf<String>()

        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    currentTag = parser.name.lowercase(Locale.ROOT)
                    if (currentTag == "item" || currentTag == "entry") {
                        inItem = true
                        isAtomEntry = currentTag == "entry"
                        itemTitle = ""
                        itemLink = ""
                        itemAuthor = ""
                        itemDateRaw = ""
                        itemSummary = ""
                        itemContent = ""
                        itemImageUrl = null
                        itemTags.clear()
                    } else if (currentTag == "link") {
                        val href = parser.getAttributeValue(null, "href")
                        val rel = parser.getAttributeValue(null, "rel")
                        val type = parser.getAttributeValue(null, "type")
                        if (inItem) {
                            if (!href.isNullOrBlank() && type?.startsWith("image/") == true && itemImageUrl == null) {
                                itemImageUrl = sanitizeImageUrl(href)
                            } else if (!href.isNullOrBlank() && (rel.isNullOrBlank() || rel == "alternate")) {
                                itemLink = href
                            }
                        } else if (!href.isNullOrBlank() && (rel.isNullOrBlank() || rel == "alternate")) {
                            siteUrl = href
                        }
                    } else if (inItem) {
                        when (currentTag) {
                            "category" -> {
                                val term = parser.getAttributeValue(null, "term")
                                if (!term.isNullOrBlank()) itemTags.add(term.trim())
                            }
                            "media:content", "media:thumbnail" -> {
                                if (itemImageUrl == null) {
                                    val medium = parser.getAttributeValue(null, "medium")
                                    val type = parser.getAttributeValue(null, "type")
                                    val url = parser.getAttributeValue(null, "url")
                                    if (!url.isNullOrBlank() &&
                                        (medium == null || medium == "image") &&
                                        (type == null || type.startsWith("image/"))
                                    ) {
                                        itemImageUrl = sanitizeImageUrl(url)
                                    }
                                }
                            }
                            "enclosure" -> {
                                if (itemImageUrl == null) {
                                    val type = parser.getAttributeValue(null, "type").orEmpty()
                                    val url = parser.getAttributeValue(null, "url")
                                    if (!url.isNullOrBlank() && type.startsWith("image/")) {
                                        itemImageUrl = sanitizeImageUrl(url)
                                    }
                                }
                            }
                        }
                    }
                }

                XmlPullParser.TEXT -> {
                    val text = parser.text?.trim().orEmpty()
                    if (text.isNotEmpty()) {
                        if (!inItem) {
                            when (currentTag) {
                                "title" -> if (feedTitle.isBlank()) feedTitle = cleanPlainText(text)
                                "link" -> if (siteUrl == fallbackUrl) siteUrl = text
                            }
                        } else {
                            when (currentTag) {
                                "title" -> itemTitle += text
                                "link" -> if (itemLink.isBlank()) itemLink = text
                                "author", "dc:creator", "name" -> if (itemAuthor.isBlank()) itemAuthor = cleanPlainText(text)
                                "pubdate", "published", "updated", "dc:date" -> if (itemDateRaw.isBlank()) itemDateRaw = text
                                "description", "summary" -> itemSummary += text
                                "content:encoded", "content" -> itemContent += text
                                "category" -> if (!isAtomEntry) itemTags.add(cleanPlainText(text))
                            }
                        }
                    }
                }

                XmlPullParser.END_TAG -> {
                    val endName = parser.name.lowercase(Locale.ROOT)
                    if (inItem && (endName == "item" || endName == "entry")) {
                        val cleanTitle = cleanPlainText(itemTitle).ifBlank { "Untitled Article" }
                        val richBody = if (itemContent.length > itemSummary.length) itemContent else itemSummary
                        if (itemImageUrl == null) {
                            itemImageUrl = extractFirstImage(richBody) ?: extractFirstImage(itemSummary)
                        }
                        val rawSummaryText = cleanPlainText(itemSummary)
                        val hnClean = parseHackerNewsMeta(rawSummaryText)
                        val paragraphs = if (hnClean != null) {
                            listOfNotNull(
                                hnClean.summaryLine,
                                hnClean.commentsUrl?.let { "Discussion: $it" }
                            )
                        } else {
                            extractParagraphs(richBody)
                        }
                        val subtitle = when {
                            hnClean != null -> hnClean.summaryLine
                            else -> rawSummaryText
                                .replace(Regex("^arXiv:\\S+\\s*Announce Type:[^.]*\\.?\\s*Abstract:\\s*", RegexOption.IGNORE_CASE), "")
                                .ifBlank { paragraphs.firstOrNull().orEmpty() }
                                .take(200)
                        }
                        val finalLink = hnClean?.articleUrl ?: itemLink.ifBlank { fallbackUrl }
                        val id = stableHash("$finalLink|$cleanTitle")

                        items.add(
                            ParsedRssArticle(
                                id = id,
                                title = cleanTitle,
                                subtitle = subtitle,
                                author = itemAuthor.ifBlank { feedTitle.ifBlank { "Staff Reporter" } }.take(64),
                                url = finalLink,
                                imageUrl = itemImageUrl,
                                publishedAt = parseDate(itemDateRaw),
                                paragraphs = if (paragraphs.isEmpty()) listOf(subtitle.ifBlank { cleanTitle }) else paragraphs,
                                tags = itemTags.distinct().filter { it.length in 2..20 }.take(3)
                            )
                        )
                        inItem = false
                    }
                    currentTag = ""
                }
            }
            eventType = parser.next()
        }

        return ParsedFeedResult(
            feedTitle = feedTitle.ifBlank { "RSS Feed" },
            resolvedFeedUrl = fallbackUrl,
            siteUrl = siteUrl,
            items = items.take(18)
        )
    }

    private fun extractFirstImage(rawHtml: String): String? {
        if (rawHtml.isBlank() || !rawHtml.contains("<img", ignoreCase = true)) return null
        val doc = Jsoup.parseBodyFragment(rawHtml)
        for (img in doc.select("img")) {
            val src = img.attr("src").ifBlank { img.attr("data-src") }
            val widthAttr = img.attr("width").toIntOrNull()
            if (widthAttr != null && widthAttr < 80) continue
            val clean = sanitizeImageUrl(src)
            if (clean != null) return clean
        }
        return null
    }

    private fun sanitizeImageUrl(raw: String): String? {
        val url = raw.trim()
        if (!url.startsWith("http://") && !url.startsWith("https://")) return null
        val lower = url.lowercase(Locale.ROOT)
        val blocked = listOf("pixel", "spacer", "1x1", "doubleclick", "tracking", "feedburner", "ads/", "badge")
        if (blocked.any { lower.contains(it) }) return null
        return url.replace("http://", "https://")
    }

    private fun extractParagraphs(rawHtml: String): List<String> {
        if (rawHtml.isBlank()) return emptyList()
        val cleanedHtml = rawHtml
            .replace(Regex("arXiv:\\S+\\s*Announce Type:.*?Abstract:\\s*", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), "")
        val doc = Jsoup.parseBodyFragment(cleanedHtml)
        doc.select("script, style, nav, footer, aside, iframe, form, figure, figcaption").remove()
        val blocks = doc.select("p, blockquote, li")
            .map { it.text().trim() }
            .filter { it.length >= 25 }
        if (blocks.isNotEmpty()) return blocks.take(45)
        val plain = doc.text().trim()
        if (plain.isBlank()) return emptyList()
        return plain.split(Regex("(?<=\\.)\\s+(?=[A-Z])"))
            .chunked(2)
            .map { it.joinToString(" ").trim() }
            .filter { it.length >= 20 }
    }

    private fun cleanPlainText(raw: String): String =
        Jsoup.parseBodyFragment(raw).text().trim()

    private fun parseDate(raw: String): Long {
        if (raw.isBlank()) return System.currentTimeMillis()
        val patterns = listOf(
            "EEE, dd MMM yyyy HH:mm:ss Z",
            "EEE, dd MMM yyyy HH:mm:ss zzz",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
            "yyyy-MM-dd HH:mm:ss"
        )
        for (pattern in patterns) {
            val sdf = SimpleDateFormat(pattern, Locale.ENGLISH).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            runCatching { return sdf.parse(raw)?.time ?: return@runCatching }
        }
        return System.currentTimeMillis()
    }

    private fun stableHash(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return digest.take(8).joinToString("") { "%02x".format(it) }
    }

    private data class HnCleanMeta(
        val articleUrl: String?,
        val commentsUrl: String?,
        val summaryLine: String
    )

    private fun parseHackerNewsMeta(summary: String): HnCleanMeta? {
        if (!summary.contains("Article URL:", ignoreCase = true) ||
            !summary.contains("Comments URL:", ignoreCase = true)
        ) return null

        val articleUrl = Regex("Article URL:\\s*(https?://\\S+)", RegexOption.IGNORE_CASE)
            .find(summary)?.groupValues?.getOrNull(1)
        val commentsUrl = Regex("Comments URL:\\s*(https?://\\S+)", RegexOption.IGNORE_CASE)
            .find(summary)?.groupValues?.getOrNull(1)
        val points = Regex("Points:\\s*(\\d+)", RegexOption.IGNORE_CASE)
            .find(summary)?.groupValues?.getOrNull(1)
        val comments = Regex("Comments:\\s*(\\d+)", RegexOption.IGNORE_CASE)
            .find(summary)?.groupValues?.getOrNull(1)
        val domain = articleUrl?.let { url ->
            runCatching { java.net.URI(url).host?.removePrefix("www.") }.getOrNull()
        }

        val parts = buildList {
            if (!domain.isNullOrBlank()) add(domain)
            if (!points.isNullOrBlank()) add("$points pts")
            if (!comments.isNullOrBlank()) add("$comments comments")
        }
        return HnCleanMeta(
            articleUrl = articleUrl,
            commentsUrl = commentsUrl,
            summaryLine = if (parts.isNotEmpty()) parts.joinToString(" · ") else "Linked community story"
        )
    }
}
