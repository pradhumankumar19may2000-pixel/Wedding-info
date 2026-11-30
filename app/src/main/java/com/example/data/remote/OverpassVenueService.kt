package com.example.data.remote

import com.example.core.GeoUtils
import com.example.domain.model.PublicVenue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class OverpassVenueService(
    private val client: OkHttpClient = defaultOverpassClient()
) {
    suspend fun fetchNearbyWeddingVenues(
        lat: Double,
        lon: Double,
        radiusKm: Int,
        fallbackCity: String,
        fallbackDistrict: String
    ): List<PublicVenue> = withContext(Dispatchers.IO) {
        val radiusMeters = (radiusKm.coerceIn(5, 100) * 1000)
        // Query real marriage gardens, banquet halls, kalyana mandapams, and event venues from OSM
        val query = """
            [out:json][timeout:20];
            (
              node["amenity"~"events_venue|community_centre|hall"](around:$radiusMeters,$lat,$lon);
              way["amenity"~"events_venue|community_centre|hall"](around:$radiusMeters,$lat,$lon);
              node["building"="wedding_hall"](around:$radiusMeters,$lat,$lon);
              way["building"="wedding_hall"](around:$radiusMeters,$lat,$lon);
              node["name"~"(marriage|banquet|lawn|mandap|mandapam|vatika|vivah|kalyana|wedding|palace|resort)",i](around:$radiusMeters,$lat,$lon);
              way["name"~"(marriage|banquet|lawn|mandap|mandapam|vatika|vivah|kalyana|wedding|palace|resort)",i](around:$radiusMeters,$lat,$lon);
            );
            out center 40;
        """.trimIndent()

        val body = queryOverpassWithFallback(query) ?: return@withContext emptyList()
        val json = runCatching { JSONObject(body) }.getOrNull() ?: return@withContext emptyList()
        val elements = json.optJSONArray("elements") ?: return@withContext emptyList()

        val venues = mutableListOf<PublicVenue>()
        val seenNames = mutableSetOf<String>()

        for (i in 0 until elements.length()) {
            val el = elements.optJSONObject(i) ?: continue
            val tags = el.optJSONObject("tags") ?: continue
            val name = tags.optString("name").trim()
            if (name.isBlank()) continue

            val elLat = if (el.has("lat")) el.optDouble("lat")
            else el.optJSONObject("center")?.optDouble("lat") ?: continue
            val elLon = if (el.has("lon")) el.optDouble("lon")
            else el.optJSONObject("center")?.optDouble("lon") ?: continue

            if (!GeoUtils.isWithinIndiaBounds(elLat, elLon)) continue

            val normalizedName = name.lowercase().replace(Regex("[^a-z0-9]"), "")
            if (!seenNames.add(normalizedName)) continue

            val category = classifyVenueCategory(name, tags)
            val addressParts = listOfNotNull(
                tags.optString("addr:housenumber").takeIf { it.isNotBlank() },
                tags.optString("addr:street").takeIf { it.isNotBlank() },
                tags.optString("addr:suburb").takeIf { it.isNotBlank() },
                tags.optString("addr:city").takeIf { it.isNotBlank() } ?: fallbackCity.takeIf { it.isNotBlank() },
                tags.optString("addr:district").takeIf { it.isNotBlank() }
            )
            val address = tags.optString("addr:full").takeIf { it.isNotBlank() }
                ?: addressParts.joinToString(", ").ifBlank { "$fallbackCity, $fallbackDistrict" }

            val rawWebsite = tags.optString("website")
                .ifBlank { tags.optString("contact:website") }
                .trim()
            val safeWebsite = rawWebsite.takeIf {
                it.startsWith("https://", ignoreCase = true) || it.startsWith("http://", ignoreCase = true)
            }

            val distance = GeoUtils.haversineKm(lat, lon, elLat, elLon)
            venues.add(
                PublicVenue(
                    id = "osm_${el.optString("type")}_${el.optLong("id")}",
                    name = name,
                    category = category,
                    address = GeoUtils.redactPhoneNumbers(address),
                    city = tags.optString("addr:city").ifBlank { fallbackCity },
                    district = tags.optString("addr:district").ifBlank { fallbackDistrict },
                    latitude = elLat,
                    longitude = elLon,
                    websiteUrl = safeWebsite,
                    distanceKm = distance
                )
            )
        }

        venues.sortedBy { it.distanceKm ?: Double.MAX_VALUE }
    }

    private fun queryOverpassWithFallback(query: String): String? {
        val endpoints = listOf(
            "https://overpass-api.de/api/interpreter",
            "https://overpass.kumi.systems/api/interpreter"
        )
        for (endpoint in endpoints) {
            val result = runCatching {
                val formBody = FormBody.Builder().add("data", query).build()
                val request = Request.Builder()
                    .url(endpoint)
                    .post(formBody)
                    .header("User-Agent", "AIWeddingFinderIndia/1.0")
                    .build()
                client.newCall(request).execute().use { response ->
                    if (response.isSuccessful) response.body?.string() else null
                }
            }.getOrNull()
            if (!result.isNullOrBlank()) return result
        }
        return null
    }

    private fun classifyVenueCategory(name: String, tags: JSONObject): String {
        val lower = name.lowercase()
        return when {
            lower.contains("lawn") || lower.contains("garden") || lower.contains("vatika") ->
                "Marriage Lawn / Garden"
            lower.contains("mandap") || lower.contains("kalyana") ->
                "Kalyana Mandapam"
            lower.contains("banquet") || lower.contains("palace") ->
                "Banquet Hall"
            tags.optString("building") == "wedding_hall" ->
                "Wedding Hall"
            else -> "Events Venue"
        }
    }

    companion object {
        fun defaultOverpassClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .build()
    }
}
