package com.example.ui.screens

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Build
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.CalendarRepository
import com.example.data.local.EventOccurrence
import com.example.ui.theme.AppRadii
import com.example.ui.theme.AppSpacing
import com.example.ui.theme.CatUrgent
import com.example.ui.theme.SmartCalendarThemeExtras
import com.example.ui.theme.categoryColorFromHex
import com.example.ui.viewmodel.CalendarUiState
import com.example.util.formatPersianDuration
import com.example.util.formatTimeMinutes
import com.example.util.toPersianDigits
import com.example.widget.SmartCalendarWidgetReceiver

@Composable
fun WidgetPreviewScreen(
    state: CalendarUiState,
    onBack: () -> Unit,
    onToggleShowHighPriority: (Boolean) -> Unit,
    onOpenAddEvent: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val extended = SmartCalendarThemeExtras.colors
    val todayEvents = remember(state.allEvents, state.today) {
        CalendarRepository.eventsForDate(state.allEvents, state.today)
    }
    val totalWindow = (state.activeEndMinutes - state.activeStartMinutes).coerceAtLeast(60)
    val busyMins = remember(todayEvents, state.activeStartMinutes, state.activeEndMinutes) {
        CalendarRepository.computeBusyMinutes(todayEvents, state.activeStartMinutes, state.activeEndMinutes)
    }
    val freePercent = (((totalWindow - busyMins).coerceAtLeast(0) * 100f) / totalWindow).toInt()
    val highPriorityEvent = remember(todayEvents, state.nowMinutes, state.widgetShowHighPriority) {
        if (!state.widgetShowHighPriority) null
        else todayEvents.firstOrNull { it.event.isHighPriority && it.endMinutes > state.nowMinutes }
            ?: todayEvents.firstOrNull { it.event.isHighPriority }
    }
    val upcoming = remember(todayEvents, highPriorityEvent) {
        todayEvents.filter { it.event.id != highPriorityEvent?.event?.id }
    }

    val backdropBrush = Brush.verticalGradient(
        colors = listOf(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.background,
            extended.successContainer
        )
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(backdropBrush)
            .statusBarsPadding(),
        contentPadding = PaddingValues(
            start = AppSpacing.PageMargin,
            end = AppSpacing.PageMargin,
            top = AppSpacing.Md,
            bottom = AppSpacing.Xl
        ),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.Lg)
    ) {
        // Header with RTL back button
        item(key = "wp_header") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.Sm)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("widget_preview_back")
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "بازگشت به تنظیمات",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = "ویجت صفحه نمایش",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "پیش‌نمایش ۴×۲ و ۴×۴ روی صفحه اصلی موبایل",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Toggle High Priority section in Widget
        item(key = "wp_toggle") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(AppRadii.Lg),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = AppSpacing.Md, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "نمایش کارت ویژه اولویت بالا در ویجت",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Switch(
                        checked = state.widgetShowHighPriority,
                        onCheckedChange = onToggleShowHighPriority
                    )
                }
            }
        }

        // 4x2 Compact Widget Preview
        item(key = "wp_4x2") {
            Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.Sm)) {
                Text(
                    text = "ویجت ۴×۲ (فشرده)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(elevation = 6.dp, shape = RoundedCornerShape(AppRadii.Widget)),
                    shape = RoundedCornerShape(AppRadii.Widget),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(AppSpacing.Sm)
                            ) {
                                Text(
                                    text = state.today.formatFull(),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(AppRadii.Full))
                                        .background(MaterialTheme.colorScheme.primaryContainer)
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = "${todayEvents.size.toPersianDigits()} برنامه",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                            WidgetAddIconButton(sizeDp = 34, onClick = onOpenAddEvent)
                        }

                        highPriorityEvent?.let { hp ->
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(AppRadii.Md),
                                color = MaterialTheme.colorScheme.errorContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.3f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            Icons.Filled.Star,
                                            contentDescription = null,
                                            tint = CatUrgent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = hp.event.title,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = formatTimeMinutes(hp.startMinutes),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                            }
                        }

                        upcoming.firstOrNull()?.let { occ ->
                            val catHex = state.categoriesById[occ.event.categoryId]?.colorHex
                            val barColor = if (catHex != null) categoryColorFromHex(catHex) else MaterialTheme.colorScheme.primary
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.Sm)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(4.dp)
                                            .height(20.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(barColor)
                                    )
                                    Text(
                                        text = occ.event.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "تا ${formatTimeMinutes(occ.endMinutes)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4x4 Expanded Widget Preview
        item(key = "wp_4x4") {
            Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.Sm)) {
                Text(
                    text = "ویجت ۴×۴ (کامل)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(elevation = 6.dp, shape = RoundedCornerShape(AppRadii.Widget)),
                    shape = RoundedCornerShape(AppRadii.Widget),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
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
                            Column {
                                Text(
                                    text = state.today.formatFull(),
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${freePercent.toPersianDigits()}٪ از روز آزاد است",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            WidgetAddIconButton(sizeDp = 38, onClick = onOpenAddEvent)
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                        highPriorityEvent?.let { hp ->
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "اولویت بالا",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(AppRadii.Md),
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.3f))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(AppSpacing.CardGap),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.Sm)
                                        ) {
                                            Icon(
                                                Icons.Filled.Star,
                                                contentDescription = null,
                                                tint = CatUrgent,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Column {
                                                Text(
                                                    text = hp.event.title,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (hp.event.location.isNotBlank()) {
                                                    Text(
                                                        text = hp.event.location,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = relativeStatusLabel(hp, state.nowMinutes),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                    }
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.Sm)) {
                            Text(
                                text = "برنامه‌های پیش‌رو",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            upcoming.take(3).forEach { occ ->
                                val catHex = state.categoriesById[occ.event.categoryId]?.colorHex
                                val barColor = if (catHex != null) categoryColorFromHex(catHex) else MaterialTheme.colorScheme.primary
                                val isRunning = state.nowMinutes in occ.startMinutes until occ.endMinutes
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(AppRadii.Md))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.Sm)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(4.dp)
                                                .height(32.dp)
                                                .clip(RoundedCornerShape(2.dp))
                                                .background(barColor)
                                        )
                                        Column {
                                            Text(
                                                text = occ.event.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${formatTimeMinutes(occ.startMinutes)} تا ${formatTimeMinutes(occ.endMinutes)}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    if (isRunning) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(AppRadii.Full))
                                                .background(MaterialTheme.colorScheme.primary)
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = "در حال اجرا",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onPrimary
                                            )
                                        }
                                    } else {
                                        Text(
                                            text = relativeStatusLabel(occ, state.nowMinutes),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Pin Widget to Home Screen Button
        item(key = "wp_pin_button") {
            Button(
                onClick = {
                    val manager = AppWidgetManager.getInstance(context)
                    val provider = ComponentName(context, SmartCalendarWidgetReceiver::class.java)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && manager.isRequestPinAppWidgetSupported) {
                        manager.requestPinAppWidget(provider, null, null)
                    } else {
                        onShowMessage("برای افزودن ویجت، صفحه اصلی گوشی را نگه دارید و «زمان یار» را انتخاب کنید")
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("pin_widget_button"),
                shape = RoundedCornerShape(AppRadii.Md),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Icon(Icons.Filled.Widgets, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "افزودن ویجت به صفحه اصلی",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                )
            }
        }
    }
}

@Composable
private fun WidgetAddIconButton(sizeDp: Int, onClick: () -> Unit) {
    val extended = SmartCalendarThemeExtras.colors
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(extended.headerGradient(MaterialTheme.colorScheme.primary))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Filled.Add,
            contentDescription = "افزودن سریع رویداد",
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.size(20.dp)
        )
    }
}

private fun relativeStatusLabel(occ: EventOccurrence, nowMinutes: Int): String {
    return when {
        nowMinutes in occ.startMinutes until occ.endMinutes -> "در حال اجرا"
        occ.startMinutes > nowMinutes -> {
            val diff = occ.startMinutes - nowMinutes
            if (diff < 60) "${diff.toPersianDigits()} دقیقه دیگر"
            else "${formatPersianDuration((diff / 30) * 30)} دیگر"
        }
        else -> "گذشته"
    }
}
