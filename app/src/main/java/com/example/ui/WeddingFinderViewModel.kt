package com.example.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.AppContainer
import com.example.core.GeoUtils
import com.example.domain.model.CityPreset
import com.example.domain.model.DateFilter
import com.example.domain.model.DiscoveryResult
import com.example.domain.model.LocationInfo
import com.example.domain.model.PublicVenue
import com.example.domain.model.RadiusKm
import com.example.domain.model.VerificationStatus
import com.example.domain.model.WeddingEvent
import com.example.worker.WeddingSyncWorker
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

sealed interface DiscoveryUiState {
    data object Idle : DiscoveryUiState
    data class Loading(val statusMessage: String) : DiscoveryUiState
    data class Success(val result: DiscoveryResult) : DiscoveryUiState
    data class Error(val message: String) : DiscoveryUiState
}

enum class VerificationFilter(val label: String) {
    ALL("All"),
    CONFIRMED("Confirmed"),
    UNVERIFIED("Unverified"),
    EXPIRED("Expired")
}

data class WeddingFinderUiState(
    val location: LocationInfo? = null,
    val radiusKm: RadiusKm = RadiusKm.KM_25,
    val autoRefreshEnabled: Boolean = true,
    val lastRefreshMillis: Long = 0L,
    val hasLocationPermission: Boolean = false,
    val dateFilter: DateFilter = DateFilter.ALL,
    val customDateIso: String? = null,
    val searchQuery: String = "",
    val verificationFilter: VerificationFilter = VerificationFilter.ALL,
    val allEvents: List<WeddingEvent> = emptyList(),
    val filteredEvents: List<WeddingEvent> = emptyList(),
    val nearbyVenues: List<PublicVenue> = emptyList(),
    val todayCount: Int = 0,
    val tomorrowCount: Int = 0,
    val upcoming7Count: Int = 0,
    val confirmedCount: Int = 0,
    val discoveryState: DiscoveryUiState = DiscoveryUiState.Idle,
    val manualSearchResults: List<LocationInfo> = emptyList(),
    val isSearchingManualLocation: Boolean = false,
    val selectedCalendarMonth: YearMonth = YearMonth.now(),
    val selectedCalendarDate: LocalDate = LocalDate.now()
)

@OptIn(ExperimentalCoroutinesApi::class)
class WeddingFinderViewModel(application: Application) : AndroidViewModel(application) {
    private val container = AppContainer.getInstance(application)
    private val prefsStore = container.prefsStore
    private val locationRepo = container.locationRepository
    private val discoveryRepo = container.discoveryRepository

    private val _dateFilter = MutableStateFlow(DateFilter.ALL)
    private val _customDateIso = MutableStateFlow<String?>(null)
    private val _searchQuery = MutableStateFlow("")
    private val _verificationFilter = MutableStateFlow(VerificationFilter.ALL)
    private val _discoveryState = MutableStateFlow<DiscoveryUiState>(DiscoveryUiState.Idle)
    private val _manualSearchResults = MutableStateFlow<List<LocationInfo>>(emptyList())
    private val _isSearchingManualLocation = MutableStateFlow(false)
    private val _hasPermission = MutableStateFlow(locationRepo.hasLocationPermission())
    private val _selectedCalendarMonth = MutableStateFlow(YearMonth.now())
    private val _selectedCalendarDate = MutableStateFlow(LocalDate.now())

    private var initialDiscoveryTriggered = false

    private val eventsFlow = prefsStore.preferencesFlow.flatMapLatest { prefs ->
        discoveryRepo.observeEvents(
            userLat = prefs.savedLocation?.latitude,
            userLon = prefs.savedLocation?.longitude
        )
    }

    private val venuesFlow = prefsStore.preferencesFlow.flatMapLatest { prefs ->
        discoveryRepo.observePublicVenues(
            userLat = prefs.savedLocation?.latitude,
            userLon = prefs.savedLocation?.longitude
        )
    }

    private val filterParamsFlow = combine(
        _dateFilter,
        _customDateIso,
        _searchQuery,
        _verificationFilter
    ) { dateFilter, customDate, query, verFilter ->
        FilterParams(dateFilter, customDate, query, verFilter)
    }

    private val calendarParamsFlow = combine(
        _selectedCalendarMonth,
        _selectedCalendarDate,
        _manualSearchResults,
        _isSearchingManualLocation
    ) { month, date, manualResults, searchingManual ->
        CalendarAndLocationState(month, date, manualResults, searchingManual)
    }

    val uiState: StateFlow<WeddingFinderUiState> = combine(
        prefsStore.preferencesFlow,
        eventsFlow,
        venuesFlow,
        filterParamsFlow,
        _discoveryState,
        _hasPermission,
        calendarParamsFlow
    ) { values ->
        val prefs = values[0] as com.example.data.local.UserPreferences
        @Suppress("UNCHECKED_CAST")
        val events = values[1] as List<WeddingEvent>
        @Suppress("UNCHECKED_CAST")
        val venues = values[2] as List<PublicVenue>
        val filters = values[3] as FilterParams
        val discState = values[4] as DiscoveryUiState
        val hasPerm = values[5] as Boolean
        val calState = values[6] as CalendarAndLocationState

        val today = LocalDate.now()
        val tomorrow = today.plusDays(1)
        val plus7 = today.plusDays(7)
        val plus30 = today.plusDays(30)

        val withinRadiusEvents = events.filter { ev ->
            ev.distanceKm == null || ev.distanceKm <= prefs.radiusKm.km
        }

        val filtered = withinRadiusEvents.filter { ev ->
            val evDate = GeoUtils.parseLocalDateOrNull(ev.weddingDate)
            val matchesDate = when (filters.dateFilter) {
                DateFilter.ALL -> true
                DateFilter.TODAY -> evDate == today
                DateFilter.TOMORROW -> evDate == tomorrow
                DateFilter.NEXT_7_DAYS -> evDate != null && !evDate.isBefore(today) && !evDate.isAfter(plus7)
                DateFilter.NEXT_30_DAYS -> evDate != null && !evDate.isBefore(today) && !evDate.isAfter(plus30)
                DateFilter.CUSTOM_DATE -> filters.customDateIso == null || ev.weddingDate == filters.customDateIso
            }

            val matchesVerification = when (filters.verificationFilter) {
                VerificationFilter.ALL -> true
                VerificationFilter.CONFIRMED -> ev.verificationStatus == VerificationStatus.CONFIRMED
                VerificationFilter.UNVERIFIED -> ev.verificationStatus == VerificationStatus.UNVERIFIED
                VerificationFilter.EXPIRED -> ev.verificationStatus == VerificationStatus.EXPIRED
            }

            val q = filters.query.trim().lowercase()
            val matchesQuery = q.isBlank() || listOfNotNull(
                ev.brideName,
                ev.groomName,
                ev.marriageLawnName,
                ev.banquetHallName,
                ev.venueAddress,
                ev.city,
                ev.district,
                ev.sourceTitle
            ).any { it.lowercase().contains(q) }

            matchesDate && matchesVerification && matchesQuery
        }

        val todayCount = withinRadiusEvents.count {
            GeoUtils.parseLocalDateOrNull(it.weddingDate) == today &&
                it.verificationStatus != VerificationStatus.EXPIRED
        }
        val tomorrowCount = withinRadiusEvents.count {
            GeoUtils.parseLocalDateOrNull(it.weddingDate) == tomorrow
        }
        val upcoming7Count = withinRadiusEvents.count {
            val d = GeoUtils.parseLocalDateOrNull(it.weddingDate)
            d != null && !d.isBefore(today) && !d.isAfter(plus7)
        }
        val confirmedCount = withinRadiusEvents.count {
            it.verificationStatus == VerificationStatus.CONFIRMED
        }

        val venuesInRadius = venues.filter { v ->
            v.distanceKm == null || v.distanceKm <= prefs.radiusKm.km
        }

        WeddingFinderUiState(
            location = prefs.savedLocation,
            radiusKm = prefs.radiusKm,
            autoRefreshEnabled = prefs.autoRefreshEnabled,
            lastRefreshMillis = prefs.lastRefreshMillis,
            hasLocationPermission = hasPerm,
            dateFilter = filters.dateFilter,
            customDateIso = filters.customDateIso,
            searchQuery = filters.query,
            verificationFilter = filters.verificationFilter,
            allEvents = withinRadiusEvents,
            filteredEvents = filtered,
            nearbyVenues = venuesInRadius,
            todayCount = todayCount,
            tomorrowCount = tomorrowCount,
            upcoming7Count = upcoming7Count,
            confirmedCount = confirmedCount,
            discoveryState = discState,
            manualSearchResults = calState.manualResults,
            isSearchingManualLocation = calState.searchingManual,
            selectedCalendarMonth = calState.month,
            selectedCalendarDate = calState.date
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = WeddingFinderUiState()
    )

    init {
        viewModelScope.launch {
            prefsStore.preferencesFlow.collect { prefs ->
                WeddingSyncWorker.scheduleOrCancel(getApplication(), prefs.autoRefreshEnabled)
                if (!initialDiscoveryTriggered && prefs.savedLocation != null) {
                    initialDiscoveryTriggered = true
                    val ageMillis = System.currentTimeMillis() - prefs.lastRefreshMillis
                    if (prefs.lastRefreshMillis == 0L || ageMillis > THREE_HOURS_MS) {
                        if (locationRepo.hasLocationPermission()) {
                            detectGpsAndRefresh()
                        } else {
                            refreshDiscovery(customQuery = null)
                        }
                    }
                }
            }
        }
    }

    fun onPermissionResult(granted: Boolean) {
        _hasPermission.value = granted
        if (granted) {
            detectGpsAndRefresh()
        }
    }

    fun detectGpsAndRefresh() {
        viewModelScope.launch {
            _discoveryState.value = DiscoveryUiState.Loading("Detecting GPS location & city...")
            val locResult = locationRepo.detectCurrentLocation()
            locResult.onSuccess { location ->
                _hasPermission.value = true
                runDiscoveryPipeline(location, uiState.value.radiusKm.km, null)
            }.onFailure { err ->
                Log.w(TAG, "GPS detection failed: ${err.message}")
                _discoveryState.value = DiscoveryUiState.Error(
                    err.localizedMessage ?: "Could not detect GPS location. Try manual city selection."
                )
            }
        }
    }

    fun refreshDiscovery(customQuery: String? = null) {
        val currentLoc = uiState.value.location ?: return
        viewModelScope.launch {
            runDiscoveryPipeline(currentLoc, uiState.value.radiusKm.km, customQuery)
        }
    }

    private suspend fun runDiscoveryPipeline(
        location: LocationInfo,
        radiusKm: Int,
        customQuery: String?
    ) {
        _discoveryState.value = DiscoveryUiState.Loading(
            if (!customQuery.isNullOrBlank()) {
                "Searching public sources for \"$customQuery\" in ${location.city}..."
            } else {
                "Discovering public venues & wedding announcements within $radiusKm km of ${location.city}..."
            }
        )
        try {
            val result = discoveryRepo.discoverAndSync(
                location = location,
                radiusKm = radiusKm,
                customQuery = customQuery
            ).getOrThrow()
            _discoveryState.value = DiscoveryUiState.Success(result)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Discovery timed out", e)
            _discoveryState.value = DiscoveryUiState.Error(
                "AI discovery timed out after 60 seconds. Check internet connection and retry."
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Discovery pipeline failed", e)
            _discoveryState.value = DiscoveryUiState.Error(
                e.localizedMessage ?: "Failed to scan public wedding sources."
            )
        }
    }

    fun setRadiusKm(radius: RadiusKm) {
        viewModelScope.launch {
            prefsStore.setRadiusKm(radius)
            refreshDiscovery()
        }
    }

    fun setDateFilter(filter: DateFilter, customDateIso: String? = null) {
        _dateFilter.value = filter
        _customDateIso.value = customDateIso
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setVerificationFilter(filter: VerificationFilter) {
        _verificationFilter.value = filter
    }

    fun setAutoRefreshEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsStore.setAutoRefreshEnabled(enabled)
        }
    }

    fun searchManualLocation(query: String) {
        viewModelScope.launch {
            _isSearchingManualLocation.value = true
            _manualSearchResults.value = runCatching {
                locationRepo.searchManualLocations(query)
            }.getOrDefault(emptyList())
            _isSearchingManualLocation.value = false
        }
    }

    fun selectManualLocation(location: LocationInfo) {
        viewModelScope.launch {
            locationRepo.selectManualLocation(location)
            _manualSearchResults.value = emptyList()
            runDiscoveryPipeline(location, uiState.value.radiusKm.km, null)
        }
    }

    fun selectPresetCity(preset: CityPreset) {
        viewModelScope.launch {
            locationRepo.selectPresetCity(preset)
            val loc = LocationInfo(
                latitude = preset.latitude,
                longitude = preset.longitude,
                city = preset.city,
                district = preset.district,
                state = preset.state,
                nearbyAreas = emptyList(),
                displayName = "${preset.city}, ${preset.state}",
                isManual = true
            )
            runDiscoveryPipeline(loc, uiState.value.radiusKm.km, null)
        }
    }

    fun selectCalendarDate(date: LocalDate) {
        _selectedCalendarDate.value = date
        _selectedCalendarMonth.value = YearMonth.from(date)
    }

    fun changeCalendarMonth(offsetMonths: Long) {
        _selectedCalendarMonth.value = _selectedCalendarMonth.value.plusMonths(offsetMonths)
    }

    fun clearCachedEvents() {
        viewModelScope.launch {
            discoveryRepo.clearCachedData()
        }
    }

    private data class FilterParams(
        val dateFilter: DateFilter,
        val customDateIso: String?,
        val query: String,
        val verificationFilter: VerificationFilter
    )

    private data class CalendarAndLocationState(
        val month: YearMonth,
        val date: LocalDate,
        val manualResults: List<LocationInfo>,
        val searchingManual: Boolean
    )

    companion object {
        private const val TAG = "WeddingFinderVM"
        private const val THREE_HOURS_MS = 3 * 60 * 60 * 1000L
    }
}
