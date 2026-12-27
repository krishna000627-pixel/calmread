package com.calmread.app.data.repository

import com.calmread.app.data.local.ArticleEntity
import com.calmread.app.data.local.StoryClusterEntity
import java.util.Locale
import kotlin.math.abs

/**
 * Lightweight on-device clustering engine that groups real incoming RSS articles
 * covering the same unfolding topic within a 72-hour window into chronological Story Timelines.
 */
object StoryClusterer {
    private const val WINDOW_MS = 72L * 3_600_000L

    private val stopWords = setOf(
        "the", "and", "for", "with", "that", "this", "from", "are", "was", "were", "has", "have",
        "had", "will", "would", "could", "should", "about", "into", "over", "after", "before",
        "between", "more", "most", "new", "how", "why", "what", "when", "where", "who", "says",
        "said", "report", "reports", "study", "paper", "finds", "found", "shows", "using", "based",
        "make", "makes", "could", "than", "their", "they", "them", "your", "our", "out", "now"
    )

    data class ClusterResult(
        val clusters: List<StoryClusterEntity>,
        val assignments: Map<String, String?>
    )

    fun cluster(articles: List<ArticleEntity>): ClusterResult {
        val recent = articles.sortedByDescending { it.publishedAt }.take(120)
        val tokenMap = recent.associate { it.id to tokenize(it.title) }
        val assigned = mutableMapOf<String, String?>()
        val clusters = mutableListOf<StoryClusterEntity>()
        val used = mutableSetOf<String>()

        for (i in recent.indices) {
            val seed = recent[i]
            if (seed.id in used) continue
            val seedTokens = tokenMap[seed.id].orEmpty()
            if (seedTokens.size < 2) continue

            val group = mutableListOf(seed)
            for (j in i + 1 until recent.size) {
                val cand = recent[j]
                if (cand.id in used) continue
                if (abs(seed.publishedAt - cand.publishedAt) > WINDOW_MS) continue
                if (cand.sourceName == seed.sourceName && group.size == 1) continue

                val candTokens = tokenMap[cand.id].orEmpty()
                if (isSimilar(seedTokens, candTokens)) {
                    group.add(cand)
                }
            }

            if (group.size >= 2) {
                val clusterId = "live_${seed.id.take(8)}"
                group.forEach {
                    used.add(it.id)
                    assigned[it.id] = clusterId
                }
                val lead = group.maxByOrNull { it.publishedAt } ?: seed
                val sources = group.map { it.sourceName }.distinct()
                clusters.add(
                    StoryClusterEntity(
                        id = clusterId,
                        title = lead.title,
                        summary = "${sources.size} sources tracking this development: ${sources.joinToString(", ")}.",
                        categoryTag = lead.folderId.replaceFirstChar { it.uppercase(Locale.ENGLISH) },
                        folderId = lead.folderId,
                        accentHex = lead.sourceAccentHex,
                        updatedAt = lead.publishedAt
                    )
                )
            }
        }

        // Clear cluster assignment for ungrouped articles
        recent.forEach { if (it.id !in used) assigned[it.id] = null }

        return ClusterResult(clusters, assigned)
    }

    private fun tokenize(title: String): Set<String> =
        title.lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .split(Regex("\\s+"))
            .filter { it.length >= 4 && it !in stopWords }
            .toSet()

    private fun isSimilar(a: Set<String>, b: Set<String>): Boolean {
        if (a.isEmpty() || b.isEmpty()) return false
        val shared = a.intersect(b)
        if (shared.size >= 3) return true
        val jaccard = shared.size.toDouble() / a.union(b).size.toDouble()
        return shared.size >= 2 && jaccard >= 0.28
    }
}
