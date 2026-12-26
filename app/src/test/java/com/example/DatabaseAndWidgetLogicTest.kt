package com.example

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.CalendarDatabase
import com.example.data.local.CalendarRepository
import com.example.data.local.CategoryEntity
import com.example.data.local.EventEntity
import com.example.data.local.EventOccurrence
import com.example.data.local.RepeatRule
import com.example.util.ExportHelper
import com.example.util.JalaliDate
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DatabaseAndWidgetLogicTest {

    private lateinit var context: Context
    private lateinit var db: CalendarDatabase
    private var syncCount = 0

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        syncCount = 0
        db = Room.inMemoryDatabaseBuilder(context, CalendarDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun normalizeNote_trimsAndNullifiesBlankValues() {
        assertNull(CalendarRepository.normalizeNote(null))
        assertNull(CalendarRepository.normalizeNote(""))
        assertNull(CalendarRepository.normalizeNote("   \n\t  "))
        assertEquals("نکته مهم جلسه", CalendarRepository.normalizeNote("  نکته مهم جلسه  "))
    }

    @Test
    fun sortEventsChronologically_ignoresHighPriorityOrdering() {
        val date = JalaliDate(1405, 10, 5)
        val lateHighPriority = EventOccurrence(
            event = EventEntity(
                id = 1,
                title = "جلسه مهم عصر",
                dateKey = date.toKey(),
                startMinutes = 17 * 60 + 30,
                endMinutes = 18 * 60 + 30,
                isHighPriority = true
            ),
            date = date
        )
        val morningNormal = EventOccurrence(
            event = EventEntity(
                id = 2,
                title = "بررسی صبح",
                dateKey = date.toKey(),
                startMinutes = 9 * 60,
                endMinutes = 10 * 60,
                isHighPriority = false
            ),
            date = date
        )
        val noonNormal = EventOccurrence(
            event = EventEntity(
                id = 3,
                title = "تماس ظهر",
                dateKey = date.toKey(),
                startMinutes = 12 * 60,
                endMinutes = 12 * 60 + 30,
                isHighPriority = false
            ),
            date = date
        )

        val sorted = CalendarRepository.sortEventsChronologically(
            listOf(lateHighPriority, noonNormal, morningNormal)
        )

        assertEquals(listOf(2L, 3L, 1L), sorted.map { it.event.id })
        assertTrue(sorted.last().event.isHighPriority)
    }

    @Test
    fun eventDao_getEventsForDateSortedByStart_ordersStrictlyByStartMinutesAsc() = runBlocking {
        val dateKey = JalaliDate(1405, 10, 6).toKey()
        val dao = db.eventDao()
        dao.insertEvent(
            EventEntity(
                title = "عصر فوری",
                dateKey = dateKey,
                startMinutes = 18 * 60,
                endMinutes = 19 * 60,
                isHighPriority = true
            )
        )
        dao.insertEvent(
            EventEntity(
                title = "صبح عادی",
                dateKey = dateKey,
                startMinutes = 8 * 60 + 30,
                endMinutes = 9 * 60,
                isHighPriority = false
            )
        )
        dao.insertEvent(
            EventEntity(
                title = "ظهر عادی",
                dateKey = dateKey,
                startMinutes = 13 * 60,
                endMinutes = 14 * 60,
                isHighPriority = false
            )
        )

        val rows = dao.getEventsForDateSortedByStart(dateKey)
        assertEquals(listOf("صبح عادی", "ظهر عادی", "عصر فوری"), rows.map { it.title })
        assertTrue(rows.last().isHighPriority)
    }

    @Test
    fun repository_triggersOnDataChangedImmediatelyOnCrud() = runBlocking {
        val repository = CalendarRepository(
            db = db,
            onDataChanged = { syncCount++ }
        )

        val insertedId = repository.addEvent(
            EventEntity(
                title = "جلسه تست",
                dateKey = JalaliDate(1405, 10, 6).toKey(),
                startMinutes = 10 * 60,
                endMinutes = 11 * 60,
                note = "  یادداشت اولیه  "
            )
        )
        assertEquals(1, syncCount)

        val loaded = repository.getEventById(insertedId)!!
        assertEquals("یادداشت اولیه", loaded.note)
        assertTrue(loaded.hasNote())

        repository.updateEvent(loaded.copy(title = "جلسه ویرایش‌شده", note = "   "))
        assertEquals(2, syncCount)

        val afterUpdate = repository.getEventById(insertedId)!!
        assertNull(afterUpdate.note)
        assertFalse(afterUpdate.hasNote())

        repository.deleteEvent(afterUpdate)
        assertEquals(3, syncCount)
        assertNull(repository.getEventById(insertedId))
    }

    @Test
    fun migration_1_2_preservesExistingV1DataAndAddsNullableNoteColumn() {
        val dbName = "migration_test_${System.nanoTime()}.db"
        val dbFile = context.getDatabasePath(dbName)
        try {
            val helperConfig = SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(1) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS `events` (
                                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                `title` TEXT NOT NULL,
                                `dateKey` INTEGER NOT NULL,
                                `startMinutes` INTEGER NOT NULL,
                                `endMinutes` INTEGER NOT NULL,
                                `location` TEXT NOT NULL,
                                `categoryId` TEXT NOT NULL,
                                `isHighPriority` INTEGER NOT NULL,
                                `repeatRule` TEXT NOT NULL,
                                `createdAt` INTEGER NOT NULL
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            """
                            INSERT INTO `events`
                            (id, title, dateKey, startMinutes, endMinutes, location, categoryId, isHighPriority, repeatRule, createdAt)
                            VALUES (42, 'جلسه قدیمی نسخه یک', 14051003, 600, 660, 'اتاق جلسات', 'work', 1, 'NONE', 123456789)
                            """.trimIndent()
                        )
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
                })
                .build()

            val helper = FrameworkSQLiteOpenHelperFactory().create(helperConfig)
            val sqliteDb = helper.writableDatabase

            // Run the real Room Migration(1, 2)
            CalendarDatabase.MIGRATION_1_2.migrate(sqliteDb)

            sqliteDb.query("SELECT id, title, dateKey, startMinutes, endMinutes, location, categoryId, isHighPriority, note FROM events WHERE id = 42")
                .use { cursor ->
                    assertTrue(cursor.moveToFirst())
                    assertEquals(42L, cursor.getLong(0))
                    assertEquals("جلسه قدیمی نسخه یک", cursor.getString(1))
                    assertEquals(14051003, cursor.getInt(2))
                    assertEquals(600, cursor.getInt(3))
                    assertEquals(660, cursor.getInt(4))
                    assertEquals("اتاق جلسات", cursor.getString(5))
                    assertEquals("work", cursor.getString(6))
                    assertEquals(1, cursor.getInt(7))
                    assertTrue(cursor.isNull(8))
                }

            // Confirm writing both non-null note and null note works after migration
            sqliteDb.execSQL(
                """
                INSERT INTO `events`
                (title, dateKey, startMinutes, endMinutes, location, categoryId, isHighPriority, repeatRule, createdAt, note)
                VALUES ('جلسه جدید', 14051004, 720, 780, '', 'personal', 0, 'NONE', 123456790, 'توضیحات جدید')
                """.trimIndent()
            )
            sqliteDb.query("SELECT note FROM events WHERE title = 'جلسه جدید'").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("توضیحات جدید", cursor.getString(0))
            }
            helper.close()
        } finally {
            dbFile.delete()
        }
    }

    @Test
    fun backupJson_handlesEventsWithNoteAndLegacyV1WithoutNote() = runBlocking {
        val repository = CalendarRepository(db = db, onDataChanged = { syncCount++ })
        val legacyJson = """
            {
              "version": 1,
              "events": [
                {
                  "title": "رویداد قدیمی بدون یادداشت",
                  "dateKey": 14051003,
                  "startMinutes": 540,
                  "endMinutes": 600,
                  "location": "دفتر",
                  "categoryId": "work",
                  "isHighPriority": false,
                  "repeatRule": "NONE"
                },
                {
                  "title": "رویداد با یادداشت",
                  "dateKey": 14051003,
                  "startMinutes": 720,
                  "endMinutes": 780,
                  "location": "",
                  "categoryId": "study",
                  "isHighPriority": true,
                  "repeatRule": "NONE",
                  "note": "  مرور فصل اول  "
                },
                {
                  "title": "رویداد با نال",
                  "dateKey": 14051003,
                  "startMinutes": 900,
                  "endMinutes": 960,
                  "note": null
                }
              ]
            }
        """.trimIndent()

        val imported = repository.importBackupJson(legacyJson)
        assertEquals(3, imported)
        assertEquals(1, syncCount)

        val rows = repository.getEventsForDateSortedByStart(14051003)
        assertNull(rows[0].note)
        assertEquals("مرور فصل اول", rows[1].note)
        assertNull(rows[2].note)

        val exportedJson = repository.exportBackupJson()
        assertTrue(exportedJson.contains("مرور فصل اول"))
    }

    @Test
    fun exportHelper_includesOptionalNoteAndEscapesCsv() {
        val date = JalaliDate(1405, 10, 5)
        val categories = mapOf(
            "work" to CategoryEntity("work", "کاری", "#2563EB", 0)
        )
        val occWithNote = EventOccurrence(
            event = EventEntity(
                id = 1,
                title = "جلسه بودجه",
                dateKey = date.toKey(),
                startMinutes = 600,
                endMinutes = 660,
                categoryId = "work",
                repeatRule = RepeatRule.NONE.name,
                note = "فایل اکسل، بررسی نهایی"
            ),
            date = date
        )
        val occWithoutNote = EventOccurrence(
            event = EventEntity(
                id = 2,
                title = "استراحت",
                dateKey = date.toKey(),
                startMinutes = 700,
                endMinutes = 730,
                categoryId = "work",
                note = "   "
            ),
            date = date
        )

        val plain = ExportHelper.buildPlainTextTable("امروز", listOf(occWithNote, occWithoutNote), categories)
        assertTrue(plain.contains("یادداشت: فایل اکسل، بررسی نهایی"))

        val csv = ExportHelper.buildCsvContent(listOf(occWithNote, occWithoutNote), categories)
        assertTrue(csv.contains(",یادداشت\n"))
        assertTrue(csv.contains("فایل اکسل، بررسی نهایی"))
    }
}
