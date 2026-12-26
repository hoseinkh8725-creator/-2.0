package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.example.util.CalendarDayVisualState
import com.example.util.JalaliDate
import com.example.util.formatTimeMinutes
import com.example.util.resolveCalendarDayVisualState
import com.example.util.resolveNowIndicatorInsertIndex
import com.example.util.toPersianDigits
import kotlinx.coroutines.launch

@Composable
fun HomeDashboardScreen(
    state: CalendarUiState,
    onSelectDate: (JalaliDate) -> Unit,
    onToggleTheme: () -> Unit,
    onToggleSearch: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onOpenAddForGap: (JalaliDate, Int, Int) -> Unit,
    onOpenEventDetails: (EventEntity) -> Unit,
    onEditEvent: (EventEntity) -> Unit,
    onDuplicateEvent: (EventEntity) -> Unit,
    onDeleteEvent: (EventEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = SmartCalendarThemeExtras.colors
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val selectedDate = state.homeSelectedDate
    val weekStart = remember(selectedDate) { selectedDate.startOfWeek() }
    val weekDays = remember(weekStart) { (0..6).map { weekStart.plusDays(it) } }
    val isSearching = state.homeSearchVisible && state.homeSearchQuery.isNotBlank()
    val isViewingToday = selectedDate == state.today && !isSearching

    val dayOccurrences = remember(state.allEvents, selectedDate) {
        CalendarRepository.eventsForDate(state.allEvents, selectedDate)
    }

    val filteredOccurrences = remember(dayOccurrences, state.allEvents, state.homeSearchVisible, state.homeSearchQuery) {
        if (state.homeSearchVisible && state.homeSearchQuery.isNotBlank()) {
            val q = state.homeSearchQuery.trim()
            state.allEvents
                .filter {
                    it.title.contains(q, ignoreCase = true) ||
                        it.location.contains(q, ignoreCase = true) ||
                        (it.note?.contains(q, ignoreCase = true) == true)
                }
                .map { com.example.data.local.EventOccurrence(it, JalaliDate.fromKey(it.dateKey)) }
                .sortedWith(compareBy({ it.date }, { it.startMinutes }))
        } else {
            dayOccurrences
        }
    }

    val nowInsertIndex = remember(filteredOccurrences, state.nowMinutes, isViewingToday) {
        if (isViewingToday) resolveNowIndicatorInsertIndex(filteredOccurrences, state.nowMinutes) else -1
    }

    // Track exact LazyColumn item index of the current-time indicator for smooth scrolling
    val nowIndicatorLazyIndex = remember(filteredOccurrences, nowInsertIndex, isViewingToday) {
        if (!isViewingToday) -1
        else if (filteredOccurrences.isEmpty()) 4
        else {
            // Fixed items before events: 0=header, 1=search, 2=week_strip, 3=timeline_header
            var count = 4
            for (i in 0 until nowInsertIndex) {
                count += 1 // event card
                if (i < filteredOccurrences.lastIndex) {
                    val gap = filteredOccurrences[i + 1].startMinutes - filteredOccurrences[i].endMinutes
                    if (gap > 30) count += 1
                }
            }
            count
        }
    }

    val subtitleLabel = when (selectedDate) {
        state.today -> "امروز • ${selectedDate.year.toPersianDigits()}"
        state.today.plusDays(1) -> "فردا • ${selectedDate.year.toPersianDigits()}"
        state.today.minusDays(1) -> "دیروز • ${selectedDate.year.toPersianDigits()}"
        else -> "${selectedDate.monthName()} • ${selectedDate.year.toPersianDigits()}"
    }

    LazyColumn(
        state = listState,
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
                        val visualState = resolveCalendarDayVisualState(
                            date = day,
                            selectedDate = selectedDate,
                            today = state.today
                        )
                        val isSelected = visualState == CalendarDayVisualState.SELECTED
                        val isTodaySecondary = visualState == CalendarDayVisualState.TODAY_SECONDARY
                        val dayEvts = CalendarRepository.eventsForDate(state.allEvents, day)
                        val dotColor = if (isSelected) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            val firstCat = dayEvts.firstOrNull()?.event?.categoryId?.let { state.categoriesById[it] }
                            if (firstCat != null) categoryColorFromHex(firstCat.colorHex) else Color.Transparent
                        }
                        val bgColor = when (visualState) {
                            CalendarDayVisualState.SELECTED -> MaterialTheme.colorScheme.primary
                            CalendarDayVisualState.TODAY_SECONDARY -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                            else -> Color.Transparent
                        }
                        val borderMod = if (isTodaySecondary) {
                            Modifier.border(
                                BorderStroke(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                                RoundedCornerShape(AppRadii.Full)
                            )
                        } else {
                            Modifier
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(AppRadii.Full))
                                .background(bgColor)
                                .then(borderMod)
                                .clickable { onSelectDate(day) }
                                .padding(vertical = 8.dp)
                                .testTag(
                                    if (isTodaySecondary) "week_day_today_secondary_${day.toKey()}"
                                    else "week_day_${day.toKey()}"
                                ),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = day.shortDayName(),
                                style = MaterialTheme.typography.labelMedium,
                                color = when {
                                    isSelected -> MaterialTheme.colorScheme.onPrimary
                                    isTodaySecondary -> MaterialTheme.colorScheme.primary
                                    day.isFriday() -> MaterialTheme.colorScheme.onErrorContainer
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                            Text(
                                text = day.day.toPersianDigits(),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (isSelected || isTodaySecondary) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = when {
                                    isSelected -> MaterialTheme.colorScheme.onPrimary
                                    isTodaySecondary -> MaterialTheme.colorScheme.primary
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

        // Timeline header with "برو به الان" pill (only when viewing today)
        if (isViewingToday) {
            item(key = "home_timeline_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "نمای زمانی روز",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(AppRadii.Full))
                            .background(MaterialTheme.colorScheme.errorContainer)
                            .clickable {
                                if (nowIndicatorLazyIndex >= 0) {
                                    scope.launch {
                                        listState.animateScrollToItem(nowIndicatorLazyIndex)
                                    }
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .testTag("home_jump_now_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MyLocation,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "برو به الان",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }
        }

        // Events list with Current Time Indicator & FreeGapDivider > 30 min
        if (filteredOccurrences.isEmpty()) {
            if (isViewingToday) {
                item(key = "home_now_indicator_empty") {
                    CurrentTimeIndicatorRow(nowMinutes = state.nowMinutes)
                }
            }
            item(key = "home_empty") {
                EmptyEventsState(
                    title = if (isSearching) {
                        "رویدادی یافت نشد"
                    } else {
                        "برنامه‌ای برای این روز ثبت نشده"
                    },
                    subtitle = "برای افزودن برنامه جدید، روی دکمه «ثبت رویداد» بزنید."
                )
            }
        } else {
            filteredOccurrences.forEachIndexed { index, occ ->
                if (isViewingToday && nowInsertIndex == index) {
                    item(key = "home_now_indicator") {
                        CurrentTimeIndicatorRow(nowMinutes = state.nowMinutes)
                    }
                }

                item(key = "evt_${occ.event.id}_${occ.date.toKey()}_$index") {
                    val isRunning = occ.date == state.today &&
                        state.nowMinutes in occ.startMinutes until occ.endMinutes
                    EventCard(
                        event = occ.event,
                        category = state.categoriesById[occ.event.categoryId],
                        isRunning = isRunning,
                        onClick = { onOpenEventDetails(occ.event) },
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

            if (isViewingToday && nowInsertIndex == filteredOccurrences.size) {
                item(key = "home_now_indicator_end") {
                    CurrentTimeIndicatorRow(nowMinutes = state.nowMinutes)
                }
            }
        }

        item(key = "bottom_spacer") { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@Composable
private fun CurrentTimeIndicatorRow(
    nowMinutes: Int,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .testTag("home_current_time_indicator"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.error)
        )
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(AppRadii.Full))
                .background(MaterialTheme.colorScheme.error)
                .padding(horizontal = 8.dp, vertical = 2.dp)
        ) {
            Text(
                text = "${formatTimeMinutes(nowMinutes)} • اکنون",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onError,
                maxLines = 1
            )
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .height(2.dp)
                .clip(RoundedCornerShape(AppRadii.Full))
                .background(MaterialTheme.colorScheme.error)
        )
    }
}
