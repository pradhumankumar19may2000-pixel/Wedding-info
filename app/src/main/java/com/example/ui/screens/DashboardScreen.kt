package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Upcoming
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.DateFilter
import com.example.domain.model.VerificationStatus
import com.example.domain.model.WeddingEvent
import com.example.ui.DiscoveryUiState
import com.example.ui.WeddingFinderUiState
import com.example.ui.components.EmptyDiscoveryState
import com.example.ui.components.GlassCard
import com.example.ui.components.PublicVenueCard
import com.example.ui.components.WeddingEventCard
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.MarigoldGold
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    uiState: WeddingFinderUiState,
    onOpenLocationPicker: () -> Unit,
    onOpenPrivacySheet: () -> Unit,
    onSelectDateFilter: (DateFilter) -> Unit,
    onNavigateToMap: () -> Unit,
    onNavigateToSearch: () -> Unit,
    onNavigateToCalendar: () -> Unit,
    onRefresh: () -> Unit,
    onRequestGps: () -> Unit,
    onEventClick: (WeddingEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("dashboard_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top Header Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "AI Wedding Finder India",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Public Wedding & Venue Intelligence • No Login Required",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = onOpenPrivacySheet,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("privacy_info_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = "Privacy and discovery engine info",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Location & Radius Glass Control Card
        item {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("location_glass_card"),
                onClick = onOpenLocationPicker,
                contentPadding = PaddingValues(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (uiState.location?.isManual == false) {
                                    Icons.Rounded.GpsFixed
                                } else {
                                    Icons.Rounded.LocationOn
                                },
                                contentDescription = "Active Location",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        Column {
                            Text(
                                text = uiState.location?.displayName ?: "Select City in India",
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val districtText = uiState.location?.let {
                                "District: ${it.district} • Within ${uiState.radiusKm.label}"
                            } ?: "Tap to detect GPS or select city"
                            Text(
                                text = districtText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    IconButton(
                        onClick = onRequestGps,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("quick_gps_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GpsFixed,
                            contentDescription = "Detect GPS location",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                val areas = uiState.location?.nearbyAreas.orEmpty()
                if (areas.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        areas.take(5).forEach { area ->
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                            ) {
                                Text(
                                    text = area,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Hero Banner with Glass Overlay & Live Counts
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .clip(RoundedCornerShape(24.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_banner),
                    contentDescription = "Indian wedding courtyard banner",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFF280811).copy(alpha = 0.25f),
                                    Color(0xFF280811).copy(alpha = 0.82f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.White.copy(alpha = 0.18f)
                        ) {
                            Text(
                                text = "Live Public Discovery",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                        if (uiState.lastRefreshMillis > 0L) {
                            val formatted = SimpleDateFormat("hh:mm a", Locale.getDefault())
                                .format(Date(uiState.lastRefreshMillis))
                            Text(
                                text = "Updated $formatted",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HeroMetricPill("Confirmed", uiState.confirmedCount.toString(), Modifier.weight(1f))
                        HeroMetricPill("Today", uiState.todayCount.toString(), Modifier.weight(1f))
                        HeroMetricPill("Next 7d", uiState.upcoming7Count.toString(), Modifier.weight(1f))
                        HeroMetricPill("Venues", uiState.nearbyVenues.size.toString(), Modifier.weight(1f))
                    }
                }
            }
        }

        // Discovery Status / Error Banner
        item {
            AnimatedVisibility(visible = uiState.discoveryState is DiscoveryUiState.Loading) {
                val msg = (uiState.discoveryState as? DiscoveryUiState.Loading)?.statusMessage.orEmpty()
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.5.dp
                        )
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            AnimatedVisibility(visible = uiState.discoveryState is DiscoveryUiState.Error) {
                val errMsg = (uiState.discoveryState as? DiscoveryUiState.Error)?.message.orEmpty()
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("discovery_error_card"),
                    highlightBorder = true,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Rounded.ErrorOutline,
                            contentDescription = "Error",
                            tint = MaterialTheme.colorScheme.error
                        )
                        Text(
                            text = errMsg,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = onRefresh,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("Retry")
                        }
                    }
                }
            }
        }

        // 8-Tile Glassmorphism Quick Actions Grid
        item {
            Text(
                text = "Quick Discovery",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(8.dp))

            val quickTiles = listOf(
                QuickTileSpec(
                    "Nearby Weddings",
                    "${uiState.allEvents.size} found",
                    Icons.Rounded.NearMe,
                    uiState.dateFilter == DateFilter.ALL,
                    "tile_nearby"
                ) { onSelectDateFilter(DateFilter.ALL) },
                QuickTileSpec(
                    "Today's Weddings",
                    "${uiState.todayCount} events",
                    Icons.Rounded.Today,
                    uiState.dateFilter == DateFilter.TODAY,
                    "tile_today"
                ) { onSelectDateFilter(DateFilter.TODAY) },
                QuickTileSpec(
                    "Tomorrow's Weddings",
                    "${uiState.tomorrowCount} events",
                    Icons.Rounded.Schedule,
                    uiState.dateFilter == DateFilter.TOMORROW,
                    "tile_tomorrow"
                ) { onSelectDateFilter(DateFilter.TOMORROW) },
                QuickTileSpec(
                    "Upcoming Weddings",
                    "${uiState.upcoming7Count} in 7d",
                    Icons.Rounded.Upcoming,
                    uiState.dateFilter == DateFilter.NEXT_7_DAYS || uiState.dateFilter == DateFilter.NEXT_30_DAYS,
                    "tile_upcoming"
                ) { onSelectDateFilter(DateFilter.NEXT_30_DAYS) },
                QuickTileSpec(
                    "Wedding Map",
                    "Live OSM pins",
                    Icons.Rounded.Map,
                    false,
                    "tile_map"
                ) { onNavigateToMap() },
                QuickTileSpec(
                    "Search Weddings",
                    "Lawn, couple, area",
                    Icons.Rounded.Search,
                    false,
                    "tile_search"
                ) { onNavigateToSearch() },
                QuickTileSpec(
                    "Wedding Calendar",
                    "Monthly view",
                    Icons.Rounded.CalendarMonth,
                    false,
                    "tile_calendar"
                ) { onNavigateToCalendar() },
                QuickTileSpec(
                    "Refresh Results",
                    "Scan public web",
                    Icons.Rounded.Refresh,
                    false,
                    "tile_refresh"
                ) { onRefresh() }
            )

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                maxItemsInEachRow = 2,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                quickTiles.forEach { tile ->
                    GlassCard(
                        modifier = Modifier
                            .weight(1f)
                            .testTag(tile.testTag),
                        onClick = tile.onClick,
                        highlightBorder = tile.selected,
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (tile.selected) CrimsonPrimary
                                        else MaterialTheme.colorScheme.primaryContainer
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = tile.icon,
                                    contentDescription = tile.title,
                                    tint = if (tile.selected) Color.White else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = tile.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = tile.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Filter Chips Strip
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    DateFilter.ALL,
                    DateFilter.TODAY,
                    DateFilter.TOMORROW,
                    DateFilter.NEXT_7_DAYS,
                    DateFilter.NEXT_30_DAYS
                ).forEach { filter ->
                    FilterChip(
                        selected = uiState.dateFilter == filter,
                        onClick = { onSelectDateFilter(filter) },
                        label = { Text(filter.label) },
                        modifier = Modifier.testTag("dashboard_filter_${filter.name}")
                    )
                }
            }
        }

        // Discovered Public Wedding Events
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Discovered Public Weddings",
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = "${uiState.filteredEvents.size} shown",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (uiState.filteredEvents.isEmpty()) {
            item {
                val infoMsg = (uiState.discoveryState as? DiscoveryUiState.Success)?.result?.notice
                    ?: "No public wedding announcements were found for ${uiState.location?.city ?: "this area"} matching '${uiState.dateFilter.label}' within ${uiState.radiusKm.label}. Try refreshing public sources or widening your distance radius."
                EmptyDiscoveryState(
                    title = "No public information found",
                    subtitle = infoMsg,
                    actionLabel = "Scan Public Sources Now",
                    onAction = onRefresh
                )
            }
        } else {
            // Confirmed & Unverified first, Expired clearly separated
            val activeEvents = uiState.filteredEvents.filter {
                it.verificationStatus != VerificationStatus.EXPIRED
            }
            val expiredEvents = uiState.filteredEvents.filter {
                it.verificationStatus == VerificationStatus.EXPIRED
            }

            items(activeEvents, key = { it.id }) { event ->
                WeddingEventCard(
                    event = event,
                    onClick = { onEventClick(event) }
                )
            }

            if (expiredEvents.isNotEmpty()) {
                item {
                    Text(
                        text = "Expired Public Announcements",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
                items(expiredEvents, key = { it.id }) { event ->
                    WeddingEventCard(
                        event = event,
                        onClick = { onEventClick(event) }
                    )
                }
            }
        }

        // Nearby Marriage Lawns & Banquet Halls discovered via OpenStreetMap Overpass
        if (uiState.nearbyVenues.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Nearby Marriage Lawns & Banquet Halls",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "Real public venues from OpenStreetMap within ${uiState.radiusKm.label}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            items(uiState.nearbyVenues.take(8), key = { it.id }) { venue ->
                PublicVenueCard(venue = venue)
            }
        }
    }
}

@Composable
private fun HeroMetricPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.16f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.88f),
                maxLines = 1
            )
        }
    }
}

private data class QuickTileSpec(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val selected: Boolean,
    val testTag: String,
    val onClick: () -> Unit
)
