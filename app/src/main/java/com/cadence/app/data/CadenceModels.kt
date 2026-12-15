package com.cadence.app.data

import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class ItemType(val label: String, val defaultCheckbox: Boolean) {
    EVENT("Event", false),
    ASSIGNMENT("Assignment", true),
    DAILY_REMINDER("Daily Reminder", false),
    MULTI_DAY_TASK("Multi-Day Task", true);

    companion object {
        fun fromString(value: String): ItemType =
            entries.firstOrNull { it.name == value } ?: EVENT
    }
}

enum class Priority(val label: String, val rank: Int) {
    LOW("Low", 1),
    MEDIUM("Med", 2),
    HIGH("High", 3);

    companion object {
        fun fromString(value: String): Priority =
            entries.firstOrNull { it.name == value } ?: MEDIUM
    }
}

enum class RecurrenceType(val label: String) {
    NONE("Once"),
    DAILY("Daily"),
    EVERY_N_DAYS("Every N Days"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly");

    companion object {
        fun fromString(value: String): RecurrenceType =
            entries.firstOrNull { it.name == value } ?: NONE
    }
}

fun CalendarItemEntity.occursOn(targetDate: LocalDate): Boolean {
    val startDate = LocalDate.ofEpochDay(dateEpochDay)
    if (targetDate.isBefore(startDate)) return false

    return when (RecurrenceType.fromString(recurrenceType)) {
        RecurrenceType.NONE -> targetDate == startDate
        RecurrenceType.DAILY -> true
        RecurrenceType.EVERY_N_DAYS -> {
            val interval = recurrenceIntervalDays.coerceAtLeast(1)
            val daysBetween = ChronoUnit.DAYS.between(startDate, targetDate)
            daysBetween % interval == 0L
        }
        RecurrenceType.WEEKLY -> targetDate.dayOfWeek == startDate.dayOfWeek
        RecurrenceType.MONTHLY -> {
            val targetDay = startDate.dayOfMonth.coerceAtMost(targetDate.lengthOfMonth())
            targetDate.dayOfMonth == targetDay
        }
    }
}

fun CalendarItemEntity.latestOccurrenceOnOrBefore(referenceDate: LocalDate): LocalDate? {
    val startDate = LocalDate.ofEpochDay(dateEpochDay)
    if (referenceDate.isBefore(startDate)) return null

    return when (RecurrenceType.fromString(recurrenceType)) {
        RecurrenceType.NONE -> startDate
        RecurrenceType.DAILY -> referenceDate
        RecurrenceType.EVERY_N_DAYS -> {
            val interval = recurrenceIntervalDays.coerceAtLeast(1).toLong()
            val daysBetween = ChronoUnit.DAYS.between(startDate, referenceDate)
            startDate.plusDays((daysBetween / interval) * interval)
        }
        RecurrenceType.WEEKLY -> {
            val daysBetween = ChronoUnit.DAYS.between(startDate, referenceDate)
            startDate.plusDays((daysBetween / 7L) * 7L)
        }
        RecurrenceType.MONTHLY -> {
            var candidate = referenceDate.withDayOfMonth(
                startDate.dayOfMonth.coerceAtMost(referenceDate.lengthOfMonth())
            )
            if (candidate.isAfter(referenceDate)) {
                val prevMonth = referenceDate.minusMonths(1)
                candidate = prevMonth.withDayOfMonth(
                    startDate.dayOfMonth.coerceAtMost(prevMonth.lengthOfMonth())
                )
            }
            if (candidate.isBefore(startDate)) startDate else candidate
        }
    }
}

fun formatMinutes(minutes: Int): String {
    val clamped = minutes.coerceIn(0, 1439)
    val hour24 = clamped / 60
    val minute = clamped % 60
    val period = if (hour24 < 12) "AM" else "PM"
    val hour12 = when {
        hour24 == 0 -> 12
        hour24 > 12 -> hour24 - 12
        else -> hour24
    }
    return "%d:%02d %s".format(hour12, minute, period)
}
