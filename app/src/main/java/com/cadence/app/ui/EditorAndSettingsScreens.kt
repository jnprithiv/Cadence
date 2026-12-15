package com.cadence.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cadence.app.data.*
import com.cadence.app.ui.theme.*
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ItemEditorScreen(
    existingItem: CalendarItemEntity?,
    defaultDate: LocalDate,
    tags: List<TagEntity>,
    onQuickCreateTag: (String, Long) -> Unit,
    onSave: (CalendarItemEntity) -> Unit,
    onDelete: ((CalendarItemEntity) -> Unit)?,
    onClose: () -> Unit
) {
    var title by remember { mutableStateOf(existingItem?.title ?: "") }
    var notes by remember { mutableStateOf(existingItem?.notes ?: "") }
    var date by remember { mutableStateOf(existingItem?.let { LocalDate.ofEpochDay(it.dateEpochDay) } ?: defaultDate) }
    var timeMinutes by remember { mutableStateOf(existingItem?.timeMinutes) }
    var selectedTagId by remember { mutableStateOf(existingItem?.tagId) }
    var priority by remember { mutableStateOf(existingItem?.priority ?: 1) }
    var recurrence by remember { mutableStateOf(existingItem?.recurrence ?: RecurrenceRule.NONE) }
    var intervalText by remember { mutableStateOf((existingItem?.recurrenceIntervalDays ?: 3).toString()) }
    var showCheckbox by remember { mutableStateOf(existingItem?.showCheckbox ?: false) }
    var advanceAlerts by remember { mutableStateOf(existingItem?.advanceAlerts ?: false) }

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showQuickTagDialog by remember { mutableStateOf(false) }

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
                    Text(
                        text = if (existingItem == null) "New Item" else "Edit Item",
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                },
                actions = {
                    if (existingItem != null && onDelete != null) {
                        IconButton(onClick = { onDelete(existingItem); onClose() }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = CoralAccent)
                        }
                    }
                    Button(
                        enabled = title.isNotBlank(),
                        onClick = {
                            onSave(
                                CalendarItemEntity(
                                    id = existingItem?.id ?: 0,
                                    title = title.trim(),
                                    notes = notes.trim(),
                                    dateEpochDay = date.toEpochDay(),
                                    timeMinutes = timeMinutes,
                                    tagId = selectedTagId,
                                    priority = priority,
                                    recurrence = recurrence,
                                    recurrenceIntervalDays = intervalText.toIntOrNull()?.coerceAtLeast(1) ?: 1,
                                    showCheckbox = showCheckbox,
                                    advanceAlerts = advanceAlerts,
                                    isCompleted = existingItem?.isCompleted ?: false
                                )
                            )
                            onClose()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = TealAccent, contentColor = Color(0xFF06201D)),
                        modifier = Modifier.padding(end = 10.dp)
                    ) {
                        Text("Save", fontWeight = FontWeight.Bold)
                    }
                }
            )
        }
    ) { pad ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(pad)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes (optional)") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )

            // Date & Time Row
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CardSurface,
                    border = BorderStroke(1.dp, BorderHairline),
                    modifier = Modifier.weight(1f).clickable { showDatePicker = true }
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Text("DATE", color = TextTertiary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        Text(date.format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy")), color = TextPrimary, fontSize = 14.sp)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CardSurface,
                    border = BorderStroke(1.dp, BorderHairline),
                    modifier = Modifier.weight(1f).clickable { showTimePicker = true }
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("TIME", color = TextTertiary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = timeMinutes?.let { RecurrenceEngine.formatMinutes(it) } ?: "Morning alert",
                                color = if (timeMinutes != null) TealAccent else TextSecondary,
                                fontSize = 14.sp
                            )
                        }
                        if (timeMinutes != null) {
                            IconButton(onClick = { timeMinutes = null }, modifier = Modifier.size(24.dp)) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear time", tint = TextTertiary, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }

            // Custom Tags (No Predefined Tags)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionHeader("TAG", TextSecondary)
                    TextButton(onClick = { showQuickTagDialog = true }) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = TealAccent)
                        Spacer(Modifier.width(4.dp))
                        Text("New Tag", color = TealAccent, fontSize = 13.sp)
                    }
                }
                if (tags.isEmpty()) {
                    Text(
                        "No tags yet. Tap + New Tag or define tags in Settings.",
                        color = TextTertiary,
                        fontSize = 12.sp
                    )
                } else {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        tags.forEach { tag ->
                            val selected = selectedTagId == tag.id
                            val c = Color(tag.colorHex)
                            FilterChip(
                                selected = selected,
                                onClick = { selectedTagId = if (selected) null else tag.id },
                                label = { Text(tag.name) },
                                leadingIcon = {
                                    Box(Modifier.size(8.dp).clip(CircleShape).background(c))
                                }
                            )
                        }
                    }
                }
            }

            // Priority
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader("PRIORITY", TextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf(0 to "Low", 1 to "Medium", 2 to "High").forEach { (p, label) ->
                        val active = priority == p
                        val c = priorityColor(p)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) c.copy(alpha = 0.2f) else CardSurface,
                            border = BorderStroke(1.dp, if (active) c else BorderHairline),
                            modifier = Modifier.weight(1f).clickable { priority = p }
                        ) {
                            Text(
                                text = label,
                                color = if (active) c else TextSecondary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 10.dp)
                            )
                        }
                    }
                }
            }

            // Recurrence
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader("REPEAT", TextSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        RecurrenceRule.NONE to "Once",
                        RecurrenceRule.DAILY to "Daily",
                        RecurrenceRule.CUSTOM_DAYS to "Every N Days",
                        RecurrenceRule.WEEKLY to "Weekly",
                        RecurrenceRule.MONTHLY to "Monthly"
                    ).forEach { (rule, label) ->
                        FilterChip(
                            selected = recurrence == rule,
                            onClick = {
                                recurrence = rule
                                if (existingItem == null) {
                                    val multiDay = rule == RecurrenceRule.CUSTOM_DAYS || rule == RecurrenceRule.WEEKLY || rule == RecurrenceRule.MONTHLY
                                    if (multiDay) {
                                        showCheckbox = true
                                        advanceAlerts = true
                                    } else if (rule == RecurrenceRule.DAILY) {
                                        showCheckbox = false
                                        advanceAlerts = false
                                    }
                                }
                            },
                            label = { Text(label) }
                        )
                    }
                }
                if (recurrence == RecurrenceRule.CUSTOM_DAYS) {
                    OutlinedTextField(
                        value = intervalText,
                        onValueChange = { intervalText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Repeat every how many days?") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Checkbox & Advance Alerts Card
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CardSurface,
                border = BorderStroke(1.dp, BorderHairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Show Checkbox", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                            Text("Tracks completion & moves to Overdue if missed", color = TextSecondary, fontSize = 12.sp)
                        }
                        Switch(checked = showCheckbox, onCheckedChange = {
                            showCheckbox = it
                            if (it && existingItem == null) advanceAlerts = true
                        })
                    }
                    HorizontalDivider(color = BorderHairline)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("1 & 2 Day Advance Alerts", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                            Text("Fires morning alerts 2 days & 1 day before due date", color = TextSecondary, fontSize = 12.sp)
                        }
                        Switch(checked = advanceAlerts, onCheckedChange = { advanceAlerts = it })
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val initMillis = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val dpState = rememberDatePickerState(initialSelectedDateMillis = initMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    dpState.selectedDateMillis?.let {
                        date = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()
                    }
                    showDatePicker = false
                }) { Text("OK", color = TealAccent) }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } }
        ) { DatePicker(state = dpState) }
    }

    if (showTimePicker) {
        TimePickerModal(
            initialMinutes = timeMinutes ?: 540,
            onConfirm = { timeMinutes = it; showTimePicker = false },
            onDismiss = { showTimePicker = false }
        )
    }

    if (showQuickTagDialog) {
        AddTagDialog(
            onConfirm = { name, color -> onQuickCreateTag(name, color); showQuickTagDialog = false },
            onDismiss = { showQuickTagDialog = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    state: CadenceUiState,
    vm: CadenceViewModel,
    onClose: () -> Unit
) {
    var selectedSection by remember { mutableIntStateOf(0) }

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
                title = { Text("Settings", color = TextPrimary, fontWeight = FontWeight.SemiBold) }
            )
        }
    ) { pad ->
        Column(modifier = Modifier.fillMaxSize().padding(pad)) {
            TabRow(
                selectedTabIndex = selectedSection,
                containerColor = ChromeSurface,
                contentColor = TealAccent
            ) {
                listOf("General", "Tags", "Timetable").forEachIndexed { idx, label ->
                    Tab(
                        selected = selectedSection == idx,
                        onClick = { selectedSection = idx },
                        text = { Text(label, fontWeight = FontWeight.Medium) }
                    )
                }
            }

            when (selectedSection) {
                0 -> GeneralSettingsTab(state.settings, state.holidays.values.toList(), vm)
                1 -> TagsSettingsTab(state.tags, vm)
                2 -> TimetableSettingsTab(state.classSlots, vm)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GeneralSettingsTab(
    settings: AppSettingsEntity,
    overrides: List<HolidayOverrideEntity>,
    vm: CadenceViewModel
) {
    var pickingField by remember { mutableStateOf<String?>(null) }
    val offDays = remember(settings.weeklyOffDaysCsv) { RecurrenceEngine.parseWeeklyOffDays(settings.weeklyOffDaysCsv) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { SectionHeader("NOTIFICATION TIMING", TealAccent) }
        item { SettingsTimeRow("Class Day Alert Time", settings.classDayAlertMinutes) { pickingField = "class" } }
        item { SettingsTimeRow("Holiday Alert Time", settings.holidayAlertMinutes) { pickingField = "holiday" } }
        item {
            SettingsSwitchRow(
                title = "Repeat Every 2 Hours",
                subtitle = "Repeats unseen notifications every 2 hours until acknowledged",
                checked = settings.repeatEveryTwoHours
            ) { v -> vm.updateSettings { it.copy(repeatEveryTwoHours = v) } }
        }
        item {
            SettingsSwitchRow(
                title = "Pause Repeats During Class",
                subtitle = "If a 2-hour repeat lands in class, waits until class ends",
                checked = settings.delayDuringClass
            ) { v -> vm.updateSettings { it.copy(delayDuringClass = v) } }
        }
        item { SectionHeader("OVERNIGHT QUIET HOURS", AmberAccent) }
        item { SettingsTimeRow("Quiet Hours Start", settings.quietStartMinutes) { pickingField = "qStart" } }
        item { SettingsTimeRow("Quiet Hours End", settings.quietEndMinutes) { pickingField = "qEnd" } }

        item {
            Spacer(Modifier.height(4.dp))
            SectionHeader("WEEKLY OFF-DAYS (HOLIDAY DEFAULT)", AmberAccent)
            Text("Unselected days automatically follow Class Day rules.", color = TextTertiary, fontSize = 12.sp)
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (1..7).forEach { d ->
                    val isOff = d in offDays
                    FilterChip(
                        selected = isOff,
                        onClick = {
                            val next = if (isOff) offDays - d else offDays + d
                            vm.updateSettings { it.copy(weeklyOffDaysCsv = next.sorted().joinToString(",")) }
                        },
                        label = { Text(RecurrenceEngine.dayShortName(d)) }
                    )
                }
            }
        }

        if (overrides.isNotEmpty()) {
            item { SectionHeader("DATE OVERRIDES", TextSecondary) }
            items(overrides) { ov ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = CardSurface,
                    border = BorderStroke(1.dp, BorderHairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "${LocalDate.ofEpochDay(ov.epochDay)} • ${if (ov.isHoliday) "Holiday" else "Class Day"}",
                            color = TextPrimary,
                            fontSize = 13.sp
                        )
                        IconButton(onClick = { vm.deleteHolidayOverride(ov) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Remove", tint = CoralAccent)
                        }
                    }
                }
            }
        }
    }

    pickingField?.let { field ->
        val init = when (field) {
            "class" -> settings.classDayAlertMinutes
            "holiday" -> settings.holidayAlertMinutes
            "qStart" -> settings.quietStartMinutes
            else -> settings.quietEndMinutes
        }
        TimePickerModal(
            initialMinutes = init,
            onConfirm = { m ->
                vm.updateSettings {
                    when (field) {
                        "class" -> it.copy(classDayAlertMinutes = m)
                        "holiday" -> it.copy(holidayAlertMinutes = m)
                        "qStart" -> it.copy(quietStartMinutes = m)
                        else -> it.copy(quietEndMinutes = m)
                    }
                }
                pickingField = null
            },
            onDismiss = { pickingField = null }
        )
    }
}

@Composable
private fun TagsSettingsTab(tags: List<TagEntity>, vm: CadenceViewModel) {
    var showAdd by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Button(
            onClick = { showAdd = true },
            colors = ButtonDefaults.buttonColors(containerColor = TealAccent, contentColor = Color(0xFF06201D)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("Create New Tag", fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(14.dp))

        if (tags.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No tags defined yet. Add your own tags above.", color = TextTertiary, fontSize = 14.sp)
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(tags, key = { it.id }) { tag ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CardSurface,
                        border = BorderStroke(1.dp, BorderHairline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(Modifier.size(14.dp).clip(CircleShape).background(Color(tag.colorHex)))
                            Spacer(Modifier.width(12.dp))
                            Text(tag.name, color = TextPrimary, fontSize = 15.sp, modifier = Modifier.weight(1f))
                            IconButton(onClick = { vm.toggleTagVisibility(tag) }) {
                                Icon(
                                    imageVector = if (tag.isVisible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                    contentDescription = "Toggle visibility",
                                    tint = if (tag.isVisible) TealAccent else TextTertiary
                                )
                            }
                            IconButton(onClick = { vm.deleteTag(tag) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete tag", tint = CoralAccent)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        AddTagDialog(
            onConfirm = { name, color -> vm.saveTag(name, color); showAdd = false },
            onDismiss = { showAdd = false }
        )
    }
}

@Composable
private fun TimetableSettingsTab(slots: List<ClassSlotEntity>, vm: CadenceViewModel) {
    var selectedDay by remember { mutableIntStateOf(1) }
    var showAddSlot by remember { mutableStateOf(false) }
    var showJsonDialog by remember { mutableStateOf(false) }
    var jsonText by remember { mutableStateOf("") }
    var statusMsg by remember { mutableStateOf<String?>(null) }
    val clipboard = LocalClipboardManager.current

    val daySlots = remember(slots, selectedDay) { slots.filter { it.dayOfWeek == selectedDay } }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = {
                    val text = if (slots.isEmpty()) TimetableJsonCodec.sampleJson() else TimetableJsonCodec.exportTimetable(slots)
                    clipboard.setText(AnnotatedString(text))
                    statusMsg = if (slots.isEmpty()) "Copied sample JSON template." else "Copied current timetable JSON."
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Copy JSON", fontSize = 13.sp)
            }
            Button(
                onClick = {
                    jsonText = clipboard.getText()?.text ?: TimetableJsonCodec.sampleJson()
                    showJsonDialog = true
                },
                colors = ButtonDefaults.buttonColors(containerColor = TealAccent, contentColor = Color(0xFF06201D)),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Import JSON", fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }

        statusMsg?.let { Text(it, color = AmberAccent, fontSize = 12.sp) }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items((1..7).toList()) { d ->
                FilterChip(
                    selected = selectedDay == d,
                    onClick = { selectedDay = d },
                    label = { Text(RecurrenceEngine.dayShortName(d)) }
                )
            }
        }

        OutlinedButton(onClick = { showAddSlot = true }, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Rounded.Add, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("Add Class to ${RecurrenceEngine.dayShortName(selectedDay)}")
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
            items(daySlots, key = { it.id }) { s ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CardSurface,
                    border = BorderStroke(1.dp, BorderHairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(s.subject, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            Text(
                                "${RecurrenceEngine.formatMinutes(s.startMinutes)} - ${RecurrenceEngine.formatMinutes(s.endMinutes)}" +
                                    if (s.room.isNotBlank()) " • ${s.room}" else "",
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                        IconButton(onClick = { vm.deleteClassSlot(s) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete class", tint = CoralAccent)
                        }
                    }
                }
            }
        }
    }

    if (showAddSlot) {
        AddClassDialog(
            dayOfWeek = selectedDay,
            onConfirm = { slot -> vm.saveClassSlot(slot); showAddSlot = false },
            onDismiss = { showAddSlot = false }
        )
    }

    if (showJsonDialog) {
        AlertDialog(
            onDismissRequest = { showJsonDialog = false },
            title = { Text("Import Timetable JSON") },
            text = {
                OutlinedTextField(
                    value = jsonText,
                    onValueChange = { jsonText = it },
                    minLines = 6,
                    maxLines = 12,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.importTimetableJson(jsonText) { msg -> statusMsg = msg }
                    showJsonDialog = false
                }) { Text("Import", color = TealAccent) }
            },
            dismissButton = { TextButton(onClick = { showJsonDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun SettingsTimeRow(label: String, minutes: Int, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = CardSurface,
        border = BorderStroke(1.dp, BorderHairline),
        modifier = Modifier.fillMaxWidth().clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, color = TextPrimary, fontSize = 14.sp)
            Text(RecurrenceEngine.formatMinutes(minutes), color = TealAccent, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun SettingsSwitchRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = CardSurface,
        border = BorderStroke(1.dp, BorderHairline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Text(subtitle, color = TextSecondary, fontSize = 12.sp)
            }
            Switch(checked = checked, onCheckedChange = onChange)
        }
    }
}

@Composable
private fun AddTagDialog(onConfirm: (String, Long) -> Unit, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var colorHex by remember { mutableStateOf(TagSwatchPalette.first()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Tag") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Tag name") },
                    singleLine = true
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TagSwatchPalette.forEach { hex ->
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .border(
                                    width = if (colorHex == hex) 2.5.dp else 0.dp,
                                    color = if (colorHex == hex) Color.White else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { colorHex = hex }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = name.isNotBlank(), onClick = { onConfirm(name, colorHex) }) {
                Text("Add", color = TealAccent)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddClassDialog(dayOfWeek: Int, onConfirm: (ClassSlotEntity) -> Unit, onDismiss: () -> Unit) {
    var subject by remember { mutableStateOf("") }
    var room by remember { mutableStateOf("") }
    var startMin by remember { mutableIntStateOf(540) }
    var endMin by remember { mutableIntStateOf(590) }
    var pickingStart by remember { mutableStateOf<Boolean?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Class (${RecurrenceEngine.dayShortName(dayOfWeek)})") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject") }, singleLine = true)
                OutlinedTextField(value = room, onValueChange = { room = it }, label = { Text("Room / Lab (optional)") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { pickingStart = true }, modifier = Modifier.weight(1f)) {
                        Text("Start ${RecurrenceEngine.formatMinutes(startMin)}", fontSize = 12.sp)
                    }
                    OutlinedButton(onClick = { pickingStart = false }, modifier = Modifier.weight(1f)) {
                        Text("End ${RecurrenceEngine.formatMinutes(endMin)}", fontSize = 12.sp)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = subject.isNotBlank() && endMin > startMin,
                onClick = {
                    onConfirm(
                        ClassSlotEntity(
                            dayOfWeek = dayOfWeek,
                            subject = subject.trim(),
                            room = room.trim(),
                            startMinutes = startMin,
                            endMinutes = endMin
                        )
                    )
                }
            ) { Text("Save", color = TealAccent) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )

    pickingStart?.let { isStart ->
        TimePickerModal(
            initialMinutes = if (isStart) startMin else endMin,
            onConfirm = { m ->
                if (isStart) startMin = m else endMin = m
                pickingStart = null
            },
            onDismiss = { pickingStart = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimePickerModal(initialMinutes: Int, onConfirm: (Int) -> Unit, onDismiss: () -> Unit) {
    val tpState = rememberTimePickerState(
        initialHour = (initialMinutes / 60).coerceIn(0, 23),
        initialMinute = (initialMinutes % 60).coerceIn(0, 59)
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pick Time") },
        text = { TimePicker(state = tpState) },
        confirmButton = {
            TextButton(onClick = { onConfirm(tpState.hour * 60 + tpState.minute) }) {
                Text("OK", color = TealAccent)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}