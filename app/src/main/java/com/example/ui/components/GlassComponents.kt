package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.GeoUtils
import com.example.domain.model.CityPreset
import com.example.domain.model.IndianCityPresets
import com.example.domain.model.LocationInfo
import com.example.domain.model.PublicVenue
import com.example.domain.model.RadiusKm
import com.example.domain.model.VerificationStatus
import com.example.domain.model.WeddingEvent
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ConfirmedEmerald
import com.example.ui.theme.ConfirmedEmeraldSoft
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.ExpiredSlate
import com.example.ui.theme.ExpiredSlateSoft
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.MarigoldGold
import com.example.ui.theme.UnverifiedAmber
import com.example.ui.theme.UnverifiedAmberSoft

@Composable
fun GlassBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val dark = isSystemInDarkTheme()
    val bgBrush = if (dark) {
        Brush.radialGradient(
            colors = listOf(
                Color(0xFF3A1220),
                Color(0xFF1F1117),
                Color(0xFF140C10)
            ),
            center = Offset(220f, 120f),
            radius = 1600f
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color(0xFFFDF7EE),
                Color(0xFFFBF0E6),
                Color(0xFFF9EAE8),
                Color(0xFFFBF7F2)
            ),
            start = Offset(0f, 0f),
            end = Offset(900f, 1800f)
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgBrush)
    ) {
        content()
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    highlightBorder: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val dark = isSystemInDarkTheme()
    val glassBg = if (dark) {
        Color(0xFF281A20).copy(alpha = 0.78f)
    } else {
        Color.White.copy(alpha = 0.76f)
    }
    val borderColor = when {
        highlightBorder -> CrimsonPrimary.copy(alpha = 0.45f)
        dark -> ChampagneGold.copy(alpha = 0.25f)
        else -> GoldHairline.copy(alpha = 0.42f)
    }
    val shape = RoundedCornerShape(22.dp)

    Surface(
        modifier = modifier
            .clip(shape)
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
            ),
        shape = shape,
        color = glassBg,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun VerificationBadge(
    status: VerificationStatus,
    modifier: Modifier = Modifier
) {
    val (bgColor, fgColor, icon) = when (status) {
        VerificationStatus.CONFIRMED -> Triple(
            ConfirmedEmeraldSoft,
            ConfirmedEmerald,
            Icons.Rounded.Verified
        )
        VerificationStatus.UNVERIFIED -> Triple(
            UnverifiedAmberSoft,
            UnverifiedAmber,
            Icons.Rounded.ErrorOutline
        )
        VerificationStatus.EXPIRED -> Triple(
            ExpiredSlateSoft,
            ExpiredSlate,
            Icons.Rounded.EventBusy
        )
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = bgColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = status.label,
                tint = fgColor,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = status.label,
                style = MaterialTheme.typography.labelSmall,
                color = fgColor,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun WeddingEventCard(
    event: WeddingEvent,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("wedding_event_card_${event.id}"),
        onClick = onClick,
        highlightBorder = event.verificationStatus == VerificationStatus.CONFIRMED
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            VerificationBadge(status = event.verificationStatus)
            if (event.distanceKm != null) {
                Text(
                    text = GeoUtils.formatDistance(event.distanceKm),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = event.coupleHeadline,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.CalendarMonth,
                contentDescription = "Wedding date",
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = GeoUtils.formatDisplayDate(event.weddingDate),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            val timeDisplay = event.weddingTime?.takeIf { it.isNotBlank() } ?: "Time not disclosed"
            Text(
                text = "• $timeDisplay",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Place,
                contentDescription = "Venue address",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(16.dp)
            )
            Column {
                val venueTitle = listOfNotNull(event.marriageLawnName, event.banquetHallName)
                    .distinct()
                    .joinToString(" • ")
                if (venueTitle.isNotBlank()) {
                    Text(
                        text = venueTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = "${event.venueAddress} (${event.city}, ${event.district})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Public,
                    contentDescription = "Public source",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = event.sourceTitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(
                onClick = { openExternalUrl(context, event.sourceUrl) },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("open_source_${event.id}")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = "Open source link",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun PublicVenueCard(
    venue: PublicVenue,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("public_venue_card_${venue.id}"),
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.secondaryContainer
            ) {
                Text(
                    text = venue.category,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            if (venue.distanceKm != null) {
                Text(
                    text = GeoUtils.formatDistance(venue.distanceKm),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = venue.name,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = venue.address,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(
                onClick = { openNavigation(context, venue.latitude, venue.longitude, venue.name) },
                modifier = Modifier.testTag("venue_navigate_${venue.id}"),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Directions,
                    contentDescription = "Navigate to venue",
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Directions", style = MaterialTheme.typography.labelMedium)
            }
            if (!venue.websiteUrl.isNullOrBlank()) {
                OutlinedButton(
                    onClick = { openExternalUrl(context, venue.websiteUrl) },
                    modifier = Modifier.testTag("venue_website_${venue.id}"),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = "Open venue website",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Website", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
fun EmptyDiscoveryState(
    title: String = "No public information found",
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("empty_discovery_state"),
        contentPadding = PaddingValues(20.dp)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_empty_discovery),
            contentDescription = "No public wedding information illustration",
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .clip(RoundedCornerShape(16.dp)),
            contentScale = ContentScale.Crop
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (actionLabel != null && onAction != null) {
            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = onAction,
                modifier = Modifier.testTag("empty_state_action_button")
            ) {
                Text(actionLabel)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun WeddingDetailSheet(
    event: WeddingEvent,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                VerificationBadge(status = event.verificationStatus)
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close detail")
                }
            }

            Text(
                text = event.coupleHeadline,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            DetailInfoRow("Bride's Name", event.brideName ?: "Not publicly disclosed")
            DetailInfoRow("Groom's Name", event.groomName ?: "Not publicly disclosed")
            DetailInfoRow("Wedding Date", GeoUtils.formatDisplayDate(event.weddingDate))
            DetailInfoRow("Wedding Time", event.weddingTime ?: "Not publicly disclosed")
            DetailInfoRow("Marriage Lawn", event.marriageLawnName ?: "Not specified")
            DetailInfoRow("Banquet Hall", event.banquetHallName ?: "Not specified")
            DetailInfoRow("Venue Address", event.venueAddress)
            DetailInfoRow("City & District", "${event.city}, ${event.district}")
            DetailInfoRow(
                "Coordinates",
                if (event.coordinatesVerified && event.latitude != null && event.longitude != null) {
                    "${String.format("%.4f", event.latitude)}, ${String.format("%.4f", event.longitude)} (Verified)"
                } else {
                    "Unverified — not plotted on confirmed map"
                }
            )
            if (event.distanceKm != null) {
                DetailInfoRow("Distance", GeoUtils.formatDistance(event.distanceKm))
            }
            DetailInfoRow(
                "Source Published",
                event.sourcePublishedDate ?: "Date not stated on source"
            )
            DetailInfoRow("Verification Note", event.verificationNotes)

            Spacer(modifier = Modifier.height(4.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { openExternalUrl(context, event.sourceUrl) },
                    modifier = Modifier.testTag("detail_open_source_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("View Public Source")
                }

                if (event.coordinatesVerified && event.latitude != null && event.longitude != null) {
                    FilledTonalButton(
                        onClick = {
                            openNavigation(
                                context,
                                event.latitude,
                                event.longitude,
                                event.primaryVenueName
                            )
                        },
                        modifier = Modifier.testTag("detail_navigate_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Directions,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Navigate to Venue")
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailInfoRow(label: String, value: String) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LocationPickerSheet(
    currentLocation: LocationInfo?,
    currentRadius: RadiusKm,
    searchResults: List<LocationInfo>,
    isSearching: Boolean,
    onRequestGps: () -> Unit,
    onSearchQuery: (String) -> Unit,
    onSelectLocation: (LocationInfo) -> Unit,
    onSelectPreset: (CityPreset) -> Unit,
    onSelectRadius: (RadiusKm) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Location & Search Radius",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close location sheet")
                    }
                }
                if (currentLocation != null) {
                    Text(
                        text = "Active: ${currentLocation.displayName} (${if (currentLocation.isManual) "Manual" else "GPS"})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                Button(
                    onClick = {
                        onRequestGps()
                        onDismiss()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("use_gps_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Icon(Icons.Rounded.GpsFixed, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Detect Current Location (GPS)")
                }
            }

            item {
                Text(
                    text = "Search Radius",
                    style = MaterialTheme.typography.titleSmall
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RadiusKm.entries.forEach { radius ->
                        val selected = radius == currentRadius
                        AssistChip(
                            onClick = { onSelectRadius(radius) },
                            label = { Text(radius.label) },
                            leadingIcon = if (selected) {
                                {
                                    Icon(
                                        Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else null,
                            modifier = Modifier.testTag("radius_chip_${radius.km}")
                        )
                    }
                }
            }

            item {
                Text(
                    text = "Manual City or District in India",
                    style = MaterialTheme.typography.titleSmall
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        label = { Text("Enter city, district or town") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("manual_location_input")
                    )
                    FilledTonalButton(
                        onClick = { onSearchQuery(query) },
                        enabled = query.isNotBlank() && !isSearching,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("manual_location_search_btn")
                    ) {
                        if (isSearching) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Rounded.Search, contentDescription = "Search Indian city")
                        }
                    }
                }
            }

            if (searchResults.isNotEmpty()) {
                items(searchResults) { loc ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSelectLocation(loc)
                                onDismiss()
                            },
                        shape = RoundedCornerShape(14.dp),
                        tonalElevation = 1.dp,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Rounded.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column {
                                Text(loc.displayName, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "District: ${loc.district} • ${loc.state}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Popular Indian Cities",
                    style = MaterialTheme.typography.titleSmall
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IndianCityPresets.popular.forEach { preset ->
                        AssistChip(
                            onClick = {
                                onSelectPreset(preset)
                                onDismiss()
                            },
                            label = { Text(preset.city) },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.LocationCity,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                            },
                            modifier = Modifier.testTag("preset_city_${preset.city}")
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacyAndTechSheet(
    autoRefreshEnabled: Boolean,
    onToggleAutoRefresh: (Boolean) -> Unit,
    onClearCache: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text("Privacy & Discovery Engine", style = MaterialTheme.typography.headlineMedium)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close privacy sheet")
                }
            }

            GlassCard(contentPadding = PaddingValues(14.dp)) {
                Text("Zero-Account Personal Privacy", style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "• No registration, email, login, or subscription required.\n" +
                        "• Discovered weddings & preferences are stored locally on your device via Room & DataStore.\n" +
                        "• GPS permission is requested explicitly and never sent unless discovering nearby areas.\n" +
                        "• Only publicly accessible sources are scanned; login walls and private groups are never bypassed.\n" +
                        "• Phone numbers are automatically redacted.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            GlassCard(contentPadding = PaddingValues(14.dp)) {
                Text("Open-Source & Free Stack", style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "• Maps & Geocoding: OpenStreetMap (OSMDroid), Nominatim & Overpass API (no map API key required).\n" +
                        "• Public Discovery: Public web search, Google News India RSS & local venue public websites.\n" +
                        "• AI Verification: Gemini via Firebase AI Logic with App Check attestation (no API key required).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Periodic Background Refresh", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Automatically check public sources every 12h on connected networks",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = autoRefreshEnabled,
                    onCheckedChange = onToggleAutoRefresh,
                    modifier = Modifier.testTag("auto_refresh_switch")
                )
            }

            OutlinedButton(
                onClick = {
                    onClearCache()
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("clear_cache_button")
            ) {
                Text("Clear Cached Wedding Events")
            }
        }
    }
}

fun openExternalUrl(context: Context, url: String) {
    val safeUrl = if (url.startsWith("http://") || url.startsWith("https://")) {
        url
    } else {
        "https://$url"
    }
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)))
    }
}

fun openNavigation(context: Context, lat: Double, lon: Double, label: String) {
    val encodedLabel = Uri.encode(label)
    val geoUri = Uri.parse("geo:$lat,$lon?q=$lat,$lon($encodedLabel)")
    val mapIntent = Intent(Intent.ACTION_VIEW, geoUri)
    runCatching {
        context.startActivity(mapIntent)
    }.onFailure {
        val fallbackUri = Uri.parse("https://www.openstreetmap.org/?mlat=$lat&mlon=$lon#map=16/$lat/$lon")
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, fallbackUri)) }
    }
}
