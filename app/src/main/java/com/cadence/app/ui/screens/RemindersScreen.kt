package com.cadence.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cadence.app.data.CalendarItemEntity
import com.cadence.app.ui.CadenceUiState
import com.cadence.app.ui.components.CadenceItemCard
import com.cadence.app.ui.theme.CadenceColors
import java.time.LocalDate

@Composable
fun RemindersScreen(
    uiState: CadenceUiState,
    onToggleComplete: (Long, LocalDate, Boolean) -> Unit,
    onEditItem: (CalendarItemEntity) -> Unit
) {
    val overdue = uiState.overdueItems()
    val checkable = uiState.upcomingCheckableItems()
    val dailyReminders = uiState.todaysDailyReminders()

    if (overdue.isEmpty() && checkable.isEmpty() && dailyReminders.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 40.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Rounded.NotificationsNone,
                    contentDescription = null,
                    tint = CadenceColors.TextMuted,
                    modifier = Modifier.size(44.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "All caught up",
                    color = CadenceColors.TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Add assignments, multi-day tasks, or daily reminders with +.",
                    color = CadenceColors.TextSecondary,
                    fontSize = 13.sp
                )
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (overdue.isNotEmpty()) {
            item {
                SectionHeader(title = "OVERDUE", count = overdue.size, color = CadenceColors.PriorityHigh)
            }
            items(overdue, key = { "ov_${it.item.id}_${it.occurrenceDate.toEpochDay()}" }) { resolved ->
                CadenceItemCard(
                    resolved = resolved,
                    showDateBadge = true,
                    onToggleComplete = {
                        onToggleComplete(resolved.item.id, resolved.occurrenceDate, resolved.isCompleted)
                    },
                    onClick = { onEditItem(resolved.item) }
                )
            }
            item { Spacer(modifier = Modifier.height(6.dp)) }
        }

        if (checkable.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "ASSIGNMENTS & CHECKABLE ITEMS",
                    count = checkable.size,
                    color = CadenceColors.AccentIndigo
                )
            }
            items(checkable, key = { "chk_${it.item.id}_${it.occurrenceDate.toEpochDay()}" }) { resolved ->
                CadenceItemCard(
                    resolved = resolved,
                    showDateBadge = true,
                    onToggleComplete = {
                        onToggleComplete(resolved.item.id, resolved.occurrenceDate, resolved.isCompleted)
                    },
                    onClick = { onEditItem(resolved.item) }
                )
            }
            item { Spacer(modifier = Modifier.height(6.dp)) }
        }

        if (dailyReminders.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "TODAY'S DAILY REMINDERS",
                    count = dailyReminders.size,
                    color = CadenceColors.TextSecondary
                )
            }
            items(dailyReminders, key = { "day_${it.item.id}_${it.occurrenceDate.toEpochDay()}" }) { resolved ->
                CadenceItemCard(
                    resolved = resolved,
                    forceHideCheckbox = true,
                    onToggleComplete = {},
                    onClick = { onEditItem(resolved.item) }
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String, count: Int, color: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            color = color,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp
        )
        Text(
            text = count.toString(),
            color = color,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
