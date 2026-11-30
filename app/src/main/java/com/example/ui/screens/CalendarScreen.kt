package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.GeoUtils
import com.example.domain.model.VerificationStatus
import com.example.domain.model.WeddingEvent
import com.example.ui.WeddingFinderUiState
import com.example.ui.components.EmptyDiscoveryState
import com.example.ui.components.GlassCard
import com.example.ui.components.PublicVenueCard
import com.example.ui.components.WeddingEventCard
import com.example.ui.theme.ConfirmedEmerald
import com.example.ui.theme.UnverifiedAmber
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun CalendarScreen(
    uiState: WeddingFinderUiState,
    onSelectDate: (LocalDate) -> Unit,
    onChangeMonth: (Long) -> Unit,
    onRefresh: () -> Unit,
    onEventClick: (WeddingEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Calendar, 1 = Public Venues

    val eventsByDate = remember(uiState.allEvents) {
        uiState.allEvents.groupBy { GeoUtils.parseLocalDateOrNull(it.weddingDate) }
    }
    val selectedDateEvents = remember(eventsByDate, uiState.selectedCalendarDate) {
        eventsByDate[uiState.selectedCalendarDate].orEmpty()
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("calendar_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Wedding Calendar & Venues",
                style = MaterialTheme.typography.headlineLarge
            )
            Spacer(modifier = Modifier.height(8.dp))
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    modifier = Modifier.testTag("calendar_tab_button")
                ) {
                    Text("Wedding Calendar")
                }
                SegmentedButton(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    modifier = Modifier.testTag("venues_tab_button")
                ) {
                    Text("Local Venues (${uiState.nearbyVenues.size})")
                }
            }
        }

        if (selectedTab == 0) {
            item {
                MonthCalendarGlassCard(
                    month = uiState.selectedCalendarMonth,
                    selectedDate = uiState.selectedCalendarDate,
                    eventsByDate = eventsByDate,
                    onSelectDate = onSelectDate,
                    onChangeMonth = onChangeMonth
                )
            }

            item {
                val dateLabel = uiState.selectedCalendarDate.format(
                    DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.ENGLISH)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = dateLabel,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "${selectedDateEvents.size} events",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (selectedDateEvents.isEmpty()) {
                item {
                    EmptyDiscoveryState(
                        title = "No public information found",
                        subtitle = "No publicly disclosed weddings were found for this date within ${uiState.radiusKm.label} of ${uiState.location?.city ?: "your area"}.",
                        actionLabel = "Refresh Public Sources",
                        onAction = onRefresh
                    )
                }
            } else {
                items(selectedDateEvents, key = { it.id }) { event ->
                    WeddingEventCard(
                        event = event,
                        onClick = { onEventClick(event) }
                    )
                }
            }
        } else {
            if (uiState.nearbyVenues.isEmpty()) {
                item {
                    EmptyDiscoveryState(
                        title = "No public information found",
                        subtitle = "No OpenStreetMap marriage gardens or banquet halls were cached yet for this location.",
                        actionLabel = "Discover Local Venues",
                        onAction = onRefresh
                    )
                }
            } else {
                items(uiState.nearbyVenues, key = { it.id }) { venue ->
                    PublicVenueCard(venue = venue)
                }
            }
        }
    }
}

@Composable
private fun MonthCalendarGlassCard(
    month: YearMonth,
    selectedDate: LocalDate,
    eventsByDate: Map<LocalDate?, List<WeddingEvent>>,
    onSelectDate: (LocalDate) -> Unit,
    onChangeMonth: (Long) -> Unit
) {
    GlassCard(contentPadding = PaddingValues(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { onChangeMonth(-1) },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("calendar_prev_month")
            ) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous month")
            }

            Text(
                text = month.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)),
                style = MaterialTheme.typography.titleLarge
            )

            IconButton(
                onClick = { onChangeMonth(1) },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("calendar_next_month")
            ) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next month")
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(modifier = Modifier.fillMaxWidth()) {
            listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat").forEach { dayName ->
                Text(
                    text = dayName,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        val firstOfMonth = month.atDay(1)
        val leadingEmptyDays = firstOfMonth.dayOfWeek.value % 7 // Sun=0..Sat=6
        val totalDays = month.lengthOfMonth()
        val totalCells = ((leadingEmptyDays + totalDays + 6) / 7) * 7

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            for (rowStart in 0 until totalCells step 7) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    for (offset in 0 until 7) {
                        val cellIndex = rowStart + offset
                        val dayNumber = cellIndex - leadingEmptyDays + 1
                        if (dayNumber in 1..totalDays) {
                            val date = month.atDay(dayNumber)
                            val dayEvents = eventsByDate[date].orEmpty()
                            val isSelected = date == selectedDate
                            val isToday = date == LocalDate.now()

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        when {
                                            isSelected -> MaterialTheme.colorScheme.primary
                                            isToday -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                                            else -> Color.Transparent
                                        }
                                    )
                                    .then(
                                        if (isToday && !isSelected) {
                                            Modifier.border(
                                                1.dp,
                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                                                RoundedCornerShape(12.dp)
                                            )
                                        } else Modifier
                                    )
                                    .clickable { onSelectDate(date) },
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = dayNumber.toString(),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                                    )
                                    if (dayEvents.isNotEmpty()) {
                                        val hasConfirmed = dayEvents.any {
                                            it.verificationStatus == VerificationStatus.CONFIRMED
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (isSelected) Color.White
                                                    else if (hasConfirmed) ConfirmedEmerald
                                                    else UnverifiedAmber
                                                )
                                        )
                                    }
                                }
                            }
                        } else {
                            Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                        }
                    }
                }
            }
        }
    }
}
