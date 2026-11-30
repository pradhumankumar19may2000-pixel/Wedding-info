package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.domain.model.PublicVenue
import com.example.domain.model.VerificationStatus
import com.example.domain.model.WeddingEvent

@Entity(tableName = "wedding_events")
data class WeddingEventEntity(
    @PrimaryKey val id: String,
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
    val verificationStatus: String,
    val verificationNotes: String,
    val discoveredAtMillis: Long
) {
    fun toDomain(distanceKm: Double? = null): WeddingEvent = WeddingEvent(
        id = id,
        brideName = brideName,
        groomName = groomName,
        weddingDate = weddingDate,
        weddingTime = weddingTime,
        marriageLawnName = marriageLawnName,
        banquetHallName = banquetHallName,
        venueAddress = venueAddress,
        city = city,
        district = district,
        latitude = latitude,
        longitude = longitude,
        coordinatesVerified = coordinatesVerified,
        sourceUrl = sourceUrl,
        sourceTitle = sourceTitle,
        sourcePublishedDate = sourcePublishedDate,
        verificationStatus = runCatching {
            VerificationStatus.valueOf(verificationStatus)
        }.getOrDefault(VerificationStatus.UNVERIFIED),
        verificationNotes = verificationNotes,
        distanceKm = distanceKm,
        discoveredAtMillis = discoveredAtMillis
    )

    companion object {
        fun fromDomain(event: WeddingEvent): WeddingEventEntity = WeddingEventEntity(
            id = event.id,
            brideName = event.brideName,
            groomName = event.groomName,
            weddingDate = event.weddingDate,
            weddingTime = event.weddingTime,
            marriageLawnName = event.marriageLawnName,
            banquetHallName = event.banquetHallName,
            venueAddress = event.venueAddress,
            city = event.city,
            district = event.district,
            latitude = event.latitude,
            longitude = event.longitude,
            coordinatesVerified = event.coordinatesVerified,
            sourceUrl = event.sourceUrl,
            sourceTitle = event.sourceTitle,
            sourcePublishedDate = event.sourcePublishedDate,
            verificationStatus = event.verificationStatus.name,
            verificationNotes = event.verificationNotes,
            discoveredAtMillis = event.discoveredAtMillis
        )
    }
}

@Entity(tableName = "public_venues")
data class PublicVenueEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: String,
    val address: String,
    val city: String,
    val district: String,
    val latitude: Double,
    val longitude: Double,
    val websiteUrl: String?,
    val cachedAtMillis: Long
) {
    fun toDomain(distanceKm: Double? = null): PublicVenue = PublicVenue(
        id = id,
        name = name,
        category = category,
        address = address,
        city = city,
        district = district,
        latitude = latitude,
        longitude = longitude,
        websiteUrl = websiteUrl,
        distanceKm = distanceKm
    )

    companion object {
        fun fromDomain(venue: PublicVenue): PublicVenueEntity = PublicVenueEntity(
            id = venue.id,
            name = venue.name,
            category = venue.category,
            address = venue.address,
            city = venue.city,
            district = venue.district,
            latitude = venue.latitude,
            longitude = venue.longitude,
            websiteUrl = venue.websiteUrl,
            cachedAtMillis = System.currentTimeMillis()
        )
    }
}
