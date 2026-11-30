package com.example.core

import android.content.Context
import com.example.data.local.AppDatabase
import com.example.data.local.UserPreferencesDataStore
import com.example.data.remote.GeminiWeddingDiscoveryEngine
import com.example.data.remote.NominatimService
import com.example.data.remote.OverpassVenueService
import com.example.data.remote.PublicWebFetcher
import com.example.data.repository.LocationRepository
import com.example.data.repository.WeddingDiscoveryRepository

class AppContainer private constructor(context: Context) {
    private val appContext = context.applicationContext

    val database: AppDatabase by lazy { AppDatabase.getInstance(appContext) }
    val prefsStore: UserPreferencesDataStore by lazy { UserPreferencesDataStore(appContext) }
    val nominatimService: NominatimService by lazy { NominatimService() }
    val overpassService: OverpassVenueService by lazy { OverpassVenueService() }
    val webFetcher: PublicWebFetcher by lazy { PublicWebFetcher() }
    val geminiEngine: GeminiWeddingDiscoveryEngine by lazy { GeminiWeddingDiscoveryEngine() }

    val locationRepository: LocationRepository by lazy {
        LocationRepository(
            context = appContext,
            nominatimService = nominatimService,
            prefsStore = prefsStore
        )
    }

    val discoveryRepository: WeddingDiscoveryRepository by lazy {
        WeddingDiscoveryRepository(
            weddingDao = database.weddingDao(),
            prefsStore = prefsStore,
            overpassService = overpassService,
            nominatimService = nominatimService,
            webFetcher = webFetcher,
            geminiEngine = geminiEngine
        )
    }

    companion object {
        @Volatile
        private var INSTANCE: AppContainer? = null

        fun getInstance(context: Context): AppContainer {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: AppContainer(context).also { INSTANCE = it }
            }
        }
    }
}
