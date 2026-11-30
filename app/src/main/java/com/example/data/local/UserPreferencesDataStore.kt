package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.IndianCityPresets
import com.example.domain.model.LocationInfo
import com.example.domain.model.RadiusKm
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
    name = "wedding_finder_prefs"
)

data class UserPreferences(
    val radiusKm: RadiusKm = RadiusKm.KM_25,
    val autoRefreshEnabled: Boolean = true,
    val lastRefreshMillis: Long = 0L,
    val savedLocation: LocationInfo? = null
)

class UserPreferencesDataStore(private val context: Context) {
    private object Keys {
        val RADIUS_KM = intPreferencesKey("radius_km")
        val AUTO_REFRESH = booleanPreferencesKey("auto_refresh_enabled")
        val LAST_REFRESH = longPreferencesKey("last_refresh_millis")
        val LAT = doublePreferencesKey("loc_lat")
        val LON = doublePreferencesKey("loc_lon")
        val CITY = stringPreferencesKey("loc_city")
        val DISTRICT = stringPreferencesKey("loc_district")
        val STATE = stringPreferencesKey("loc_state")
        val NEARBY_AREAS = stringPreferencesKey("loc_nearby_areas")
        val DISPLAY_NAME = stringPreferencesKey("loc_display_name")
        val IS_MANUAL = booleanPreferencesKey("loc_is_manual")
        val LOC_UPDATED = longPreferencesKey("loc_updated")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val radiusInt = prefs[Keys.RADIUS_KM] ?: RadiusKm.KM_25.km
        val radius = RadiusKm.entries.firstOrNull { it.km == radiusInt } ?: RadiusKm.KM_25
        val lat = prefs[Keys.LAT]
        val lon = prefs[Keys.LON]
        val city = prefs[Keys.CITY]
        val location = if (lat != null && lon != null && !city.isNullOrBlank()) {
            LocationInfo(
                latitude = lat,
                longitude = lon,
                city = city,
                district = prefs[Keys.DISTRICT].orEmpty().ifBlank { city },
                state = prefs[Keys.STATE].orEmpty(),
                nearbyAreas = prefs[Keys.NEARBY_AREAS]
                    ?.split("|")
                    ?.filter { it.isNotBlank() }
                    ?: emptyList(),
                displayName = prefs[Keys.DISPLAY_NAME].orEmpty().ifBlank { city },
                isManual = prefs[Keys.IS_MANUAL] ?: true,
                updatedAtMillis = prefs[Keys.LOC_UPDATED] ?: 0L
            )
        } else {
            val preset = IndianCityPresets.popular.first()
            LocationInfo(
                latitude = preset.latitude,
                longitude = preset.longitude,
                city = preset.city,
                district = preset.district,
                state = preset.state,
                nearbyAreas = listOf("Connaught Place", "Chanakyapuri", "Karol Bagh", "South Delhi"),
                displayName = "${preset.city}, ${preset.state}",
                isManual = true,
                updatedAtMillis = 0L
            )
        }

        UserPreferences(
            radiusKm = radius,
            autoRefreshEnabled = prefs[Keys.AUTO_REFRESH] ?: true,
            lastRefreshMillis = prefs[Keys.LAST_REFRESH] ?: 0L,
            savedLocation = location
        )
    }

    suspend fun setRadiusKm(radiusKm: RadiusKm) {
        context.dataStore.edit { it[Keys.RADIUS_KM] = radiusKm.km }
    }

    suspend fun setAutoRefreshEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_REFRESH] = enabled }
    }

    suspend fun setLastRefreshMillis(timestamp: Long) {
        context.dataStore.edit { it[Keys.LAST_REFRESH] = timestamp }
    }

    suspend fun saveLocation(location: LocationInfo) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LAT] = location.latitude
            prefs[Keys.LON] = location.longitude
            prefs[Keys.CITY] = location.city
            prefs[Keys.DISTRICT] = location.district
            prefs[Keys.STATE] = location.state
            prefs[Keys.NEARBY_AREAS] = location.nearbyAreas.joinToString("|")
            prefs[Keys.DISPLAY_NAME] = location.displayName
            prefs[Keys.IS_MANUAL] = location.isManual
            prefs[Keys.LOC_UPDATED] = location.updatedAtMillis
        }
    }
}
