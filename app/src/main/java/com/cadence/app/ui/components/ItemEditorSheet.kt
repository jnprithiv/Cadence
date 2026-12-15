package com.cadence.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cadence.app.data.CalendarItemEntity
import com.cadence.app.data.CategoryEntity
import com.cadence.app.data.ItemType
import com.cadence.app.data.Priority
import com.cadence.app.data.RecurrenceType
import com.cadence.app.data.formatMinutes
import com.cadence.app.ui.theme.CadenceColors
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

private val PickerDateFmt = DateTimeFormatter.ofPattern("EEE, MMM d, yyyy")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItemEditorSheet(
    initialDate: LocalDate,
    editingItem: CalendarItemEntity?,
    categories: List<CategoryEntity>,
    onDismiss: () -> Unit,
    onDelete: (CalendarItemEntity) -> Unit,
    onSave: (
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
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var title by remember { mutableStateOf(editingItem?.title ?: "") }
    var notes by remember { mutableStateOf(editingItem?.notes ?: "") }
    var itemType by remember {
        mutableStateOf(editingItem?.let { ItemType.fromString(it.itemType) } ?: ItemType.EVENT)
    }
    var date by remember {
        mutableStateOf(editingItem?.let { LocalDate.ofEpochDay(it.dateEpochDay) } ?: initialDate)
    }
    var startMinutes by remember { mutableIntStateOf(editingItem?.startTimeMinutes ?: 480) } // 8:00 AM
    var hasEndTime by remember { mutableStateOf(editingItem?.endTimeMinutes != null) }
    var endMinutes by remember { mutableIntStateOf(editingItem?.endTimeMinutes ?: 540) }
    var categoryId by remember {
        mutableLongStateOf(editingItem?.categoryId ?: categories.firstOrNull()?.id ?: 1L)
    }
    var priority by remember {
        mutableStateOf(editingItem?.let { Priority.fromString(it.priority) } ?: Priority.MEDIUM)
    }
    var showCheckbox by remember { mutableStateOf(editingItem?.showCheckbox ?: itemType.defaultCheckbox) }
    var recurrence by remember {
        mutableStateOf(editingItem?.let { RecurrenceType.fromString(it.recurrenceType) } ?: RecurrenceType.NONE)
    }
    var intervalDaysText by remember {
        mutableStateOf((editingItem?.recurrenceIntervalDays ?: 3).toString())
    }

    var showDateDialog by remember { mutableStateOf(false) }
    var showStartTimeDialog by remember { mutableStateOf(false) }
    var showEndTimeDialog by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CadenceColors.SurfaceElevated,
        contentColor = CadenceColors.TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (editingItem == null) "New Item" else "Edit Item",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = CadenceColors.TextPrimary
                )
                if (editingItem != null) {
                    IconButton(onClick = { onDelete(editingItem) }) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = "Delete",
                            tint = CadenceColors.PriorityHigh
                        )
                    }
                }
            }

            // Item Type Presets
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ItemType.entries.forEach { type ->
                    FilterChip(
                        selected = itemType == type,
                        onClick = {
                            itemType = type
                            showCheckbox = type.defaultCheckbox
                            when (type) {
                                ItemType.DAILY_REMINDER -> recurrence = RecurrenceType.DAILY
                                ItemType.MULTI_DAY_TASK -> {
                                    if (recurrence == RecurrenceType.NONE || recurrence == RecurrenceType.DAILY) {
                                        recurrence = RecurrenceType.EVERY_N_DAYS
                                    }
                                }
                                else -> {}
                            }
                        },
                        label = { Text(type.label, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CadenceColors.AccentIndigo,
                            selectedLabelColor = CadenceColors.Canvas,
                            containerColor = CadenceColors.SurfaceCard,
                            labelColor = CadenceColors.TextSecondary
                        )
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = textFieldColors()
            )

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes (optional)") },
                maxLines = 3,
                modifier = Modifier.fillMaxWidth(),
                colors = textFieldColors()
            )

            // Date & Start Time pickers
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PickerTile(
                    icon = Icons.Rounded.CalendarMonth,
                    label = "Date",
                    value = date.format(PickerDateFmt),
                    onClick = { showDateDialog = true },
                    modifier = Modifier.weight(1.3f)
                )
                PickerTile(
                    icon = Icons.Rounded.Schedule,
                    label = "Time",
                    value = formatMinutes(startMinutes),
                    onClick = { showStartTimeDialog = true },
                    modifier = Modifier.weight(1f)
                )
            }

            // Optional End Time toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("End time", color = CadenceColors.TextSecondary, fontSize = 14.sp)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (hasEndTime) {
                        TextButton(onClick = { showEndTimeDialog = true }) {
                            Text(formatMinutes(endMinutes), color = CadenceColors.AccentIndigo)
                        }
                    }
                    Switch(
                        checked = hasEndTime,
                        onCheckedChange = { enabled ->
                            hasEndTime = enabled
                            if (enabled && endMinutes <= startMinutes) {
                                endMinutes = (startMinutes + 60).coerceAtMost(1435)
                            }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = CadenceColors.Canvas,
                            checkedTrackColor = CadenceColors.AccentIndigo
                        )
                    )
                }
            }

            // Category chips
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Category", color = CadenceColors.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { cat ->
                        val catColor = Color(cat.colorHex)
                        val selected = categoryId == cat.id
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) catColor.copy(alpha = 0.22f) else CadenceColors.SurfaceCard)
                                .border(
                                    1.dp,
                                    if (selected) catColor else CadenceColors.BorderSubtle,
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable { categoryId = cat.id }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(catColor))
                            Text(
                                text = cat.name,
                                color = if (selected) CadenceColors.TextPrimary else CadenceColors.TextSecondary,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }

            // Priority selector
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Priority", color = CadenceColors.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Priority.entries.forEach { p ->
                        val color = when (p) {
                            Priority.HIGH -> CadenceColors.PriorityHigh
                            Priority.MEDIUM -> CadenceColors.PriorityMedium
                            Priority.LOW -> CadenceColors.PriorityLow
                        }
                        val selected = priority == p
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) color.copy(alpha = 0.2f) else CadenceColors.SurfaceCard)
                                .border(
                                    1.dp,
                                    if (selected) color else CadenceColors.BorderSubtle,
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable { priority = p }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = p.label,
                                color = if (selected) color else CadenceColors.TextSecondary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // Recurrence selector
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Repeat", color = CadenceColors.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RecurrenceType.entries.forEach { rec ->
                        FilterChip(
                            selected = recurrence == rec,
                            onClick = { recurrence = rec },
                            label = { Text(rec.label, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CadenceColors.AccentIndigo,
                                selectedLabelColor = CadenceColors.Canvas,
                                containerColor = CadenceColors.SurfaceCard,
                                labelColor = CadenceColors.TextSecondary
                            )
                        )
                    }
                }
                if (recurrence == RecurrenceType.EVERY_N_DAYS) {
                    OutlinedTextField(
                        value = intervalDaysText,
                        onValueChange = { intervalDaysText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Repeat every how many days?") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = textFieldColors()
                    )
                }
            }

            // Show Checkbox toggle (disabled visual when Daily Reminder, tracked in backend)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(CadenceColors.SurfaceCard)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Show Checkbox", color = CadenceColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    Text(
                        text = if (itemType == ItemType.DAILY_REMINDER)
                            "Hidden on daily reminders (tracked in backend)"
                        else
                            "Enable for assignments, deadlines, or multi-day tasks",
                        color = CadenceColors.TextSecondary,
                        fontSize = 11.sp
                    )
                }
                Switch(
                    checked = showCheckbox,
                    enabled = itemType != ItemType.DAILY_REMINDER,
                    onCheckedChange = { showCheckbox = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = CadenceColors.Canvas,
                        checkedTrackColor = CadenceColors.AccentIndigo
                    )
                )
            }

            Button(
                onClick = {
                    val interval = intervalDaysText.toIntOrNull()?.coerceAtLeast(1) ?: 1
                    onSave(
                        editingItem?.id ?: 0L,
                        title,
                        notes,
                        itemType,
                        date,
                        startMinutes,
                        if (hasEndTime) endMinutes else null,
                        categoryId,
                        priority,
                        if (itemType == ItemType.DAILY_REMINDER) false else showCheckbox,
                        recurrence,
                        interval
                    )
                },
                enabled = title.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CadenceColors.AccentIndigo,
                    contentColor = CadenceColors.Canvas
                )
            ) {
                Text(
                    text = if (editingItem == null) "Save to Cadence" else "Update Item",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }

    if (showDateDialog) {
        val initialMillis = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDateDialog = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        date = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                    }
                    showDateDialog = false
                }) { Text("OK", color = CadenceColors.AccentIndigo) }
            },
            dismissButton = {
                TextButton(onClick = { showDateDialog = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showStartTimeDialog) {
        TimePickerModal(
            initialMinutes = startMinutes,
            onDismiss = { showStartTimeDialog = false },
            onConfirm = { picked ->
                startMinutes = picked
                if (hasEndTime && endMinutes <= picked) {
                    endMinutes = (picked + 60).coerceAtMost(1435)
                }
                showStartTimeDialog = false
            }
        )
    }

    if (showEndTimeDialog) {
        TimePickerModal(
            initialMinutes = endMinutes,
            onDismiss = { showEndTimeDialog = false },
            onConfirm = { picked ->
                endMinutes = picked
                showEndTimeDialog = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimePickerModal(
    initialMinutes: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    val state = rememberTimePickerState(
        initialHour = initialMinutes / 60,
        initialMinute = initialMinutes % 60,
        is24Hour = false
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CadenceColors.SurfaceElevated,
        confirmButton = {
            TextButton(onClick = { onConfirm(state.hour * 60 + state.minute) }) {
                Text("OK", color = CadenceColors.AccentIndigo)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
        text = { TimePicker(state = state) }
    )
}

@Composable
private fun PickerTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(CadenceColors.SurfaceCard)
            .border(1.dp, CadenceColors.BorderSubtle, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = CadenceColors.AccentIndigo, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text(label, color = CadenceColors.TextMuted, fontSize = 10.sp)
            Text(value, color = CadenceColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun textFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = CadenceColors.AccentIndigo,
    unfocusedBorderColor = CadenceColors.BorderSubtle,
    focusedLabelColor = CadenceColors.AccentIndigo,
    unfocusedLabelColor = CadenceColors.TextSecondary,
    focusedTextColor = CadenceColors.TextPrimary,
    unfocusedTextColor = CadenceColors.TextPrimary
)
