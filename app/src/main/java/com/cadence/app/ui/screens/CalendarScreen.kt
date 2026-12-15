package com.cadence.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cadence.app.data.CalendarItemEntity
import com.cadence.app.ui.CadenceUiState
import com.cadence.app.ui.CalendarViewMode
import com.cadence.app.ui.components.CadenceItemCard
import com.cadence.app.ui.theme.CadenceColors
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val MonthHeaderFmt = DateTimeFormatter.ofPattern("MMMM yyyy")
private val DayHeaderFmt = DateTimeFormatter.ofPattern("EEE, MMM d")
private val DaySubFmt = DateTimeFormatter.ofPattern("yyyy")
private val Weekdays = listOf("S", "M", "T", "W", "T", "F", "S")

@Composable
fun CalendarScreen(
    uiState: CadenceUiState,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onPrevDay: () -> Unit,
    onNextDay: () -> Unit,
    onJumpToday: () -> Unit,
    onDayClickedInMonth: (LocalDate) -> Unit,
    onToggleComplete: (Long, LocalDate, Boolean) -> Unit,
    onEditItem: (CalendarItemEntity) -> Unit
) {
    when (uiState.calendarViewMode) {
        CalendarViewMode.MONTH -> MonthlyCalendarView(
            uiState = uiState,
            onPrevMonth = onPrevMonth,
            onNextMonth = onNextMonth,
            onJumpToday = onJumpToday,
            onDayClicked = onDayClickedInMonth
        )
        CalendarViewMode.DAY -> DailyAgendaView(
            uiState = uiState,
            onPrevDay = onPrevDay,
            onNextDay = onNextDay,
            onJumpToday = onJumpToday,
            onToggleComplete = onToggleComplete,
            onEditItem = onEditItem
        )
    }
}

@Composable
private fun MonthlyCalendarView(
    uiState: CadenceUiState,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onJumpToday: () -> Unit,
    onDayClicked: (LocalDate) -> Unit
) {
    val today = LocalDate.now()
    val month = uiState.visibleMonth
    val firstOfMonth = month.atDay(1)
    val leadingBlanks = firstOfMonth.dayOfWeek.value % 7 // Sunday = 0
    val daysInMonth = month.lengthOfMonth()
    val totalCells = ((leadingBlanks + daysInMonth + 6) / 7) * 7
    val rows = totalCells / 7

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onPrevMonth) {
                    Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous month", tint = CadenceColors.TextSecondary)
                }
                Text(
                    text = month.format(MonthHeaderFmt),
                    color = CadenceColors.TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onNextMonth) {
                    Icon(Icons.Rounded.ChevronRight, contentDescription = "Next month", tint = CadenceColors.TextSecondary)
                }
            }
            TextButton(onClick = onJumpToday) {
                Text("Today", color = CadenceColors.AccentIndigo, fontWeight = FontWeight.SemiBold)
            }
        }

        Row(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
            Weekdays.forEach { day ->
                Text(
                    text = day,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    color = CadenceColors.TextMuted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(CadenceColors.SurfaceCard)
                .border(1.dp, CadenceColors.BorderSubtle, RoundedCornerShape(18.dp))
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            for (row in 0 until rows) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    for (col in 0 until 7) {
                        val cellIndex = row * 7 + col
                        val dayNum = cellIndex - leadingBlanks + 1
                        if (dayNum in 1..daysInMonth) {
                            val date = month.atDay(dayNum)
                            val isToday = date == today
                            val isSelected = date == uiState.selectedDate
                            val dots = uiState.dotColorsForDate(date)

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(0.92f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        when {
                                            isToday -> CadenceColors.AccentIndigoDim
                                            isSelected -> CadenceColors.SurfaceElevated
                                            else -> Color.Transparent
                                        }
                                    )
                                    .then(
                                        if (isToday) Modifier.border(
                                            1.dp,
                                            CadenceColors.AccentIndigo,
                                            RoundedCornerShape(12.dp)
                                        ) else Modifier
                                    )
                                    .clickable { onDayClicked(date) }
                                    .padding(vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = dayNum.toString(),
                                    color = if (isToday) CadenceColors.AccentIndigo else CadenceColors.TextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.height(6.dp)
                                ) {
                                    dots.forEach { hex ->
                                        Box(
                                            modifier = Modifier
                                                .size(5.dp)
                                                .clip(CircleShape)
                                                .background(Color(hex))
                                        )
                                    }
                                }
                            }
                        } else {
                            Spacer(modifier = Modifier.weight(1f).aspectRatio(0.92f))
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Tap any date to open its compact daily schedule.",
            color = CadenceColors.TextMuted,
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun DailyAgendaView(
    uiState: CadenceUiState,
    onPrevDay: () -> Unit,
    onNextDay: () -> Unit,
    onJumpToday: () -> Unit,
    onToggleComplete: (Long, LocalDate, Boolean) -> Unit,
    onEditItem: (CalendarItemEntity) -> Unit
) {
    val date = uiState.selectedDate
    val isToday = date == LocalDate.now()
    val dayItems = uiState.itemsForDate(date)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onPrevDay) {
                    Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous day", tint = CadenceColors.TextSecondary)
                }
                Column {
                    Text(
                        text = date.format(DayHeaderFmt),
                        color = CadenceColors.TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isToday) "Today • ${dayItems.size} scheduled" else "${date.format(DaySubFmt)} • ${dayItems.size} scheduled",
                        color = if (isToday) CadenceColors.AccentIndigo else CadenceColors.TextSecondary,
                        fontSize = 12.sp
                    )
                }
                IconButton(onClick = onNextDay) {
                    Icon(Icons.Rounded.ChevronRight, contentDescription = "Next day", tint = CadenceColors.TextSecondary)
                }
            }
            if (!isToday) {
                TextButton(onClick = onJumpToday) {
                    Text("Today", color = CadenceColors.AccentIndigo, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        if (dayItems.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 80.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Rounded.Today,
                        contentDescription = null,
                        tint = CadenceColors.TextMuted,
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Clear day",
                        color = CadenceColors.TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "No empty hours shown. Tap + to schedule something.",
                        color = CadenceColors.TextSecondary,
                        fontSize = 13.sp
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(top = 6.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(dayItems, key = { "${it.item.id}_${it.occurrenceDate.toEpochDay()}" }) { resolved ->
                    CadenceItemCard(
                        resolved = resolved,
                        onToggleComplete = {
                            onToggleComplete(resolved.item.id, resolved.occurrenceDate, resolved.isCompleted)
                        },
                        onClick = { onEditItem(resolved.item) }
                    )
                }
            }
        }
    }
}
