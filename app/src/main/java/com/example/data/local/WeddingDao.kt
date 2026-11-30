package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WeddingDao {
    @Query("SELECT * FROM wedding_events ORDER BY weddingDate ASC, discoveredAtMillis DESC")
    fun observeAllEvents(): Flow<List<WeddingEventEntity>>

    @Query("SELECT * FROM wedding_events")
    suspend fun getAllEventsOnce(): List<WeddingEventEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEvents(events: List<WeddingEventEntity>)

    @Query(
        "UPDATE wedding_events SET verificationStatus = 'EXPIRED', " +
            "verificationNotes = 'Event date has passed.' " +
            "WHERE weddingDate < :todayIso AND verificationStatus != 'EXPIRED'"
    )
    suspend fun markExpiredBefore(todayIso: String)

    @Query("DELETE FROM wedding_events")
    suspend fun clearAllEvents()

    @Query("SELECT * FROM public_venues ORDER BY name ASC")
    fun observeAllVenues(): Flow<List<PublicVenueEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVenues(venues: List<PublicVenueEntity>)

    @Query("DELETE FROM public_venues WHERE city = :city")
    suspend fun deleteVenuesForCity(city: String)
}
