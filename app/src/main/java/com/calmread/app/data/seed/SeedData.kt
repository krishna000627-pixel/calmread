package com.calmread.app.data.seed

import com.calmread.app.data.local.FeedSourceEntity
import com.calmread.app.data.local.FolderEntity

object Encoding {
    const val SEP = "\u001F"
    fun join(list: List<String>): String = list.joinToString(SEP)
    fun split(encoded: String): List<String> =
        if (encoded.isEmpty()) emptyList() else encoded.split(SEP)
}

/**
 * 100% free, verified, non-paywalled RSS catalog focused on:
 * - Business & global economics
 * - Technology & engineering
 * - Open-access research & paper summaries (arXiv, ScienceDaily, Phys.org, Quanta, MIT News)
 */
object SeedData {
    val folders = listOf(
        FolderEntity("business", "Business", "💼", 0xFF2D5A4CL),
        FolderEntity("tech", "Tech", "⌘", 0xFF2F5575L),
        FolderEntity("research", "Research", "🔬", 0xFF6B4F43L),
        FolderEntity("knowledge", "Knowledge", "📚", 0xFF5A4E75L)
    )

    val feeds = listOf(
        // Business — Free & Non-Paywalled
        FeedSourceEntity(
            id = "f_bbc_biz",
            title = "BBC Business",
            description = "Global markets, companies & macroeconomic briefs",
            url = "https://feeds.bbci.co.uk/news/business/rss.xml",
            folderId = "business",
            siteUrl = "https://www.bbc.com/news/business",
            lastSyncedAt = 0L,
            badgeColorHex = 0xFF2D5A4CL,
            isEnabled = true,
            isResearchSource = false
        ),
        FeedSourceEntity(
            id = "f_npr_biz",
            title = "NPR Business",
            description = "Free reporting on trade, labor, finance & industry",
            url = "https://feeds.npr.org/1006/rss.xml",
            folderId = "business",
            siteUrl = "https://www.npr.org/sections/business",
            lastSyncedAt = 0L,
            badgeColorHex = 0xFF3E6B5EL,
            isEnabled = true,
            isResearchSource = false
        ),
        FeedSourceEntity(
            id = "f_conversation_biz",
            title = "The Conversation (Business)",
            description = "Researcher-written essays on economics & business",
            url = "https://theconversation.com/global/topics/business-10/articles.atom",
            folderId = "business",
            siteUrl = "https://theconversation.com",
            lastSyncedAt = 0L,
            badgeColorHex = 0xFF5C6B4EL,
            isEnabled = true,
            isResearchSource = true
        ),

        // Tech — Free & Non-Paywalled
        FeedSourceEntity(
            id = "f_arstechnica",
            title = "Ars Technica",
            description = "Deep tech, enterprise, policy & hardware reporting",
            url = "https://arstechnica.com/feed/",
            folderId = "tech",
            siteUrl = "https://arstechnica.com",
            lastSyncedAt = 0L,
            badgeColorHex = 0xFF8A4B2AL,
            isEnabled = true,
            isResearchSource = false
        ),
        FeedSourceEntity(
            id = "f_techcrunch",
            title = "TechCrunch",
            description = "Startups, AI tools, venture & product launches",
            url = "https://techcrunch.com/feed/",
            folderId = "tech",
            siteUrl = "https://techcrunch.com",
            lastSyncedAt = 0L,
            badgeColorHex = 0xFF2E6E52L,
            isEnabled = true,
            isResearchSource = false
        ),
        FeedSourceEntity(
            id = "f_verge",
            title = "The Verge",
            description = "Consumer tech, platforms & digital culture",
            url = "https://www.theverge.com/rss/index.xml",
            folderId = "tech",
            siteUrl = "https://www.theverge.com",
            lastSyncedAt = 0L,
            badgeColorHex = 0xFF2F5575L,
            isEnabled = false,
            isResearchSource = false
        ),
        FeedSourceEntity(
            id = "f_hn_best",
            title = "Hacker News Best",
            description = "Community-curated engineering & startup reads",
            url = "https://hnrss.org/best",
            folderId = "tech",
            siteUrl = "https://news.ycombinator.com",
            lastSyncedAt = 0L,
            badgeColorHex = 0xFFA45A2AL,
            isEnabled = true,
            isResearchSource = false
        ),

        // Free Research & Paper Summaries (Zero Paywalls)
        FeedSourceEntity(
            id = "f_arxiv_ai",
            title = "arXiv CS.AI",
            description = "Open-access AI research paper abstracts",
            url = "https://rss.arxiv.org/rss/cs.AI",
            folderId = "research",
            siteUrl = "https://arxiv.org/list/cs.AI/recent",
            lastSyncedAt = 0L,
            badgeColorHex = 0xFF6B3E44L,
            isEnabled = true,
            isResearchSource = true
        ),
        FeedSourceEntity(
            id = "f_arxiv_lg",
            title = "arXiv Machine Learning",
            description = "Latest open-access cs.LG preprints & abstracts",
            url = "https://rss.arxiv.org/rss/cs.LG",
            folderId = "research",
            siteUrl = "https://arxiv.org/list/cs.LG/recent",
            lastSyncedAt = 0L,
            badgeColorHex = 0xFF7A4E58L,
            isEnabled = false,
            isResearchSource = true
        ),
        FeedSourceEntity(
            id = "f_sciencedaily_sci",
            title = "ScienceDaily (Top Science)",
            description = "Clear digest summaries of peer-reviewed studies",
            url = "https://www.sciencedaily.com/rss/top/science.xml",
            folderId = "research",
            siteUrl = "https://www.sciencedaily.com",
            lastSyncedAt = 0L,
            badgeColorHex = 0xFF4F5D75L,
            isEnabled = true,
            isResearchSource = true
        ),
        FeedSourceEntity(
            id = "f_sciencedaily_tech",
            title = "ScienceDaily (Tech Papers)",
            description = "Engineering & computing study summaries",
            url = "https://www.sciencedaily.com/rss/top/technology.xml",
            folderId = "research",
            siteUrl = "https://www.sciencedaily.com/news/computers_math/",
            lastSyncedAt = 0L,
            badgeColorHex = 0xFF3A5A78L,
            isEnabled = false,
            isResearchSource = true
        ),
        FeedSourceEntity(
            id = "f_phys",
            title = "Phys.org",
            description = "Peer-reviewed physics, tech & earth breakthroughs",
            url = "https://phys.org/rss-feed/",
            folderId = "research",
            siteUrl = "https://phys.org",
            lastSyncedAt = 0L,
            badgeColorHex = 0xFF3B6064L,
            isEnabled = true,
            isResearchSource = true
        ),
        FeedSourceEntity(
            id = "f_quanta",
            title = "Quanta Magazine",
            description = "Deep explanatory summaries of math, physics & CS",
            url = "https://api.quantamagazine.org/feed/",
            folderId = "research",
            siteUrl = "https://www.quantamagazine.org",
            lastSyncedAt = 0L,
            badgeColorHex = 0xFF6D4C6BL,
            isEnabled = true,
            isResearchSource = true
        ),
        FeedSourceEntity(
            id = "f_mit_research",
            title = "MIT News (Research)",
            description = "Open summaries of new MIT lab papers & findings",
            url = "https://news.mit.edu/rss/research",
            folderId = "research",
            siteUrl = "https://news.mit.edu/topic/research",
            lastSyncedAt = 0L,
            badgeColorHex = 0xFF5A4E44L,
            isEnabled = true,
            isResearchSource = true
        ),

        // Knowledge, Essays & Substack (100% Free Public Feeds)
        FeedSourceEntity(
            id = "f_bytebytego",
            title = "ByteByteGo (Substack)",
            description = "Visual essays on system design & software architecture",
            url = "https://blog.bytebytego.com/feed",
            folderId = "knowledge",
            siteUrl = "https://blog.bytebytego.com",
            lastSyncedAt = 0L,
            badgeColorHex = 0xFF4F5D75L,
            isEnabled = true,
            isResearchSource = false
        ),
        FeedSourceEntity(
            id = "f_oneusefulthing",
            title = "One Useful Thing (Substack)",
            description = "Ethan Mollick's clear essays on AI research & work",
            url = "https://www.oneusefulthing.org/feed",
            folderId = "knowledge",
            siteUrl = "https://www.oneusefulthing.org",
            lastSyncedAt = 0L,
            badgeColorHex = 0xFF5A4E75L,
            isEnabled = true,
            isResearchSource = true
        ),
        FeedSourceEntity(
            id = "f_experimental_history",
            title = "Experimental History (Substack)",
            description = "Witty, sharp essays on psychology & real science",
            url = "https://www.experimental-history.com/feed",
            folderId = "knowledge",
            siteUrl = "https://www.experimental-history.com",
            lastSyncedAt = 0L,
            badgeColorHex = 0xFF7B5040L,
            isEnabled = true,
            isResearchSource = false
        ),
        FeedSourceEntity(
            id = "f_farnam_street",
            title = "Farnam Street",
            description = "Mental models, clear thinking & timeless wisdom",
            url = "https://fs.blog/feed/",
            folderId = "knowledge",
            siteUrl = "https://fs.blog",
            lastSyncedAt = 0L,
            badgeColorHex = 0xFF3E6B5EL,
            isEnabled = true,
            isResearchSource = false
        ),
        FeedSourceEntity(
            id = "f_aeon",
            title = "Aeon Essays",
            description = "Thoughtful long-form essays on science & philosophy",
            url = "https://aeon.co/feed.rss",
            folderId = "knowledge",
            siteUrl = "https://aeon.co",
            lastSyncedAt = 0L,
            badgeColorHex = 0xFF6D4C6BL,
            isEnabled = true,
            isResearchSource = false
        ),
        FeedSourceEntity(
            id = "f_ben_evans",
            title = "Benedict Evans",
            description = "Weekly essays on tech strategy & big shifts",
            url = "https://www.ben-evans.com/benedictevans?format=rss",
            folderId = "knowledge",
            siteUrl = "https://www.ben-evans.com",
            lastSyncedAt = 0L,
            badgeColorHex = 0xFF2F5575L,
            isEnabled = false,
            isResearchSource = false
        ),
        FeedSourceEntity(
            id = "f_the_diff",
            title = "The Diff (Substack)",
            description = "Inflections in finance, startups & technology",
            url = "https://www.thediff.co/feed",
            folderId = "knowledge",
            siteUrl = "https://www.thediff.co",
            lastSyncedAt = 0L,
            badgeColorHex = 0xFF2D5A4CL,
            isEnabled = false,
            isResearchSource = false
        ),
        FeedSourceEntity(
            id = "f_noema",
            title = "Noema Magazine",
            description = "Essays on science, geopolitics & emerging tech",
            url = "https://www.noemamag.com/feed/",
            folderId = "knowledge",
            siteUrl = "https://www.noemamag.com",
            lastSyncedAt = 0L,
            badgeColorHex = 0xFF4F4A3EL,
            isEnabled = false,
            isResearchSource = false
        )
    )
}
