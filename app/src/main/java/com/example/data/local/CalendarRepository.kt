package com.example.data.local

import com.example.util.JalaliCalendar
import com.example.util.JalaliDate
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject

data class EventOccurrence(
    val event: EventEntity,
    val date: JalaliDate
) {
    val startMinutes: Int get() = event.startMinutes
    val endMinutes: Int get() = event.endMinutes
    val durationMinutes: Int get() = (endMinutes - startMinutes).coerceAtLeast(15)
}

data class FreeSlot(
    val date: JalaliDate,
    val startMinutes: Int,
    val endMinutes: Int
) {
    val durationMinutes: Int get() = (endMinutes - startMinutes).coerceAtLeast(0)
}

data class ConflictResult(
    val conflictingEvent: EventOccurrence,
    val suggestedSlots: List<FreeSlot>
)

class CalendarRepository(
    private val db: CalendarDatabase,
    private val onDataChanged: (suspend () -> Unit)? = null
) {
    private val eventDao = db.eventDao()
    private val categoryDao = db.categoryDao()
    private val templateDao = db.templateDao()
    private val settingDao = db.settingDao()

    val events: Flow<List<EventEntity>> = eventDao.observeAllEvents()
    val categories: Flow<List<CategoryEntity>> = categoryDao.observeAllCategories()
    val templates: Flow<List<TemplateEntity>> = templateDao.observeAllTemplates()
    val settings: Flow<List<SettingEntity>> = settingDao.observeAllSettings()

    suspend fun getAllEventsOnce(): List<EventEntity> = eventDao.getAllEventsOnce()
    suspend fun getEventsForDateSortedByStart(dateKey: Int): List<EventEntity> =
        eventDao.getEventsForDateSortedByStart(dateKey)
    suspend fun getEventById(id: Long): EventEntity? = eventDao.getEventById(id)
    suspend fun getAllCategoriesOnce(): List<CategoryEntity> = categoryDao.getAllCategoriesOnce()

    suspend fun addEvent(event: EventEntity): Long {
        val insertedId = eventDao.insertEvent(event.copy(note = normalizeNote(event.note)))
        notifyDataChanged()
        return insertedId
    }

    suspend fun updateEvent(event: EventEntity) {
        eventDao.updateEvent(event.copy(note = normalizeNote(event.note)))
        notifyDataChanged()
    }

    suspend fun deleteEvent(event: EventEntity) {
        eventDao.deleteEvent(event)
        notifyDataChanged()
    }

    suspend fun deleteEventsByIds(ids: List<Long>) {
        eventDao.deleteEventsByIds(ids)
        notifyDataChanged()
    }

    suspend fun restoreEvents(events: List<EventEntity>) {
        eventDao.insertEvents(events.map { it.copy(note = normalizeNote(it.note)) })
        notifyDataChanged()
    }

    suspend fun addTemplate(template: TemplateEntity): Long = templateDao.insertTemplate(template)

    suspend fun updateTemplate(template: TemplateEntity) = templateDao.updateTemplate(template)

    suspend fun deleteTemplate(template: TemplateEntity) = templateDao.deleteTemplate(template)

    suspend fun setSetting(key: String, value: String) {
        settingDao.putSetting(SettingEntity(key, value))
        if (key == SettingKeys.ACTIVE_START_MINUTES ||
            key == SettingKeys.ACTIVE_END_MINUTES ||
            key == SettingKeys.WIDGET_SHOW_HIGH_PRIORITY
        ) {
            notifyDataChanged()
        }
    }

    suspend fun getSetting(key: String): String? = settingDao.getSetting(key)

    suspend fun addCategory(nameFa: String): Result<CategoryEntity> {
        val current = categoryDao.getAllCategoriesOnce()
        val validation = com.example.util.CategoryValidator.validateNewCategoryName(nameFa, current)
        if (validation is com.example.util.CategoryValidationResult.Invalid) {
            return Result.failure(IllegalArgumentException(validation.errorMessageFa))
        }
        val trimmed = nameFa.trim()
        val nextSortOrder = (current.maxOfOrNull { it.sortOrder } ?: 0) + 1
        val colorHex = com.example.util.CategoryDefaults.FALLBACK_COLORS[
            current.size % com.example.util.CategoryDefaults.FALLBACK_COLORS.size
        ]
        val newCategory = CategoryEntity(
            id = "cat_${System.currentTimeMillis()}",
            nameFa = trimmed,
            colorHex = colorHex,
            sortOrder = nextSortOrder
        )
        categoryDao.insertCategory(newCategory)
        notifyDataChanged()
        return Result.success(newCategory)
    }

    suspend fun deleteCategory(
        categoryId: String,
        deleteMode: com.example.util.CategoryDeleteMode
    ): Boolean {
        val current = categoryDao.getAllCategoriesOnce()
        if (!com.example.util.CategoryValidator.canDeleteCategory(categoryId, current)) {
            return false
        }
        when (deleteMode) {
            com.example.util.CategoryDeleteMode.REASSIGN_TO_GENERAL -> {
                categoryDao.reassignEventsCategory(categoryId, com.example.util.CategoryDefaults.GENERAL_ID)
            }
            com.example.util.CategoryDeleteMode.CLEAR_CATEGORY_AND_FILTER -> {
                categoryDao.clearEventsCategory(categoryId)
            }
        }
        categoryDao.deleteCategoryById(categoryId)
        notifyDataChanged()
        return true
    }

    private suspend fun notifyDataChanged() {
        onDataChanged?.invoke()
    }

    /** Ensures default categories (including protected general fallback) and templates exist if DB was opened empty or upgraded */
    suspend fun ensureDefaultsPresent() {
        val existing = categoryDao.getAllCategoriesOnce()
        if (existing.isEmpty()) {
            categoryDao.insertCategories(CalendarDatabase.DEFAULT_CATEGORIES)
        } else if (existing.none { it.id == com.example.util.CategoryDefaults.GENERAL_ID }) {
            categoryDao.insertCategory(
                CategoryEntity(
                    id = com.example.util.CategoryDefaults.GENERAL_ID,
                    nameFa = com.example.util.CategoryDefaults.GENERAL_NAME_FA,
                    colorHex = com.example.util.CategoryDefaults.GENERAL_COLOR_HEX,
                    sortOrder = -1
                )
            )
        }
        if (templateDao.getAllTemplatesOnce().isEmpty()) {
            templateDao.insertTemplates(CalendarDatabase.DEFAULT_TEMPLATES)
        }
    }

    /** Export all events, templates, and categories into a portable JSON string */
    suspend fun exportBackupJson(): String {
        val root = JSONObject()
        root.put("version", 1)
        root.put("exportedAt", System.currentTimeMillis())

        val eventsArr = JSONArray()
        eventDao.getAllEventsOnce().forEach { e ->
            eventsArr.put(JSONObject().apply {
                put("title", e.title)
                put("dateKey", e.dateKey)
                put("startMinutes", e.startMinutes)
                put("endMinutes", e.endMinutes)
                put("location", e.location)
                put("categoryId", e.categoryId)
                put("isHighPriority", e.isHighPriority)
                put("repeatRule", e.repeatRule)
                if (!e.note.isNullOrBlank()) {
                    put("note", e.note)
                }
            })
        }
        root.put("events", eventsArr)

        val templatesArr = JSONArray()
        templateDao.getAllTemplatesOnce().forEach { t ->
            templatesArr.put(JSONObject().apply {
                put("chipLabel", t.chipLabel)
                put("title", t.title)
                put("startMinutes", t.startMinutes)
                put("endMinutes", t.endMinutes)
                put("location", t.location)
                put("categoryId", t.categoryId)
                put("isHighPriority", t.isHighPriority)
            })
        }
        root.put("templates", templatesArr)

        val backupLabel = JalaliDate.today().formatShort()
        setSetting(SettingKeys.LAST_BACKUP_DATE, backupLabel)
        return root.toString(2)
    }

    /** Restore events and templates from backup JSON, returning restored event count */
    suspend fun importBackupJson(json: String): Int {
        val root = JSONObject(json)
        val eventsArr = root.optJSONArray("events") ?: JSONArray()
        val parsedEvents = mutableListOf<EventEntity>()
        for (i in 0 until eventsArr.length()) {
            val obj = eventsArr.getJSONObject(i)
            parsedEvents.add(
                EventEntity(
                    title = obj.getString("title"),
                    dateKey = obj.getInt("dateKey"),
                    startMinutes = obj.getInt("startMinutes"),
                    endMinutes = obj.getInt("endMinutes"),
                    location = obj.optString("location", ""),
                    categoryId = obj.optString("categoryId", "work"),
                    isHighPriority = obj.optBoolean("isHighPriority", false),
                    repeatRule = obj.optString("repeatRule", RepeatRule.NONE.name),
                    note = if (obj.has("note") && !obj.isNull("note")) {
                        normalizeNote(obj.optString("note", ""))
                    } else {
                        null
                    }
                )
            )
        }
        val templatesArr = root.optJSONArray("templates")
        val parsedTemplates = mutableListOf<TemplateEntity>()
        if (templatesArr != null) {
            for (i in 0 until templatesArr.length()) {
                val obj = templatesArr.getJSONObject(i)
                parsedTemplates.add(
                    TemplateEntity(
                        chipLabel = obj.getString("chipLabel"),
                        title = obj.getString("title"),
                        startMinutes = obj.getInt("startMinutes"),
                        endMinutes = obj.getInt("endMinutes"),
                        location = obj.optString("location", ""),
                        categoryId = obj.optString("categoryId", "work"),
                        isHighPriority = obj.optBoolean("isHighPriority", false)
                    )
                )
            }
        }
        eventDao.clearAllEvents()
        eventDao.insertEvents(parsedEvents)
        if (parsedTemplates.isNotEmpty()) {
            templateDao.clearAllTemplates()
            templateDao.insertTemplates(parsedTemplates)
        }
        setSetting(SettingKeys.LAST_BACKUP_DATE, JalaliDate.today().formatShort())
        notifyDataChanged()
        return parsedEvents.size
    }

    companion object {
        fun occursOnDate(event: EventEntity, targetDate: JalaliDate): Boolean {
            val eventDate = JalaliDate.fromKey(event.dateKey)
            if (targetDate < eventDate) return false
            return when (event.repeatRuleEnum()) {
                RepeatRule.NONE -> event.dateKey == targetDate.toKey()
                RepeatRule.DAILY -> true
                RepeatRule.WEEKLY -> eventDate.dayOfWeekIndex() == targetDate.dayOfWeekIndex()
                RepeatRule.MONTHLY -> {
                    val maxDay = JalaliCalendar.daysInMonth(targetDate.year, targetDate.month)
                    val targetDay = eventDate.day.coerceAtMost(maxDay)
                    targetDate.day == targetDay
                }
            }
        }

        /** Normalizes optional event note: trims whitespace and turns blank strings into null. */
        fun normalizeNote(raw: String?): String? = raw?.trim()?.takeIf { it.isNotEmpty() }

        /**
         * Sorts event occurrences strictly by start time ascending (no priority grouping or reordering).
         * Priority is preserved purely as a display indicator on each item.
         */
        fun sortEventsChronologically(events: List<EventOccurrence>): List<EventOccurrence> {
            return events.sortedWith(compareBy({ it.startMinutes }, { it.endMinutes }))
        }

        fun eventsForDate(allEvents: List<EventEntity>, date: JalaliDate): List<EventOccurrence> {
            return sortEventsChronologically(
                allEvents
                    .filter { occursOnDate(it, date) }
                    .map { EventOccurrence(it, date) }
            )
        }

        fun eventsInRange(
            allEvents: List<EventEntity>,
            startDate: JalaliDate,
            endDate: JalaliDate
        ): List<EventOccurrence> {
            val result = mutableListOf<EventOccurrence>()
            var cursor = startDate
            var safety = 0
            while (cursor <= endDate && safety < 366) {
                result.addAll(eventsForDate(allEvents, cursor))
                cursor = cursor.plusDays(1)
                safety++
            }
            return result
        }

        /** Compute free time intervals between activeStart and activeEnd for a single date */
        fun computeFreeSlots(
            dayEvents: List<EventOccurrence>,
            date: JalaliDate,
            activeStartMinutes: Int,
            activeEndMinutes: Int,
            minDurationMinutes: Int = 30
        ): List<FreeSlot> {
            if (activeEndMinutes <= activeStartMinutes) return emptyList()
            val merged = mergeBusyIntervals(
                dayEvents.map {
                    it.startMinutes.coerceIn(activeStartMinutes, activeEndMinutes) to
                        it.endMinutes.coerceIn(activeStartMinutes, activeEndMinutes)
                }.filter { it.second > it.first }
            )
            val free = mutableListOf<FreeSlot>()
            var cursor = activeStartMinutes
            for ((busyStart, busyEnd) in merged) {
                if (busyStart - cursor >= minDurationMinutes) {
                    free.add(FreeSlot(date, cursor, busyStart))
                }
                if (busyEnd > cursor) cursor = busyEnd
            }
            if (activeEndMinutes - cursor >= minDurationMinutes) {
                free.add(FreeSlot(date, cursor, activeEndMinutes))
            }
            return free
        }

        fun computeBusyMinutes(
            dayEvents: List<EventOccurrence>,
            activeStartMinutes: Int,
            activeEndMinutes: Int
        ): Int {
            val merged = mergeBusyIntervals(
                dayEvents.map {
                    it.startMinutes.coerceIn(activeStartMinutes, activeEndMinutes) to
                        it.endMinutes.coerceIn(activeStartMinutes, activeEndMinutes)
                }.filter { it.second > it.first }
            )
            return merged.sumOf { (s, e) -> (e - s).coerceAtLeast(0) }
        }

        fun detectConflictAndSuggest(
            allEvents: List<EventEntity>,
            date: JalaliDate,
            startMinutes: Int,
            endMinutes: Int,
            editingEventId: Long?,
            activeStartMinutes: Int,
            activeEndMinutes: Int
        ): ConflictResult? {
            if (endMinutes <= startMinutes) return null
            val dayEvents = eventsForDate(allEvents, date)
                .filter { editingEventId == null || it.event.id != editingEventId }
            val conflicting = dayEvents.firstOrNull { occ ->
                startMinutes < occ.endMinutes && endMinutes > occ.startMinutes
            } ?: return null

            val duration = (endMinutes - startMinutes).coerceAtLeast(15)
            val windowStart = minOf(activeStartMinutes, 7 * 60)
            val windowEnd = maxOf(activeEndMinutes, 22 * 60)
            val suggestions = mutableListOf<FreeSlot>()

            // Candidate right before the conflicting event
            val beforeStart = conflicting.startMinutes - duration
            if (beforeStart >= windowStart) {
                val overlapsBefore = dayEvents.any {
                    beforeStart < it.endMinutes && conflicting.startMinutes > it.startMinutes
                }
                if (!overlapsBefore) {
                    suggestions.add(FreeSlot(date, beforeStart, conflicting.startMinutes))
                }
            }
            // Candidate right after the conflicting event
            val afterEnd = conflicting.endMinutes + duration
            if (afterEnd <= windowEnd) {
                val overlapsAfter = dayEvents.any {
                    conflicting.endMinutes < it.endMinutes && afterEnd > it.startMinutes
                }
                if (!overlapsAfter) {
                    suggestions.add(FreeSlot(date, conflicting.endMinutes, afterEnd))
                }
            }
            // Fallback: scan full day free slots fitting duration
            if (suggestions.size < 2) {
                val allFree = computeFreeSlots(dayEvents, date, windowStart, windowEnd, duration)
                for (slot in allFree) {
                    val candidate = FreeSlot(date, slot.startMinutes, slot.startMinutes + duration)
                    if (suggestions.none { it.startMinutes == candidate.startMinutes }) {
                        suggestions.add(candidate)
                    }
                    if (suggestions.size >= 2) break
                }
            }
            return ConflictResult(conflicting, suggestions.take(2))
        }

        private fun mergeBusyIntervals(intervals: List<Pair<Int, Int>>): List<Pair<Int, Int>> {
            if (intervals.isEmpty()) return emptyList()
            val sorted = intervals.sortedBy { it.first }
            val merged = mutableListOf<Pair<Int, Int>>()
            var (curStart, curEnd) = sorted.first()
            for (i in 1 until sorted.size) {
                val (s, e) = sorted[i]
                if (s <= curEnd) {
                    curEnd = maxOf(curEnd, e)
                } else {
                    merged.add(curStart to curEnd)
                    curStart = s
                    curEnd = e
                }
            }
            merged.add(curStart to curEnd)
            return merged
        }
    }
}
