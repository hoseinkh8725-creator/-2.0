package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.example.data.local.FreeSlot
import com.example.ui.components.EmptyEventsState
import com.example.ui.components.JalaliDatePickerDialog
import com.example.ui.components.SimpleTimePickerDialog
import com.example.ui.theme.AppRadii
import com.example.ui.theme.AppSpacing
import com.example.ui.theme.CatUrgent
import com.example.ui.theme.SmartCalendarThemeExtras
import com.example.ui.theme.categoryColorFromHex
import com.example.ui.viewmodel.CalendarUiState
import com.example.ui.viewmodel.DateRangePreset
import com.example.util.JalaliDate
import com.example.util.formatPersianDuration
import com.example.util.formatTimeMinutes
import com.example.util.toPersianDigits

private data class TimelineSegment(
    val startMinutes: Int,
    val endMinutes: Int,
    val isFree: Boolean,
    val infoText: String,
    val color: Color
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FreeSlotsScreen(
    state: CalendarUiState,
    rangeDates: List<JalaliDate>,
    onSelectRange: (DateRangePreset) -> Unit,
    onSelectCustomDates: (JalaliDate, JalaliDate) -> Unit,
    onSelectMinDuration: (Int) -> Unit,
    onUpdateActiveHours: (Int, Int) -> Unit,
    onReserveSlot: (FreeSlot) -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = SmartCalendarThemeExtras.colors
    var selectedSegmentInfo by remember { mutableStateOf("لمس کنید") }
    var showCustomStartPicker by remember { mutableStateOf(false) }
    var showCustomEndPicker by remember { mutableStateOf(false) }
    var showActiveStartPicker by remember { mutableStateOf(false) }
    var showActiveEndPicker by remember { mutableStateOf(false) }

    val primaryDate = rangeDates.firstOrNull() ?: state.today
    val primaryDayEvents = remember(state.allEvents, primaryDate) {
        CalendarRepository.eventsForDate(state.allEvents, primaryDate)
    }

    val activeStart = state.activeStartMinutes
    val activeEnd = state.activeEndMinutes.coerceAtLeast(activeStart + 60)
    val totalWindowMinutes = (activeEnd - activeStart).coerceAtLeast(60)

    // Build continuous horizontal timeline segments for primary day
    val segments = remember(primaryDayEvents, state.categoriesById, activeStart, activeEnd, extended) {
        val list = mutableListOf<TimelineSegment>()
        var cursor = activeStart
        primaryDayEvents
            .filter { it.endMinutes > activeStart && it.startMinutes < activeEnd }
            .sortedBy { it.startMinutes }
            .forEach { occ ->
                val s = occ.startMinutes.coerceIn(activeStart, activeEnd)
                val e = occ.endMinutes.coerceIn(activeStart, activeEnd)
                if (s > cursor) {
                    val dur = s - cursor
                    list.add(
                        TimelineSegment(
                            startMinutes = cursor,
                            endMinutes = s,
                            isFree = true,
                            infoText = "${formatTimeMinutes(cursor)} تا ${formatTimeMinutes(s)} • ${formatPersianDuration(dur)} آزاد",
                            color = extended.successContainer
                        )
                    )
                }
                if (e > cursor) {
                    val actualStart = maxOf(s, cursor)
                    val catHex = state.categoriesById[occ.event.categoryId]?.colorHex
                    val busyColor = if (occ.event.isHighPriority) CatUrgent
                    else if (catHex != null) categoryColorFromHex(catHex)
                    else Color(0xFF0052CC)
                    val pSuffix = if (occ.event.isHighPriority) " (اولویت بالا)" else ""
                    list.add(
                        TimelineSegment(
                            startMinutes = actualStart,
                            endMinutes = e,
                            isFree = false,
                            infoText = "${formatTimeMinutes(actualStart)} تا ${formatTimeMinutes(e)} • ${occ.event.title}$pSuffix",
                            color = busyColor
                        )
                    )
                    cursor = e
                }
            }
        if (activeEnd > cursor) {
            val dur = activeEnd - cursor
            list.add(
                TimelineSegment(
                    startMinutes = cursor,
                    endMinutes = activeEnd,
                    isFree = true,
                    infoText = "${formatTimeMinutes(cursor)} تا ${formatTimeMinutes(activeEnd)} • ${formatPersianDuration(dur)} آزاد",
                    color = extended.successContainer
                )
            )
        }
        list
    }

    val busyMinutes = remember(primaryDayEvents, activeStart, activeEnd) {
        CalendarRepository.computeBusyMinutes(primaryDayEvents, activeStart, activeEnd)
    }
    val freeMinutes = (totalWindowMinutes - busyMinutes).coerceAtLeast(0)
    val freePercent = ((freeMinutes * 100f) / totalWindowMinutes).toInt()
    val busyWeight = busyMinutes.toFloat().coerceAtLeast(0.01f)
    val freeWeight = freeMinutes.toFloat().coerceAtLeast(0.01f)

    // Compute suggested slots across the selected range
    val allSuggestedSlots = remember(state.allEvents, rangeDates, activeStart, activeEnd, state.freeSlotsMinDuration) {
        rangeDates.flatMap { d ->
            val evts = CalendarRepository.eventsForDate(state.allEvents, d)
            CalendarRepository.computeFreeSlots(evts, d, activeStart, activeEnd, state.freeSlotsMinDuration)
        }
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
        item(key = "fs_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "زمان‌های آزاد و نمودار روز",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "تحلیل بازه‌های خالی و اشغال روزانه",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(extended.successContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.EventAvailable,
                        contentDescription = null,
                        tint = extended.onSuccessContainer,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Filter Card
        item(key = "fs_filters") {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(elevation = 1.dp, shape = RoundedCornerShape(AppRadii.Lg)),
                shape = RoundedCornerShape(AppRadii.Lg),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(AppSpacing.Md),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.CardGap)
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.Sm),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.Sm)
                    ) {
                        DateRangePreset.entries.forEach { preset ->
                            val selected = state.freeSlotsRange == preset
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(AppRadii.Full))
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    )
                                    .clickable { onSelectRange(preset) }
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                                    .testTag("free_range_${preset.name.lowercase()}")
                            ) {
                                Text(
                                    text = preset.labelFa,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    if (state.freeSlotsRange == DateRangePreset.CUSTOM) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.Sm)
                        ) {
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(AppRadii.Md))
                                    .clickable { showCustomStartPicker = true },
                                shape = RoundedCornerShape(AppRadii.Md),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = "از: ${state.freeSlotsCustomStart.formatShort()}",
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(AppRadii.Md))
                                    .clickable { showCustomEndPicker = true },
                                shape = RoundedCornerShape(AppRadii.Md),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = "تا: ${state.freeSlotsCustomEnd.formatShort()}",
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(30 to "۳۰د", 60 to "۱س", 120 to "۲س").forEach { (mins, label) ->
                                val selected = state.freeSlotsMinDuration == mins
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(AppRadii.Full))
                                        .background(
                                            if (selected) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.surfaceVariant
                                        )
                                        .clickable { onSelectMinDuration(mins) }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                        .testTag("free_min_dur_$mins")
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary
                                        else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "ساعات فعال:",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = formatTimeMinutes(activeStart),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { showActiveStartPicker = true }
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                            Text("تا", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = formatTimeMinutes(activeEnd),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { showActiveEndPicker = true }
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }

        // Daily Horizontal Timeline Chart Card
        item(key = "fs_timeline_chart") {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(elevation = 1.dp, shape = RoundedCornerShape(AppRadii.Lg)),
                shape = RoundedCornerShape(AppRadii.Lg),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(AppSpacing.Md),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.CardGap)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (primaryDate == state.today) "نمودار زمانی امروز" else "نمودار ${primaryDate.formatShort()}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = selectedSegmentInfo,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .padding(start = 8.dp)
                                .testTag("timeline_detail_text")
                        )
                    }

                    // Continuous proportional horizontal bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                            .clip(RoundedCornerShape(AppRadii.Md))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(AppRadii.Md))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        segments.forEach { seg ->
                            val segWeight = (seg.endMinutes - seg.startMinutes).coerceAtLeast(10).toFloat()
                            val borderMod = if (seg.isFree) {
                                Modifier.border(1.dp, extended.success, RoundedCornerShape(AppRadii.Sm))
                            } else {
                                Modifier
                            }
                            Box(
                                modifier = Modifier
                                    .weight(segWeight)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(AppRadii.Sm))
                                    .background(seg.color)
                                    .then(borderMod)
                                    .clickable { selectedSegmentInfo = seg.infoText }
                            )
                        }
                    }

                    // Axis Labels with current time indicator
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = formatTimeMinutes(activeStart),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (primaryDate == state.today) {
                            Text(
                                text = "اکنون (${formatTimeMinutes(state.nowMinutes)})",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = formatTimeMinutes(activeEnd),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                    // Free / Busy Progress Bar
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(AppRadii.Full))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
                        ) {
                            if (freeMinutes > 0) {
                                Box(
                                    modifier = Modifier
                                        .weight(freeWeight)
                                        .fillMaxHeight()
                                        .background(extended.success)
                                )
                            }
                            if (busyMinutes > 0) {
                                Box(
                                    modifier = Modifier
                                        .weight(busyWeight)
                                        .fillMaxHeight()
                                        .background(MaterialTheme.colorScheme.primary)
                                )
                            }
                        }
                        Text(
                            text = "${freePercent.toPersianDigits()}٪ آزاد • ${formatPersianDuration(freeMinutes)} خالی / ${formatPersianDuration(busyMinutes)} پر",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Suggested Free Slots Header
        item(key = "fs_suggested_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "بازه‌های پیشنهادی",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${allSuggestedSlots.size.toPersianDigits()} بازه یافت شد",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (allSuggestedSlots.isEmpty()) {
            item(key = "fs_empty") {
                EmptyEventsState(
                    title = "بازه آزادی با این شرایط یافت نشد",
                    subtitle = "حداقل مدت را کاهش دهید یا بازه زمانی را گسترش دهید."
                )
            }
        } else {
            allSuggestedSlots.forEachIndexed { idx, slot ->
                item(key = "slot_${slot.date.toKey()}_${slot.startMinutes}_$idx") {
                    val dayText = if (slot.date == state.today) "امروز"
                    else if (slot.date == state.today.plusDays(1)) "فردا"
                    else slot.date.formatShort()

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
                                .padding(AppSpacing.Md),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(AppSpacing.CardGap)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(4.dp)
                                        .height(44.dp)
                                        .clip(RoundedCornerShape(AppRadii.Sm))
                                        .background(extended.success)
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "${formatTimeMinutes(slot.startMinutes)} تا ${formatTimeMinutes(slot.endMinutes)}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "$dayText • ${formatPersianDuration(slot.durationMinutes)} آزاد",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(AppRadii.Full))
                                    .background(extended.successContainer)
                                    .clickable { onReserveSlot(slot) }
                                    .padding(horizontal = 14.dp, vertical = 9.dp)
                                    .testTag("reserve_slot_$idx")
                            ) {
                                Text(
                                    text = "+ رزرو",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = extended.onSuccessContainer
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCustomStartPicker) {
        JalaliDatePickerDialog(
            initialDate = state.freeSlotsCustomStart,
            onDismiss = { showCustomStartPicker = false },
            onConfirm = {
                showCustomStartPicker = false
                onSelectCustomDates(it, state.freeSlotsCustomEnd)
            }
        )
    }
    if (showCustomEndPicker) {
        JalaliDatePickerDialog(
            initialDate = state.freeSlotsCustomEnd,
            onDismiss = { showCustomEndPicker = false },
            onConfirm = {
                showCustomEndPicker = false
                onSelectCustomDates(state.freeSlotsCustomStart, it)
            }
        )
    }
    if (showActiveStartPicker) {
        SimpleTimePickerDialog(
            title = "شروع ساعات فعال",
            initialMinutes = activeStart,
            onDismiss = { showActiveStartPicker = false },
            onConfirm = {
                showActiveStartPicker = false
                onUpdateActiveHours(it, activeEnd)
            }
        )
    }
    if (showActiveEndPicker) {
        SimpleTimePickerDialog(
            title = "پایان ساعات فعال",
            initialMinutes = activeEnd,
            onDismiss = { showActiveEndPicker = false },
            onConfirm = {
                showActiveEndPicker = false
                onUpdateActiveHours(activeStart, it)
            }
        )
    }
}
