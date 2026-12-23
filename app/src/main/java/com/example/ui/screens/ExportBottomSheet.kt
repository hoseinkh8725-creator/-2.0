package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.CalendarRepository
import com.example.data.local.EventOccurrence
import com.example.ui.components.JalaliDatePickerDialog
import com.example.ui.theme.AppRadii
import com.example.ui.theme.AppSpacing
import com.example.ui.viewmodel.CalendarUiState
import com.example.ui.viewmodel.ExportRangePreset
import com.example.util.ExportHelper
import com.example.util.JalaliDate
import com.example.util.formatTimeMinutes

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExportBottomSheet(
    state: CalendarUiState,
    rangePair: Pair<JalaliDate, JalaliDate>,
    onDismiss: () -> Unit,
    onSelectRange: (ExportRangePreset) -> Unit,
    onSelectCustomDates: (JalaliDate, JalaliDate) -> Unit,
    onExportCsv: (android.net.Uri, List<EventOccurrence>) -> Unit,
    onExportPdf: (android.net.Uri, String, List<EventOccurrence>) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var copiedFeedback by remember { mutableStateOf(false) }
    var showStartPicker by remember { mutableStateOf(false) }
    var showEndPicker by remember { mutableStateOf(false) }

    val occurrences = remember(state.allEvents, rangePair) {
        CalendarRepository.eventsInRange(state.allEvents, rangePair.first, rangePair.second)
    }

    val rangeLabel = remember(state.exportRange, rangePair) {
        when (state.exportRange) {
            ExportRangePreset.CUSTOM -> "${rangePair.first.formatShort()} تا ${rangePair.second.formatShort()}"
            else -> state.exportRange.labelFa
        }
    }

    val csvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) onExportCsv(uri, occurrences)
    }

    val pdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) onExportPdf(uri, rangeLabel, occurrences)
    }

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
            verticalArrangement = Arrangement.spacedBy(AppSpacing.Md)
        ) {
            // Header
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
                        imageVector = Icons.Filled.TableChart,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "خروجی جدولی و گزارش",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                IconButton(onClick = onDismiss) {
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
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Range Selector
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "بازه گزارش",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.Sm),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.Sm)
                ) {
                    ExportRangePreset.entries.forEach { preset ->
                        val selected = state.exportRange == preset
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(AppRadii.Full))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                                .clickable {
                                    copiedFeedback = false
                                    onSelectRange(preset)
                                }
                                .padding(horizontal = 12.dp, vertical = 7.dp)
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
                if (state.exportRange == ExportRangePreset.CUSTOM) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.Sm)
                    ) {
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(AppRadii.Md))
                                .clickable { showStartPicker = true },
                            shape = RoundedCornerShape(AppRadii.Md),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = "از: ${state.exportCustomStart.formatShort()}",
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(AppRadii.Md))
                                .clickable { showEndPicker = true },
                            shape = RoundedCornerShape(AppRadii.Md),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = "تا: ${state.exportCustomEnd.formatShort()}",
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }

            // Horizontally scrollable table preview
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(AppRadii.Lg),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    // Header row
                    Row(
                        modifier = Modifier
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(vertical = 10.dp, horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TableCell("تاریخ", 64.dp, bold = true)
                        TableCell("ساعت", 64.dp, bold = true)
                        TableCell("عنوان", 150.dp, bold = true)
                        TableCell("دسته", 72.dp, bold = true)
                        TableCell("مکان", 110.dp, bold = true)
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                    if (occurrences.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .width(460.dp)
                                .padding(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "رویدادی در این بازه ثبت نشده است",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        occurrences.take(12).forEachIndexed { idx, occ ->
                            Row(
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                TableCell(occ.date.formatShort(), 64.dp)
                                TableCell(formatTimeMinutes(occ.startMinutes), 64.dp)
                                TableCell(occ.event.title, 150.dp)
                                TableCell(state.categoriesById[occ.event.categoryId]?.nameFa ?: "عمومی", 72.dp)
                                TableCell(occ.event.location.ifBlank { "—" }, 110.dp)
                            }
                            if (idx < occurrences.take(12).lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                            }
                        }
                    }
                }
            }

            // 3 Action Buttons
            Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.Sm)) {
                Button(
                    onClick = {
                        val plain = ExportHelper.buildPlainTextTable(
                            rangeLabel = rangeLabel,
                            occurrences = occurrences,
                            categoriesById = state.categoriesById
                        )
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("برنامه زمان یار", plain))
                        copiedFeedback = true
                        onShowMessage("متن جدولی در کلیپ‌بورد کپی شد")
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("export_copy_table_button"),
                    shape = RoundedCornerShape(AppRadii.Md),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (copiedFeedback) "متن جدولی کپی شد" else "کپی متن جدولی (ایتا، بله، تلگرام، واتس‌اپ)",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.Sm)
                ) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(AppRadii.Md))
                            .clickable {
                                csvLauncher.launch("smart_calendar_${rangePair.first.toKey()}.csv")
                            }
                            .testTag("export_csv_button"),
                        shape = RoundedCornerShape(AppRadii.Md),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "خروجی CSV / Excel",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                maxLines = 1
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(AppRadii.Md))
                            .clickable {
                                pdfLauncher.launch("smart_calendar_${rangePair.first.toKey()}.pdf")
                            }
                            .testTag("export_pdf_button"),
                        shape = RoundedCornerShape(AppRadii.Md),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "خروجی PDF چاپ",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }

    if (showStartPicker) {
        JalaliDatePickerDialog(
            initialDate = state.exportCustomStart,
            onDismiss = { showStartPicker = false },
            onConfirm = {
                showStartPicker = false
                onSelectCustomDates(it, state.exportCustomEnd)
            }
        )
    }
    if (showEndPicker) {
        JalaliDatePickerDialog(
            initialDate = state.exportCustomEnd,
            onDismiss = { showEndPicker = false },
            onConfirm = {
                showEndPicker = false
                onSelectCustomDates(state.exportCustomStart, it)
            }
        )
    }
}

@Composable
private fun TableCell(
    text: String,
    width: androidx.compose.ui.unit.Dp,
    bold: Boolean = false
) {
    Text(
        text = text,
        style = if (bold) MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
        else MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.width(width)
    )
}
