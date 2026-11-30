package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.model.DateFilter
import com.example.domain.model.RadiusKm
import com.example.domain.model.WeddingEvent
import com.example.ui.DiscoveryUiState
import com.example.ui.VerificationFilter
import com.example.ui.WeddingFinderUiState
import com.example.ui.components.EmptyDiscoveryState
import com.example.ui.components.GlassCard
import com.example.ui.components.PublicVenueCard
import com.example.ui.components.WeddingEventCard
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    uiState: WeddingFinderUiState,
    onQueryChange: (String) -> Unit,
    onSearchPublicWeb: (String) -> Unit,
    onSelectDateFilter: (DateFilter, String?) -> Unit,
    onSelectRadius: (RadiusKm) -> Unit,
    onSelectVerificationFilter: (VerificationFilter) -> Unit,
    onEventClick: (WeddingEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    var showDatePicker by remember { mutableStateOf(false) }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val millis = datePickerState.selectedDateMillis
                        if (millis != null) {
                            val localDate = Instant.ofEpochMilli(millis)
                                .atZone(ZoneId.systemDefault())
                                .toLocalDate()
                            val iso = localDate.format(DateTimeFormatter.ISO_LOCAL_DATE)
                            onSelectDateFilter(DateFilter.CUSTOM_DATE, iso)
                        }
                        showDatePicker = false
                    }
                ) { Text("Apply Date") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    val matchingVenues = remember(uiState.nearbyVenues, uiState.searchQuery) {
        val q = uiState.searchQuery.trim().lowercase()
        if (q.isBlank()) uiState.nearbyVenues
        else uiState.nearbyVenues.filter {
            it.name.lowercase().contains(q) ||
                it.address.lowercase().contains(q) ||
                it.category.lowercase().contains(q)
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("search_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Smart Wedding Search",
                style = MaterialTheme.typography.headlineLarge
            )
            Text(
                text = "Search by marriage lawn, banquet hall, bride/groom name, area, date, or distance",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            GlassCard(contentPadding = PaddingValues(14.dp)) {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = onQueryChange,
                    label = { Text("Lawn, banquet hall, bride, groom, or area") },
                    leadingIcon = {
                        Icon(Icons.Rounded.Search, contentDescription = "Search icon")
                    },
                    trailingIcon = {
                        if (uiState.searchQuery.isNotBlank()) {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(Icons.Rounded.Clear, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("smart_search_input")
                )

                Spacer(modifier = Modifier.height(10.dp))

                val isLoading = uiState.discoveryState is DiscoveryUiState.Loading
                Button(
                    onClick = { onSearchPublicWeb(uiState.searchQuery) },
                    enabled = !isLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("search_public_web_button")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Scanning Public Sources...")
                    } else {
                        Icon(Icons.Rounded.Public, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            if (uiState.searchQuery.isBlank()) "Discover Public Weddings in ${uiState.location?.city ?: "Area"}"
                            else "Search Public Web for \"${uiState.searchQuery.trim()}\""
                        )
                    }
                }
            }
        }

        // Date Range Filter Chips
        item {
            Text("Timeframe", style = MaterialTheme.typography.labelLarge)
            Spacer(modifier = Modifier.height(6.dp))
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
                        onClick = { onSelectDateFilter(filter, null) },
                        label = { Text(filter.label) },
                        modifier = Modifier.testTag("search_date_${filter.name}")
                    )
                }
                FilterChip(
                    selected = uiState.dateFilter == DateFilter.CUSTOM_DATE,
                    onClick = { showDatePicker = true },
                    leadingIcon = {
                        Icon(
                            Icons.Rounded.CalendarToday,
                            contentDescription = "Pick date",
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(
                            if (uiState.dateFilter == DateFilter.CUSTOM_DATE && uiState.customDateIso != null) {
                                uiState.customDateIso
                            } else "Specific Date"
                        )
                    },
                    modifier = Modifier.testTag("search_date_picker_chip")
                )
            }
        }

        // Distance Radius Filter Chips
        item {
            Text("Distance Radius", style = MaterialTheme.typography.labelLarge)
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RadiusKm.entries.forEach { radius ->
                    FilterChip(
                        selected = uiState.radiusKm == radius,
                        onClick = { onSelectRadius(radius) },
                        label = { Text(radius.label) },
                        modifier = Modifier.testTag("search_radius_${radius.km}")
                    )
                }
            }
        }

        // Verification Status Chips
        item {
            Text("Verification Status", style = MaterialTheme.typography.labelLarge)
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VerificationFilter.entries.forEach { vf ->
                    FilterChip(
                        selected = uiState.verificationFilter == vf,
                        onClick = { onSelectVerificationFilter(vf) },
                        label = { Text(vf.label) },
                        modifier = Modifier.testTag("search_verification_${vf.name}")
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Public Wedding Results", style = MaterialTheme.typography.titleLarge)
                Text(
                    "${uiState.filteredEvents.size} found",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (uiState.filteredEvents.isEmpty()) {
            item {
                EmptyDiscoveryState(
                    title = "No public information found",
                    subtitle = "No publicly disclosed wedding events matched your current search criteria within ${uiState.radiusKm.label} of ${uiState.location?.city ?: "your area"}.",
                    actionLabel = "Search Public Web",
                    onAction = { onSearchPublicWeb(uiState.searchQuery) }
                )
            }
        } else {
            items(uiState.filteredEvents, key = { it.id }) { event ->
                WeddingEventCard(
                    event = event,
                    onClick = { onEventClick(event) }
                )
            }
        }

        if (matchingVenues.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Matching Marriage Lawns & Banquet Halls (${matchingVenues.size})",
                    style = MaterialTheme.typography.titleMedium
                )
            }
            items(matchingVenues.take(10), key = { it.id }) { venue ->
                PublicVenueCard(venue = venue)
            }
        }
    }
}
