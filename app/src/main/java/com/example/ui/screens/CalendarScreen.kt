package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.CalendarRepository
import com.example.data.local.EventEntity
import com.example.data.local.EventOccurrence
import com.example.ui.components.CategoryDot
import com.example.ui.components.EmptyEventsState
import com.example.ui.components.EventCard
import com.example.ui.theme.AppRadii
import com.example.ui.theme.AppSpacing
import com.example.ui.theme.CatHealth
import com.example.ui.theme.CatPersonal
import com.example.ui.theme.CatStudy
import com.example.ui.theme.CatUrgent
import com.example.ui.theme.CatWork
import com.example.ui.theme.categoryColorFromHex
import com.example.ui.viewmodel.CalendarUiState
import com.example.ui.viewmodel.CalendarViewMode
import com.example.ui.viewmodel.EventFilter
import com.example.util.JalaliCalendar
import com.example.util.JalaliDate
import com.example.util.toPersianDigits

@Composable
fun CalendarScreen(
    state: CalendarUiState,
    onOpenExport: () -> Unit,
    onToggleMultiSelect: () -> Unit,
    onToggleEventSelection: (Long) -> Unit,
    onDeleteSelected: () -> Unit,
    onSetViewMode: (CalendarViewMode) -> Unit,
    onSelectFilter: (EventFilter) -> Unit,
    onSelectDate: (JalaliDate) -> Unit,
    onShiftMonth: (Int) -> Unit,
    onEditEvent: (EventEntity) -> Unit,
    onDuplicateEvent: (EventEntity) -> Unit,
    onDeleteEvent: (EventEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val displayedMonthHeader = remember(state.calendarDisplayedYear, state.calendarDisplayedMonth) {
        JalaliDate(state.calendarDisplayedYear, state.calendarDisplayedMonth, 1).formatMonthYear()
    }

    val monthCells = remember(state.calendarDisplayedYear, state.calendarDisplayedMonth) {
        JalaliCalendar.buildMonthGrid(state.calendarDisplayedYear, state.calendarDisplayedMonth)
    }

    val weekDays = remember(state.calendarSelectedDate) {
        val start = state.calendarSelectedDate.startOfWeek()
        (0..6).map { start.plusDays(it) }
    }

    val filterPredicate: (EventOccurrence) -> Boolean = remember(state.calendarFilter) {
        { occ ->
            when (state.calendarFilter) {
                EventFilter.ALL -> true
                EventFilter.HIGH_PRIORITY -> occ.event.isHighPriority
                EventFilter.WORK -> occ.event.categoryId == "work"
                EventFilter.STUDY -> occ.event.categoryId == "study"
                EventFilter.PERSONAL -> occ.event.categoryId == "personal"
                EventFilter.HEALTH -> occ.event.categoryId == "health"
            }
        }
    }

    val selectedDayEvents = remember(state.allEvents, state.calendarSelectedDate, state.calendarFilter) {
        CalendarRepository.eventsForDate(state.allEvents, state.calendarSelectedDate)
            .filter(filterPredicate)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(
            start = AppSpacing.PageMargin,
            end = AppSpacing.PageMargin,
            top = AppSpacing.Lg,
            bottom = 128.dp
        ),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.CardGap)
    ) {
        // Header
        item(key = "cal_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = displayedMonthHeader,
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "تقویم شمسی و مدیریت رویدادها",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        onClick = onOpenExport,
                        modifier = Modifier.testTag("calendar_export_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.TableChart,
                                contentDescription = "خروجی جدولی و گزارش",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = onToggleMultiSelect,
                        modifier = Modifier.testTag("calendar_multiselect_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(
                                    if (state.calendarMultiSelect) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceVariant
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Checklist,
                                contentDescription = "انتخاب گروهی",
                                tint = if (state.calendarMultiSelect) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        // Segmented Control: روز | هفته | ماه
        item(key = "cal_segmented") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(AppRadii.Md))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                CalendarViewMode.entries.forEach { mode ->
                    val selected = state.calendarViewMode == mode
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(AppRadii.Md))
                            .clickable { onSetViewMode(mode) }
                            .testTag("cal_mode_${mode.name.lowercase()}"),
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
                        border = if (selected) BorderStroke(1.dp, MaterialTheme.colorScheme.outline) else null
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = mode.labelFa,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                color = if (selected) MaterialTheme.colorScheme.onSurface
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Horizontal filter chips
        item(key = "cal_filters") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.Sm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChipPill(
                    label = "همه",
                    selected = state.calendarFilter == EventFilter.ALL,
                    onClick = { onSelectFilter(EventFilter.ALL) }
                )
                FilterChipPill(
                    label = "اولویت بالا",
                    selected = state.calendarFilter == EventFilter.HIGH_PRIORITY,
                    isPriority = true,
                    onClick = { onSelectFilter(EventFilter.HIGH_PRIORITY) }
                )
                FilterChipPill(
                    label = "کاری",
                    selected = state.calendarFilter == EventFilter.WORK,
                    dotColor = CatWork,
                    onClick = { onSelectFilter(EventFilter.WORK) }
                )
                FilterChipPill(
                    label = "آموزش",
                    selected = state.calendarFilter == EventFilter.STUDY,
                    dotColor = CatStudy,
                    onClick = { onSelectFilter(EventFilter.STUDY) }
                )
                FilterChipPill(
                    label = "شخصی",
                    selected = state.calendarFilter == EventFilter.PERSONAL,
                    dotColor = CatPersonal,
                    onClick = { onSelectFilter(EventFilter.PERSONAL) }
                )
                FilterChipPill(
                    label = "ورزش",
                    selected = state.calendarFilter == EventFilter.HEALTH,
                    dotColor = CatHealth,
                    onClick = { onSelectFilter(EventFilter.HEALTH) }
                )
            }
        }

        // Calendar View Grid based on Segmented Control
        when (state.calendarViewMode) {
            CalendarViewMode.MONTH -> {
                item(key = "cal_month_grid") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(AppRadii.Lg),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(AppSpacing.CardGap),
                            verticalArrangement = Arrangement.spacedBy(AppSpacing.Sm)
                        ) {
                            // Month navigation arrows
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(onClick = { onShiftMonth(-1) }) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = "ماه قبل",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = displayedMonthHeader,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                IconButton(onClick = { onShiftMonth(1) }) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                        contentDescription = "ماه بعد",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            // Day headers
                            Row(modifier = Modifier.fillMaxWidth()) {
                                JalaliCalendar.DAY_SHORT_NAMES.forEachIndexed { idx, name ->
                                    Box(
                                        modifier = Modifier.weight(1f),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = name,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (idx == 6) MaterialTheme.colorScheme.onErrorContainer
                                            else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            // Month cells
                            monthCells.chunked(7).forEach { week ->
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    week.forEach { cell ->
                                        val isSelected = cell.date == state.calendarSelectedDate
                                        val dayEvts = CalendarRepository.eventsForDate(state.allEvents, cell.date)
                                            .filter(filterPredicate)
                                        val dayColor = when {
                                            isSelected -> MaterialTheme.colorScheme.onPrimary
                                            !cell.inCurrentMonth -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                            cell.date.isFriday() -> MaterialTheme.colorScheme.error
                                            else -> MaterialTheme.colorScheme.onSurface
                                        }

                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(AppRadii.Md))
                                                .background(
                                                    if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent
                                                )
                                                .clickable { onSelectDate(cell.date) }
                                                .padding(vertical = 8.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = cell.date.day.toPersianDigits(),
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = if (isSelected || cell.date == state.today) FontWeight.Bold else FontWeight.Medium
                                                ),
                                                color = dayColor
                                            )
                                            if (dayEvts.isNotEmpty()) {
                                                if (isSelected) {
                                                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                        dayEvts.take(3).forEach { _ ->
                                                            CategoryDot(
                                                                color = MaterialTheme.colorScheme.onPrimary,
                                                                sizeDp = 5
                                                            )
                                                        }
                                                    }
                                                } else {
                                                    val catHex = state.categoriesById[dayEvts.first().event.categoryId]?.colorHex
                                                    val barColor = if (dayEvts.first().event.isHighPriority) {
                                                        CatUrgent
                                                    } else if (catHex != null) {
                                                        categoryColorFromHex(catHex)
                                                    } else {
                                                        CatWork
                                                    }
                                                    Box(
                                                        modifier = Modifier
                                                            .width(16.dp)
                                                            .height(4.dp)
                                                            .clip(RoundedCornerShape(AppRadii.Full))
                                                            .background(barColor)
                                                    )
                                                }
                                            } else {
                                                Spacer(modifier = Modifier.height(4.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            CalendarViewMode.WEEK -> {
                item(key = "cal_week_grid") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(AppRadii.Lg),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(AppSpacing.CardGap),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            weekDays.forEach { d ->
                                val isSelected = d == state.calendarSelectedDate
                                val evts = CalendarRepository.eventsForDate(state.allEvents, d).filter(filterPredicate)
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(AppRadii.Md))
                                        .background(if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                                        .clickable { onSelectDate(d) }
                                        .padding(vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = d.shortDayName(),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = d.day.toPersianDigits(),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${evts.size.toPersianDigits()}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f) else MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            CalendarViewMode.DAY -> {
                item(key = "cal_day_selector") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(AppRadii.Lg),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { onSelectDate(state.calendarSelectedDate.minusDays(1)) }) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "روز قبل")
                            }
                            Text(
                                text = state.calendarSelectedDate.formatFull(),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            IconButton(onClick = { onSelectDate(state.calendarSelectedDate.plusDays(1)) }) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "روز بعد")
                            }
                        }
                    }
                }
            }
        }

        // Selected day events header + bulk delete badge
        item(key = "cal_events_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "برنامه ${state.calendarSelectedDate.formatFull()}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (state.calendarMultiSelect && state.calendarSelectedIds.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(AppRadii.Full))
                            .background(MaterialTheme.colorScheme.errorContainer)
                            .clickable(onClick = onDeleteSelected)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .testTag("bulk_delete_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "حذف ${state.calendarSelectedIds.size.toPersianDigits()} مورد",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }
        }

        if (selectedDayEvents.isEmpty()) {
            item(key = "cal_empty") {
                EmptyEventsState(
                    title = "رویدادی در این تاریخ نیست",
                    subtitle = "فیلتر را تغییر دهید یا برنامه جدیدی ثبت کنید."
                )
            }
        } else {
            selectedDayEvents.forEachIndexed { idx, occ ->
                item(key = "cal_evt_${occ.event.id}_$idx") {
                    val isRunning = occ.date == state.today &&
                        state.nowMinutes in occ.startMinutes until occ.endMinutes
                    EventCard(
                        event = occ.event,
                        category = state.categoriesById[occ.event.categoryId],
                        isRunning = isRunning,
                        multiSelectMode = state.calendarMultiSelect,
                        isSelected = occ.event.id in state.calendarSelectedIds,
                        onToggleSelect = { onToggleEventSelection(occ.event.id) },
                        onEdit = { onEditEvent(occ.event) },
                        onDuplicate = { onDuplicateEvent(occ.event) },
                        onDelete = { onDeleteEvent(occ.event) }
                    )
                }
            }
        }
    }
}

@Composable
private fun FilterChipPill(
    label: String,
    selected: Boolean,
    dotColor: Color? = null,
    isPriority: Boolean = false,
    onClick: () -> Unit
) {
    val bgColor = when {
        selected -> MaterialTheme.colorScheme.primary
        isPriority -> MaterialTheme.colorScheme.errorContainer
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val contentColor = when {
        selected -> MaterialTheme.colorScheme.onPrimary
        isPriority -> MaterialTheme.colorScheme.onErrorContainer
        else -> MaterialTheme.colorScheme.onSurface
    }

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(AppRadii.Full))
            .background(bgColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (isPriority) {
            Icon(
                imageVector = Icons.Filled.Star,
                contentDescription = null,
                tint = if (selected) contentColor else CatUrgent,
                modifier = Modifier.size(14.dp)
            )
        } else if (dotColor != null) {
            CategoryDot(color = if (selected) contentColor else dotColor, sizeDp = 8)
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = contentColor,
            maxLines = 1
        )
    }
}
