package com.example.data.repository

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import com.example.data.local.UserPreferencesDataStore
import com.example.data.remote.NominatimService
import com.example.domain.model.CityPreset
import com.example.domain.model.LocationInfo
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

class LocationRepository(
    private val context: Context,
    private val nominatimService: NominatimService,
    private val prefsStore: UserPreferencesDataStore
) {
    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    @SuppressLint("MissingPermission")
    suspend fun detectCurrentLocation(): Result<LocationInfo> = withContext(Dispatchers.IO) {
        if (!hasLocationPermission()) {
            return@withContext Result.failure(
                SecurityException("Location permission not granted. Select a city manually or allow location access.")
            )
        }

        val androidLocation = getFusedLocation() ?: getLastKnownFrameworkLocation()
            ?: return@withContext Result.failure(
                IllegalStateException("Unable to obtain GPS fix. Ensure device location is enabled or select a city manually.")
            )

        val info = runCatching {
            nominatimService.reverseGeocode(androidLocation.latitude, androidLocation.longitude)
        }.getOrElse {
            LocationInfo(
                latitude = androidLocation.latitude,
                longitude = androidLocation.longitude,
                city = "Current GPS Area",
                district = "India",
                state = "India",
                nearbyAreas = emptyList(),
                displayName = "GPS (${String.format("%.3f", androidLocation.latitude)}, ${String.format("%.3f", androidLocation.longitude)})",
                isManual = false
            )
        }

        prefsStore.saveLocation(info)
        Result.success(info)
    }

    suspend fun searchManualLocations(query: String): List<LocationInfo> {
        return nominatimService.searchLocationsInIndia(query)
    }

    suspend fun selectManualLocation(location: LocationInfo) {
        prefsStore.saveLocation(location.copy(isManual = true, updatedAtMillis = System.currentTimeMillis()))
    }

    suspend fun selectPresetCity(preset: CityPreset) {
        val location = LocationInfo(
            latitude = preset.latitude,
            longitude = preset.longitude,
            city = preset.city,
            district = preset.district,
            state = preset.state,
            nearbyAreas = emptyList(),
            displayName = "${preset.city}, ${preset.state}",
            isManual = true,
            updatedAtMillis = System.currentTimeMillis()
        )
        prefsStore.saveLocation(location)
    }

    @SuppressLint("MissingPermission")
    private suspend fun getFusedLocation(): Location? = withTimeoutOrNull(12_000L) {
        suspendCancellableCoroutine { cont ->
            val client = LocationServices.getFusedLocationProviderClient(context)
            val cts = CancellationTokenSource()
            cont.invokeOnCancellation { cts.cancel() }

            client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cts.token)
                .addOnSuccessListener { location ->
                    if (location != null) {
                        if (cont.isActive) cont.resume(location)
                    } else {
                        client.lastLocation
                            .addOnSuccessListener { last ->
                                if (cont.isActive) cont.resume(last)
                            }
                            .addOnFailureListener {
                                if (cont.isActive) cont.resume(null)
                            }
                    }
                }
                .addOnFailureListener {
                    if (cont.isActive) cont.resume(null)
                }
        }
    }

    @SuppressLint("MissingPermission")
    private fun getLastKnownFrameworkLocation(): Location? {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
        return providers.mapNotNull { provider ->
            runCatching { lm.getLastKnownLocation(provider) }.getOrNull()
        }.maxByOrNull { it.time }
    }
}
