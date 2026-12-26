package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppPreferences
import com.example.data.local.CalendarDatabase
import com.example.data.local.CalendarRepository
import com.example.data.local.CategoryEntity
import com.example.data.local.ConflictResult
import com.example.data.local.EventEntity
import com.example.data.local.EventOccurrence
import com.example.data.local.FreeSlot
import com.example.data.local.RepeatRule
import com.example.data.local.SettingKeys
import com.example.data.local.TemplateEntity
import com.example.ui.theme.ThemeMode
import com.example.util.CategoryDefaults
import com.example.util.CategoryDeleteMode
import com.example.util.ExportHelper
import com.example.util.JalaliCalendar
import com.example.util.JalaliDate
import com.example.util.toPersianDigits
import com.example.widget.SmartCalendarWidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AppTab(val labelFa: String) {
    HOME("خانه"),
    CALENDAR("تقویم"),
    FREE_SLOTS("زمان آزاد"),
    SETTINGS("تنظیمات")
}

enum class CalendarViewMode(val labelFa: String) {
    DAY("روز"),
    WEEK("هفته"),
    MONTH("ماه")
}

object CalendarFilterKeys {
    const val ALL = "all"
    const val HIGH_PRIORITY = "high_priority"
}

enum class DateRangePreset(val labelFa: String) {
    TODAY("امروز"),
    TOMORROW("فردا"),
    THIS_WEEK("این هفته"),
    CUSTOM("بازه دلخواه")
}

enum class ExportRangePreset(val labelFa: String) {
    TODAY("امروز"),
    THIS_WEEK("هفته جاری"),
    THIS_MONTH("ماه جاری"),
    CUSTOM("بازه دلخواه")
}

data class AddEventDraft(
    val editingEventId: Long? = null,
    val title: String = "",
    val date: JalaliDate = JalaliDate.today(),
    val startMinutes: Int = 10 * 60,
    val endMinutes: Int = 11 * 60,
    val location: String = "",
    val categoryId: String = "work",
    val isHighPriority: Boolean = false,
    val repeatRule: RepeatRule = RepeatRule.NONE,
    val note: String = ""
)

data class UndoPayload(
    val message: String,
    val undoLabel: String = "بازگردانی",
    val action: suspend () -> Unit
)

data class CalendarUiState(
    val today: JalaliDate = JalaliDate.today(),
    val nowMinutes: Int = JalaliCalendar.currentTimeMinutes(),
    val onboardingReady: Boolean = false,
    val showOnboarding: Boolean = false,
    val currentTab: AppTab = AppTab.HOME,
    val showWidgetPreview: Boolean = false,
    val showCategoriesManager: Boolean = false,
    val showTemplatesSheet: Boolean = false,
    val showExportSheet: Boolean = false,
    val showAddEventSheet: Boolean = false,
    val addEventDraft: AddEventDraft = AddEventDraft(),
    val selectedEventForDetails: EventEntity? = null,
    val conflictResult: ConflictResult? = null,
    val allEvents: List<EventEntity> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val categoriesById: Map<String, CategoryEntity> = emptyMap(),
    val templates: List<TemplateEntity> = emptyList(),
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val activeStartMinutes: Int = 8 * 60,
    val activeEndMinutes: Int = 22 * 60,
    val lastBackupDate: String = "—",
    val widgetShowHighPriority: Boolean = true,
    // Home state
    val homeSelectedDate: JalaliDate = JalaliDate.today(),
    val homeSearchVisible: Boolean = false,
    val homeSearchQuery: String = "",
    // Calendar state
    val calendarViewMode: CalendarViewMode = CalendarViewMode.MONTH,
    val calendarSelectedDate: JalaliDate = JalaliDate.today(),
    val calendarDisplayedYear: Int = JalaliDate.today().year,
    val calendarDisplayedMonth: Int = JalaliDate.today().month,
    val calendarFilterKey: String = CalendarFilterKeys.ALL,
    val calendarMultiSelect: Boolean = false,
    val calendarSelectedIds: Set<Long> = emptySet(),
    // Free Slots state
    val freeSlotsRange: DateRangePreset = DateRangePreset.TODAY,
    val freeSlotsCustomStart: JalaliDate = JalaliDate.today(),
    val freeSlotsCustomEnd: JalaliDate = JalaliDate.today().plusDays(6),
    val freeSlotsMinDuration: Int = 60,
    // Export state
    val exportRange: ExportRangePreset = ExportRangePreset.THIS_WEEK,
    val exportCustomStart: JalaliDate = JalaliDate.today(),
    val exportCustomEnd: JalaliDate = JalaliDate.today().plusDays(6)
)

private data class LocalNavState(
    val currentTab: AppTab = AppTab.HOME,
    val showWidgetPreview: Boolean = false,
    val showCategoriesManager: Boolean = false,
    val showOnboardingOverlay: Boolean = false,
    val showTemplatesSheet: Boolean = false,
    val showExportSheet: Boolean = false,
    val showAddEventSheet: Boolean = false,
    val addEventDraft: AddEventDraft = AddEventDraft(),
    val selectedEventForDetailsId: Long? = null,
    val fallbackEventForDetails: EventEntity? = null,
    val homeSelectedDate: JalaliDate = JalaliDate.today(),
    val homeSearchVisible: Boolean = false,
    val homeSearchQuery: String = ""
)

private data class CalendarScreenState(
    val viewMode: CalendarViewMode = CalendarViewMode.MONTH,
    val selectedDate: JalaliDate = JalaliDate.today(),
    val displayedYear: Int = JalaliDate.today().year,
    val displayedMonth: Int = JalaliDate.today().month,
    val filterKey: String = CalendarFilterKeys.ALL,
    val multiSelect: Boolean = false,
    val selectedIds: Set<Long> = emptySet()
)

private data class AnalysisAndExportState(
    val freeSlotsRange: DateRangePreset = DateRangePreset.TODAY,
    val freeSlotsCustomStart: JalaliDate = JalaliDate.today(),
    val freeSlotsCustomEnd: JalaliDate = JalaliDate.today().plusDays(6),
    val freeSlotsMinDuration: Int = 60,
    val exportRange: ExportRangePreset = ExportRangePreset.THIS_WEEK,
    val exportCustomStart: JalaliDate = JalaliDate.today(),
    val exportCustomEnd: JalaliDate = JalaliDate.today().plusDays(6)
)

class CalendarViewModel(application: Application) : AndroidViewModel(application) {
    private val db = CalendarDatabase.getInstance(application)
    private val repository = CalendarRepository(
        db = db,
        onDataChanged = { SmartCalendarWidgetUpdater.updateAll(application) }
    )
    private val appPreferences = AppPreferences(application)

    private val localNav = MutableStateFlow(LocalNavState())
    private val calendarState = MutableStateFlow(CalendarScreenState())
    private val analysisState = MutableStateFlow(AnalysisAndExportState())
    private val clockState = MutableStateFlow(JalaliDate.today() to JalaliCalendar.currentTimeMinutes())
    private val onboardingSeenState = MutableStateFlow<Boolean?>(null)

    private val _snackbarEvents = MutableSharedFlow<UndoPayload>(extraBufferCapacity = 8)
    val snackbarEvents: SharedFlow<UndoPayload> = _snackbarEvents.asSharedFlow()

    init {
        viewModelScope.launch(Dispatchers.IO) {
            repository.ensureDefaultsPresent()
        }
        viewModelScope.launch {
            appPreferences.onboardingSeen.collect { seen ->
                onboardingSeenState.value = seen
            }
        }
    }

    private val dbCombined = combine(
        repository.events,
        repository.categories,
        repository.templates,
        repository.settings
    ) { events, categories, templates, settings ->
        DbSnapshot(events, categories, templates, settings.associate { it.key to it.value })
    }

    private val metaCombined = combine(
        clockState,
        onboardingSeenState
    ) { clock, seen ->
        clock to seen
    }

    val uiState: StateFlow<CalendarUiState> = combine(
        dbCombined,
        localNav,
        calendarState,
        analysisState,
        metaCombined
    ) { dbSnap, nav, cal, analysis, meta ->
        val (clockPair, onboardingSeen) = meta
        val today = clockPair.first
        val nowMinutes = clockPair.second
        val themeStr = dbSnap.settings[SettingKeys.THEME_MODE] ?: ThemeMode.SYSTEM.name
        val themeMode = ThemeMode.entries.firstOrNull { it.name == themeStr } ?: ThemeMode.SYSTEM
        val activeStart = dbSnap.settings[SettingKeys.ACTIVE_START_MINUTES]?.toIntOrNull() ?: (8 * 60)
        val activeEnd = dbSnap.settings[SettingKeys.ACTIVE_END_MINUTES]?.toIntOrNull() ?: (22 * 60)
        val lastBackup = dbSnap.settings[SettingKeys.LAST_BACKUP_DATE] ?: "—"
        val widgetHp = dbSnap.settings[SettingKeys.WIDGET_SHOW_HIGH_PRIORITY]?.toBooleanStrictOrNull() ?: true

        val onboardingReady = onboardingSeen != null
        val shouldShowOnboarding = (onboardingSeen == false) || nav.showOnboardingOverlay

        val conflict = if (nav.showAddEventSheet) {
            CalendarRepository.detectConflictAndSuggest(
                allEvents = dbSnap.events,
                date = nav.addEventDraft.date,
                startMinutes = nav.addEventDraft.startMinutes,
                endMinutes = nav.addEventDraft.endMinutes,
                editingEventId = nav.addEventDraft.editingEventId,
                activeStartMinutes = activeStart,
                activeEndMinutes = activeEnd
            )
        } else null

        val resolvedDetailsEvent = nav.selectedEventForDetailsId?.let { targetId ->
            dbSnap.events.firstOrNull { it.id == targetId }
                ?: nav.fallbackEventForDetails?.takeIf { it.id == targetId }
        }

        CalendarUiState(
            today = today,
            nowMinutes = nowMinutes,
            onboardingReady = onboardingReady,
            showOnboarding = shouldShowOnboarding,
            currentTab = nav.currentTab,
            showWidgetPreview = nav.showWidgetPreview,
            showCategoriesManager = nav.showCategoriesManager,
            showTemplatesSheet = nav.showTemplatesSheet,
            showExportSheet = nav.showExportSheet,
            showAddEventSheet = nav.showAddEventSheet,
            addEventDraft = nav.addEventDraft,
            selectedEventForDetails = resolvedDetailsEvent,
            conflictResult = conflict,
            allEvents = dbSnap.events,
            categories = dbSnap.categories,
            categoriesById = dbSnap.categories.associateBy { it.id },
            templates = dbSnap.templates,
            themeMode = themeMode,
            activeStartMinutes = activeStart,
            activeEndMinutes = activeEnd,
            lastBackupDate = lastBackup,
            widgetShowHighPriority = widgetHp,
            homeSelectedDate = nav.homeSelectedDate,
            homeSearchVisible = nav.homeSearchVisible,
            homeSearchQuery = nav.homeSearchQuery,
            calendarViewMode = cal.viewMode,
            calendarSelectedDate = cal.selectedDate,
            calendarDisplayedYear = cal.displayedYear,
            calendarDisplayedMonth = cal.displayedMonth,
            calendarFilterKey = cal.filterKey,
            calendarMultiSelect = cal.multiSelect,
            calendarSelectedIds = cal.selectedIds,
            freeSlotsRange = analysis.freeSlotsRange,
            freeSlotsCustomStart = analysis.freeSlotsCustomStart,
            freeSlotsCustomEnd = analysis.freeSlotsCustomEnd,
            freeSlotsMinDuration = analysis.freeSlotsMinDuration,
            exportRange = analysis.exportRange,
            exportCustomStart = analysis.exportCustomStart,
            exportCustomEnd = analysis.exportCustomEnd
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = CalendarUiState()
    )

    // --- Clock ticker (lifecycle-aware caller) ---
    fun refreshCurrentTime() {
        clockState.value = JalaliDate.today() to JalaliCalendar.currentTimeMinutes()
    }

    // --- Onboarding ---
    fun completeOnboarding() {
        localNav.value = localNav.value.copy(showOnboardingOverlay = false)
        onboardingSeenState.value = true
        viewModelScope.launch {
            appPreferences.setOnboardingSeen(true)
        }
    }

    fun reopenOnboarding() {
        localNav.value = localNav.value.copy(showOnboardingOverlay = true)
    }

    // --- Navigation ---
    fun selectTab(tab: AppTab) {
        localNav.value = localNav.value.copy(
            currentTab = tab,
            showWidgetPreview = false,
            showCategoriesManager = false,
            selectedEventForDetailsId = null,
            fallbackEventForDetails = null
        )
    }

    fun openWidgetPreview() {
        localNav.value = localNav.value.copy(showWidgetPreview = true, showCategoriesManager = false)
    }

    fun closeWidgetPreview() {
        localNav.value = localNav.value.copy(showWidgetPreview = false)
    }

    fun openCategoriesManager() {
        localNav.value = localNav.value.copy(showCategoriesManager = true, showWidgetPreview = false)
    }

    fun closeCategoriesManager() {
        localNav.value = localNav.value.copy(showCategoriesManager = false)
    }

    // --- Dynamic Category Management ---
    fun addCategory(nameFa: String, onError: (String?) -> Unit) {
        viewModelScope.launch {
            val result = repository.addCategory(nameFa)
            result.onSuccess {
                onError(null)
                _snackbarEvents.emit(
                    UndoPayload(
                        message = "دسته‌بندی «${it.nameFa}» اضافه شد",
                        undoLabel = "بستن",
                        action = {}
                    )
                )
            }.onFailure { err ->
                onError(err.message ?: "خطا در افزودن دسته‌بندی")
            }
        }
    }

    fun deleteCategory(category: CategoryEntity, mode: CategoryDeleteMode) {
        viewModelScope.launch {
            val deleted = repository.deleteCategory(category.id, mode)
            if (deleted) {
                if (calendarState.value.filterKey == category.id ||
                    mode == CategoryDeleteMode.CLEAR_CATEGORY_AND_FILTER
                ) {
                    calendarState.value = calendarState.value.copy(filterKey = CalendarFilterKeys.ALL)
                }
                if (localNav.value.addEventDraft.categoryId == category.id) {
                    localNav.value = localNav.value.copy(
                        addEventDraft = localNav.value.addEventDraft.copy(
                            categoryId = CategoryDefaults.GENERAL_ID
                        )
                    )
                }
                _snackbarEvents.emit(
                    UndoPayload(
                        message = "دسته‌بندی «${category.nameFa}» حذف شد",
                        undoLabel = "بستن",
                        action = {}
                    )
                )
            }
        }
    }

    fun openTemplatesSheet() {
        localNav.value = localNav.value.copy(showTemplatesSheet = true)
    }

    fun closeTemplatesSheet() {
        localNav.value = localNav.value.copy(showTemplatesSheet = false)
    }

    fun openExportSheet() {
        localNav.value = localNav.value.copy(showExportSheet = true)
    }

    fun closeExportSheet() {
        localNav.value = localNav.value.copy(showExportSheet = false)
    }

    // --- Home ---
    fun selectHomeDate(date: JalaliDate) {
        localNav.value = localNav.value.copy(homeSelectedDate = date)
    }

    fun toggleHomeSearch() {
        val visible = !localNav.value.homeSearchVisible
        localNav.value = localNav.value.copy(
            homeSearchVisible = visible,
            homeSearchQuery = if (!visible) "" else localNav.value.homeSearchQuery
        )
    }

    fun updateHomeSearchQuery(query: String) {
        localNav.value = localNav.value.copy(homeSearchQuery = query)
    }

    // --- Add / Edit Event Sheet ---
    fun openAddEventSheet(
        date: JalaliDate? = null,
        startMinutes: Int? = null,
        endMinutes: Int? = null
    ) {
        val defaultDate = date ?: when (localNav.value.currentTab) {
            AppTab.CALENDAR -> calendarState.value.selectedDate
            else -> localNav.value.homeSelectedDate
        }
        val start = startMinutes ?: 10 * 60
        val end = endMinutes ?: (start + 60).coerceAtMost(23 * 60 + 45)
        localNav.value = localNav.value.copy(
            showAddEventSheet = true,
            addEventDraft = AddEventDraft(
                date = defaultDate,
                startMinutes = start,
                endMinutes = end
            )
        )
    }

    fun openEventDetails(event: EventEntity) {
        localNav.value = localNav.value.copy(
            selectedEventForDetailsId = event.id,
            fallbackEventForDetails = event,
            showWidgetPreview = false,
            showCategoriesManager = false
        )
    }

    fun openEventDetailsById(eventId: Long) {
        if (eventId <= 0L) return
        val existing = uiState.value.allEvents.firstOrNull { it.id == eventId }
        if (existing != null) {
            openEventDetails(existing)
            return
        }
        viewModelScope.launch {
            val loaded = withContext(Dispatchers.IO) { repository.getEventById(eventId) }
            if (loaded != null) {
                openEventDetails(loaded)
            }
        }
    }

    fun closeEventDetails() {
        localNav.value = localNav.value.copy(
            selectedEventForDetailsId = null,
            fallbackEventForDetails = null
        )
    }

    fun openEditEventSheet(event: EventEntity) {
        localNav.value = localNav.value.copy(
            showAddEventSheet = true,
            addEventDraft = AddEventDraft(
                editingEventId = event.id,
                title = event.title,
                date = JalaliDate.fromKey(event.dateKey),
                startMinutes = event.startMinutes,
                endMinutes = event.endMinutes,
                location = event.location,
                categoryId = event.categoryId,
                isHighPriority = event.isHighPriority,
                repeatRule = event.repeatRuleEnum(),
                note = event.note.orEmpty()
            )
        )
    }

    fun closeAddEventSheet() {
        localNav.value = localNav.value.copy(showAddEventSheet = false)
    }

    fun updateDraft(transform: (AddEventDraft) -> AddEventDraft) {
        localNav.value = localNav.value.copy(addEventDraft = transform(localNav.value.addEventDraft))
    }

    fun applyTemplateToDraft(template: TemplateEntity) {
        localNav.value = localNav.value.copy(
            addEventDraft = localNav.value.addEventDraft.copy(
                title = template.title,
                startMinutes = template.startMinutes,
                endMinutes = template.endMinutes,
                location = template.location,
                categoryId = template.categoryId,
                isHighPriority = template.isHighPriority
            )
        )
    }

    fun applySuggestedSlot(slot: FreeSlot) {
        localNav.value = localNav.value.copy(
            addEventDraft = localNav.value.addEventDraft.copy(
                date = slot.date,
                startMinutes = slot.startMinutes,
                endMinutes = slot.endMinutes
            )
        )
    }

    fun saveDraftEvent() {
        val draft = localNav.value.addEventDraft
        val title = draft.title.trim()
        if (title.isEmpty()) return
        val safeEnd = if (draft.endMinutes > draft.startMinutes) {
            draft.endMinutes
        } else {
            (draft.startMinutes + 30).coerceAtMost(23 * 60 + 59)
        }
        viewModelScope.launch {
            val normalizedNote = CalendarRepository.normalizeNote(draft.note)
            val editingId = draft.editingEventId
            if (editingId != null) {
                val previous = uiState.value.allEvents.firstOrNull { it.id == editingId }
                    ?: localNav.value.fallbackEventForDetails?.takeIf { it.id == editingId }
                val updated = EventEntity(
                    id = editingId,
                    title = title,
                    dateKey = draft.date.toKey(),
                    startMinutes = draft.startMinutes,
                    endMinutes = safeEnd,
                    location = draft.location.trim(),
                    categoryId = draft.categoryId,
                    isHighPriority = draft.isHighPriority,
                    repeatRule = draft.repeatRule.name,
                    createdAt = previous?.createdAt ?: System.currentTimeMillis(),
                    note = normalizedNote
                )
                repository.updateEvent(updated)
                if (localNav.value.selectedEventForDetailsId == editingId) {
                    localNav.value = localNav.value.copy(fallbackEventForDetails = updated)
                }
                if (previous != null) {
                    _snackbarEvents.emit(
                        UndoPayload(
                            message = "رویداد «$title» ویرایش شد",
                            undoLabel = "بازگردانی",
                            action = {
                                repository.updateEvent(previous)
                            }
                        )
                    )
                }
            } else {
                val created = EventEntity(
                    title = title,
                    dateKey = draft.date.toKey(),
                    startMinutes = draft.startMinutes,
                    endMinutes = safeEnd,
                    location = draft.location.trim(),
                    categoryId = draft.categoryId,
                    isHighPriority = draft.isHighPriority,
                    repeatRule = draft.repeatRule.name,
                    note = normalizedNote
                )
                repository.addEvent(created)
            }
            localNav.value = localNav.value.copy(
                showAddEventSheet = false,
                homeSelectedDate = draft.date
            )
            calendarState.value = calendarState.value.copy(
                selectedDate = draft.date,
                displayedYear = draft.date.year,
                displayedMonth = draft.date.month
            )
        }
    }

    fun duplicateEvent(event: EventEntity) {
        viewModelScope.launch {
            val copy = event.copy(
                id = 0L,
                title = "${event.title} (کپی)",
                createdAt = System.currentTimeMillis()
            )
            repository.addEvent(copy)
            _snackbarEvents.emit(
                UndoPayload(
                    message = "کپی از «${event.title}» ثبت شد",
                    undoLabel = "بستن",
                    action = {}
                )
            )
        }
    }

    fun deleteEvent(event: EventEntity) {
        viewModelScope.launch {
            repository.deleteEvent(event)
            if (localNav.value.selectedEventForDetailsId == event.id) {
                localNav.value = localNav.value.copy(
                    selectedEventForDetailsId = null,
                    fallbackEventForDetails = null
                )
            }
            _snackbarEvents.emit(
                UndoPayload(
                    message = "رویداد «${event.title}» حذف شد",
                    undoLabel = "بازگردانی",
                    action = {
                        repository.addEvent(event)
                    }
                )
            )
        }
    }

    fun deleteSelectedCalendarEvents() {
        val ids = calendarState.value.selectedIds.toList()
        if (ids.isEmpty()) return
        val backup = uiState.value.allEvents.filter { it.id in ids }
        viewModelScope.launch {
            repository.deleteEventsByIds(ids)
            calendarState.value = calendarState.value.copy(
                multiSelect = false,
                selectedIds = emptySet()
            )
            if (localNav.value.selectedEventForDetailsId in ids) {
                localNav.value = localNav.value.copy(
                    selectedEventForDetailsId = null,
                    fallbackEventForDetails = null
                )
            }
            _snackbarEvents.emit(
                UndoPayload(
                    message = "${backup.size.toPersianDigits()} رویداد حذف شد",
                    undoLabel = "بازگردانی",
                    action = {
                        repository.restoreEvents(backup)
                    }
                )
            )
        }
    }

    // --- Calendar controls ---
    fun setCalendarViewMode(mode: CalendarViewMode) {
        calendarState.value = calendarState.value.copy(viewMode = mode)
    }

    fun selectCalendarDate(date: JalaliDate) {
        calendarState.value = calendarState.value.copy(
            selectedDate = date,
            displayedYear = date.year,
            displayedMonth = date.month
        )
    }

    fun shiftCalendarMonth(delta: Int) {
        val current = JalaliDate(calendarState.value.displayedYear, calendarState.value.displayedMonth, 1)
        val target = current.plusMonths(delta)
        calendarState.value = calendarState.value.copy(
            displayedYear = target.year,
            displayedMonth = target.month
        )
    }

    fun setCalendarFilterKey(filterKey: String) {
        calendarState.value = calendarState.value.copy(filterKey = filterKey)
    }

    fun toggleCalendarMultiSelect() {
        val next = !calendarState.value.multiSelect
        calendarState.value = calendarState.value.copy(
            multiSelect = next,
            selectedIds = if (!next) emptySet() else calendarState.value.selectedIds
        )
    }

    fun toggleCalendarEventSelection(eventId: Long) {
        val current = calendarState.value.selectedIds
        val updated = if (eventId in current) current - eventId else current + eventId
        calendarState.value = calendarState.value.copy(selectedIds = updated)
    }

    // --- Free slots controls ---
    fun setFreeSlotsRange(range: DateRangePreset) {
        analysisState.value = analysisState.value.copy(freeSlotsRange = range)
    }

    fun setFreeSlotsCustomDates(start: JalaliDate, end: JalaliDate) {
        val s = if (start <= end) start else end
        val e = if (end >= start) end else start
        analysisState.value = analysisState.value.copy(
            freeSlotsCustomStart = s,
            freeSlotsCustomEnd = e
        )
    }

    fun setFreeSlotsMinDuration(minutes: Int) {
        analysisState.value = analysisState.value.copy(freeSlotsMinDuration = minutes)
    }

    fun setActiveHours(startMinutes: Int, endMinutes: Int) {
        if (endMinutes <= startMinutes + 60) return
        viewModelScope.launch {
            repository.setSetting(SettingKeys.ACTIVE_START_MINUTES, startMinutes.toString())
            repository.setSetting(SettingKeys.ACTIVE_END_MINUTES, endMinutes.toString())
        }
    }

    // --- Export controls ---
    fun setExportRange(range: ExportRangePreset) {
        analysisState.value = analysisState.value.copy(exportRange = range)
    }

    fun setExportCustomDates(start: JalaliDate, end: JalaliDate) {
        val s = if (start <= end) start else end
        val e = if (end >= start) end else start
        analysisState.value = analysisState.value.copy(
            exportCustomStart = s,
            exportCustomEnd = e
        )
    }

    fun getExportRangeDates(state: CalendarUiState): Pair<JalaliDate, JalaliDate> {
        val today = state.today
        return when (state.exportRange) {
            ExportRangePreset.TODAY -> today to today
            ExportRangePreset.THIS_WEEK -> {
                val start = today.startOfWeek()
                start to start.plusDays(6)
            }
            ExportRangePreset.THIS_MONTH -> {
                val start = JalaliDate(today.year, today.month, 1)
                val end = JalaliDate(today.year, today.month, JalaliCalendar.daysInMonth(today.year, today.month))
                start to end
            }
            ExportRangePreset.CUSTOM -> state.exportCustomStart to state.exportCustomEnd
        }
    }

    fun getFreeSlotsRangeDates(state: CalendarUiState): List<JalaliDate> {
        val today = state.today
        return when (state.freeSlotsRange) {
            DateRangePreset.TODAY -> listOf(today)
            DateRangePreset.TOMORROW -> listOf(today.plusDays(1))
            DateRangePreset.THIS_WEEK -> {
                val start = today.startOfWeek()
                (0..6).map { start.plusDays(it) }
            }
            DateRangePreset.CUSTOM -> {
                val list = mutableListOf<JalaliDate>()
                var c = state.freeSlotsCustomStart
                var guard = 0
                while (c <= state.freeSlotsCustomEnd && guard < 14) {
                    list.add(c)
                    c = c.plusDays(1)
                    guard++
                }
                if (list.isEmpty()) listOf(today) else list
            }
        }
    }

    fun writeCsvToUri(context: Context, uri: Uri, occurrences: List<EventOccurrence>) {
        val categories = uiState.value.categoriesById
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                try {
                    val content = ExportHelper.buildCsvContent(occurrences, categories)
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(content.toByteArray(Charsets.UTF_8))
                    }
                    true
                } catch (_: Exception) {
                    false
                }
            }
            _snackbarEvents.emit(
                UndoPayload(
                    message = if (ok) "فایل CSV با موفقیت ذخیره شد" else "ذخیره فایل CSV ناموفق بود",
                    undoLabel = "بستن",
                    action = {}
                )
            )
        }
    }

    fun writePdfToUri(
        context: Context,
        uri: Uri,
        rangeLabel: String,
        occurrences: List<EventOccurrence>
    ) {
        val categories = uiState.value.categoriesById
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                try {
                    val typeface = androidx.core.content.res.ResourcesCompat.getFont(
                        context,
                        com.example.R.font.vazirmatn
                    )
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        ExportHelper.writePdfReport(
                            outputStream = stream,
                            rangeLabel = rangeLabel,
                            occurrences = occurrences,
                            categoriesById = categories,
                            typeface = typeface
                        )
                    }
                    true
                } catch (_: Exception) {
                    false
                }
            }
            _snackbarEvents.emit(
                UndoPayload(
                    message = if (ok) "فایل PDF آماده چاپ ذخیره شد" else "ذخیره فایل PDF ناموفق بود",
                    undoLabel = "بستن",
                    action = {}
                )
            )
        }
    }

    // --- Settings & Templates ---
    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            repository.setSetting(SettingKeys.THEME_MODE, mode.name)
        }
    }

    fun toggleThemeQuick() {
        val next = when (uiState.value.themeMode) {
            ThemeMode.LIGHT -> ThemeMode.DARK
            ThemeMode.DARK -> ThemeMode.LIGHT
            ThemeMode.SYSTEM -> ThemeMode.DARK
        }
        setThemeMode(next)
    }

    fun setWidgetShowHighPriority(show: Boolean) {
        viewModelScope.launch {
            repository.setSetting(SettingKeys.WIDGET_SHOW_HIGH_PRIORITY, show.toString())
        }
    }

    fun saveTemplate(template: TemplateEntity) {
        viewModelScope.launch {
            if (template.id == 0L) repository.addTemplate(template)
            else repository.updateTemplate(template)
        }
    }

    fun deleteTemplate(template: TemplateEntity) {
        viewModelScope.launch {
            repository.deleteTemplate(template)
            _snackbarEvents.emit(
                UndoPayload(
                    message = "قالب «${template.chipLabel}» حذف شد",
                    undoLabel = "بازگردانی",
                    action = { repository.addTemplate(template.copy(id = 0L)) }
                )
            )
        }
    }

    fun exportBackupToUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                try {
                    val json = repository.exportBackupJson()
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(json.toByteArray(Charsets.UTF_8))
                    }
                    true
                } catch (_: Exception) {
                    false
                }
            }
            _snackbarEvents.emit(
                UndoPayload(
                    message = if (ok) "فایل پشتیبان JSON ذخیره شد" else "خطا در ذخیره فایل پشتیبان",
                    undoLabel = "بستن",
                    action = {}
                )
            )
        }
    }

    fun importBackupFromUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            val resultCount = withContext(Dispatchers.IO) {
                try {
                    val json = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)
                        ?.use { it.readText() } ?: return@withContext -1
                    repository.importBackupJson(json)
                } catch (_: Exception) {
                    -1
                }
            }
            _snackbarEvents.emit(
                UndoPayload(
                    message = if (resultCount >= 0) {
                        "${resultCount.toPersianDigits()} رویداد بازیابی شد"
                    } else {
                        "فایل پشتیبان معتبر نیست"
                    },
                    undoLabel = "بستن",
                    action = {}
                )
            )
        }
    }

    fun showMessage(message: String) {
        viewModelScope.launch {
            _snackbarEvents.emit(UndoPayload(message = message, undoLabel = "بستن", action = {}))
        }
    }

    private data class DbSnapshot(
        val events: List<EventEntity>,
        val categories: List<CategoryEntity>,
        val templates: List<TemplateEntity>,
        val settings: Map<String, String>
    )
}
