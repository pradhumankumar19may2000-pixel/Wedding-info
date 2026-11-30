package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.example.core.GeoUtils
import com.example.domain.model.PublicVenue
import com.example.domain.model.WeddingEvent
import com.example.ui.WeddingFinderUiState
import com.example.ui.components.GlassCard
import com.example.ui.components.VerificationBadge
import com.example.ui.components.openExternalUrl
import com.example.ui.components.openNavigation
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import java.io.File

private sealed interface MapSelection {
    data class ConfirmedWedding(val event: WeddingEvent) : MapSelection
    data class LocalVenue(val venue: PublicVenue) : MapSelection
}

@Composable
fun MapScreen(
    uiState: WeddingFinderUiState,
    onEventClick: (WeddingEvent) -> Unit,
    onCenterGps: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showPublicVenuesLayer by remember { mutableStateOf(true) }
    var selectedItem by remember { mutableStateOf<MapSelection?>(null) }

    // Strictly ONLY CONFIRMED weddings with verified coordinates are placed as wedding markers
    val confirmedMapEvents = remember(uiState.allEvents) {
        uiState.allEvents.filter { it.isEligibleForMap }
    }

    // Configure OSMDroid without needing storage permissions
    remember {
        val osmdroidBase = File(context.cacheDir, "osmdroid").apply { mkdirs() }
        val osmdroidTiles = File(osmdroidBase, "tiles").apply { mkdirs() }
        Configuration.getInstance().apply {
            userAgentValue = context.packageName
            osmdroidBasePath = osmdroidBase
            osmdroidTileCache = osmdroidTiles
        }
        true
    }

    val mapView = remember {
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            controller.setZoom(12.0)
        }
    }

    DisposableEffect(mapView) {
        mapView.onResume()
        onDispose {
            mapView.onPause()
            mapView.onDetach()
        }
    }

    val centerLat = uiState.location?.latitude ?: 28.6139
    val centerLon = uiState.location?.longitude ?: 77.2090

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("map_screen")
    ) {
        AndroidView(
            factory = { mapView },
            update = { mv ->
                mv.overlays.clear()

                // User / Selected City Anchor Marker
                val anchorPoint = GeoPoint(centerLat, centerLon)
                val anchorMarker = Marker(mv).apply {
                    position = anchorPoint
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    title = uiState.location?.displayName ?: "Search Center"
                    icon = ContextCompat.getDrawable(context, android.R.drawable.ic_menu_mylocation)
                    setOnMarkerClickListener { _, _ -> true }
                }
                mv.overlays.add(anchorMarker)

                // Confirmed Wedding Markers ONLY
                confirmedMapEvents.forEach { event ->
                    val lat = event.latitude ?: return@forEach
                    val lon = event.longitude ?: return@forEach
                    val marker = Marker(mv).apply {
                        position = GeoPoint(lat, lon)
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                        title = event.coupleHeadline
                        snippet = "${event.primaryVenueName} • ${GeoUtils.formatDisplayDate(event.weddingDate)}"
                        icon = ContextCompat.getDrawable(context, android.R.drawable.star_big_on)
                        setOnMarkerClickListener { _, _ ->
                            selectedItem = MapSelection.ConfirmedWedding(event)
                            true
                        }
                    }
                    mv.overlays.add(marker)
                }

                // Optional OpenStreetMap Public Marriage Lawn / Banquet Hall markers (distinct from confirmed weddings)
                if (showPublicVenuesLayer) {
                    uiState.nearbyVenues.take(30).forEach { venue ->
                        val marker = Marker(mv).apply {
                            position = GeoPoint(venue.latitude, venue.longitude)
                            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                            title = "${venue.name} (${venue.category})"
                            snippet = venue.address
                            icon = ContextCompat.getDrawable(context, android.R.drawable.ic_dialog_map)
                            setOnMarkerClickListener { _, _ ->
                                selectedItem = MapSelection.LocalVenue(venue)
                                true
                            }
                        }
                        mv.overlays.add(marker)
                    }
                }

                if (mv.mapCenter.latitude == 0.0 && mv.mapCenter.longitude == 0.0) {
                    mv.controller.setCenter(anchorPoint)
                }
                mv.invalidate()
            },
            modifier = Modifier.fillMaxSize()
        )

        // Top Floating Glass Controls
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GlassCard(contentPadding = PaddingValues(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Live Wedding Map (OpenStreetMap)",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "${confirmedMapEvents.size} confirmed wedding pins • Unverified reports excluded",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = {
                            mapView.controller.animateTo(GeoPoint(centerLat, centerLon))
                            mapView.controller.setZoom(12.5)
                            onCenterGps()
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("map_recenter_button")
                    ) {
                        Icon(
                            Icons.Rounded.GpsFixed,
                            contentDescription = "Center map on location",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = showPublicVenuesLayer,
                        onClick = { showPublicVenuesLayer = !showPublicVenuesLayer },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.LocationCity,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text("Public Venues (${uiState.nearbyVenues.size})") },
                        modifier = Modifier.testTag("map_toggle_venues_chip")
                    )
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.tertiaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Verified,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                "${confirmedMapEvents.size} Confirmed",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                }
            }
        }

        // Bottom Selected Marker Info Sheet
        selectedItem?.let { selection ->
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(14.dp)
                    .testTag("map_marker_detail_card"),
                highlightBorder = true,
                contentPadding = PaddingValues(16.dp)
            ) {
                when (selection) {
                    is MapSelection.ConfirmedWedding -> {
                        val ev = selection.event
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            VerificationBadge(status = ev.verificationStatus)
                            IconButton(onClick = { selectedItem = null }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Dismiss marker details")
                            }
                        }
                        Text(ev.coupleHeadline, style = MaterialTheme.typography.titleLarge)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${GeoUtils.formatDisplayDate(ev.weddingDate)} • ${ev.weddingTime ?: "Time not disclosed"}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${ev.primaryVenueName} — ${ev.venueAddress}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (ev.distanceKm != null) {
                            Text(
                                text = GeoUtils.formatDistance(ev.distanceKm),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    if (ev.latitude != null && ev.longitude != null) {
                                        openNavigation(context, ev.latitude, ev.longitude, ev.primaryVenueName)
                                    }
                                },
                                modifier = Modifier.testTag("map_navigate_button")
                            ) {
                                Icon(Icons.Rounded.Directions, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Navigate")
                            }
                            FilledTonalButton(onClick = { onEventClick(ev) }) {
                                Icon(Icons.Rounded.Info, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Details")
                            }
                        }
                    }

                    is MapSelection.LocalVenue -> {
                        val venue = selection.venue
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Text(
                                    text = "Public Venue • ${venue.category}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            IconButton(onClick = { selectedItem = null }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Dismiss venue details")
                            }
                        }
                        Text(venue.name, style = MaterialTheme.typography.titleLarge)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = venue.address,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (venue.distanceKm != null) {
                            Text(
                                text = GeoUtils.formatDistance(venue.distanceKm),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    openNavigation(context, venue.latitude, venue.longitude, venue.name)
                                },
                                modifier = Modifier.testTag("map_venue_navigate_button")
                            ) {
                                Icon(Icons.Rounded.Directions, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Navigate")
                            }
                            if (!venue.websiteUrl.isNullOrBlank()) {
                                OutlinedButton(
                                    onClick = { openExternalUrl(context, venue.websiteUrl) }
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.OpenInNew,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Website")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
