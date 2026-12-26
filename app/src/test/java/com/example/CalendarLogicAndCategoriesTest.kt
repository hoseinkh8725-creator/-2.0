package com.example

import com.example.data.local.CategoryEntity
import com.example.data.local.EventEntity
import com.example.data.local.EventOccurrence
import com.example.util.CalendarDayVisualState
import com.example.util.CategoryDefaults
import com.example.util.CategoryValidationResult
import com.example.util.CategoryValidator
import com.example.util.JalaliDate
import com.example.util.computeTimelineProgressFraction
import com.example.util.resolveCalendarDayVisualState
import com.example.util.resolveNowIndicatorInsertIndex
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CalendarLogicAndCategoriesTest {

    private val baseCategories = listOf(
        CategoryEntity(
            id = CategoryDefaults.GENERAL_ID,
            nameFa = CategoryDefaults.GENERAL_NAME_FA,
            colorHex = CategoryDefaults.GENERAL_COLOR_HEX,
            sortOrder = -1
        ),
        CategoryEntity(id = "work", nameFa = "کاری", colorHex = "#2563EB", sortOrder = 0),
        CategoryEntity(id = "study", nameFa = "مطالعه", colorHex = "#7C3AED", sortOrder = 1)
    )

    @Test
    fun validateNewCategoryName_rejectsEmptyOrBlank() {
        assertTrue(CategoryValidator.validateNewCategoryName("", baseCategories) is CategoryValidationResult.Invalid)
        assertTrue(CategoryValidator.validateNewCategoryName("   ", baseCategories) is CategoryValidationResult.Invalid)
    }

    @Test
    fun validateNewCategoryName_rejectsTooLong() {
        val longName = "ا".repeat(29)
        assertTrue(CategoryValidator.validateNewCategoryName(longName, baseCategories) is CategoryValidationResult.Invalid)
    }

    @Test
    fun validateNewCategoryName_rejectsReservedSystemNames() {
        assertTrue(CategoryValidator.validateNewCategoryName("عمومی", baseCategories) is CategoryValidationResult.Invalid)
        assertTrue(CategoryValidator.validateNewCategoryName("بدون دسته‌بندی", baseCategories) is CategoryValidationResult.Invalid)
        assertTrue(CategoryValidator.validateNewCategoryName("بدون دسته بندی", baseCategories) is CategoryValidationResult.Invalid)
    }

    @Test
    fun validateNewCategoryName_rejectsDuplicatesWithArabicAndZwnjNormalization() {
        val listWithZwnj = baseCategories + CategoryEntity(
            id = "cat_1",
            nameFa = "کار\u200Cهای مهم",
            colorHex = "#059669",
            sortOrder = 2
        )
        assertTrue(CategoryValidator.validateNewCategoryName("كاری", listWithZwnj) is CategoryValidationResult.Invalid)
        assertTrue(CategoryValidator.validateNewCategoryName("کارهای مهم", listWithZwnj) is CategoryValidationResult.Invalid)
    }

    @Test
    fun validateNewCategoryName_acceptsValidCustomCategory() {
        assertEquals(
            CategoryValidationResult.Valid,
            CategoryValidator.validateNewCategoryName("تدریس", baseCategories)
        )
    }

    @Test
    fun canDeleteCategory_protectsGeneralAndLastRemainingCategory() {
        assertFalse(CategoryValidator.canDeleteCategory(CategoryDefaults.GENERAL_ID, baseCategories))
        assertTrue(CategoryValidator.canDeleteCategory("work", baseCategories))

        val singleCustom = listOf(
            CategoryEntity(id = "only_one", nameFa = "شخصی", colorHex = "#059669", sortOrder = 0)
        )
        assertFalse(CategoryValidator.canDeleteCategory("only_one", singleCustom))
    }

    @Test
    fun resolveCalendarDayVisualState_handlesSelectedTodayAndDualIndicator() {
        val today = JalaliDate(1405, 10, 3)
        val otherDay = JalaliDate(1405, 10, 10)
        val prevMonthDay = JalaliDate(1405, 9, 30)

        // When today is selected, single solid SELECTED pill is shown
        assertEquals(
            CalendarDayVisualState.SELECTED,
            resolveCalendarDayVisualState(date = today, selectedDate = today, today = today)
        )

        // When another day is selected, selected is SELECTED and today keeps TODAY_SECONDARY
        assertEquals(
            CalendarDayVisualState.SELECTED,
            resolveCalendarDayVisualState(date = otherDay, selectedDate = otherDay, today = today)
        )
        assertEquals(
            CalendarDayVisualState.TODAY_SECONDARY,
            resolveCalendarDayVisualState(date = today, selectedDate = otherDay, today = today)
        )

        // Normal and out-of-month states
        assertEquals(
            CalendarDayVisualState.NORMAL,
            resolveCalendarDayVisualState(date = JalaliDate(1405, 10, 5), selectedDate = otherDay, today = today)
        )
        assertEquals(
            CalendarDayVisualState.OUT_OF_MONTH,
            resolveCalendarDayVisualState(
                date = prevMonthDay,
                selectedDate = otherDay,
                today = today,
                inCurrentMonth = false
            )
        )
    }

    @Test
    fun resolveNowIndicatorInsertIndex_placesLineChronologically() {
        val today = JalaliDate(1405, 10, 3)
        val occurrences = listOf(
            makeOccurrence(id = 1, date = today, start = 9 * 60, end = 10 * 60),
            makeOccurrence(id = 2, date = today, start = 12 * 60, end = 13 * 60),
            makeOccurrence(id = 3, date = today, start = 16 * 60, end = 17 * 60)
        )

        assertEquals(0, resolveNowIndicatorInsertIndex(occurrences, 8 * 60))
        assertEquals(1, resolveNowIndicatorInsertIndex(occurrences, 9 * 60 + 30))
        assertEquals(1, resolveNowIndicatorInsertIndex(occurrences, 11 * 60))
        assertEquals(2, resolveNowIndicatorInsertIndex(occurrences, 14 * 60))
        assertEquals(3, resolveNowIndicatorInsertIndex(occurrences, 18 * 60))
    }

    @Test
    fun computeTimelineProgressFraction_handlesInAndOutOfWindow() {
        val start = 8 * 60
        val end = 22 * 60

        assertNull(computeTimelineProgressFraction(7 * 60, start, end))
        assertNull(computeTimelineProgressFraction(23 * 60, start, end))
        assertNull(computeTimelineProgressFraction(10 * 60, end, start))

        assertEquals(0f, computeTimelineProgressFraction(start, start, end)!!, 0.0001f)
        assertEquals(1f, computeTimelineProgressFraction(end, start, end)!!, 0.0001f)
        assertEquals(0.5f, computeTimelineProgressFraction(15 * 60, start, end)!!, 0.0001f)
    }

    private fun makeOccurrence(
        id: Long,
        date: JalaliDate,
        start: Int,
        end: Int
    ): EventOccurrence {
        return EventOccurrence(
            event = EventEntity(
                id = id,
                title = "Event $id",
                dateKey = date.toKey(),
                startMinutes = start,
                endMinutes = end,
                categoryId = CategoryDefaults.GENERAL_ID
            ),
            date = date
        )
    }
}
