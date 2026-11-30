package com.example.data.repository

import com.example.core.GeoUtils
import com.example.data.local.PublicVenueEntity
import com.example.data.local.UserPreferencesDataStore
import com.example.data.local.WeddingDao
import com.example.data.local.WeddingEventEntity
import com.example.data.remote.GeminiWeddingDiscoveryEngine
import com.example.data.remote.NominatimService
import com.example.data.remote.OverpassVenueService
import com.example.data.remote.PublicWebFetcher
import com.example.domain.model.DiscoveryResult
import com.example.domain.model.LocationInfo
import com.example.domain.model.PublicVenue
import com.example.domain.model.VerificationStatus
import com.example.domain.model.WeddingEvent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class WeddingDiscoveryRepository(
    private val weddingDao: WeddingDao,
    private val prefsStore: UserPreferencesDataStore,
    private val overpassService: OverpassVenueService,
    private val nominatimService: NominatimService,
    private val webFetcher: PublicWebFetcher,
    private val geminiEngine: GeminiWeddingDiscoveryEngine
) {
    fun observeEvents(userLat: Double?, userLon: Double?): Flow<List<WeddingEvent>> {
        return weddingDao.observeAllEvents().map { entities ->
            val today = GeoUtils.todayIso()
            entities.map { entity ->
                val dist = if (userLat != null && userLon != null &&
                    entity.latitude != null && entity.longitude != null
                ) {
                    GeoUtils.haversineKm(userLat, userLon, entity.latitude, entity.longitude)
                } else {
                    null
                }
                val base = entity.toDomain(distanceKm = dist)
                val parsedDate = GeoUtils.parseLocalDateOrNull(base.weddingDate)
                val todayDate = GeoUtils.parseLocalDateOrNull(today)
                if (parsedDate != null && todayDate != null && parsedDate.isBefore(todayDate)) {
                    base.copy(verificationStatus = VerificationStatus.EXPIRED)
                } else {
                    base
                }
            }
        }
    }

    fun observePublicVenues(userLat: Double?, userLon: Double?): Flow<List<PublicVenue>> {
        return weddingDao.observeAllVenues().map { entities ->
            entities.map { entity ->
                val dist = if (userLat != null && userLon != null) {
                    GeoUtils.haversineKm(userLat, userLon, entity.latitude, entity.longitude)
                } else {
                    null
                }
                entity.toDomain(distanceKm = dist)
            }.sortedBy { it.distanceKm ?: Double.MAX_VALUE }
        }
    }

    suspend fun discoverAndSync(
        location: LocationInfo,
        radiusKm: Int,
        customQuery: String? = null
    ): Result<DiscoveryResult> {
        return runCatching {
            val todayIso = GeoUtils.todayIso()
            weddingDao.markExpiredBefore(todayIso)

            // 1. Discover real nearby marriage gardens & banquet halls via OpenStreetMap Overpass
            val nearbyVenues = overpassService.fetchNearbyWeddingVenues(
                lat = location.latitude,
                lon = location.longitude,
                radiusKm = radiusKm,
                fallbackCity = location.city,
                fallbackDistrict = location.district
            )
            if (nearbyVenues.isNotEmpty()) {
                weddingDao.deleteVenuesForCity(location.city)
                weddingDao.upsertVenues(nearbyVenues.map { PublicVenueEntity.fromDomain(it) })
            }

            // 2. Fetch real public web search hits, RSS announcements, and public venue websites
            val (webDocs, sourcesChecked) = webFetcher.gatherPublicSources(
                city = location.city,
                district = location.district,
                customQuery = customQuery,
                nearbyVenues = nearbyVenues
            )

            // 3. Use Gemini AI (Firebase AI Logic) to extract verified events with zero fabrication
            val (rawEvents, summaryNote) = geminiEngine.extractVerifiedWeddings(
                location = location,
                radiusKm = radiusKm,
                customQuery = customQuery,
                webDocuments = webDocs,
                nearbyVenues = nearbyVenues
            )

            // 4. Verify venue coordinates (match Overpass venue or geocode via Nominatim)
            val verifiedEvents = rawEvents.map { event ->
                verifyEventCoordinatesAndStatus(event, nearbyVenues, location)
            }

            // 5. Deduplicate against existing Room records + current batch
            val existing = weddingDao.getAllEventsOnce().associateBy { it.id }
            val merged = deduplicateAndMerge(existing, verifiedEvents)
            if (merged.isNotEmpty()) {
                weddingDao.upsertEvents(merged.map { WeddingEventEntity.fromDomain(it) })
            }

            prefsStore.setLastRefreshMillis(System.currentTimeMillis())

            val confirmed = merged.count { it.verificationStatus == VerificationStatus.CONFIRMED }
            val unverified = merged.count { it.verificationStatus == VerificationStatus.UNVERIFIED }
            val expired = merged.count { it.verificationStatus == VerificationStatus.EXPIRED }

            DiscoveryResult(
                eventsFound = merged.size,
                confirmedCount = confirmed,
                unverifiedCount = unverified,
                expiredCount = expired,
                venuesFound = nearbyVenues.size,
                sourcesChecked = sourcesChecked,
                notice = summaryNote.ifBlank {
                    if (merged.isEmpty()) "No public information found for ${location.city}."
                    else null
                }
            )
        }
    }

    private suspend fun verifyEventCoordinatesAndStatus(
        event: WeddingEvent,
        nearbyVenues: List<PublicVenue>,
        location: LocationInfo
    ): WeddingEvent {
        val venueNameTarget = event.marriageLawnName ?: event.banquetHallName
        // Try matching a known OSM Overpass venue first
        val osmMatch = venueNameTarget?.let { target ->
            val targetNorm = target.lowercase().replace(Regex("[^a-z0-9]"), "")
            nearbyVenues.firstOrNull { venue ->
                val vNorm = venue.name.lowercase().replace(Regex("[^a-z0-9]"), "")
                vNorm.contains(targetNorm) || targetNorm.contains(vNorm)
            }
        }

        val coords: Pair<Double, Double>? = if (osmMatch != null) {
            osmMatch.latitude to osmMatch.longitude
        } else {
            val query = venueNameTarget ?: event.venueAddress
            if (query.isNotBlank()) nominatimService.geocodeVenue(query, event.city) else null
        }

        val hasVerifiedCoords = coords != null &&
            GeoUtils.haversineKm(location.latitude, location.longitude, coords.first, coords.second) <= 150.0

        val finalStatus = when {
            event.verificationStatus == VerificationStatus.EXPIRED -> VerificationStatus.EXPIRED
            event.verificationStatus == VerificationStatus.CONFIRMED && hasVerifiedCoords ->
                VerificationStatus.CONFIRMED
            else -> VerificationStatus.UNVERIFIED
        }

        val updatedNotes = buildString {
            append(event.verificationNotes)
            if (!hasVerifiedCoords && finalStatus != VerificationStatus.EXPIRED) {
                append(" • Coordinates could not be independently verified; excluded from confirmed map pins.")
            }
            val missing = buildList {
                if (event.brideName.isNullOrBlank()) add("bride name")
                if (event.groomName.isNullOrBlank()) add("groom name")
                if (event.weddingTime.isNullOrBlank()) add("wedding time")
            }
            if (missing.isNotEmpty()) {
                append(" • Not publicly disclosed: ${missing.joinToString(", ")}.")
            }
        }

        return event.copy(
            latitude = if (hasVerifiedCoords) coords?.first else null,
            longitude = if (hasVerifiedCoords) coords?.second else null,
            coordinatesVerified = hasVerifiedCoords,
            verificationStatus = finalStatus,
            verificationNotes = updatedNotes.trim()
        )
    }

    private fun deduplicateAndMerge(
        existing: Map<String, WeddingEventEntity>,
        incoming: List<WeddingEvent>
    ): List<WeddingEvent> {
        val map = LinkedHashMap<String, WeddingEvent>()
        for (event in incoming) {
            val prev = map[event.id] ?: existing[event.id]?.toDomain()
            if (prev == null) {
                map[event.id] = event
            } else {
                // Keep stronger verification status and fill missing fields from verified metadata
                val preferNew = statusRank(event.verificationStatus) >= statusRank(prev.verificationStatus)
                val primary = if (preferNew) event else prev
                val secondary = if (preferNew) prev else event
                map[event.id] = primary.copy(
                    brideName = primary.brideName ?: secondary.brideName,
                    groomName = primary.groomName ?: secondary.groomName,
                    weddingTime = primary.weddingTime ?: secondary.weddingTime,
                    marriageLawnName = primary.marriageLawnName ?: secondary.marriageLawnName,
                    banquetHallName = primary.banquetHallName ?: secondary.banquetHallName,
                    latitude = primary.latitude ?: secondary.latitude,
                    longitude = primary.longitude ?: secondary.longitude,
                    coordinatesVerified = primary.coordinatesVerified || secondary.coordinatesVerified
                )
            }
        }
        return map.values.toList()
    }

    private fun statusRank(status: VerificationStatus): Int = when (status) {
        VerificationStatus.CONFIRMED -> 3
        VerificationStatus.UNVERIFIED -> 2
        VerificationStatus.EXPIRED -> 1
    }

    suspend fun clearCachedData() {
        weddingDao.clearAllEvents()
    }
}
