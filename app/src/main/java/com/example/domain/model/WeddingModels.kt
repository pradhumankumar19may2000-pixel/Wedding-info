package com.example.domain.model

enum class VerificationStatus(val label: String) {
    CONFIRMED("Confirmed"),
    UNVERIFIED("Unverified Report"),
    EXPIRED("Expired")
}

enum class DateFilter(val label: String) {
    ALL("All"),
    TODAY("Today"),
    TOMORROW("Tomorrow"),
    NEXT_7_DAYS("Next 7 Days"),
    NEXT_30_DAYS("Next 30 Days"),
    CUSTOM_DATE("By Date")
}

enum class RadiusKm(val km: Int, val label: String) {
    KM_5(5, "5 km"),
    KM_10(10, "10 km"),
    KM_25(25, "25 km"),
    KM_50(50, "50 km"),
    KM_100(100, "100 km")
}

data class LocationInfo(
    val latitude: Double,
    val longitude: Double,
    val city: String,
    val district: String,
    val state: String,
    val nearbyAreas: List<String>,
    val displayName: String,
    val isManual: Boolean,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

data class WeddingEvent(
    val id: String,
    val brideName: String?,
    val groomName: String?,
    val weddingDate: String,
    val weddingTime: String?,
    val marriageLawnName: String?,
    val banquetHallName: String?,
    val venueAddress: String,
    val city: String,
    val district: String,
    val latitude: Double?,
    val longitude: Double?,
    val coordinatesVerified: Boolean,
    val sourceUrl: String,
    val sourceTitle: String,
    val sourcePublishedDate: String?,
    val verificationStatus: VerificationStatus,
    val verificationNotes: String,
    val distanceKm: Double? = null,
    val discoveredAtMillis: Long = System.currentTimeMillis()
) {
    val primaryVenueName: String
        get() = marriageLawnName?.takeIf { it.isNotBlank() }
            ?: banquetHallName?.takeIf { it.isNotBlank() }
            ?: venueAddress.substringBefore(",").ifBlank { city }

    val coupleHeadline: String
        get() = when {
            !brideName.isNullOrBlank() && !groomName.isNullOrBlank() ->
                "$brideName & $groomName"
            !brideName.isNullOrBlank() -> "$brideName's Wedding"
            !groomName.isNullOrBlank() -> "$groomName's Wedding"
            else -> primaryVenueName
        }

    val isEligibleForMap: Boolean
        get() = verificationStatus == VerificationStatus.CONFIRMED &&
            coordinatesVerified &&
            latitude != null &&
            longitude != null
}

data class PublicVenue(
    val id: String,
    val name: String,
    val category: String,
    val address: String,
    val city: String,
    val district: String,
    val latitude: Double,
    val longitude: Double,
    val websiteUrl: String?,
    val distanceKm: Double? = null
)

data class DiscoveryResult(
    val eventsFound: Int,
    val confirmedCount: Int,
    val unverifiedCount: Int,
    val expiredCount: Int,
    val venuesFound: Int,
    val sourcesChecked: List<String>,
    val notice: String?
)

data class CityPreset(
    val city: String,
    val district: String,
    val state: String,
    val latitude: Double,
    val longitude: Double
)

object IndianCityPresets {
    val popular = listOf(
        CityPreset("New Delhi", "New Delhi", "Delhi", 28.6139, 77.2090),
        CityPreset("Jaipur", "Jaipur", "Rajasthan", 26.9124, 75.7873),
        CityPreset("Udaipur", "Udaipur", "Rajasthan", 24.5854, 73.7125),
        CityPreset("Mumbai", "Mumbai Suburban", "Maharashtra", 19.0760, 72.8777),
        CityPreset("Bengaluru", "Bengaluru Urban", "Karnataka", 12.9716, 77.5946),
        CityPreset("Lucknow", "Lucknow", "Uttar Pradesh", 26.8467, 80.9462),
        CityPreset("Varanasi", "Varanasi", "Uttar Pradesh", 25.3176, 82.9739),
        CityPreset("Hyderabad", "Hyderabad", "Telangana", 17.3850, 78.4867),
        CityPreset("Pune", "Pune", "Maharashtra", 18.5204, 73.8567),
        CityPreset("Ahmedabad", "Ahmedabad", "Gujarat", 23.0225, 72.5714),
        CityPreset("Kolkata", "Kolkata", "West Bengal", 22.5726, 88.3639),
        CityPreset("Chandigarh", "Chandigarh", "Chandigarh", 30.7333, 76.7794),
        CityPreset("Indore", "Indore", "Madhya Pradesh", 22.7196, 75.8577),
        CityPreset("Bhopal", "Bhopal", "Madhya Pradesh", 23.2599, 77.4126),
        CityPreset("Patna", "Patna", "Bihar", 25.5941, 85.1376),
        CityPreset("Kochi", "Ernakulam", "Kerala", 9.9312, 76.2673)
    )
}
