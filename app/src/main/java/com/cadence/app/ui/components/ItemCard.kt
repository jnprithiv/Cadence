package com.cadence.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cadence.app.data.Priority
import com.cadence.app.data.RecurrenceType
import com.cadence.app.data.formatMinutes
import com.cadence.app.ui.ResolvedItem
import com.cadence.app.ui.theme.CadenceColors
import java.time.format.DateTimeFormatter

private val ShortDateFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d")

@Composable
fun CadenceItemCard(
    resolved: ResolvedItem,
    showDateBadge: Boolean = false,
    forceHideCheckbox: Boolean = false,
    onToggleComplete: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val item = resolved.item
    val accentColor = Color(resolved.category?.colorHex ?: 0xFF7C8CFFL)
    val priority = Priority.fromString(item.priority)
    val recurrence = RecurrenceType.fromString(item.recurrenceType)
    val showCheck = item.showCheckbox && !forceHideCheckbox

    val priorityColor = when (priority) {
        Priority.HIGH -> CadenceColors.PriorityHigh
        Priority.MEDIUM -> CadenceColors.PriorityMedium
        Priority.LOW -> CadenceColors.PriorityLow
    }

    val timeLabel = buildString {
        append(formatMinutes(item.startTimeMinutes))
        if (item.endTimeMinutes != null) {
            append(" – ")
            append(formatMinutes(item.endTimeMinutes))
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(RoundedCornerShape(14.dp))
            .background(CadenceColors.SurfaceCard)
            .border(1.dp, CadenceColors.BorderSubtle, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .alpha(if (resolved.isCompleted && showCheck) 0.55f else 1f)
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .fillMaxHeight()
                .background(accentColor)
        )

        Row(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (showCheck) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(
                            if (resolved.isCompleted) accentColor else Color.Transparent
                        )
                        .border(
                            width = 2.dp,
                            color = if (resolved.isCompleted) accentColor else CadenceColors.TextSecondary,
                            shape = CircleShape
                        )
                        .clickable(onClick = onToggleComplete),
                    contentAlignment = Alignment.Center
                ) {
                    if (resolved.isCompleted) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Completed",
                            tint = CadenceColors.Canvas,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = item.title,
                        color = CadenceColors.TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textDecoration = if (resolved.isCompleted && showCheck) TextDecoration.LineThrough else null,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (recurrence != RecurrenceType.NONE) {
                        Icon(
                            imageVector = Icons.Rounded.Repeat,
                            contentDescription = recurrence.label,
                            tint = CadenceColors.TextSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (showDateBadge) {
                        Text(
                            text = resolved.occurrenceDate.format(ShortDateFmt),
                            color = CadenceColors.AccentIndigo,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Text(
                        text = timeLabel,
                        color = CadenceColors.TextSecondary,
                        fontSize = 12.sp
                    )
                    if (resolved.category != null) {
                        Text(
                            text = "• ${resolved.category.name}",
                            color = accentColor,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (item.notes.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = item.notes,
                        color = CadenceColors.TextMuted,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(priorityColor.copy(alpha = 0.14f))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = priority.label,
                    color = priorityColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
