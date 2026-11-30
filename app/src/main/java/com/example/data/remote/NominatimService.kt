package com.example.data.remote

import com.example.core.GeoUtils
import com.example.domain.model.LocationInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

class NominatimService(
    private val client: OkHttpClient = defaultNominatimClient()
) {
    suspend fun reverseGeocode(lat: Double, lon: Double): LocationInfo = withContext(Dispatchers.IO) {
        val url = "https://nominatim.openstreetmap.org/reverse?format=jsonv2&lat=$lat&lon=$lon&addressdetails=1&zoom=14"
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .header("Accept-Language", "en-IN,en;q=0.9")
            .build()

        val body = client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("Nominatim reverse geocoding failed (${response.code})")
            }
            response.body?.string().orEmpty()
        }

        val json = JSONObject(body)
        val addr = json.optJSONObject("address") ?: JSONObject()

        val city = firstNonBlank(
            addr.optString("city"),
            addr.optString("town"),
            addr.optString("village"),
            addr.optString("municipality"),
            addr.optString("state_district"),
            "Selected Location"
        )
        val district = firstNonBlank(
            addr.optString("state_district"),
            addr.optString("county"),
            city
        )
        val state = addr.optString("state").ifBlank { "India" }

        val nearbyAreas = listOfNotNull(
            addr.optString("suburb").takeIf { it.isNotBlank() },
            addr.optString("neighbourhood").takeIf { it.isNotBlank() },
            addr.optString("city_district").takeIf { it.isNotBlank() },
            addr.optString("town").takeIf { it.isNotBlank() && it != city }
        ).distinct()

        LocationInfo(
            latitude = lat,
            longitude = lon,
            city = city,
            district = district,
            state = state,
            nearbyAreas = nearbyAreas,
            displayName = if (state.isNotBlank() && state != city) "$city, $state" else city,
            isManual = false,
            updatedAtMillis = System.currentTimeMillis()
        )
    }

    suspend fun searchLocationsInIndia(query: String): List<LocationInfo> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return@withContext emptyList()
        val encoded = URLEncoder.encode(trimmed, "UTF-8")
        val url = "https://nominatim.openstreetmap.org/search?format=jsonv2&countrycodes=in&addressdetails=1&limit=8&q=$encoded"
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .header("Accept-Language", "en-IN,en;q=0.9")
            .build()

        val body = client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return@withContext emptyList()
            response.body?.string().orEmpty()
        }

        val array = JSONArray(body)
        buildList {
            for (i in 0 until array.length()) {
                val item = array.getJSONObject(i)
                val lat = item.optString("lat").toDoubleOrNull() ?: continue
                val lon = item.optString("lon").toDoubleOrNull() ?: continue
                if (!GeoUtils.isWithinIndiaBounds(lat, lon)) continue

                val addr = item.optJSONObject("address") ?: JSONObject()
                val city = firstNonBlank(
                    addr.optString("city"),
                    addr.optString("town"),
                    addr.optString("village"),
                    addr.optString("county"),
                    addr.optString("state_district"),
                    item.optString("name"),
                    trimmed
                )
                val district = firstNonBlank(
                    addr.optString("state_district"),
                    addr.optString("county"),
                    city
                )
                val state = addr.optString("state").ifBlank { "India" }
                val nearbyAreas = listOfNotNull(
                    addr.optString("suburb").takeIf { it.isNotBlank() },
                    addr.optString("neighbourhood").takeIf { it.isNotBlank() },
                    addr.optString("city_district").takeIf { it.isNotBlank() }
                ).distinct()

                add(
                    LocationInfo(
                        latitude = lat,
                        longitude = lon,
                        city = city,
                        district = district,
                        state = state,
                        nearbyAreas = nearbyAreas,
                        displayName = item.optString("display_name")
                            .split(",")
                            .take(3)
                            .joinToString(",")
                            .trim()
                            .ifBlank { "$city, $state" },
                        isManual = true,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    suspend fun geocodeVenue(venueQuery: String, city: String): Pair<Double, Double>? =
        withContext(Dispatchers.IO) {
            val fullQuery = listOf(venueQuery.trim(), city.trim(), "India")
                .filter { it.isNotBlank() }
                .joinToString(", ")
            val encoded = URLEncoder.encode(fullQuery, "UTF-8")
            val url = "https://nominatim.openstreetmap.org/search?format=jsonv2&countrycodes=in&limit=1&q=$encoded"
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .build()

            runCatching {
                val body = client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@withContext null
                    response.body?.string().orEmpty()
                }
                val array = JSONArray(body)
                if (array.length() == 0) return@withContext null
                val first = array.getJSONObject(0)
                val lat = first.optString("lat").toDoubleOrNull() ?: return@withContext null
                val lon = first.optString("lon").toDoubleOrNull() ?: return@withContext null
                if (GeoUtils.isWithinIndiaBounds(lat, lon)) lat to lon else null
            }.getOrNull()
        }

    private fun firstNonBlank(vararg values: String): String =
        values.firstOrNull { it.isNotBlank() }.orEmpty()

    companion object {
        private const val USER_AGENT = "AIWeddingFinderIndia/1.0 (OpenStreetMap-Geocoding)"

        fun defaultNominatimClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()
    }
}
