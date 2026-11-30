package com.example.core

import java.security.MessageDigest
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

object GeoUtils {
    private const val EARTH_RADIUS_KM = 6371.0

    fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2.0) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2.0)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return ((EARTH_RADIUS_KM * c) * 10.0).roundToInt() / 10.0
    }

    fun isWithinIndiaBounds(lat: Double, lon: Double): Boolean {
        return lat in 6.5..37.6 && lon in 68.0..97.5
    }

    fun formatDistance(distanceKm: Double?): String {
        return if (distanceKm == null) "Distance unavailable"
        else if (distanceKm < 1.0) "${(distanceKm * 1000).roundToInt()} m away"
        else String.format(Locale.US, "%.1f km away", distanceKm)
    }

    fun todayIso(): String = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)

    fun tomorrowIso(): String = LocalDate.now().plusDays(1).format(DateTimeFormatter.ISO_LOCAL_DATE)

    fun parseLocalDateOrNull(iso: String?): LocalDate? {
        if (iso.isNullOrBlank()) return null
        return runCatching { LocalDate.parse(iso.trim(), DateTimeFormatter.ISO_LOCAL_DATE) }.getOrNull()
    }

    fun formatDisplayDate(iso: String): String {
        val parsed = parseLocalDateOrNull(iso) ?: return iso
        return parsed.format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.ENGLISH))
    }

    /**
     * Strips phone numbers and private contact fragments from extracted text to comply
     * with privacy requirement: never expose private phone numbers.
     */
    fun redactPhoneNumbers(input: String): String {
        val phonePattern = Regex("""(?<!\d)(?:\+91[\s-]?)?[6-9]\d{4}[\s-]?\d{5}(?!\d)|(?<!\d)\d{3,5}[\s-]?\d{6,8}(?!\d)""")
        return phonePattern.replace(input, "[redacted]")
    }

    fun buildDeduplicationId(
        venueName: String,
        weddingDate: String,
        brideName: String?,
        groomName: String?,
        city: String
    ): String {
        val normalized = listOf(
            venueName.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]"), ""),
            weddingDate.trim(),
            brideName.orEmpty().lowercase(Locale.ROOT).replace(Regex("[^a-z]"), ""),
            groomName.orEmpty().lowercase(Locale.ROOT).replace(Regex("[^a-z]"), ""),
            city.lowercase(Locale.ROOT).replace(Regex("[^a-z]"), "")
        ).joinToString("|")
        val digest = MessageDigest.getInstance("SHA-256").digest(normalized.toByteArray())
        return digest.take(12).joinToString("") { "%02x".format(it) }
    }
}
