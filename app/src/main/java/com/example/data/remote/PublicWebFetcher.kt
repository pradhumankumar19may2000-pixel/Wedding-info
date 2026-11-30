package com.example.data.remote

import android.util.Log
import com.example.core.GeoUtils
import com.example.domain.model.PublicVenue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.Jsoup
import org.jsoup.parser.Parser
import java.net.URLEncoder
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.TimeUnit

data class PublicWebDocument(
    val sourceUrl: String,
    val title: String,
    val snippet: String,
    val publishedHint: String?
)

class PublicWebFetcher(
    private val client: OkHttpClient = defaultWebClient()
) {
    /**
     * Fetches strictly public search listings, public RSS announcements, and publicly
     * accessible venue pages. Never bypasses login pages, paywalls, private groups, or 401/403.
     */
    suspend fun gatherPublicSources(
        city: String,
        district: String,
        customQuery: String?,
        nearbyVenues: List<PublicVenue>
    ): Pair<List<PublicWebDocument>, List<String>> = withContext(Dispatchers.IO) {
        val docs = mutableListOf<PublicWebDocument>()
        val sourcesChecked = mutableListOf<String>()

        val today = LocalDate.now()
        val monthYear = today.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH))
        val targetArea = listOf(city, district).filter { it.isNotBlank() }.distinct().joinToString(" ")

        val webQueries = buildList {
            if (!customQuery.isNullOrBlank()) {
                add("\"$customQuery\" wedding $city India")
                add("\"$customQuery\" marriage event $city")
            } else {
                add("wedding invitation \"$city\" \"$monthYear\"")
                add("marriage garden OR banquet hall event \"$targetArea\" wedding $monthYear")
            }
        }

        // 1. Public web search via DuckDuckGo HTML endpoint (no API key required)
        for (query in webQueries) {
            sourcesChecked.add("Public Web Search: $query")
            docs.addAll(fetchDuckDuckGoPublicHits(query))
        }

        // 2. Public wedding & civic event announcements via Google News India RSS (no API key required)
        val rssQuery = if (!customQuery.isNullOrBlank()) {
            "$customQuery wedding $city India"
        } else {
            "wedding OR vivah OR marriage $city India"
        }
        sourcesChecked.add("Public Announcements RSS: $rssQuery")
        docs.addAll(fetchPublicRssAnnouncements(rssQuery))

        // 3. Inspect public websites of nearby OSM-discovered marriage gardens & banquet halls
        val venueSites = nearbyVenues
            .mapNotNull { venue -> venue.websiteUrl?.let { venue to it } }
            .take(4)

        for ((venue, url) in venueSites) {
            sourcesChecked.add("Public Venue Website: ${venue.name}")
            fetchPublicPageSummary(url, venue.name)?.let { docs.add(it) }
        }

        val uniqueDocs = docs.distinctBy { it.sourceUrl }
        uniqueDocs to sourcesChecked
    }

    private fun fetchDuckDuckGoPublicHits(query: String): List<PublicWebDocument> {
        return runCatching {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val url = "https://html.duckduckgo.com/html/?q=$encoded"
            val request = Request.Builder()
                .url(url)
                .header(
                    "User-Agent",
                    "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Mobile Safari/537.36"
                )
                .header("Accept-Language", "en-IN,en;q=0.9")
                .build()

            val html = client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    Log.w(TAG, "Public search returned HTTP ${response.code}")
                    return emptyList()
                }
                response.body?.string().orEmpty()
            }

            if (html.isBlank()) return emptyList()
            val document = Jsoup.parse(html)
            val results = document.select(".result")

            results.take(8).mapNotNull { el ->
                val titleAnchor = el.selectFirst("a.result__a") ?: return@mapNotNull null
                val resolvedUrl = resolveDuckDuckGoHref(titleAnchor.attr("href"))
                if (!resolvedUrl.startsWith("http") || isLoginOrPrivateWall(resolvedUrl)) {
                    return@mapNotNull null
                }

                val title = GeoUtils.redactPhoneNumbers(titleAnchor.text().trim())
                val snippet = GeoUtils.redactPhoneNumbers(
                    el.selectFirst(".result__snippet")?.text()?.trim().orEmpty()
                )
                if (title.isBlank() && snippet.isBlank()) return@mapNotNull null

                PublicWebDocument(
                    sourceUrl = resolvedUrl,
                    title = title,
                    snippet = snippet,
                    publishedHint = null
                )
            }
        }.onFailure {
            Log.w(TAG, "Public search fetch failed: ${it.message}")
        }.getOrDefault(emptyList())
    }

    private fun fetchPublicRssAnnouncements(query: String): List<PublicWebDocument> {
        return runCatching {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val url = "https://news.google.com/rss/search?q=$encoded&hl=en-IN&gl=IN&ceid=IN:en"
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "AIWeddingFinderIndia/1.0")
                .build()

            val xml = client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return emptyList()
                response.body?.string().orEmpty()
            }
            if (xml.isBlank()) return emptyList()

            val doc = Jsoup.parse(xml, "", Parser.xmlParser())
            doc.select("item").take(10).mapNotNull { item ->
                val link = item.selectFirst("link")?.text()?.trim().orEmpty()
                val title = GeoUtils.redactPhoneNumbers(
                    item.selectFirst("title")?.text()?.trim().orEmpty()
                )
                val pubDate = item.selectFirst("pubDate")?.text()?.trim()
                val rawDesc = item.selectFirst("description")?.text().orEmpty()
                val cleanDesc = GeoUtils.redactPhoneNumbers(
                    Jsoup.parse(rawDesc).text().trim()
                )
                if (!link.startsWith("http") || title.isBlank()) return@mapNotNull null

                PublicWebDocument(
                    sourceUrl = link,
                    title = title,
                    snippet = cleanDesc.ifBlank { title },
                    publishedHint = pubDate
                )
            }
        }.onFailure {
            Log.w(TAG, "Public RSS fetch failed: ${it.message}")
        }.getOrDefault(emptyList())
    }

    private fun fetchPublicPageSummary(url: String, venueName: String): PublicWebDocument? {
        if (isLoginOrPrivateWall(url)) return null
        return runCatching {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "AIWeddingFinderIndia/1.0 (Public-Event-Discovery)")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null
                val contentType = response.header("Content-Type").orEmpty()
                if (!contentType.contains("text/html", ignoreCase = true) &&
                    !contentType.contains("application/xhtml", ignoreCase = true)
                ) {
                    return null
                }
                val html = response.body?.string().orEmpty()
                if (html.isBlank()) return null

                val doc = Jsoup.parse(html)
                val bodyLower = doc.body().text().lowercase(Locale.ROOT)
                if (bodyLower.contains("sign in to continue") ||
                    bodyLower.contains("log in to view") ||
                    bodyLower.contains("private group")
                ) {
                    return null
                }

                doc.select("script, style, noscript").remove()
                val title = doc.title().ifBlank { venueName }
                val metaDate = doc.selectFirst("meta[property=article:published_time], meta[name=date]")
                    ?.attr("content")
                    ?.takeIf { it.isNotBlank() }

                val cleanText = GeoUtils.redactPhoneNumbers(
                    doc.body().text().replace(Regex("\\s+"), " ").take(1800)
                )
                if (cleanText.isBlank()) return null

                PublicWebDocument(
                    sourceUrl = url,
                    title = title,
                    snippet = cleanText,
                    publishedHint = metaDate
                )
            }
        }.getOrNull()
    }

    private fun resolveDuckDuckGoHref(href: String): String {
        if (href.contains("uddg=")) {
            val encoded = href.substringAfter("uddg=").substringBefore("&")
            return runCatching { java.net.URLDecoder.decode(encoded, "UTF-8") }.getOrDefault(href)
        }
        return if (href.startsWith("//")) "https:$href" else href
    }

    private fun isLoginOrPrivateWall(url: String): Boolean {
        val lower = url.lowercase(Locale.ROOT)
        return lower.contains("/login") ||
            lower.contains("/signin") ||
            lower.contains("accounts.google.com") ||
            lower.contains("facebook.com/groups")
    }

    companion object {
        private const val TAG = "PublicWebFetcher"

        fun defaultWebClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }
}
