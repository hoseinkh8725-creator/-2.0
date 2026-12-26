package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.util.JalaliDate
import com.example.widget.SmartCalendarWidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        EventEntity::class,
        CategoryEntity::class,
        TemplateEntity::class,
        SettingEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class CalendarDatabase : RoomDatabase() {
    abstract fun eventDao(): EventDao
    abstract fun categoryDao(): CategoryDao
    abstract fun templateDao(): TemplateDao
    abstract fun settingDao(): SettingDao

    companion object {
        @Volatile
        private var INSTANCE: CalendarDatabase? = null

        /**
         * Safe migration from v1 to v2: adds optional nullable `note` column to `events`
         * without deleting or modifying any existing user records.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE events ADD COLUMN note TEXT DEFAULT NULL")
            }
        }

        fun getInstance(context: Context): CalendarDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context.applicationContext).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(context: Context): CalendarDatabase {
            return Room.databaseBuilder(
                context,
                CalendarDatabase::class.java,
                "smart_calendar.db"
            )
                .addMigrations(MIGRATION_1_2)
                .addCallback(SeedDatabaseCallback(context))
                .build()
        }

        val DEFAULT_CATEGORIES = listOf(
            CategoryEntity(id = "general", nameFa = "عمومی", colorHex = "#64748B", sortOrder = -1),
            CategoryEntity(id = "work", nameFa = "کاری", colorHex = "#2563EB", sortOrder = 0),
            CategoryEntity(id = "study", nameFa = "آموزش", colorHex = "#7C3AED", sortOrder = 1),
            CategoryEntity(id = "personal", nameFa = "شخصی", colorHex = "#059669", sortOrder = 2),
            CategoryEntity(id = "health", nameFa = "ورزش", colorHex = "#EA580C", sortOrder = 3),
            CategoryEntity(id = "urgent", nameFa = "مهم/فوری", colorHex = "#E11D48", sortOrder = 4)
        )

        val DEFAULT_TEMPLATES = listOf(
            TemplateEntity(
                chipLabel = "باشگاه",
                title = "تمرین باشگاه ورزشی",
                startMinutes = 18 * 60,
                endMinutes = 19 * 60,
                location = "باشگاه انقلاب",
                categoryId = "health"
            ),
            TemplateEntity(
                chipLabel = "جلسه هفتگی",
                title = "جلسه هفتگی تیم",
                startMinutes = 10 * 60,
                endMinutes = 11 * 60 + 30,
                location = "دفتر مرکزی",
                categoryId = "work"
            ),
            TemplateEntity(
                chipLabel = "مطالعه",
                title = "مطالعه کتاب",
                startMinutes = 21 * 60,
                endMinutes = 21 * 60 + 45,
                location = "منزل",
                categoryId = "study"
            )
        )

        private fun buildSeedEvents(today: JalaliDate): List<EventEntity> {
            val yesterday = today.minusDays(1)
            val twoDaysAgo = today.minusDays(2)
            val tomorrow = today.plusDays(1)
            val inThreeDays = today.plusDays(3)
            val inFiveDays = today.plusDays(5)
            val inSevenDays = today.plusDays(7)
            return listOf(
                EventEntity(
                    title = "جلسه هم‌اندیشی محصول",
                    dateKey = today.toKey(),
                    startMinutes = 9 * 60,
                    endMinutes = 10 * 60 + 30,
                    location = "دفتر مرکزی، اتاق شیشه‌ای",
                    categoryId = "work",
                    isHighPriority = false,
                    note = "مرور اولویت‌های فصل جدید و زمان‌بندی انتشار نسخه بعدی."
                ),
                EventEntity(
                    title = "مطالعه معماری Compose Glance",
                    dateKey = today.toKey(),
                    startMinutes = 12 * 60,
                    endMinutes = 13 * 60 + 15,
                    location = "کتابخانه منزل",
                    categoryId = "study",
                    isHighPriority = false
                ),
                EventEntity(
                    title = "جلسه فروش و بررسی قرارداد",
                    dateKey = today.toKey(),
                    startMinutes = 17 * 60 + 30,
                    endMinutes = 19 * 60,
                    location = "دفتر خیابان ولیعصر",
                    categoryId = "urgent",
                    isHighPriority = true,
                    note = "نسخه نهایی قرارداد به همراه ضمایم مالی آماده شود."
                ),
                EventEntity(
                    title = "مرور اسپرینت و برنامه‌ریزی",
                    dateKey = yesterday.toKey(),
                    startMinutes = 10 * 60,
                    endMinutes = 11 * 60,
                    location = "اتاق جلسات طبقه ۳",
                    categoryId = "personal",
                    isHighPriority = false
                ),
                EventEntity(
                    title = "کارگاه طراحی رابط کاربری",
                    dateKey = twoDaysAgo.toKey(),
                    startMinutes = 14 * 60,
                    endMinutes = 16 * 60,
                    location = "آنلاین",
                    categoryId = "study",
                    isHighPriority = false
                ),
                EventEntity(
                    title = "تمرین باشگاه ورزشی",
                    dateKey = tomorrow.toKey(),
                    startMinutes = 18 * 60,
                    endMinutes = 19 * 60 + 30,
                    location = "باشگاه انقلاب",
                    categoryId = "health",
                    isHighPriority = false
                ),
                EventEntity(
                    title = "بررسی گزارش ماهانه پروژه",
                    dateKey = inThreeDays.toKey(),
                    startMinutes = 11 * 60,
                    endMinutes = 12 * 60 + 30,
                    location = "دفتر مرکزی",
                    categoryId = "work",
                    isHighPriority = false
                ),
                EventEntity(
                    title = "پیاده‌روی صبحگاهی",
                    dateKey = inFiveDays.toKey(),
                    startMinutes = 8 * 60,
                    endMinutes = 9 * 60,
                    location = "پارک ملت",
                    categoryId = "health",
                    isHighPriority = false
                ),
                EventEntity(
                    title = "تحویل نسخه نهایی اپلیکیشن",
                    dateKey = inSevenDays.toKey(),
                    startMinutes = 15 * 60,
                    endMinutes = 16 * 60 + 30,
                    location = "دفتر خیابان ولیعصر",
                    categoryId = "urgent",
                    isHighPriority = true
                )
            )
        }
    }

    private class SeedDatabaseCallback(private val context: Context) : Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            CoroutineScope(Dispatchers.IO).launch {
                val database = getInstance(context)
                database.categoryDao().insertCategories(DEFAULT_CATEGORIES)
                database.templateDao().insertTemplates(DEFAULT_TEMPLATES)
                database.eventDao().insertEvents(buildSeedEvents(JalaliDate.today()))
                database.settingDao().putSetting(
                    SettingEntity(SettingKeys.ACTIVE_START_MINUTES, (8 * 60).toString())
                )
                database.settingDao().putSetting(
                    SettingEntity(SettingKeys.ACTIVE_END_MINUTES, (22 * 60).toString())
                )
                database.settingDao().putSetting(
                    SettingEntity(SettingKeys.THEME_MODE, "SYSTEM")
                )
                database.settingDao().putSetting(
                    SettingEntity(
                        SettingKeys.LAST_BACKUP_DATE,
                        JalaliDate.today().minusDays(2).formatShort()
                    )
                )
                SmartCalendarWidgetUpdater.updateAll(context)
            }
        }
    }
}
