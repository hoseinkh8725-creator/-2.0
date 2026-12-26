package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import com.example.ui.theme.CatUrgent
import com.example.ui.theme.CatWork
import com.example.ui.theme.categoryColorFromHex
import com.example.ui.viewmodel.CalendarFilterKeys
import com.example.ui.viewmodel.CalendarUiState
import com.example.ui.viewmodel.CalendarViewMode
import com.example.util.CalendarDayVisualState
import com.example.util.JalaliCalendar
import com.example.util.JalaliDate
import com.example.util.resolveCalendarDayVisualState
import com.example.util.toPersianDigits

@Composable
fun CalendarScreen(
    state: CalendarUiState,
    onOpenExport: () -> Unit,
    onToggleMultiSelect: () -> Unit,
    onToggleEventSelection: (Long) -> Unit,
    onDeleteSelected: () -> Unit,
    onSetViewMode: (CalendarViewMode) -> Unit,
    onSelectFilterKey: (String) -> Unit,
    onSelectDate: (JalaliDate) -> Unit,
    onShiftMonth: (Int) -> Unit,
    onOpenEventDetails: (EventEntity) -> Unit,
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

    val filterPredicate: (EventOccurrence) -> Boolean = remember(state.calendarFilterKey) {
        { occ ->
            when (state.calendarFilterKey) {
                CalendarFilterKeys.ALL -> true
                CalendarFilterKeys.HIGH_PRIORITY -> occ.event.isHighPriority
                else -> occ.event.categoryId == state.calendarFilterKey
            }
        }
    }

    val selectedDayEvents = remember(state.allEvents, state.calendarSelectedDate, state.calendarFilterKey) {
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

        // Horizontal dynamic filter chips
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
                    selected = state.calendarFilterKey == CalendarFilterKeys.ALL,
                    testTag = "cal_filter_all",
                    onClick = { onSelectFilterKey(CalendarFilterKeys.ALL) }
                )
                FilterChipPill(
                    label = "اولویت بالا",
                    selected = state.calendarFilterKey == CalendarFilterKeys.HIGH_PRIORITY,
                    isPriority = true,
                    testTag = "cal_filter_high_priority",
                    onClick = { onSelectFilterKey(CalendarFilterKeys.HIGH_PRIORITY) }
                )
                state.categories.filter { it.id != "urgent" }.forEach { cat ->
                    FilterChipPill(
                        label = cat.nameFa,
                        selected = state.calendarFilterKey == cat.id,
                        dotColor = categoryColorFromHex(cat.colorHex),
                        testTag = "cal_filter_${cat.id}",
                        onClick = { onSelectFilterKey(cat.id) }
                    )
                }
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

                            // Month cells with Dual Indicator (Selected + Today)
                            monthCells.chunked(7).forEach { week ->
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    week.forEach { cell ->
                                        val visualState = resolveCalendarDayVisualState(
                                            date = cell.date,
                                            selectedDate = state.calendarSelectedDate,
                                            today = state.today,
                                            inCurrentMonth = cell.inCurrentMonth
                                        )
                                        val isSelected = visualState == CalendarDayVisualState.SELECTED
                                        val isTodaySecondary = visualState == CalendarDayVisualState.TODAY_SECONDARY
                                        val dayEvts = CalendarRepository.eventsForDate(state.allEvents, cell.date)
                                            .filter(filterPredicate)
                                        val dayColor = when (visualState) {
                                            CalendarDayVisualState.SELECTED -> MaterialTheme.colorScheme.onPrimary
                                            CalendarDayVisualState.TODAY_SECONDARY -> MaterialTheme.colorScheme.primary
                                            CalendarDayVisualState.OUT_OF_MONTH -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                            CalendarDayVisualState.NORMAL -> if (cell.date.isFriday()) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                                        }
                                        val bgColor = when (visualState) {
                                            CalendarDayVisualState.SELECTED -> MaterialTheme.colorScheme.primary
                                            CalendarDayVisualState.TODAY_SECONDARY -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                                            else -> Color.Transparent
                                        }
                                        val borderMod = if (isTodaySecondary) {
                                            Modifier.border(
                                                BorderStroke(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                                                RoundedCornerShape(AppRadii.Md)
                                            )
                                        } else {
                                            Modifier
                                        }

                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(horizontal = 1.dp, vertical = 1.dp)
                                                .clip(RoundedCornerShape(AppRadii.Md))
                                                .background(bgColor)
                                                .then(borderMod)
                                                .clickable { onSelectDate(cell.date) }
                                                .padding(vertical = 8.dp)
                                                .testTag(
                                                    when {
                                                        isSelected -> "cal_month_day_selected_${cell.date.toKey()}"
                                                        isTodaySecondary -> "cal_month_day_today_secondary_${cell.date.toKey()}"
                                                        else -> "cal_month_day_${cell.date.toKey()}"
                                                    }
                                                ),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = cell.date.day.toPersianDigits(),
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = if (isSelected || isTodaySecondary) FontWeight.Bold else FontWeight.Medium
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

                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outline,
                                modifier = Modifier.padding(top = 4.dp)
                            )

                            CalendarDualIndicatorFooter(
                                today = state.today,
                                showReturnToToday = state.calendarSelectedDate != state.today,
                                onReturnToToday = { onSelectDate(state.today) }
                            )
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
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(AppSpacing.CardGap),
                            verticalArrangement = Arrangement.spacedBy(AppSpacing.Sm)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                weekDays.forEach { d ->
                                    val visualState = resolveCalendarDayVisualState(
                                        date = d,
                                        selectedDate = state.calendarSelectedDate,
                                        today = state.today
                                    )
                                    val isSelected = visualState == CalendarDayVisualState.SELECTED
                                    val isTodaySecondary = visualState == CalendarDayVisualState.TODAY_SECONDARY
                                    val evts = CalendarRepository.eventsForDate(state.allEvents, d).filter(filterPredicate)
                                    val bgColor = when (visualState) {
                                        CalendarDayVisualState.SELECTED -> MaterialTheme.colorScheme.primary
                                        CalendarDayVisualState.TODAY_SECONDARY -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                    }
                                    val borderMod = if (isTodaySecondary) {
                                        Modifier.border(
                                            BorderStroke(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                                            RoundedCornerShape(AppRadii.Md)
                                        )
                                    } else {
                                        Modifier
                                    }
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(AppRadii.Md))
                                            .background(bgColor)
                                            .then(borderMod)
                                            .clickable { onSelectDate(d) }
                                            .padding(vertical = 10.dp)
                                            .testTag(
                                                when {
                                                    isSelected -> "cal_week_day_selected_${d.toKey()}"
                                                    isTodaySecondary -> "cal_week_day_today_secondary_${d.toKey()}"
                                                    else -> "cal_week_day_${d.toKey()}"
                                                }
                                            ),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = d.shortDayName(),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = when {
                                                isSelected -> MaterialTheme.colorScheme.onPrimary
                                                isTodaySecondary -> MaterialTheme.colorScheme.primary
                                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                        )
                                        Text(
                                            text = d.day.toPersianDigits(),
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = if (isSelected || isTodaySecondary) FontWeight.Bold else FontWeight.SemiBold
                                            ),
                                            color = when {
                                                isSelected -> MaterialTheme.colorScheme.onPrimary
                                                isTodaySecondary -> MaterialTheme.colorScheme.primary
                                                else -> MaterialTheme.colorScheme.onSurface
                                            }
                                        )
                                        Text(
                                            text = evts.size.toPersianDigits(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
                                            else MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                            CalendarDualIndicatorFooter(
                                today = state.today,
                                showReturnToToday = state.calendarSelectedDate != state.today,
                                onReturnToToday = { onSelectDate(state.today) }
                            )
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
                        onClick = { onOpenEventDetails(occ.event) },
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
private fun CalendarDualIndicatorFooter(
    today: JalaliDate,
    showReturnToToday: Boolean,
    onReturnToToday: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                )
                Text(
                    text = "روز انتخاب‌شده",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
                        .border(
                            BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)),
                            CircleShape
                        )
                )
                Text(
                    text = "امروز (${today.formatShort()})",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (showReturnToToday) {
            Row(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(AppRadii.Full))
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .clickable(onClick = onReturnToToday)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("calendar_return_today_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Today,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "بازگشت به امروز",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 1
                )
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
    testTag: String? = null,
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
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(AppRadii.Full))
            .background(bgColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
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
