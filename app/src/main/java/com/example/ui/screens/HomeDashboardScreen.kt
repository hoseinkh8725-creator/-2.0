package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.CalendarRepository
import com.example.data.local.EventEntity
import com.example.ui.components.CategoryDot
import com.example.ui.components.EmptyEventsState
import com.example.ui.components.EventCard
import com.example.ui.components.FreeGapDivider
import com.example.ui.theme.AppRadii
import com.example.ui.theme.AppSpacing
import com.example.ui.theme.SmartCalendarThemeExtras
import com.example.ui.theme.categoryColorFromHex
import com.example.ui.viewmodel.CalendarUiState
import com.example.util.JalaliDate
import com.example.util.toPersianDigits

@Composable
fun HomeDashboardScreen(
    state: CalendarUiState,
    onSelectDate: (JalaliDate) -> Unit,
    onToggleTheme: () -> Unit,
    onToggleSearch: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onOpenAddForGap: (JalaliDate, Int, Int) -> Unit,
    onEditEvent: (EventEntity) -> Unit,
    onDuplicateEvent: (EventEntity) -> Unit,
    onDeleteEvent: (EventEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = SmartCalendarThemeExtras.colors
    val selectedDate = state.homeSelectedDate
    val weekStart = remember(selectedDate) { selectedDate.startOfWeek() }
    val weekDays = remember(weekStart) { (0..6).map { weekStart.plusDays(it) } }

    val dayOccurrences = remember(state.allEvents, selectedDate) {
        CalendarRepository.eventsForDate(state.allEvents, selectedDate)
    }

    val filteredOccurrences = remember(dayOccurrences, state.allEvents, state.homeSearchVisible, state.homeSearchQuery) {
        if (state.homeSearchVisible && state.homeSearchQuery.isNotBlank()) {
            val q = state.homeSearchQuery.trim()
            state.allEvents
                .filter { it.title.contains(q, ignoreCase = true) || it.location.contains(q, ignoreCase = true) }
                .map { com.example.data.local.EventOccurrence(it, JalaliDate.fromKey(it.dateKey)) }
                .sortedWith(compareBy({ it.date }, { it.startMinutes }))
        } else {
            dayOccurrences
        }
    }

    val subtitleLabel = when (selectedDate) {
        state.today -> "امروز • ${selectedDate.year.toPersianDigits()}"
        state.today.plusDays(1) -> "فردا • ${selectedDate.year.toPersianDigits()}"
        state.today.minusDays(1) -> "دیروز • ${selectedDate.year.toPersianDigits()}"
        else -> "${selectedDate.monthName()} • ${selectedDate.year.toPersianDigits()}"
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(
            start = AppSpacing.PageMargin,
            end = AppSpacing.PageMargin,
            top = AppSpacing.Md,
            bottom = 128.dp
        ),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.CardGap)
    ) {
        // Gradient Header Card
        item(key = "home_header") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(elevation = 4.dp, shape = RoundedCornerShape(AppRadii.Lg))
                    .clip(RoundedCornerShape(AppRadii.Lg))
                    .background(extended.headerGradient(MaterialTheme.colorScheme.primary))
                    .padding(AppSpacing.Md)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.Xs)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.Sm)
                        ) {
                            Text(
                                text = selectedDate.formatFull(),
                                style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(AppRadii.Full))
                                    .background(Color.White.copy(alpha = 0.22f))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = "${dayOccurrences.size.toPersianDigits()} رویداد",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    maxLines = 1
                                )
                            }
                        }
                        Text(
                            text = subtitleLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(
                            onClick = onToggleTheme,
                            modifier = Modifier.testTag("home_theme_toggle")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.20f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (extended.isDark) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                                    contentDescription = "تغییر حالت روشن و تاریک",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = onToggleSearch,
                            modifier = Modifier.testTag("home_search_toggle")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.20f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (state.homeSearchVisible) Icons.Filled.Close else Icons.Filled.Search,
                                    contentDescription = "جستجو در رویدادها",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Expandable search bar
        item(key = "home_search_bar") {
            AnimatedVisibility(visible = state.homeSearchVisible) {
                OutlinedTextField(
                    value = state.homeSearchQuery,
                    onValueChange = onSearchQueryChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_search_input"),
                    placeholder = { Text("جستجو در عنوان یا مکان رویدادها...") },
                    singleLine = true,
                    leadingIcon = {
                        Icon(Icons.Filled.Search, contentDescription = null)
                    },
                    shape = RoundedCornerShape(AppRadii.Md),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    )
                )
            }
        }

        // 7-day Jalali Week Strip (Saturday..Friday)
        item(key = "week_strip") {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(elevation = 1.dp, shape = RoundedCornerShape(AppRadii.Lg)),
                shape = RoundedCornerShape(AppRadii.Lg),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    weekDays.forEach { day ->
                        val isSelected = day == selectedDate
                        val dayEvts = CalendarRepository.eventsForDate(state.allEvents, day)
                        val dotColor = if (isSelected) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            val firstCat = dayEvts.firstOrNull()?.event?.categoryId?.let { state.categoriesById[it] }
                            if (firstCat != null) categoryColorFromHex(firstCat.colorHex) else Color.Transparent
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(AppRadii.Full))
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent
                                )
                                .clickable { onSelectDate(day) }
                                .padding(vertical = 8.dp)
                                .testTag("week_day_${day.toKey()}"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = day.shortDayName(),
                                style = MaterialTheme.typography.labelMedium,
                                color = when {
                                    isSelected -> MaterialTheme.colorScheme.onPrimary
                                    day.isFriday() -> MaterialTheme.colorScheme.onErrorContainer
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                            Text(
                                text = day.day.toPersianDigits(),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (isSelected || day == state.today) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = when {
                                    isSelected -> MaterialTheme.colorScheme.onPrimary
                                    day.isFriday() -> MaterialTheme.colorScheme.error
                                    else -> MaterialTheme.colorScheme.onSurface
                                }
                            )
                            CategoryDot(
                                color = if (dayEvts.isNotEmpty()) dotColor else Color.Transparent,
                                sizeDp = 6
                            )
                        }
                    }
                }
            }
        }

        // Events list with FreeGapDivider > 30 min
        if (filteredOccurrences.isEmpty()) {
            item(key = "home_empty") {
                EmptyEventsState(
                    title = if (state.homeSearchVisible && state.homeSearchQuery.isNotBlank()) {
                        "رویدادی یافت نشد"
                    } else {
                        "برنامه‌ای برای این روز ثبت نشده"
                    },
                    subtitle = "برای افزودن برنامه جدید، روی دکمه «ثبت رویداد» بزنید."
                )
            }
        } else {
            val isSearching = state.homeSearchVisible && state.homeSearchQuery.isNotBlank()
            filteredOccurrences.forEachIndexed { index, occ ->
                item(key = "evt_${occ.event.id}_${occ.date.toKey()}_$index") {
                    val isRunning = occ.date == state.today &&
                        state.nowMinutes in occ.startMinutes until occ.endMinutes
                    EventCard(
                        event = occ.event,
                        category = state.categoriesById[occ.event.categoryId],
                        isRunning = isRunning,
                        onEdit = { onEditEvent(occ.event) },
                        onDuplicate = { onDuplicateEvent(occ.event) },
                        onDelete = { onDeleteEvent(occ.event) }
                    )
                }

                // Show green free-gap divider between consecutive events > 30 minutes apart
                if (!isSearching && index < filteredOccurrences.lastIndex) {
                    val nextOcc = filteredOccurrences[index + 1]
                    val gap = nextOcc.startMinutes - occ.endMinutes
                    if (gap > 30) {
                        item(key = "gap_${occ.event.id}_${nextOcc.event.id}") {
                            FreeGapDivider(
                                startMinutes = occ.endMinutes,
                                endMinutes = nextOcc.startMinutes,
                                showTimeRange = index == 0,
                                onClick = {
                                    onOpenAddForGap(selectedDate, occ.endMinutes, nextOcc.startMinutes)
                                }
                            )
                        }
                    }
                }
            }
        }

        item(key = "bottom_spacer") { Spacer(modifier = Modifier.height(8.dp)) }
    }
}
