package com.example.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.example.MainActivity
import com.example.R
import com.example.data.local.CalendarDatabase
import com.example.data.local.CalendarRepository
import com.example.data.local.EventOccurrence
import com.example.data.local.SettingKeys
import com.example.util.JalaliCalendar
import com.example.util.JalaliDate
import com.example.util.formatPersianDuration
import com.example.util.formatTimeMinutes
import com.example.util.toPersianDigits
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SmartCalendarWidget : GlanceAppWidget() {

    companion object {
        const val EXTRA_OPEN_ADD_EVENT = "extra_open_add_event"
        private val COMPACT_SIZE = DpSize(250.dp, 110.dp)
        private val EXPANDED_SIZE = DpSize(250.dp, 220.dp)

        // Day / Night ColorProviders matching exact app design tokens
        private val SurfaceBg = ColorProvider(
            day = Color(0xF2FFFFFF),
            night = Color(0xF2161C24)
        )
        private val SurfaceVariantBg = ColorProvider(
            day = Color(0x99E9EEF5),
            night = Color(0x99222B36)
        )
        private val PrimaryColor = ColorProvider(
            day = Color(0xFF0052CC),
            night = Color(0xFF4C9AFF)
        )
        private val PrimaryContainer = ColorProvider(
            day = Color(0xFFE5F0FF),
            night = Color(0xFF003D99)
        )
        private val OnPrimaryContainer = ColorProvider(
            day = Color(0xFF002966),
            night = Color(0xFFDEEBFF)
        )
        private val OnPrimary = ColorProvider(
            day = Color(0xFFFFFFFF),
            night = Color(0xFF002966)
        )
        private val OnSurface = ColorProvider(
            day = Color(0xFF12161C),
            night = Color(0xFFF0F4F8)
        )
        private val OnSurfaceVariant = ColorProvider(
            day = Color(0xFF5A6572),
            night = Color(0xFF94A3B8)
        )
        private val OutlineColor = ColorProvider(
            day = Color(0xFFDCE3EC),
            night = Color(0xFF2A3441)
        )
        private val ErrorContainer = ColorProvider(
            day = Color(0xFFFFF1F2),
            night = Color(0xFF2D161E)
        )
        private val OnErrorContainer = ColorProvider(
            day = Color(0xFF9F1239),
            night = Color(0xFFFECDD3)
        )
    }

    override val sizeMode: SizeMode = SizeMode.Responsive(setOf(COMPACT_SIZE, EXPANDED_SIZE))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val data = withContext(Dispatchers.IO) {
            loadWidgetData(context)
        }
        provideContent {
            val size = LocalSize.current
            val isExpanded = size.height >= 190.dp
            val openHomeIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openAddIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_OPEN_ADD_EVENT, true)
            }
            WidgetContent(
                data = data,
                isExpanded = isExpanded,
                openHomeIntent = openHomeIntent,
                openAddIntent = openAddIntent
            )
        }
    }

    private suspend fun loadWidgetData(context: Context): WidgetData {
        val db = CalendarDatabase.getInstance(context)
        val repo = CalendarRepository(db)
        repo.ensureDefaultsPresent()
        val today = JalaliDate.today()
        val allEvents = repo.getAllEventsOnce()
        val categories = repo.getAllCategoriesOnce().associateBy { it.id }
        val todayEvents = CalendarRepository.eventsForDate(allEvents, today)
        val activeStart = repo.getSetting(SettingKeys.ACTIVE_START_MINUTES)?.toIntOrNull() ?: (8 * 60)
        val activeEnd = repo.getSetting(SettingKeys.ACTIVE_END_MINUTES)?.toIntOrNull() ?: (22 * 60)
        val showHighPriority = repo.getSetting(SettingKeys.WIDGET_SHOW_HIGH_PRIORITY)?.toBooleanStrictOrNull() ?: true
        val totalWindow = (activeEnd - activeStart).coerceAtLeast(60)
        val busyMinutes = CalendarRepository.computeBusyMinutes(todayEvents, activeStart, activeEnd)
        val freePercent = (((totalWindow - busyMinutes).coerceAtLeast(0) * 100f) / totalWindow).toInt()
        val nowMinutes = JalaliCalendar.currentTimeMinutes()

        val highPriorityEvent = if (showHighPriority) {
            todayEvents.firstOrNull { it.event.isHighPriority && it.endMinutes > nowMinutes }
                ?: todayEvents.firstOrNull { it.event.isHighPriority }
        } else null

        val regularUpcoming = todayEvents.filter { it.event.id != highPriorityEvent?.event?.id }

        return WidgetData(
            dateLabel = today.formatFull(),
            totalCount = todayEvents.size,
            freePercent = freePercent,
            nowMinutes = nowMinutes,
            highPriorityEvent = highPriorityEvent,
            upcomingEvents = regularUpcoming,
            categoryColorsHex = categories.mapValues { it.value.colorHex }
        )
    }

    @Composable
    private fun WidgetContent(
        data: WidgetData,
        isExpanded: Boolean,
        openHomeIntent: Intent,
        openAddIntent: Intent
    ) {
        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .cornerRadius(24.dp)
                .background(SurfaceBg)
                .padding(14.dp)
                .clickable(actionStartActivity(openHomeIntent))
        ) {
            Column(modifier = GlanceModifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = data.dateLabel,
                                style = TextStyle(
                                    color = OnSurface,
                                    fontSize = if (isExpanded) 17.sp else 15.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                maxLines = 1
                            )
                            if (!isExpanded) {
                                Spacer(GlanceModifier.width(6.dp))
                                Box(
                                    modifier = GlanceModifier
                                        .cornerRadius(99.dp)
                                        .background(PrimaryContainer)
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "${data.totalCount.toPersianDigits()} برنامه",
                                        style = TextStyle(
                                            color = OnPrimaryContainer,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    )
                                }
                            }
                        }
                        if (isExpanded) {
                            Spacer(GlanceModifier.height(2.dp))
                            Text(
                                text = "${data.freePercent.toPersianDigits()}٪ از روز آزاد است",
                                style = TextStyle(
                                    color = OnSurfaceVariant,
                                    fontSize = 12.sp
                                )
                            )
                        }
                    }

                    // Gradient + button
                    Box(
                        modifier = GlanceModifier
                            .size(if (isExpanded) 38.dp else 34.dp)
                            .cornerRadius(99.dp)
                            .background(ImageProvider(R.drawable.bg_widget_add_gradient))
                            .clickable(actionStartActivity(openAddIntent)),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            provider = ImageProvider(R.drawable.ic_widget_add),
                            contentDescription = "افزودن سریع رویداد",
                            modifier = GlanceModifier.size(20.dp)
                        )
                    }
                }

                if (isExpanded) {
                    Spacer(GlanceModifier.height(8.dp))
                    Box(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(OutlineColor)
                    ) {}
                }

                Spacer(GlanceModifier.height(10.dp))

                // High Priority Card
                data.highPriorityEvent?.let { hp ->
                    if (isExpanded) {
                        Text(
                            text = "اولویت بالا",
                            style = TextStyle(
                                color = OnErrorContainer,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        )
                        Spacer(GlanceModifier.height(4.dp))
                    }
                    Row(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .cornerRadius(14.dp)
                            .background(ErrorContainer)
                            .padding(horizontal = 10.dp, vertical = if (isExpanded) 10.dp else 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            provider = ImageProvider(R.drawable.ic_widget_star),
                            contentDescription = "اولویت بالا",
                            modifier = GlanceModifier.size(16.dp)
                        )
                        Spacer(GlanceModifier.width(6.dp))
                        Column(modifier = GlanceModifier.defaultWeight()) {
                            Text(
                                text = hp.event.title,
                                style = TextStyle(
                                    color = OnErrorContainer,
                                    fontSize = if (isExpanded) 13.sp else 12.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                maxLines = 1
                            )
                            if (isExpanded && hp.event.location.isNotBlank()) {
                                Text(
                                    text = hp.event.location,
                                    style = TextStyle(
                                        color = OnErrorContainer,
                                        fontSize = 11.sp
                                    ),
                                    maxLines = 1
                                )
                            }
                        }
                        Spacer(GlanceModifier.width(6.dp))
                        Text(
                            text = if (isExpanded) {
                                relativeTimeLabel(hp, data.nowMinutes)
                            } else {
                                formatTimeMinutes(hp.startMinutes)
                            },
                            style = TextStyle(
                                color = OnErrorContainer,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            maxLines = 1
                        )
                    }
                    Spacer(GlanceModifier.height(8.dp))
                }

                // Upcoming events list
                if (isExpanded) {
                    Text(
                        text = "برنامه‌های پیش‌رو",
                        style = TextStyle(
                            color = OnSurfaceVariant,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    )
                    Spacer(GlanceModifier.height(6.dp))
                }

                val maxItems = if (isExpanded) 3 else 1
                val displayList = data.upcomingEvents.take(maxItems)
                if (displayList.isEmpty() && data.highPriorityEvent == null) {
                    Box(
                        modifier = GlanceModifier.fillMaxWidth().padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "امروز برنامه‌ای ثبت نشده است",
                            style = TextStyle(
                                color = OnSurfaceVariant,
                                fontSize = 12.sp
                            )
                        )
                    }
                } else {
                    displayList.forEach { occ ->
                        val catColor = parseGlanceColor(data.categoryColorsHex[occ.event.categoryId])
                        val isRunning = data.nowMinutes in occ.startMinutes until occ.endMinutes
                        Row(
                            modifier = GlanceModifier
                                .fillMaxWidth()
                                .cornerRadius(12.dp)
                                .background(if (isExpanded) SurfaceVariantBg else ColorProvider(Color.Transparent, Color.Transparent))
                                .padding(horizontal = if (isExpanded) 10.dp else 4.dp, vertical = if (isExpanded) 7.dp else 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = GlanceModifier
                                    .width(4.dp)
                                    .height(if (isExpanded) 30.dp else 18.dp)
                                    .cornerRadius(2.dp)
                                    .background(ColorProvider(catColor, catColor))
                            ) {}
                            Spacer(GlanceModifier.width(8.dp))
                            Column(modifier = GlanceModifier.defaultWeight()) {
                                Text(
                                    text = occ.event.title,
                                    style = TextStyle(
                                        color = OnSurface,
                                        fontSize = if (isExpanded) 13.sp else 12.sp,
                                        fontWeight = if (isExpanded) FontWeight.Bold else FontWeight.Normal
                                    ),
                                    maxLines = 1
                                )
                                if (isExpanded) {
                                    Text(
                                        text = "${formatTimeMinutes(occ.startMinutes)} تا ${formatTimeMinutes(occ.endMinutes)}",
                                        style = TextStyle(
                                            color = OnSurfaceVariant,
                                            fontSize = 11.sp
                                        ),
                                        maxLines = 1
                                    )
                                }
                            }
                            Spacer(GlanceModifier.width(6.dp))
                            if (isRunning) {
                                Box(
                                    modifier = GlanceModifier
                                        .cornerRadius(99.dp)
                                        .background(PrimaryColor)
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "در حال اجرا",
                                        style = TextStyle(
                                            color = OnPrimary,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    )
                                }
                            } else {
                                Text(
                                    text = if (isExpanded) {
                                        relativeTimeLabel(occ, data.nowMinutes)
                                    } else {
                                        "تا ${formatTimeMinutes(occ.endMinutes)}"
                                    },
                                    style = TextStyle(
                                        color = if (isExpanded) OnSurfaceVariant else PrimaryColor,
                                        fontSize = 11.sp
                                    ),
                                    maxLines = 1
                                )
                            }
                        }
                        if (isExpanded) {
                            Spacer(GlanceModifier.height(6.dp))
                        }
                    }
                }
            }
        }
    }

    private fun relativeTimeLabel(occ: EventOccurrence, nowMinutes: Int): String {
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

    private fun parseGlanceColor(hex: String?): Color {
        if (hex.isNullOrBlank()) return Color(0xFF2563EB)
        return try {
            val cleaned = hex.removePrefix("#")
            val value = cleaned.toLong(16)
            if (cleaned.length == 6) Color(0xFF000000L or value) else Color(value)
        } catch (_: Exception) {
            Color(0xFF2563EB)
        }
    }
}

private data class WidgetData(
    val dateLabel: String,
    val totalCount: Int,
    val freePercent: Int,
    val nowMinutes: Int,
    val highPriorityEvent: EventOccurrence?,
    val upcomingEvents: List<EventOccurrence>,
    val categoryColorsHex: Map<String, String>
)
