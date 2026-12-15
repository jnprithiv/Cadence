package com.cadence.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.cadence.app.data.*
import com.cadence.app.notifications.NotificationScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate

data class CadenceUiState(
    val items: List<CalendarItemEntity> = emptyList(),
    val tags: List<TagEntity> = emptyList(),
    val logs: Map<Pair<Long, Long>, OccurrenceLogEntity> = emptyMap(),
    val classSlots: List<ClassSlotEntity> = emptyList(),
    val holidays: Map<Long, HolidayOverrideEntity> = emptyMap(),
    val settings: AppSettingsEntity = AppSettingsEntity(),
    val selectedDate: LocalDate = LocalDate.now(),
    val isDailyView: Boolean = false,
    val searchQuery: String = "",
    val searchTagId: Long? = null,
    val searchPriority: Int? = null
)

class CadenceViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = CadenceDatabase.getInstance(application).dao()

    private val selectedDate = MutableStateFlow(LocalDate.now())
    private val isDailyView = MutableStateFlow(false)
    private val searchQuery = MutableStateFlow("")
    private val searchTagId = MutableStateFlow<Long?>(null)
    private val searchPriority = MutableStateFlow<Int?>(null)

    private val dataFlow = combine(
        dao.observeAllItems(),
        dao.observeTags(),
        dao.observeOccurrenceLogs(),
        ::Triple
    )

    private val scheduleFlow = combine(
        dao.observeClassSlots(),
        dao.observeHolidayOverrides(),
        dao.observeSettings(),
        ::Triple
    )

    private val metaFlow = combine(
        selectedDate,
        isDailyView,
        searchQuery,
        searchTagId,
        searchPriority
    ) { date, daily, q, tagId, prio ->
        UiMeta(date, daily, q, tagId, prio)
    }

    val uiState: StateFlow<CadenceUiState> = combine(dataFlow, scheduleFlow, metaFlow) { d, s, m ->
        CadenceUiState(
            items = d.first,
            tags = d.second,
            logs = d.third.associateBy { it.itemId to it.occurrenceEpochDay },
            classSlots = s.first,
            holidays = s.second.associateBy { it.epochDay },
            settings = s.third ?: AppSettingsEntity(),
            selectedDate = m.date,
            isDailyView = m.daily,
            searchQuery = m.q,
            searchTagId = m.tagId,
            searchPriority = m.prio
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CadenceUiState())

    init {
        viewModelScope.launch(Dispatchers.IO) {
            if (dao.getSettingsOnce() == null) {
                dao.upsertSettings(AppSettingsEntity())
            }
            NotificationScheduler.rescheduleAll(getApplication())
        }
    }

    private fun refreshAlarms() {
        viewModelScope.launch(Dispatchers.IO) {
            NotificationScheduler.rescheduleAll(getApplication())
        }
    }

    fun selectDateAndOpenDay(date: LocalDate) {
        selectedDate.value = date
        isDailyView.value = true
    }

    fun selectDate(date: LocalDate) {
        selectedDate.value = date
    }

    fun toggleCalendarMode() {
        isDailyView.value = !isDailyView.value
    }

    fun setSearchQuery(q: String) { searchQuery.value = q }
    fun setSearchTagFilter(id: Long?) { searchTagId.value = if (searchTagId.value == id) null else id }
    fun setSearchPriorityFilter(p: Int?) { searchPriority.value = if (searchPriority.value == p) null else p }

    fun saveItem(item: CalendarItemEntity) = viewModelScope.launch(Dispatchers.IO) {
        dao.upsertItem(item)
        refreshAlarms()
    }

    fun deleteItem(item: CalendarItemEntity) = viewModelScope.launch(Dispatchers.IO) {
        dao.deleteItem(item)
        refreshAlarms()
    }

    fun toggleCompletion(item: CalendarItemEntity, occurrenceDate: LocalDate, newDone: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            if (item.recurrence == RecurrenceRule.NONE) {
                dao.setItemCompleted(item.id, newDone)
            }
            dao.upsertOccurrenceLog(
                OccurrenceLogEntity(
                    itemId = item.id,
                    occurrenceEpochDay = occurrenceDate.toEpochDay(),
                    isCompleted = newDone,
                    isSeenToday = newDone
                )
            )
            if (newDone) {
                NotificationScheduler.cancelRepeatAndNotification(
                    getApplication(), item.id, occurrenceDate.toEpochDay()
                )
            }
            refreshAlarms()
        }
    }

    fun saveTag(name: String, colorHex: Long) = viewModelScope.launch(Dispatchers.IO) {
        val clean = name.trim()
        if (clean.isNotEmpty()) {
            dao.upsertTag(TagEntity(name = clean, colorHex = colorHex))
        }
    }

    fun toggleTagVisibility(tag: TagEntity) = viewModelScope.launch(Dispatchers.IO) {
        dao.setTagVisibility(tag.id, !tag.isVisible)
    }

    fun deleteTag(tag: TagEntity) = viewModelScope.launch(Dispatchers.IO) {
        dao.deleteTag(tag)
    }

    fun updateSettings(transform: (AppSettingsEntity) -> AppSettingsEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            val current = dao.getSettingsOnce() ?: AppSettingsEntity()
            dao.upsertSettings(transform(current))
            refreshAlarms()
        }
    }

    fun toggleDateHoliday(date: LocalDate) = viewModelScope.launch(Dispatchers.IO) {
        val settings = dao.getSettingsOnce() ?: AppSettingsEntity()
        val overrides = dao.getAllHolidaysOnce().associateBy { it.epochDay }
        val currentlyHoliday = RecurrenceEngine.isHoliday(date, settings, overrides)
        dao.upsertHolidayOverride(
            HolidayOverrideEntity(
                epochDay = date.toEpochDay(),
                isHoliday = !currentlyHoliday,
                label = if (!currentlyHoliday) "Holiday" else "Working Day"
            )
        )
        refreshAlarms()
    }

    fun deleteHolidayOverride(override: HolidayOverrideEntity) = viewModelScope.launch(Dispatchers.IO) {
        dao.deleteHolidayOverride(override)
        refreshAlarms()
    }

    fun saveClassSlot(slot: ClassSlotEntity) = viewModelScope.launch(Dispatchers.IO) {
        dao.upsertClassSlot(slot)
        refreshAlarms()
    }

    fun deleteClassSlot(slot: ClassSlotEntity) = viewModelScope.launch(Dispatchers.IO) {
        dao.deleteClassSlot(slot)
        refreshAlarms()
    }

    fun importTimetableJson(raw: String, onResult: (String) -> Unit) = viewModelScope.launch(Dispatchers.IO) {
        val parsed = TimetableJsonCodec.importTimetable(raw)
        parsed.onSuccess { slots ->
            dao.replaceAllClassSlots(slots)
            refreshAlarms()
            onResult("Imported ${slots.size} class slots.")
        }.onFailure { err ->
            onResult("Import error: ${err.message}")
        }
    }

    private data class UiMeta(
        val date: LocalDate,
        val daily: Boolean,
        val q: String,
        val tagId: Long?,
        val prio: Int?
    )
}