package com.cadence.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cadence.app.data.*
import com.cadence.app.ui.theme.*
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

@Composable
fun CalendarTabScreen(
    state: CadenceUiState,
    onSelectDay: (LocalDate) -> Unit,
    onChangeDate: (LocalDate) -> Unit,
    onToggleHoliday: (LocalDate) -> Unit,
    onToggleDone: (CalendarItemEntity, LocalDate, Boolean) -> Unit,
    onEditItem: (CalendarItemEntity) -> Unit
) {
    val visibleTagIds = remember(state.tags) { state.tags.filter { it.isVisible }.map { it.id }.toSet() }
    val filteredItems = remember(state.items, visibleTagIds) {
        state.items.filter { it.tagId == null || it.tagId in visibleTagIds }
    }
    val tagMap = remember(state.tags) { state.tags.associateBy { it.id } }

    if (state.isDailyView) {
        DailyAgendaView(
            date = state.selectedDate,
            items = filteredItems,
            logs = state.logs,
            tagMap = tagMap,
            classSlots = state.classSlots,
            settings = state.settings,
            holidays = state.holidays,
            onChangeDate = onChangeDate,
            onToggleHoliday = onToggleHoliday,
            onToggleDone = onToggleDone,
            onEditItem = onEditItem
        )
    } else {
        MonthGridView(
            selectedDate = state.selectedDate,
            items = filteredItems,
            logs = state.logs,
            tagMap = tagMap,
            settings = state.settings,
            holidays = state.holidays,
            onTapDay = onSelectDay
        )
    }
}

@Composable
private fun MonthGridView(
    selectedDate: LocalDate,
    items: List<CalendarItemEntity>,
    logs: Map<Pair<Long, Long>, OccurrenceLogEntity>,
    tagMap: Map<Long, TagEntity>,
    settings: AppSettingsEntity,
    holidays: Map<Long, HolidayOverrideEntity>,
    onTapDay: (LocalDate) -> Unit
) {
    var displayedMonth by remember { mutableStateOf(YearMonth.from(selectedDate)) }
    val today = LocalDate.now()
    val firstOfMonth = displayedMonth.atDay(1)
    val leadingBlanks = firstOfMonth.dayOfWeek.value - 1 // Mon = 0
    val daysInMonth = displayedMonth.lengthOfMonth()
    val totalCells = ((leadingBlanks + daysInMonth + 6) / 7) * 7

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = displayedMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy")),
                    color = TextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.width(10.dp))
                TextButton(
                    onClick = { displayedMonth = YearMonth.from(today) },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                ) {
                    Text("Today", color = TealAccent, fontSize = 13.sp)
                }
            }
            Row {
                IconButton(onClick = { displayedMonth = displayedMonth.minusMonths(1) }) {
                    Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous Month", tint = TextSecondary)
                }
                IconButton(onClick = { displayedMonth = displayedMonth.plusMonths(1) }) {
                    Icon(Icons.Rounded.ChevronRight, contentDescription = "Next Month", tint = TextSecondary)
                }
            }
        }

        // Weekday Header
        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
            listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN").forEach { day ->
                Text(
                    text = day,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    color = if (day == "SUN") AmberAccent.copy(alpha = 0.85f) else TextTertiary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        // Google Calendar-style full month grid
        val rows = totalCells / 7
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            for (r in 0 until rows) {
                Row(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    for (c in 0 until 7) {
                        val cellIndex = r * 7 + c
                        val dayNum = cellIndex - leadingBlanks + 1
                        if (dayNum in 1..daysInMonth) {
                            val date = displayedMonth.atDay(dayNum)
                            val dayItems = RecurrenceEngine.instancesForDate(items, logs, date)
                            val isToday = date == today
                            val isHoliday = RecurrenceEngine.isHoliday(date, settings, holidays)

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        when {
                                            isToday -> ElevatedSurface
                                            isHoliday -> Color(0xFF171614)
                                            else -> CardSurface
                                        }
                                    )
                                    .border(
                                        width = if (isToday) 1.5.dp else 0.7.dp,
                                        color = if (isToday) TealAccent else BorderHairline,
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .clickable { onTapDay(date) }
                                    .padding(5.dp)
                            ) {
                                Column(modifier = Modifier.fillMaxSize()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = dayNum.toString(),
                                            color = if (isToday) TealAccent else TextPrimary,
                                            fontSize = 13.sp,
                                            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium
                                        )
                                        if (isHoliday) {
                                            Box(
                                                modifier = Modifier
                                                    .size(5.dp)
                                                    .clip(CircleShape)
                                                    .background(AmberAccent)
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    dayItems.take(3).forEach { inst ->
                                        val barColor = inst.item.tagId?.let { tagMap[it]?.colorHex }
                                            ?.let { Color(it) }
                                            ?: priorityColor(inst.item.priority)
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 1.dp)
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(barColor.copy(alpha = if (inst.isCompleted) 0.25f else 0.85f))
                                                .padding(horizontal = 3.dp, vertical = 1.dp)
                                        ) {
                                            Text(
                                                text = inst.item.title,
                                                color = if (inst.isCompleted) TextSecondary else Color(0xFF0A0D12),
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    if (dayItems.size > 3) {
                                        Text(
                                            text = "+${dayItems.size - 3}",
                                            color = TextTertiary,
                                            fontSize = 9.sp
                                        )
                                    }
                                }
                            }
                        } else {
                            Spacer(modifier = Modifier.weight(1f).fillMaxHeight())
                        }
                    }
                }
            }
        }
    }
}

private sealed class DayFeedEntry(val sortMinutes: Int) {
    class ClassBlock(val slot: ClassSlotEntity) : DayFeedEntry(slot.startMinutes)
    class ScheduledItem(val instance: ItemInstance) : DayFeedEntry(instance.item.timeMinutes ?: -1)
}

@Composable
private fun DailyAgendaView(
    date: LocalDate,
    items: List<CalendarItemEntity>,
    logs: Map<Pair<Long, Long>, OccurrenceLogEntity>,
    tagMap: Map<Long, TagEntity>,
    classSlots: List<ClassSlotEntity>,
    settings: AppSettingsEntity,
    holidays: Map<Long, HolidayOverrideEntity>,
    onChangeDate: (LocalDate) -> Unit,
    onToggleHoliday: (LocalDate) -> Unit,
    onToggleDone: (CalendarItemEntity, LocalDate, Boolean) -> Unit,
    onEditItem: (CalendarItemEntity) -> Unit
) {
    val isHoliday = RecurrenceEngine.isHoliday(date, settings, holidays)
    val dayItems = remember(items, logs, date) { RecurrenceEngine.instancesForDate(items, logs, date) }
    val dayClasses = remember(classSlots, date, isHoliday) {
        if (isHoliday) emptyList() else classSlots.filter { it.dayOfWeek == date.dayOfWeek.value }
    }
    val feed = remember(dayItems, dayClasses) {
        (dayItems.map { DayFeedEntry.ScheduledItem(it) } + dayClasses.map { DayFeedEntry.ClassBlock(it) })
            .sortedBy { it.sortMinutes }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .padding(horizontal = 16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { onChangeDate(date.minusDays(1)) }) {
                    Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous Day", tint = TextSecondary)
                }
                Column {
                    Text(
                        text = date.format(DateTimeFormatter.ofPattern("EEE, d MMM")),
                        color = TextPrimary,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (isHoliday) "Holiday (${RecurrenceEngine.formatMinutes(settings.holidayAlertMinutes)})"
                        else "Class Day (${RecurrenceEngine.formatMinutes(settings.classDayAlertMinutes)})",
                        color = if (isHoliday) AmberAccent else TextSecondary,
                        fontSize = 12.sp
                    )
                }
                IconButton(onClick = { onChangeDate(date.plusDays(1)) }) {
                    Icon(Icons.Rounded.ChevronRight, contentDescription = "Next Day", tint = TextSecondary)
                }
            }

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = if (isHoliday) AmberAccent.copy(alpha = 0.16f) else ElevatedSurface,
                border = BorderStroke(1.dp, if (isHoliday) AmberAccent else BorderHairline),
                modifier = Modifier.clickable { onToggleHoliday(date) }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isHoliday) Icons.Rounded.WbSunny else Icons.Rounded.School,
                        contentDescription = null,
                        tint = if (isHoliday) AmberAccent else TealAccent,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = if (isHoliday) "Holiday" else "Class Day",
                        color = if (isHoliday) AmberAccent else TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        if (feed.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.EventAvailable, contentDescription = null, tint = TextTertiary, modifier = Modifier.size(44.dp))
                    Spacer(Modifier.height(10.dp))
                    Text("No events or classes scheduled", color = TextSecondary, fontSize = 15.sp)
                    Text("Tap + to add an item for this day", color = TextTertiary, fontSize = 13.sp)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 90.dp, top = 4.dp)
            ) {
                items(feed) { entry ->
                    when (entry) {
                        is DayFeedEntry.ClassBlock -> ClassSlotCard(entry.slot)
                        is DayFeedEntry.ScheduledItem -> ItemAgendaCard(
                            instance = entry.instance,
                            tag = entry.instance.item.tagId?.let { tagMap[it] },
                            showDateBadge = false,
                            onToggleDone = { done -> onToggleDone(entry.instance.item, entry.instance.occurrenceDate, done) },
                            onClick = { onEditItem(entry.instance.item) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ClassSlotCard(slot: ClassSlotEntity) {
    val accent = Color(slot.colorHex)
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = ChromeSurface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(38.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(accent)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.School, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(slot.subject, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
                if (slot.room.isNotBlank()) {
                    Text(slot.room, color = TextSecondary, fontSize = 12.sp)
                }
            }
            Text(
                text = "${RecurrenceEngine.formatMinutes(slot.startMinutes)}\n${RecurrenceEngine.formatMinutes(slot.endMinutes)}",
                color = accent,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.End,
                lineHeight = 16.sp
            )
        }
    }
}

@Composable
fun ItemAgendaCard(
    instance: ItemInstance,
    tag: TagEntity?,
    showDateBadge: Boolean,
    isOverdue: Boolean = false,
    onToggleDone: (Boolean) -> Unit,
    onClick: () -> Unit
) {
    val item = instance.item
    val stripColor = tag?.let { Color(it.colorHex) } ?: priorityColor(item.priority)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CardSurface,
        border = BorderStroke(1.dp, if (isOverdue) CoralAccent.copy(alpha = 0.55f) else BorderHairline),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(44.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(stripColor)
            )
            Spacer(Modifier.width(10.dp))

            if (item.showCheckbox) {
                IconButton(
                    onClick = { onToggleDone(!instance.isCompleted) },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = if (instance.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = "Toggle done",
                        tint = if (instance.isCompleted) MintAccent else TealAccent,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(Modifier.width(6.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    color = if (instance.isCompleted) TextTertiary else TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    textDecoration = if (instance.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (item.notes.isNotBlank()) {
                    Text(
                        text = item.notes,
                        color = TextSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    tag?.let { MiniPill(text = it.name, color = Color(it.colorHex)) }
                    MiniPill(text = priorityLabel(item.priority), color = priorityColor(item.priority))
                    if (item.recurrence != RecurrenceRule.NONE) {
                        Icon(Icons.Rounded.Repeat, contentDescription = "Recurring", tint = TextTertiary, modifier = Modifier.size(14.dp))
                    }
                    if (showDateBadge) {
                        Text(
                            text = instance.occurrenceDate.format(DateTimeFormatter.ofPattern("d MMM")),
                            color = if (isOverdue) CoralAccent else TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Spacer(Modifier.width(8.dp))
            Text(
                text = item.timeMinutes?.let { RecurrenceEngine.formatMinutes(it) } ?: "Anytime",
                color = if (item.timeMinutes != null) TextPrimary else TextTertiary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun MiniPill(text: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.16f))
            .padding(horizontal = 7.dp, vertical = 2.dp)
    ) {
        Text(text = text, color = color, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun RemindersTabScreen(
    state: CadenceUiState,
    onToggleDone: (CalendarItemEntity, LocalDate, Boolean) -> Unit,
    onEditItem: (CalendarItemEntity) -> Unit
) {
    val today = LocalDate.now()
    val tagMap = remember(state.tags) { state.tags.associateBy { it.id } }
    val overdue = remember(state.items, state.logs) { RecurrenceEngine.overdueInstances(state.items, state.logs, today) }
    val checkable = remember(state.items, state.logs) { RecurrenceEngine.upcomingCheckableInstances(state.items, state.logs, today) }
    val todayDaily = remember(state.items, state.logs) {
        RecurrenceEngine.instancesForDate(state.items, state.logs, today).filter { !it.item.showCheckbox }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 92.dp)
    ) {
        if (overdue.isNotEmpty()) {
            item { SectionHeader("OVERDUE (${overdue.size})", CoralAccent) }
            items(overdue, key = { "ov-${it.item.id}-${it.occurrenceDate}" }) { inst ->
                ItemAgendaCard(
                    instance = inst,
                    tag = inst.item.tagId?.let { tagMap[it] },
                    showDateBadge = true,
                    isOverdue = true,
                    onToggleDone = { done -> onToggleDone(inst.item, inst.occurrenceDate, done) },
                    onClick = { onEditItem(inst.item) }
                )
            }
        }

        item { SectionHeader("CHECKABLE TASKS", TealAccent) }
        if (checkable.isEmpty()) {
            item { Text("No upcoming checkable tasks.", color = TextTertiary, fontSize = 13.sp) }
        } else {
            items(checkable, key = { "chk-${it.item.id}-${it.occurrenceDate}" }) { inst ->
                ItemAgendaCard(
                    instance = inst,
                    tag = inst.item.tagId?.let { tagMap[it] },
                    showDateBadge = true,
                    onToggleDone = { done -> onToggleDone(inst.item, inst.occurrenceDate, done) },
                    onClick = { onEditItem(inst.item) }
                )
            }
        }

        item { Spacer(Modifier.height(6.dp)); SectionHeader("TODAY'S TIMED & DAILY REMINDERS", AmberAccent) }
        if (todayDaily.isEmpty()) {
            item { Text("No timed reminders left for today.", color = TextTertiary, fontSize = 13.sp) }
        } else {
            items(todayDaily, key = { "td-${it.item.id}-${it.occurrenceDate}" }) { inst ->
                ItemAgendaCard(
                    instance = inst,
                    tag = inst.item.tagId?.let { tagMap[it] },
                    showDateBadge = false,
                    onToggleDone = { done -> onToggleDone(inst.item, inst.occurrenceDate, done) },
                    onClick = { onEditItem(inst.item) }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    state: CadenceUiState,
    onQueryChange: (String) -> Unit,
    onSelectTag: (Long?) -> Unit,
    onSelectPriority: (Int?) -> Unit,
    onToggleDone: (CalendarItemEntity, LocalDate, Boolean) -> Unit,
    onEditItem: (CalendarItemEntity) -> Unit,
    onClose: () -> Unit
) {
    val tagMap = remember(state.tags) { state.tags.associateBy { it.id } }
    val results = remember(state.items, state.searchQuery, state.searchTagId, state.searchPriority) {
        state.items.filter { item ->
            val qOk = state.searchQuery.isBlank() ||
                item.title.contains(state.searchQuery, ignoreCase = true) ||
                item.notes.contains(state.searchQuery, ignoreCase = true)
            val tOk = state.searchTagId == null || item.tagId == state.searchTagId
            val pOk = state.searchPriority == null || item.priority == state.searchPriority
            qOk && tOk && pOk
        }
    }

    Scaffold(
        containerColor = ObsidianBg,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = ChromeSurface),
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                    }
                },
                title = {
                    TextField(
                        value = state.searchQuery,
                        onValueChange = onQueryChange,
                        placeholder = { Text("Search events, reminders, notes...", color = TextTertiary) },
                        singleLine = true,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                actions = {
                    if (state.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = TextSecondary)
                        }
                    }
                }
            )
        }
    ) { pad ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(pad)
                .padding(horizontal = 16.dp)
        ) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 10.dp)
            ) {
                items(listOf(2 to "High", 1 to "Med", 0 to "Low")) { (prio, label) ->
                    FilterChip(
                        selected = state.searchPriority == prio,
                        onClick = { onSelectPriority(prio) },
                        label = { Text(label) }
                    )
                }
                items(state.tags) { tag ->
                    FilterChip(
                        selected = state.searchTagId == tag.id,
                        onClick = { onSelectTag(tag.id) },
                        label = { Text(tag.name) }
                    )
                }
            }

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 30.dp)
            ) {
                items(results, key = { it.id }) { item ->
                    val d = LocalDate.ofEpochDay(item.dateEpochDay)
                    ItemAgendaCard(
                        instance = ItemInstance(item, d, item.isCompleted, false),
                        tag = item.tagId?.let { tagMap[it] },
                        showDateBadge = true,
                        onToggleDone = { done -> onToggleDone(item, d, done) },
                        onClick = { onEditItem(item) }
                    )
                }
            }
        }
    }
}

@Composable
fun SectionHeader(title: String, color: Color) {
    Text(
        text = title,
        color = color,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.8.sp,
        modifier = Modifier.padding(vertical = 4.dp)
    )
}

fun priorityColor(priority: Int): Color = when (priority) {
    2 -> CoralAccent
    1 -> AmberAccent
    else -> MintAccent
}

fun priorityLabel(priority: Int): String = when (priority) {
    2 -> "High"
    1 -> "Med"
    else -> "Low"
}