package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class RepeatRule(val labelFa: String) {
    NONE("بدون تکرار"),
    DAILY("هر روز"),
    WEEKLY("هر هفته"),
    MONTHLY("هر ماه")
}

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val id: String,
    val nameFa: String,
    val colorHex: String,
    val sortOrder: Int
)

@Entity(tableName = "events")
data class EventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    /** Jalali date integer key YYYYMMDD, e.g. 14051003 */
    val dateKey: Int,
    /** Minutes from midnight, e.g. 09:00 = 540 */
    val startMinutes: Int,
    /** Minutes from midnight, e.g. 10:30 = 630 */
    val endMinutes: Int,
    val location: String = "",
    val categoryId: String = "work",
    val isHighPriority: Boolean = false,
    val repeatRule: String = RepeatRule.NONE.name,
    val createdAt: Long = System.currentTimeMillis(),
    val note: String? = null
) {
    fun repeatRuleEnum(): RepeatRule =
        RepeatRule.entries.firstOrNull { it.name == repeatRule } ?: RepeatRule.NONE

    fun hasNote(): Boolean = !note.isNullOrBlank()
}

@Entity(tableName = "templates")
data class TemplateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val chipLabel: String,
    val title: String,
    val startMinutes: Int,
    val endMinutes: Int,
    val location: String = "",
    val categoryId: String = "work",
    val isHighPriority: Boolean = false
)

@Entity(tableName = "app_settings")
data class SettingEntity(
    @PrimaryKey val key: String,
    val value: String
)

object SettingKeys {
    const val THEME_MODE = "theme_mode"
    const val ACTIVE_START_MINUTES = "active_start_minutes"
    const val ACTIVE_END_MINUTES = "active_end_minutes"
    const val LAST_BACKUP_DATE = "last_backup_date"
    const val WIDGET_SHOW_HIGH_PRIORITY = "widget_show_high_priority"
}
