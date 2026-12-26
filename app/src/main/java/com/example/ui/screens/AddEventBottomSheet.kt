package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.CategoryEntity
import com.example.data.local.ConflictResult
import com.example.data.local.FreeSlot
import com.example.data.local.RepeatRule
import com.example.data.local.TemplateEntity
import com.example.ui.components.CategoryDot
import com.example.ui.components.JalaliDatePickerDialog
import com.example.ui.components.SimpleTimePickerDialog
import com.example.ui.theme.AppRadii
import com.example.ui.theme.AppSpacing
import com.example.ui.theme.CatUrgent
import com.example.ui.theme.categoryColorFromHex
import com.example.ui.viewmodel.AddEventDraft
import com.example.util.formatTimeMinutes

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEventBottomSheet(
    draft: AddEventDraft,
    templates: List<TemplateEntity>,
    categories: List<CategoryEntity>,
    conflictResult: ConflictResult?,
    onDismiss: () -> Unit,
    onApplyTemplate: (TemplateEntity) -> Unit,
    onUpdateDraft: ((AddEventDraft) -> AddEventDraft) -> Unit,
    onApplySuggestedSlot: (FreeSlot) -> Unit,
    onSave: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showDatePicker by remember { mutableStateOf(false) }
    var showStartPicker by remember { mutableStateOf(false) }
    var showEndPicker by remember { mutableStateOf(false) }
    var repeatMenuExpanded by remember { mutableStateOf(false) }
    val isEditing = draft.editingEventId != null

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = AppRadii.Xl, topEnd = AppRadii.Xl),
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 6.dp)
                    .width(40.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(AppRadii.Full))
                    .background(MaterialTheme.colorScheme.outline)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = AppSpacing.PageMargin)
                .padding(bottom = AppSpacing.Lg)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.CardGap)
        ) {
            // Sheet Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.Sm)
                ) {
                    Icon(
                        imageVector = Icons.Filled.EditCalendar,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = if (isEditing) "ویرایش رویداد" else "ثبت رویداد جدید",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_add_sheet_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "بستن پنل",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Quick Templates Horizontal Row
            if (templates.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.Sm)
                ) {
                    Text(
                        text = "قالب‌ها:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    templates.forEach { tpl ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(AppRadii.Full))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .clickable { onApplyTemplate(tpl) }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .testTag("template_chip_${tpl.id}")
                        ) {
                            Text(
                                text = tpl.chipLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Title input
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "عنوان رویداد",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = draft.title,
                    onValueChange = { value -> onUpdateDraft { it.copy(title = value) } },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("event_title_input"),
                    placeholder = { Text("مثلاً: جلسه هماهنگی پروژه") },
                    singleLine = true,
                    shape = RoundedCornerShape(AppRadii.Md),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    )
                )
            }

            // Jalali Date, Start Time, End Time
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.Sm)
            ) {
                SelectorFieldBox(
                    label = "تاریخ",
                    value = draft.date.formatWithYear(),
                    onClick = { showDatePicker = true },
                    modifier = Modifier
                        .weight(1.35f)
                        .testTag("event_date_field")
                )
                SelectorFieldBox(
                    label = "از ساعت",
                    value = formatTimeMinutes(draft.startMinutes),
                    onClick = { showStartPicker = true },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("event_start_field")
                )
                SelectorFieldBox(
                    label = "تا ساعت",
                    value = formatTimeMinutes(draft.endMinutes),
                    onClick = { showEndPicker = true },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("event_end_field")
                )
            }

            // Location and Repeat Rule
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.Sm),
                verticalAlignment = Alignment.Bottom
            ) {
                Column(
                    modifier = Modifier.weight(1.1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "مکان (اختیاری)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = draft.location,
                        onValueChange = { value -> onUpdateDraft { it.copy(location = value) } },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("event_location_input"),
                        placeholder = { Text("محل برگزاری") },
                        singleLine = true,
                        shape = RoundedCornerShape(AppRadii.Md),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                        )
                    )
                }

                Box(modifier = Modifier.weight(1f)) {
                    SelectorFieldBox(
                        label = "تکرار",
                        value = draft.repeatRule.labelFa,
                        onClick = { repeatMenuExpanded = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(80.dp)
                            .testTag("event_repeat_field")
                    )
                    DropdownMenu(
                        expanded = repeatMenuExpanded,
                        onDismissRequest = { repeatMenuExpanded = false },
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        RepeatRule.entries.forEach { rule ->
                            DropdownMenuItem(
                                text = { Text(rule.labelFa, style = MaterialTheme.typography.bodyMedium) },
                                onClick = {
                                    repeatMenuExpanded = false
                                    onUpdateDraft { it.copy(repeatRule = rule) }
                                }
                            )
                        }
                    }
                }
            }

            // Categories and High Priority Chips
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "دسته‌بندی و اولویت",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.Sm),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.Sm)
                ) {
                    categories.filter { it.id != "urgent" }.forEach { cat ->
                        val selected = draft.categoryId == cat.id
                        val dotColor = categoryColorFromHex(cat.colorHex)
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(AppRadii.Full))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outline.copy(alpha = 0f),
                                    shape = RoundedCornerShape(AppRadii.Full)
                                )
                                .clickable { onUpdateDraft { it.copy(categoryId = cat.id) } }
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CategoryDot(color = dotColor, sizeDp = 9)
                            Text(
                                text = cat.nameFa,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    // High Priority Star Chip
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(AppRadii.Full))
                            .background(
                                if (draft.isHighPriority) MaterialTheme.colorScheme.errorContainer
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                            .border(
                                width = 1.dp,
                                color = if (draft.isHighPriority) MaterialTheme.colorScheme.error
                                else MaterialTheme.colorScheme.outline.copy(alpha = 0f),
                                shape = RoundedCornerShape(AppRadii.Full)
                            )
                            .clickable {
                                onUpdateDraft { it.copy(isHighPriority = !it.isHighPriority) }
                            }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                            .testTag("high_priority_chip"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = if (draft.isHighPriority) CatUrgent else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "اولویت بالا",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (draft.isHighPriority) MaterialTheme.colorScheme.onErrorContainer
                            else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Optional multiline Note input
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "یادداشت (اختیاری)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = draft.note,
                    onValueChange = { value -> onUpdateDraft { it.copy(note = value) } },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("event_note_input"),
                    placeholder = { Text("توضیحات یا نکات تکمیلی...") },
                    minLines = 3,
                    maxLines = 5,
                    singleLine = false,
                    shape = RoundedCornerShape(AppRadii.Md),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    )
                )
            }

            // Live Conflict Alert Banner
            conflictResult?.let { conflict ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("conflict_alert_banner"),
                    shape = RoundedCornerShape(AppRadii.Lg),
                    color = MaterialTheme.colorScheme.errorContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(AppSpacing.CardGap),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.CardGap)
                    ) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.Sm)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Warning,
                                contentDescription = "هشدار تداخل زمانی",
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "این زمان با رویداد «${conflict.conflictingEvent.event.title} - ${formatTimeMinutes(conflict.conflictingEvent.startMinutes)} تا ${formatTimeMinutes(conflict.conflictingEvent.endMinutes)}» هم‌پوشانی دارد.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }

                        if (conflict.suggestedSlots.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(AppSpacing.Sm),
                                verticalArrangement = Arrangement.spacedBy(AppSpacing.Sm)
                            ) {
                                Text(
                                    text = "پیشنهاد زمان آزاد:",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.align(Alignment.CenterVertically)
                                )
                                conflict.suggestedSlots.forEachIndexed { idx, slot ->
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(AppRadii.Full))
                                            .background(MaterialTheme.colorScheme.surface)
                                            .border(
                                                1.dp,
                                                MaterialTheme.colorScheme.error,
                                                RoundedCornerShape(AppRadii.Full)
                                            )
                                            .clickable { onApplySuggestedSlot(slot) }
                                            .padding(horizontal = 12.dp, vertical = 6.dp)
                                            .testTag("conflict_suggestion_$idx")
                                    ) {
                                        Text(
                                            text = "${formatTimeMinutes(slot.startMinutes)} تا ${formatTimeMinutes(slot.endMinutes)}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Wide Submit Button
            Button(
                onClick = onSave,
                enabled = draft.title.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_event_button"),
                shape = RoundedCornerShape(AppRadii.Md),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isEditing) "ذخیره تغییرات" else "ثبت رویداد",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                )
            }
        }
    }

    if (showDatePicker) {
        JalaliDatePickerDialog(
            initialDate = draft.date,
            onDismiss = { showDatePicker = false },
            onConfirm = { picked ->
                showDatePicker = false
                onUpdateDraft { it.copy(date = picked) }
            }
        )
    }
    if (showStartPicker) {
        SimpleTimePickerDialog(
            title = "ساعت شروع",
            initialMinutes = draft.startMinutes,
            onDismiss = { showStartPicker = false },
            onConfirm = { mins ->
                showStartPicker = false
                onUpdateDraft {
                    val newEnd = if (it.endMinutes <= mins) (mins + 60).coerceAtMost(23 * 60 + 59) else it.endMinutes
                    it.copy(startMinutes = mins, endMinutes = newEnd)
                }
            }
        )
    }
    if (showEndPicker) {
        SimpleTimePickerDialog(
            title = "ساعت پایان",
            initialMinutes = draft.endMinutes,
            onDismiss = { showEndPicker = false },
            onConfirm = { mins ->
                showEndPicker = false
                onUpdateDraft {
                    it.copy(endMinutes = mins.coerceAtLeast((it.startMinutes + 15).coerceAtMost(23 * 60 + 59)))
                }
            }
        )
    }
}

@Composable
private fun SelectorFieldBox(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .clip(RoundedCornerShape(AppRadii.Md))
                .clickable(onClick = onClick),
            shape = RoundedCornerShape(AppRadii.Md),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Box(
                modifier = Modifier.padding(horizontal = 12.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
            }
        }
    }
}
