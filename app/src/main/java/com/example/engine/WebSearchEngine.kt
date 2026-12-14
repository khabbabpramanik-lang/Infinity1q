package com.example.engine

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class SearchResultItem(
    val title: String,
    val snippet: String,
    val url: String,
    val engine: String
)

enum class SearchEngineOption(val id: String, val label: String) {
    ALL("ALL", "All Engines (Google, Yahoo, Wiki, DDG)"),
    GOOGLE("GOOGLE", "Google + Web"),
    YAHOO("YAHOO", "Yahoo + Web"),
    BING("BING", "Bing + Web"),
    WIKIPEDIA("WIKIPEDIA", "Wikipedia + Knowledge")
}

class WebSearchEngine {
    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    suspend fun search(query: String, engine: SearchEngineOption): List<SearchResultItem> =
        withContext(Dispatchers.IO) {
            val encoded = URLEncoder.encode(query.trim(), "UTF-8")
            val results = mutableListOf<SearchResultItem>()

            // 1. DuckDuckGo Instant Answer JSON API (fast, structured)
            runCatching {
                val req = Request.Builder()
                    .url("https://api.duckduckgo.com/?q=$encoded&format=json&no_html=1&skip_disambig=1")
                    .header("User-Agent", "OmniAI-Android/1.0")
                    .build()
                client.newCall(req).execute().use { resp ->
                    val body = resp.body?.string().orEmpty()
                    if (resp.isSuccessful && body.isNotBlank()) {
                        val json = JSONObject(body)
                        val abstractText = json.optString("AbstractText")
                        val abstractUrl = json.optString("AbstractURL")
                        val heading = json.optString("Heading")
                        if (abstractText.isNotBlank()) {
                            results += SearchResultItem(
                                title = heading.ifBlank { query },
                                snippet = abstractText,
                                url = abstractUrl.ifBlank { "https://duckduckgo.com/?q=$encoded" },
                                engine = "DuckDuckGo"
                            )
                        }
                        val related = json.optJSONArray("RelatedTopics") ?: JSONArray()
                        for (i in 0 until minOf(4, related.length())) {
                            val obj = related.optJSONObject(i) ?: continue
                            val text = obj.optString("Text")
                            val firstUrl = obj.optString("FirstURL")
                            if (text.isNotBlank() && firstUrl.isNotBlank()) {
                                results += SearchResultItem(
                                    title = text.substringBefore(" - ").take(80),
                                    snippet = text,
                                    url = firstUrl,
                                    engine = "DuckDuckGo"
                                )
                            }
                        }
                    }
                }
            }

            // 2. Wikipedia OpenSearch API (encyclopedic & technical facts)
            runCatching {
                val req = Request.Builder()
                    .url("https://en.wikipedia.org/w/api.php?action=opensearch&search=$encoded&limit=4&namespace=0&format=json")
                    .header("User-Agent", "OmniAI-Android/1.0")
                    .build()
                client.newCall(req).execute().use { resp ->
                    val body = resp.body?.string().orEmpty()
                    if (resp.isSuccessful && body.startsWith("[")) {
                        val root = JSONArray(body)
                        val titles = root.optJSONArray(1) ?: JSONArray()
                        val descriptions = root.optJSONArray(2) ?: JSONArray()
                        val urls = root.optJSONArray(3) ?: JSONArray()
                        for (i in 0 until titles.length()) {
                            val title = titles.optString(i)
                            val desc = descriptions.optString(i)
                            val link = urls.optString(i)
                            if (title.isNotBlank() && link.isNotBlank()) {
                                results += SearchResultItem(
                                    title = title,
                                    snippet = desc.ifBlank { "Wikipedia reference article for $title" },
                                    url = link,
                                    engine = "Wikipedia"
                                )
                            }
                        }
                    }
                }
            }

            // 3. Direct search engine deep-links for Google, Yahoo, Bing, GitHub
            when (engine) {
                SearchEngineOption.GOOGLE -> results += SearchResultItem(
                    title = "Google Search: $query",
                    snippet = "Open live Google Search results for '$query'",
                    url = "https://www.google.com/search?q=$encoded",
                    engine = "Google"
                )
                SearchEngineOption.YAHOO -> results += SearchResultItem(
                    title = "Yahoo Search: $query",
                    snippet = "Open live Yahoo Search results for '$query'",
                    url = "https://search.yahoo.com/search?p=$encoded",
                    engine = "Yahoo"
                )
                SearchEngineOption.BING -> results += SearchResultItem(
                    title = "Bing Search: $query",
                    snippet = "Open live Bing Search results for '$query'",
                    url = "https://www.bing.com/search?q=$encoded",
                    engine = "Bing"
                )
                SearchEngineOption.ALL -> {
                    results += SearchResultItem(
                        title = "Google Search: $query",
                        snippet = "Explore full web index on Google",
                        url = "https://www.google.com/search?q=$encoded",
                        engine = "Google"
                    )
                    results += SearchResultItem(
                        title = "Yahoo Search: $query",
                        snippet = "Explore news & web index on Yahoo",
                        url = "https://search.yahoo.com/search?p=$encoded",
                        engine = "Yahoo"
                    )
                }
                SearchEngineOption.WIKIPEDIA -> Unit
            }

            results.distinctBy { it.url }
        }
}
