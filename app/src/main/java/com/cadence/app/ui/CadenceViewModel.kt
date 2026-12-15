package com.cadence.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cadence.app.data.CadenceDatabase
import com.cadence.app.data.CalendarItemEntity
import com.cadence.app.data.CategoryEntity
import com.cadence.app.data.ItemType
import com.cadence.app.data.OccurrenceCompletionEntity
import com.cadence.app.data.Priority
import com.cadence.app.data.RecurrenceType
import com.cadence.app.data.latestOccurrenceOnOrBefore
import com.cadence.app.data.occursOn
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

enum class BottomTab(val label: String) {
    CALENDAR("Calendar"),
    REMINDERS("Reminders"),
    MANAGE("Manage")
}

enum class CalendarViewMode {
    MONTH,
    DAY
}

data class ResolvedItem(
    val item: CalendarItemEntity,
    val category: CategoryEntity?,
    val occurrenceDate: LocalDate,
    val isCompleted: Boolean
)

data class CadenceUiState(
    val activeTab: BottomTab = BottomTab.CALENDAR,
    val calendarViewMode: CalendarViewMode = CalendarViewMode.MONTH,
    val selectedDate: LocalDate = LocalDate.now(),
    val visibleMonth: YearMonth = YearMonth.now(),
    val categories: List<CategoryEntity> = emptyList(),
    val allItems: List<CalendarItemEntity> = emptyList(),
    val completions: Map<Pair<Long, Long>, Boolean> = emptyMap(),
    val isSearchOpen: Boolean = false,
    val searchQuery: String = "",
    val searchCategoryId: Long? = null,
    val searchPriority: Priority? = null,
    val isEditorOpen: Boolean = false,
    val editingItem: CalendarItemEntity? = null
) {
    private val categoryMap: Map<Long, CategoryEntity>
        get() = categories.associateBy { it.id }

    private val visibleCategoryIds: Set<Long>
        get() = categories.filter { it.isVisible }.map { it.id }.toSet()

    fun isCompleted(itemId: Long, date: LocalDate): Boolean =
        completions[itemId to date.toEpochDay()] == true

    fun itemsForDate(date: LocalDate): List<ResolvedItem> {
        val visibleIds = visibleCategoryIds
        val catMap = categoryMap
        return allItems
            .asSequence()
            .filter { visibleIds.isEmpty() || it.categoryId in visibleIds }
            .filter { it.occursOn(date) }
            .sortedBy { it.startTimeMinutes }
            .map { entity ->
                ResolvedItem(
                    item = entity,
                    category = catMap[entity.categoryId],
                    occurrenceDate = date,
                    isCompleted = isCompleted(entity.id, date)
                )
            }
            .toList()
    }

    fun dotColorsForDate(date: LocalDate): List<Long> {
        val visibleIds = visibleCategoryIds
        val catMap = categoryMap
        return allItems
            .asSequence()
            .filter { visibleIds.isEmpty() || it.categoryId in visibleIds }
            .filter { it.occursOn(date) }
            .mapNotNull { catMap[it.categoryId]?.colorHex ?: 0xFF7C8CFFL }
            .distinct()
            .take(4)
            .toList()
    }

    fun overdueItems(today: LocalDate = LocalDate.now()): List<ResolvedItem> {
        val yesterday = today.minusDays(1)
        val catMap = categoryMap
        return allItems
            .asSequence()
            .filter { it.showCheckbox }
            .mapNotNull { item ->
                val lastDue = item.latestOccurrenceOnOrBefore(yesterday) ?: return@mapNotNull null
                if (isCompleted(item.id, lastDue)) return@mapNotNull null
                ResolvedItem(
                    item = item,
                    category = catMap[item.categoryId],
                    occurrenceDate = lastDue,
                    isCompleted = false
                )
            }
            .sortedWith(compareBy<ResolvedItem> { it.occurrenceDate }.thenBy { it.item.startTimeMinutes })
            .toList()
    }

    fun upcomingCheckableItems(today: LocalDate = LocalDate.now()): List<ResolvedItem> {
        val catMap = categoryMap
        val windowEnd = today.plusDays(30)
        val result = mutableListOf<ResolvedItem>()
        for (item in allItems) {
            if (!item.showCheckbox) continue
            var cursor = today
            while (!cursor.isAfter(windowEnd)) {
                if (item.occursOn(cursor)) {
                    result.add(
                        ResolvedItem(
                            item = item,
                            category = catMap[item.categoryId],
                            occurrenceDate = cursor,
                            isCompleted = isCompleted(item.id, cursor)
                        )
                    )
                    break
                }
                cursor = cursor.plusDays(1)
            }
        }
        return result.sortedWith(
            compareBy<ResolvedItem> { it.isCompleted }
                .thenBy { it.occurrenceDate }
                .thenBy { it.item.startTimeMinutes }
        )
    }

    fun todaysDailyReminders(today: LocalDate = LocalDate.now()): List<ResolvedItem> {
        val catMap = categoryMap
        return allItems
            .asSequence()
            .filter { ItemType.fromString(it.itemType) == ItemType.DAILY_REMINDER }
            .filter { it.occursOn(today) }
            .sortedBy { it.startTimeMinutes }
            .map { entity ->
                ResolvedItem(
                    item = entity,
                    category = catMap[entity.categoryId],
                    occurrenceDate = today,
                    isCompleted = isCompleted(entity.id, today)
                )
            }
            .toList()
    }

    fun searchResults(): List<ResolvedItem> {
        val q = searchQuery.trim().lowercase()
        val catMap = categoryMap
        return allItems
            .asSequence()
            .filter { item ->
                val matchesText = q.isEmpty() ||
                    item.title.lowercase().contains(q) ||
                    item.notes.lowercase().contains(q)
                val matchesCat = searchCategoryId == null || item.categoryId == searchCategoryId
                val matchesPrio = searchPriority == null || Priority.fromString(item.priority) == searchPriority
                matchesText && matchesCat && matchesPrio
            }
            .sortedWith(compareByDescending<CalendarItemEntity> { it.dateEpochDay }.thenBy { it.startTimeMinutes })
            .map { item ->
                val date = LocalDate.ofEpochDay(item.dateEpochDay)
                ResolvedItem(
                    item = item,
                    category = catMap[item.categoryId],
                    occurrenceDate = date,
                    isCompleted = isCompleted(item.id, date)
                )
            }
            .toList()
    }
}

private data class LocalNavState(
    val activeTab: BottomTab = BottomTab.CALENDAR,
    val calendarViewMode: CalendarViewMode = CalendarViewMode.MONTH,
    val selectedDate: LocalDate = LocalDate.now(),
    val visibleMonth: YearMonth = YearMonth.now(),
    val isSearchOpen: Boolean = false,
    val searchQuery: String = "",
    val searchCategoryId: Long? = null,
    val searchPriority: Priority? = null,
    val isEditorOpen: Boolean = false,
    val editingItem: CalendarItemEntity? = null
)

class CadenceViewModel(private val db: CadenceDatabase) : ViewModel() {

    private val navState = MutableStateFlow(LocalNavState())

    val uiState: StateFlow<CadenceUiState> = combine(
        navState,
        db.categoryDao().observeAll(),
        db.calendarItemDao().observeAll(),
        db.occurrenceCompletionDao().observeAll()
    ) { nav, categories, items, completions ->
        CadenceUiState(
            activeTab = nav.activeTab,
            calendarViewMode = nav.calendarViewMode,
            selectedDate = nav.selectedDate,
            visibleMonth = nav.visibleMonth,
            categories = categories,
            allItems = items,
            completions = completions.associate { (it.itemId to it.occurrenceEpochDay) to it.isCompleted },
            isSearchOpen = nav.isSearchOpen,
            searchQuery = nav.searchQuery,
            searchCategoryId = nav.searchCategoryId,
            searchPriority = nav.searchPriority,
            isEditorOpen = nav.isEditorOpen,
            editingItem = nav.editingItem
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CadenceUiState()
    )

    init {
        viewModelScope.launch {
            if (db.categoryDao().count() == 0) {
                db.categoryDao().insertAll(
                    listOf(
                        CategoryEntity(name = "Personal", colorHex = 0xFF7C8CFFL),
                        CategoryEntity(name = "College", colorHex = 0xFF38BDF8L),
                        CategoryEntity(name = "Assignments", colorHex = 0xFFFB7185L),
                        CategoryEntity(name = "Health", colorHex = 0xFF34D399L),
                        CategoryEntity(name = "Deadlines", colorHex = 0xFFFBBF24L)
                    )
                )
            }
        }
    }

    fun selectTab(tab: BottomTab) {
        navState.update { it.copy(activeTab = tab) }
    }

    fun toggleCalendarViewMode() {
        navState.update { state ->
            val next = if (state.calendarViewMode == CalendarViewMode.MONTH) {
                CalendarViewMode.DAY
            } else {
                CalendarViewMode.MONTH
            }
            state.copy(calendarViewMode = next)
        }
    }

    fun selectDateAndOpenDayView(date: LocalDate) {
        navState.update {
            it.copy(
                selectedDate = date,
                visibleMonth = YearMonth.from(date),
                calendarViewMode = CalendarViewMode.DAY
            )
        }
    }

    fun selectDate(date: LocalDate) {
        navState.update {
            it.copy(
                selectedDate = date,
                visibleMonth = YearMonth.from(date)
            )
        }
    }

    fun jumpToToday() {
        val today = LocalDate.now()
        navState.update {
            it.copy(selectedDate = today, visibleMonth = YearMonth.from(today))
        }
    }

    fun changeMonth(delta: Long) {
        navState.update { state ->
            val nextMonth = state.visibleMonth.plusMonths(delta)
            state.copy(visibleMonth = nextMonth)
        }
    }

    fun changeDay(delta: Long) {
        navState.update { state ->
            val nextDate = state.selectedDate.plusDays(delta)
            state.copy(selectedDate = nextDate, visibleMonth = YearMonth.from(nextDate))
        }
    }

    fun openNewItemSheet() {
        navState.update { it.copy(isEditorOpen = true, editingItem = null) }
    }

    fun openEditItemSheet(item: CalendarItemEntity) {
        navState.update { it.copy(isEditorOpen = true, editingItem = item) }
    }

    fun closeItemSheet() {
        navState.update { it.copy(isEditorOpen = false, editingItem = null) }
    }

    fun setSearchOpen(open: Boolean) {
        navState.update {
            if (open) it.copy(isSearchOpen = true)
            else it.copy(isSearchOpen = false, searchQuery = "", searchCategoryId = null, searchPriority = null)
        }
    }

    fun updateSearchQuery(query: String) {
        navState.update { it.copy(searchQuery = query) }
    }

    fun toggleSearchCategory(categoryId: Long) {
        navState.update {
            it.copy(searchCategoryId = if (it.searchCategoryId == categoryId) null else categoryId)
        }
    }

    fun toggleSearchPriority(priority: Priority) {
        navState.update {
            it.copy(searchPriority = if (it.searchPriority == priority) null else priority)
        }
    }

    fun saveItem(
        existingId: Long,
        title: String,
        notes: String,
        itemType: ItemType,
        date: LocalDate,
        startTimeMinutes: Int,
        endTimeMinutes: Int?,
        categoryId: Long,
        priority: Priority,
        showCheckbox: Boolean,
        recurrenceType: RecurrenceType,
        recurrenceIntervalDays: Int
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            val entity = CalendarItemEntity(
                id = existingId,
                title = title.trim(),
                notes = notes.trim(),
                itemType = itemType.name,
                dateEpochDay = date.toEpochDay(),
                startTimeMinutes = startTimeMinutes,
                endTimeMinutes = endTimeMinutes,
                categoryId = categoryId,
                priority = priority.name,
                showCheckbox = showCheckbox,
                recurrenceType = recurrenceType.name,
                recurrenceIntervalDays = recurrenceIntervalDays.coerceAtLeast(1)
            )
            if (existingId == 0L) {
                db.calendarItemDao().insert(entity)
            } else {
                db.calendarItemDao().update(entity)
            }
            closeItemSheet()
        }
    }

    fun deleteItem(item: CalendarItemEntity) {
        viewModelScope.launch {
            db.calendarItemDao().delete(item)
            closeItemSheet()
        }
    }

    fun toggleCompletion(itemId: Long, date: LocalDate, currentlyCompleted: Boolean) {
        viewModelScope.launch {
            if (currentlyCompleted) {
                db.occurrenceCompletionDao().delete(itemId, date.toEpochDay())
            } else {
                db.occurrenceCompletionDao().upsert(
                    OccurrenceCompletionEntity(
                        itemId = itemId,
                        occurrenceEpochDay = date.toEpochDay(),
                        isCompleted = true
                    )
                )
            }
        }
    }

    fun addCategory(name: String, colorHex: Long) {
        if (name.isBlank()) return
        viewModelScope.launch {
            db.categoryDao().insert(CategoryEntity(name = name.trim(), colorHex = colorHex))
        }
    }

    fun toggleCategoryVisibility(category: CategoryEntity) {
        viewModelScope.launch {
            db.categoryDao().update(category.copy(isVisible = !category.isVisible))
        }
    }

    fun deleteCategory(category: CategoryEntity) {
        viewModelScope.launch {
            db.categoryDao().delete(category)
        }
    }

    class Factory(private val db: CadenceDatabase) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CadenceViewModel(db) as T
        }
    }
}
