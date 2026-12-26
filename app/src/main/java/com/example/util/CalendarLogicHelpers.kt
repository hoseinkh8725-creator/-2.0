package com.example.util

import com.example.data.local.CategoryEntity
import com.example.data.local.EventOccurrence

object CategoryDefaults {
    const val GENERAL_ID = "general"
    const val GENERAL_NAME_FA = "عمومی"
    const val GENERAL_COLOR_HEX = "#64748B"

    val FALLBACK_COLORS = listOf(
        "#2563EB",
        "#7C3AED",
        "#059669",
        "#EA580C",
        "#0891B2",
        "#4F46E5",
        "#0D9488",
        "#D97706"
    )

    fun isProtected(categoryId: String): Boolean = categoryId == GENERAL_ID
}

sealed interface CategoryValidationResult {
    data object Valid : CategoryValidationResult
    data class Invalid(val errorMessageFa: String) : CategoryValidationResult
}

object CategoryValidator {
    fun validateNewCategoryName(
        rawName: String,
        existingCategories: List<CategoryEntity>
    ): CategoryValidationResult {
        val trimmed = rawName.trim()
        if (trimmed.isEmpty()) {
            return CategoryValidationResult.Invalid("لطفاً نام دسته‌بندی را وارد کنید.")
        }
        if (trimmed.length > 28) {
            return CategoryValidationResult.Invalid("نام دسته‌بندی نباید بیشتر از ۲۸ حرف باشد.")
        }
        val normalized = normalizeName(trimmed)
        if (normalized == normalizeName(CategoryDefaults.GENERAL_NAME_FA) ||
            normalized == normalizeName("بدون دسته‌بندی")
        ) {
            return CategoryValidationResult.Invalid("این نام برای دسته پیش‌فرض سیستم رزرو شده است.")
        }
        val duplicate = existingCategories.any {
            normalizeName(it.nameFa) == normalized
        }
        if (duplicate) {
            return CategoryValidationResult.Invalid("این دسته‌بندی از قبل وجود دارد.")
        }
        return CategoryValidationResult.Valid
    }

    fun canDeleteCategory(
        categoryId: String,
        existingCategories: List<CategoryEntity>
    ): Boolean {
        if (CategoryDefaults.isProtected(categoryId)) return false
        return existingCategories.size > 1
    }

    private fun normalizeName(input: String): String {
        return input.trim()
            .replace("\u200C", "") // ignore ZWNJ differences when checking duplicates
            .replace(Regex("\\s+"), "") // ignore spacing differences (e.g. دسته بندی vs دسته‌بندی)
            .replace("ي", "ی")
            .replace("ك", "ک")
            .lowercase()
    }
}

enum class CategoryDeleteMode {
    REASSIGN_TO_GENERAL,
    CLEAR_CATEGORY_AND_FILTER
}

enum class CalendarDayVisualState {
    /** Day is selected (whether or not it is today — solid primary pill). */
    SELECTED,
    /** Day is today, while a different day is selected (secondary hollow border indicator). */
    TODAY_SECONDARY,
    /** Regular day inside displayed month. */
    NORMAL,
    /** Leading/trailing day outside displayed month. */
    OUT_OF_MONTH
}

fun resolveCalendarDayVisualState(
    date: JalaliDate,
    selectedDate: JalaliDate,
    today: JalaliDate,
    inCurrentMonth: Boolean = true
): CalendarDayVisualState {
    return when {
        date == selectedDate -> CalendarDayVisualState.SELECTED
        date == today -> CalendarDayVisualState.TODAY_SECONDARY
        !inCurrentMonth -> CalendarDayVisualState.OUT_OF_MONTH
        else -> CalendarDayVisualState.NORMAL
    }
}

/**
 * Computes the insertion index for the current-time horizontal line within a sorted list of today's events.
 * Returns 0 if now is before all events, events.size if after all events, or the index of the first
 * event whose startMinutes is strictly after nowMinutes (or currently running event boundary).
 */
fun resolveNowIndicatorInsertIndex(
    sortedOccurrences: List<EventOccurrence>,
    nowMinutes: Int
): Int {
    for (i in sortedOccurrences.indices) {
        if (nowMinutes < sortedOccurrences[i].startMinutes) {
            return i
        }
        if (nowMinutes in sortedOccurrences[i].startMinutes until sortedOccurrences[i].endMinutes) {
            return i + 1
        }
    }
    return sortedOccurrences.size
}

/**
 * Computes the horizontal position fraction [0f..1f] for the current time indicator inside an active window.
 * Returns null if nowMinutes falls outside [activeStartMinutes, activeEndMinutes].
 */
fun computeTimelineProgressFraction(
    nowMinutes: Int,
    activeStartMinutes: Int,
    activeEndMinutes: Int
): Float? {
    if (activeEndMinutes <= activeStartMinutes) return null
    if (nowMinutes < activeStartMinutes || nowMinutes > activeEndMinutes) return null
    return ((nowMinutes - activeStartMinutes).toFloat() / (activeEndMinutes - activeStartMinutes).toFloat())
        .coerceIn(0f, 1f)
}
