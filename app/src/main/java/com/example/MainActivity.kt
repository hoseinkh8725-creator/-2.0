package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.example.ui.components.GlassBottomNavigation
import com.example.ui.components.GradientAddFab
import com.example.ui.screens.AddEventBottomSheet
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.CategoriesManagerScreen
import com.example.ui.screens.EventDetailsScreen
import com.example.ui.screens.ExportBottomSheet
import com.example.ui.screens.FreeSlotsScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TemplatesManagerSheet
import com.example.ui.screens.WidgetPreviewScreen
import com.example.ui.theme.SmartCalendarTheme
import com.example.ui.viewmodel.AppTab
import com.example.ui.viewmodel.CalendarViewModel
import com.example.widget.SmartCalendarWidget
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val viewModel: CalendarViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleWidgetIntent(intent)

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val snackbarHostState = remember { SnackbarHostState() }
            val scope = rememberCoroutineScope()
            val context = LocalContext.current
            val lifecycleOwner = LocalLifecycleOwner.current

            // Lifecycle-aware 1-minute clock ticker (stops in background, zero leaks)
            LaunchedEffect(lifecycleOwner) {
                lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                    viewModel.refreshCurrentTime()
                    while (true) {
                        delay(60_000L)
                        viewModel.refreshCurrentTime()
                    }
                }
            }

            // Show Undo Snackbar for 5 seconds after edit/delete/export events
            LaunchedEffect(Unit) {
                viewModel.snackbarEvents.collect { payload ->
                    snackbarHostState.currentSnackbarData?.dismiss()
                    val job = scope.launch {
                        delay(5000L)
                        snackbarHostState.currentSnackbarData?.dismiss()
                    }
                    val result = snackbarHostState.showSnackbar(
                        message = payload.message,
                        actionLabel = payload.undoLabel,
                        duration = SnackbarDuration.Indefinite
                    )
                    job.cancel()
                    if (result == SnackbarResult.ActionPerformed) {
                        payload.action()
                    }
                }
            }

            SmartCalendarTheme(themeMode = state.themeMode) {
                if (!state.onboardingReady) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background
                    ) {}
                } else if (state.showOnboarding) {
                    OnboardingScreen(
                        onFinish = viewModel::completeOnboarding
                    )
                } else if (state.showCategoriesManager) {
                    CategoriesManagerScreen(
                        state = state,
                        onBack = viewModel::closeCategoriesManager,
                        onAddCategory = viewModel::addCategory,
                        onDeleteCategory = viewModel::deleteCategory
                    )
                } else if (state.showWidgetPreview) {
                    WidgetPreviewScreen(
                        state = state,
                        onBack = viewModel::closeWidgetPreview,
                        onToggleShowHighPriority = viewModel::setWidgetShowHighPriority,
                        onOpenAddEvent = {
                            viewModel.closeWidgetPreview()
                            viewModel.openAddEventSheet()
                        },
                        onShowMessage = viewModel::showMessage
                    )
                } else if (state.selectedEventForDetails != null) {
                    val detailsEvent = state.selectedEventForDetails!!
                    EventDetailsScreen(
                        event = detailsEvent,
                        category = state.categoriesById[detailsEvent.categoryId],
                        onBack = viewModel::closeEventDetails,
                        onEdit = { viewModel.openEditEventSheet(detailsEvent) },
                        onDelete = { viewModel.deleteEvent(detailsEvent) }
                    )
                } else {
                    Scaffold(
                        modifier = Modifier.fillMaxSize(),
                        containerColor = MaterialTheme.colorScheme.background,
                        bottomBar = {
                            GlassBottomNavigation(
                                currentTab = state.currentTab,
                                onSelectTab = viewModel::selectTab
                            )
                        },
                        snackbarHost = {
                            SnackbarHost(hostState = snackbarHostState) { data ->
                                Snackbar(
                                    snackbarData = data,
                                    containerColor = MaterialTheme.colorScheme.onSurface,
                                    contentColor = MaterialTheme.colorScheme.surface,
                                    actionColor = MaterialTheme.colorScheme.primaryContainer
                                )
                            }
                        }
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            when (state.currentTab) {
                                AppTab.HOME -> HomeDashboardScreen(
                                    state = state,
                                    onSelectDate = viewModel::selectHomeDate,
                                    onToggleTheme = viewModel::toggleThemeQuick,
                                    onToggleSearch = viewModel::toggleHomeSearch,
                                    onSearchQueryChange = viewModel::updateHomeSearchQuery,
                                    onOpenAddForGap = { date, start, end ->
                                        viewModel.openAddEventSheet(date, start, end)
                                    },
                                    onOpenEventDetails = viewModel::openEventDetails,
                                    onEditEvent = viewModel::openEditEventSheet,
                                    onDuplicateEvent = viewModel::duplicateEvent,
                                    onDeleteEvent = viewModel::deleteEvent
                                )

                                AppTab.CALENDAR -> CalendarScreen(
                                    state = state,
                                    onOpenExport = viewModel::openExportSheet,
                                    onToggleMultiSelect = viewModel::toggleCalendarMultiSelect,
                                    onToggleEventSelection = viewModel::toggleCalendarEventSelection,
                                    onDeleteSelected = viewModel::deleteSelectedCalendarEvents,
                                    onSetViewMode = viewModel::setCalendarViewMode,
                                    onSelectFilterKey = viewModel::setCalendarFilterKey,
                                    onSelectDate = viewModel::selectCalendarDate,
                                    onShiftMonth = viewModel::shiftCalendarMonth,
                                    onOpenEventDetails = viewModel::openEventDetails,
                                    onEditEvent = viewModel::openEditEventSheet,
                                    onDuplicateEvent = viewModel::duplicateEvent,
                                    onDeleteEvent = viewModel::deleteEvent
                                )

                                AppTab.FREE_SLOTS -> FreeSlotsScreen(
                                    state = state,
                                    rangeDates = viewModel.getFreeSlotsRangeDates(state),
                                    onSelectRange = viewModel::setFreeSlotsRange,
                                    onSelectCustomDates = viewModel::setFreeSlotsCustomDates,
                                    onSelectMinDuration = viewModel::setFreeSlotsMinDuration,
                                    onUpdateActiveHours = viewModel::setActiveHours,
                                    onReserveSlot = { slot ->
                                        viewModel.openAddEventSheet(slot.date, slot.startMinutes, slot.endMinutes)
                                    }
                                )

                                AppTab.SETTINGS -> SettingsScreen(
                                    state = state,
                                    onOpenExport = viewModel::openExportSheet,
                                    onOpenWidgetPreview = viewModel::openWidgetPreview,
                                    onOpenTemplatesSheet = viewModel::openTemplatesSheet,
                                    onOpenCategoriesManager = viewModel::openCategoriesManager,
                                    onOpenOnboarding = viewModel::reopenOnboarding,
                                    onSelectThemeMode = viewModel::setThemeMode,
                                    onExportBackup = { uri -> viewModel.exportBackupToUri(context, uri) },
                                    onImportBackup = { uri -> viewModel.importBackupFromUri(context, uri) }
                                )
                            }

                            // Floating gradient capsule FAB pinned bottom-end (bottom-left in RTL)
                            GradientAddFab(
                                onClick = { viewModel.openAddEventSheet() },
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(end = 16.dp, bottom = 16.dp)
                            )
                        }
                    }
                }

                // Modal Sheets
                if (state.showAddEventSheet) {
                    AddEventBottomSheet(
                        draft = state.addEventDraft,
                        templates = state.templates,
                        categories = state.categories,
                        conflictResult = state.conflictResult,
                        onDismiss = viewModel::closeAddEventSheet,
                        onApplyTemplate = viewModel::applyTemplateToDraft,
                        onUpdateDraft = viewModel::updateDraft,
                        onApplySuggestedSlot = viewModel::applySuggestedSlot,
                        onSave = viewModel::saveDraftEvent
                    )
                }

                if (state.showExportSheet) {
                    ExportBottomSheet(
                        state = state,
                        rangePair = viewModel.getExportRangeDates(state),
                        onDismiss = viewModel::closeExportSheet,
                        onSelectRange = viewModel::setExportRange,
                        onSelectCustomDates = viewModel::setExportCustomDates,
                        onExportCsv = { uri, occs -> viewModel.writeCsvToUri(context, uri, occs) },
                        onExportPdf = { uri, label, occs -> viewModel.writePdfToUri(context, uri, label, occs) },
                        onShowMessage = viewModel::showMessage
                    )
                }

                if (state.showTemplatesSheet) {
                    TemplatesManagerSheet(
                        templates = state.templates,
                        onDismiss = viewModel::closeTemplatesSheet,
                        onSaveTemplate = viewModel::saveTemplate,
                        onDeleteTemplate = viewModel::deleteTemplate
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleWidgetIntent(intent)
    }

    private fun handleWidgetIntent(intent: Intent?) {
        if (intent == null) return
        val openEventId = intent.getLongExtra(SmartCalendarWidget.EXTRA_OPEN_EVENT_ID, -1L)
        if (openEventId > 0L) {
            intent.removeExtra(SmartCalendarWidget.EXTRA_OPEN_EVENT_ID)
            viewModel.openEventDetailsById(openEventId)
            return
        }
        if (intent.getBooleanExtra(SmartCalendarWidget.EXTRA_OPEN_ADD_EVENT, false)) {
            intent.removeExtra(SmartCalendarWidget.EXTRA_OPEN_ADD_EVENT)
            viewModel.selectTab(AppTab.HOME)
            viewModel.openAddEventSheet()
        }
    }
}
