package com.example.util

import java.util.Calendar
import java.util.TimeZone

/**
 * Pure Kotlin Jalali (Solar Hijri / Persian) calendar model and conversion utilities.
 * Uses the standard astronomical/arithmetic conversion (matching jdf.scr.ir).
 */
data class JalaliDate(
    val year: Int,
    val month: Int, // 1..12
    val day: Int    // 1..31
) : Comparable<JalaliDate> {

    override fun compareTo(other: JalaliDate): Int {
        if (year != other.year) return year - other.year
        if (month != other.month) return month - other.month
        return day - other.day
    }

    /** Unique sortable integer key, e.g. 14051003 */
    fun toKey(): Int = year * 10000 + month * 100 + day

    fun toIsoString(): String = "%04d-%02d-%02d".format(year, month, day)

    fun toEpochDay(): Long = JalaliCalendar.jalaliToEpochDay(year, month, day)

    fun plusDays(days: Long): JalaliDate = JalaliCalendar.fromEpochDay(toEpochDay() + days)

    fun plusDays(days: Int): JalaliDate = plusDays(days.toLong())

    fun minusDays(days: Int): JalaliDate = plusDays(-days.toLong())

    fun plusMonths(months: Int): JalaliDate {
        val totalMonths = (year * 12 + (month - 1)) + months
        val newYear = totalMonths / 12
        val newMonth = (totalMonths % 12) + 1
        val maxDay = JalaliCalendar.daysInMonth(newYear, newMonth)
        return JalaliDate(newYear, newMonth, day.coerceAtMost(maxDay))
    }

    /** 0 = شنبه (Saturday), 1 = یکشنبه, ..., 6 = جمعه (Friday) */
    fun dayOfWeekIndex(): Int = JalaliCalendar.dayOfWeekFromEpochDay(toEpochDay())

    fun isFriday(): Boolean = dayOfWeekIndex() == 6

    fun startOfWeek(): JalaliDate = minusDays(dayOfWeekIndex())

    fun dayName(): String = JalaliCalendar.DAY_NAMES[dayOfWeekIndex()]

    fun shortDayName(): String = JalaliCalendar.DAY_SHORT_NAMES[dayOfWeekIndex()]

    fun monthName(): String = JalaliCalendar.MONTH_NAMES[(month - 1).coerceIn(0, 11)]

    /** e.g. "۳ دی" */
    fun formatShort(): String = "${day.toPersianDigits()} ${monthName()}"

    /** e.g. "چهارشنبه، ۳ دی" */
    fun formatFull(): String = "${dayName()}، ${day.toPersianDigits()} ${monthName()}"

    /** e.g. "۴ دی ۱۴۰۵" */
    fun formatWithYear(): String = "${day.toPersianDigits()} ${monthName()} ${year.toPersianDigits()}"

    /** e.g. "دی ۱۴۰۵" */
    fun formatMonthYear(): String = "${monthName()} ${year.toPersianDigits()}"

    /** e.g. "۱۴۰۵/۱۰/۰۳" */
    fun formatNumeric(): String = "%04d/%02d/%02d".format(year, month, day).toPersianDigits()

    companion object {
        fun fromKey(key: Int): JalaliDate {
            val y = key / 10000
            val m = (key % 10000) / 100
            val d = key % 100
            return JalaliDate(y, m.coerceIn(1, 12), d.coerceIn(1, 31))
        }

        fun today(): JalaliDate = JalaliCalendar.today()
    }
}

object JalaliCalendar {

    val MONTH_NAMES = listOf(
        "فروردین", "اردیبهشت", "خرداد",
        "تیر", "مرداد", "شهریور",
        "مهر", "آبان", "آذر",
        "دی", "بهمن", "اسفند"
    )

    val DAY_NAMES = listOf(
        "شنبه", "یکشنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنجشنبه", "جمعه"
    )

    val DAY_SHORT_NAMES = listOf("ش", "ی", "د", "س", "چ", "پ", "ج")

    fun today(): JalaliDate {
        val cal = Calendar.getInstance()
        return gregorianToJalali(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun currentTimeMinutes(): Int {
        val cal = Calendar.getInstance()
        return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    }

    fun isLeapYear(jy: Int): Boolean {
        val breaks = intArrayOf(
            -61, 9, 38, 199, 426, 686, 756, 818, 1111, 1181,
            1210, 1635, 2060, 2097, 2192, 2262, 2324, 2394, 2456, 3178
        )
        var jp = breaks[0]
        var jump = 0
        for (i in 1 until breaks.size) {
            val jm = breaks[i]
            jump = jm - jp
            if (jy < jm) break
            jp = jm
        }
        var n = jy - jp
        if (jump - n < 6) n = n - jump + ((jump + 4) / 33) * 33
        var leap = (((n + 1) % 33) - 1) % 4
        if (leap == -1) leap = 4
        return leap == 0
    }

    fun daysInMonth(year: Int, month: Int): Int = when (month) {
        in 1..6 -> 31
        in 7..11 -> 30
        12 -> if (isLeapYear(year)) 30 else 29
        else -> 30
    }

    /** Convert Gregorian (gy, gm 1..12, gd 1..31) to JalaliDate */
    fun gregorianToJalali(gy: Int, gm: Int, gd: Int): JalaliDate {
        val gdm = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)
        val gy2 = if (gm > 2) gy + 1 else gy
        var days = 355666 + (365 * gy) + ((gy2 + 3) / 4) - ((gy2 + 99) / 100) + ((gy2 + 399) / 400) + gd + gdm[gm - 1]
        var jy = -1595 + (33 * (days / 12053))
        days %= 12053
        jy += 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            jy += (days - 1) / 365
            days = (days - 1) % 365
        }
        val jm: Int
        val jd: Int
        if (days < 186) {
            jm = 1 + (days / 31)
            jd = 1 + (days % 31)
        } else {
            jm = 7 + ((days - 186) / 30)
            jd = 1 + ((days - 186) % 30)
        }
        return JalaliDate(jy, jm, jd)
    }

    /** Convert JalaliDate to Gregorian Triple(year, month 1..12, day 1..31) */
    fun jalaliToGregorian(jyInput: Int, jm: Int, jd: Int): Triple<Int, Int, Int> {
        val jy = jyInput + 1595
        var days = -355668 + (365 * jy) + ((jy / 33) * 8) + (((jy % 33) + 3) / 4) + jd +
            if (jm < 7) (jm - 1) * 31 else ((jm - 7) * 30) + 186
        var gy = 400 * (days / 146097)
        days %= 146097
        if (days > 36524) {
            gy += 100 * (--days / 36524)
            days %= 36524
            if (days >= 365) days++
        }
        gy += 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            gy += (days - 1) / 365
            days = (days - 1) % 365
        }
        var gd = days + 1
        val salA = intArrayOf(
            0, 31, if ((gy % 4 == 0 && gy % 100 != 0) || (gy % 400 == 0)) 29 else 28,
            31, 30, 31, 30, 31, 31, 30, 31, 30, 31
        )
        var gm = 0
        while (gm < 13 && gd > salA[gm]) {
            gd -= salA[gm]
            gm++
        }
        return Triple(gy, gm, gd)
    }

    fun jalaliToEpochDay(jy: Int, jm: Int, jd: Int): Long {
        val (gy, gm, gd) = jalaliToGregorian(jy, jm, jd)
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(gy, gm - 1, gd, 0, 0, 0)
        }
        return cal.timeInMillis / 86_400_000L
    }

    fun fromEpochDay(epochDay: Long): JalaliDate {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = epochDay * 86_400_000L
        }
        return gregorianToJalali(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    /** 0 = Saturday, 1 = Sunday, ..., 6 = Friday */
    fun dayOfWeekFromEpochDay(epochDay: Long): Int {
        // 1970-01-01 was Thursday (index 5 when Saturday=0)
        val mod = ((epochDay + 5) % 7 + 7) % 7
        return mod.toInt()
    }

    /** Build 7-column calendar cells for a Jalali month (null padding = leading/trailing days) */
    data class MonthGridCell(
        val date: JalaliDate,
        val inCurrentMonth: Boolean
    )

    fun buildMonthGrid(year: Int, month: Int): List<MonthGridCell> {
        val firstDay = JalaliDate(year, month, 1)
        val leadingCount = firstDay.dayOfWeekIndex()
        val daysCount = daysInMonth(year, month)
        val totalCells = ((leadingCount + daysCount + 6) / 7) * 7
        val cells = ArrayList<MonthGridCell>(totalCells)
        val startDate = firstDay.minusDays(leadingCount)
        for (i in 0 until totalCells) {
            val d = startDate.plusDays(i)
            cells.add(MonthGridCell(d, d.year == year && d.month == month))
        }
        return cells
    }
}

private val PERSIAN_DIGIT_CHARS = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')

fun Int.toPersianDigits(): String = this.toString().toPersianDigits()

fun String.toPersianDigits(): String {
    val sb = StringBuilder(length)
    for (ch in this) {
        if (ch in '0'..'9') {
            sb.append(PERSIAN_DIGIT_CHARS[ch - '0'])
        } else {
            sb.append(ch)
        }
    }
    return sb.toString()
}

fun String.toAsciiDigits(): String {
    val sb = StringBuilder(length)
    for (ch in this) {
        when (ch) {
            in '۰'..'۹' -> sb.append(('0' + (ch - '۰')))
            in '٠'..'٩' -> sb.append(('0' + (ch - '٠')))
            else -> sb.append(ch)
        }
    }
    return sb.toString()
}

fun formatTimeMinutes(minutes: Int): String {
    val clamped = minutes.coerceIn(0, 23 * 60 + 59)
    val h = clamped / 60
    val m = clamped % 60
    return "%02d:%02d".format(h, m).toPersianDigits()
}

fun formatTimeAscii(minutes: Int): String {
    val clamped = minutes.coerceIn(0, 23 * 60 + 59)
    val h = clamped / 60
    val m = clamped % 60
    return "%02d:%02d".format(h, m)
}

fun parseTimeToMinutes(raw: String): Int? {
    val cleaned = raw.trim().toAsciiDigits().replace("：", ":")
    val parts = cleaned.split(":")
    if (parts.size != 2) return null
    val h = parts[0].toIntOrNull() ?: return null
    val m = parts[1].toIntOrNull() ?: return null
    if (h !in 0..23 || m !in 0..59) return null
    return h * 60 + m
}

/** Human-friendly Persian duration like "۱ ساعت و نیم", "۴ ساعت و ۱۵ دقیقه", "۴۵ دقیقه" */
fun formatPersianDuration(totalMinutes: Int): String {
    val safe = totalMinutes.coerceAtLeast(0)
    val hours = safe / 60
    val mins = safe % 60
    return when {
        hours == 0 -> "${mins.toPersianDigits()} دقیقه"
        mins == 0 -> "${hours.toPersianDigits()} ساعت"
        mins == 30 -> "${hours.toPersianDigits()} ساعت و نیم"
        else -> "${hours.toPersianDigits()} ساعت و ${mins.toPersianDigits()} دقیقه"
    }
}
