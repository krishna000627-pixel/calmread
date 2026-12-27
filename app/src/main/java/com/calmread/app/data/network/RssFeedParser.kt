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
    val publishedAt: Long,
    val paragraphs: List<String>,
    val tags: List<String>
)

data class ParsedFeedResult(
    val feedTitle: String,
    val siteUrl: String,
    val items: List<ParsedRssArticle>
)

class RssFeedParser(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()
) {
    suspend fun fetchAndParse(feedUrl: String): Result<ParsedFeedResult> = withContext(Dispatchers.IO) {
        runCatching {
            val request = Request.Builder()
                .url(feedUrl.trim())
                .header("User-Agent", "CalmRead/1.0 (+Android RSS Reader)")
                .header("Accept", "application/rss+xml, application/atom+xml, application/xml, text/xml")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("Feed returned HTTP ${response.code}")
                }
                val xml = response.body?.string().orEmpty()
                if (xml.isBlank()) error("Empty response from feed")
                parseXml(xml, feedUrl)
            }
        }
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
                        itemTags.clear()
                    } else if (currentTag == "link") {
                        val href = parser.getAttributeValue(null, "href")
                        val rel = parser.getAttributeValue(null, "rel")
                        if (inItem) {
                            if (!href.isNullOrBlank() && (rel.isNullOrBlank() || rel == "alternate")) {
                                itemLink = href
                            }
                        } else if (!href.isNullOrBlank() && (rel.isNullOrBlank() || rel == "alternate")) {
                            siteUrl = href
                        }
                    } else if (inItem && currentTag == "category") {
                        val term = parser.getAttributeValue(null, "term")
                        if (!term.isNullOrBlank()) itemTags.add(term.trim())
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
                        val paragraphs = extractParagraphs(richBody)
                        val subtitle = cleanPlainText(itemSummary)
                            .ifBlank { paragraphs.firstOrNull().orEmpty() }
                            .take(180)
                        val finalLink = itemLink.ifBlank { fallbackUrl }
                        val id = stableHash("$finalLink|$cleanTitle")

                        items.add(
                            ParsedRssArticle(
                                id = id,
                                title = cleanTitle,
                                subtitle = subtitle,
                                author = itemAuthor.ifBlank { feedTitle.ifBlank { "Staff Reporter" } },
                                url = finalLink,
                                publishedAt = parseDate(itemDateRaw),
                                paragraphs = if (paragraphs.isEmpty()) listOf(subtitle.ifBlank { cleanTitle }) else paragraphs,
                                tags = itemTags.distinct().take(3)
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
            siteUrl = siteUrl,
            items = items.take(20)
        )
    }

    private fun extractParagraphs(rawHtml: String): List<String> {
        if (rawHtml.isBlank()) return emptyList()
        val doc = Jsoup.parseBodyFragment(rawHtml)
        doc.select("script, style, nav, footer, aside, iframe, form").remove()
        val blocks = doc.select("p, blockquote, li")
            .map { it.text().trim() }
            .filter { it.length >= 25 }
        if (blocks.isNotEmpty()) return blocks.take(40)
        val plain = doc.text().trim()
        return plain.split(Regex("(?<=\\.)\\s+(?=[A-Z])"))
            .chunked(2)
            .map { it.joinToString(" ").trim() }
            .filter { it.isNotBlank() }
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
}
