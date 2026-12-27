package com.calmread.app.data.network

import com.calmread.app.domain.model.TranslationDirection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/**
 * Provides tap-to-reveal inline English <-> Hindi paragraph translation for live RSS articles.
 * Seeded offline articles already carry curated high-accuracy Hindi translations in Room.
 */
class TranslationService(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()
) {
    suspend fun translateParagraph(
        text: String,
        direction: TranslationDirection
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val encodedText = URLEncoder.encode(text.take(480), Charsets.UTF_8.name())
            val langPair = "${direction.sourceCode}|${direction.targetCode}"
            val url = "https://api.mymemory.translated.net/get?q=$encodedText&langpair=$langPair"

            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "CalmRead/1.0")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) error("Translation unavailable (${response.code})")
                val body = response.body?.string().orEmpty()
                val json = JSONObject(body)
                val translated = json.optJSONObject("responseData")
                    ?.optString("translatedText")
                    ?.trim()
                    .orEmpty()
                if (translated.isBlank()) error("No translation returned")
                translated
            }
        }
    }
}
