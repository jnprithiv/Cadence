package com.cadence.app.data

import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.Locale

data class ItemInstance(
    val item: CalendarItemEntity,
    val occurrenceDate: LocalDate,
    val isCompleted: Boolean,
    val isSeenToday: Boolean
)

object RecurrenceEngine {

    fun occursOn(item: CalendarItemEntity, date: LocalDate): Boolean {
        val start = LocalDate.ofEpochDay(item.dateEpochDay)
        val diff = date.toEpochDay() - item.dateEpochDay
        if (diff < 0) return false
        return when (item.recurrence) {
            RecurrenceRule.NONE -> diff == 0L
            RecurrenceRule.DAILY -> true
            RecurrenceRule.CUSTOM_DAYS -> diff % item.recurrenceIntervalDays.coerceAtLeast(1) == 0L
            RecurrenceRule.WEEKLY -> date.dayOfWeek == start.dayOfWeek
            RecurrenceRule.MONTHLY -> date.dayOfMonth == minOf(start.dayOfMonth, date.lengthOfMonth())
            else -> diff == 0L
        }
    }

    fun isCompletedFor(
        item: CalendarItemEntity,
        date: LocalDate,
        logs: Map<Pair<Long, Long>, OccurrenceLogEntity>
    ): Boolean {
        return if (item.recurrence == RecurrenceRule.NONE) {
            item.isCompleted
        } else {
            logs[item.id to date.toEpochDay()]?.isCompleted == true
        }
    }

    fun isSeenFor(
        item: CalendarItemEntity,
        date: LocalDate,
        logs: Map<Pair<Long, Long>, OccurrenceLogEntity>
    ): Boolean {
        return logs[item.id to date.toEpochDay()]?.isSeenToday == true
    }

    fun instancesForDate(
        items: List<CalendarItemEntity>,
        logs: Map<Pair<Long, Long>, OccurrenceLogEntity>,
        date: LocalDate
    ): List<ItemInstance> {
        return items
            .filter { occursOn(it, date) }
            .map {
                ItemInstance(
                    item = it,
                    occurrenceDate = date,
                    isCompleted = isCompletedFor(it, date, logs),
                    isSeenToday = isSeenFor(it, date, logs)
                )
            }
            .sortedWith(compareBy<ItemInstance> { it.item.timeMinutes ?: -1 }.thenByDescending { it.item.priority })
    }

    fun overdueInstances(
        items: List<CalendarItemEntity>,
        logs: Map<Pair<Long, Long>, OccurrenceLogEntity>,
        today: LocalDate
    ): List<ItemInstance> {
        val result = mutableListOf<ItemInstance>()
        val todayEpoch = today.toEpochDay()
        for (item in items) {
            if (!item.showCheckbox) continue
            if (item.recurrence == RecurrenceRule.NONE) {
                if (item.dateEpochDay < todayEpoch && !item.isCompleted) {
                    val d = LocalDate.ofEpochDay(item.dateEpochDay)
                    result.add(ItemInstance(item, d, isCompleted = false, isSeenToday = isSeenFor(item, d, logs)))
                }
            } else {
                val windowStart = maxOf(item.dateEpochDay, today.minusDays(30).toEpochDay())
                var d = LocalDate.ofEpochDay(windowStart)
                while (d.isBefore(today)) {
                    if (occursOn(item, d) && !isCompletedFor(item, d, logs)) {
                        result.add(ItemInstance(item, d, isCompleted = false, isSeenToday = isSeenFor(item, d, logs)))
                    }
                    d = d.plusDays(1)
                }
            }
        }
        return result.sortedWith(compareBy<ItemInstance> { it.occurrenceDate }.thenByDescending { it.item.priority })
    }

    fun upcomingCheckableInstances(
        items: List<CalendarItemEntity>,
        logs: Map<Pair<Long, Long>, OccurrenceLogEntity>,
        today: LocalDate,
        daysAhead: Long = 30
    ): List<ItemInstance> {
        val result = mutableListOf<ItemInstance>()
        val checkable = items.filter { it.showCheckbox }
        var d = today
        val end = today.plusDays(daysAhead)
        while (!d.isAfter(end)) {
            for (item in checkable) {
                if (occursOn(item, d)) {
                    result.add(
                        ItemInstance(
                            item = item,
                            occurrenceDate = d,
                            isCompleted = isCompletedFor(item, d, logs),
                            isSeenToday = isSeenFor(item, d, logs)
                        )
                    )
                }
            }
            d = d.plusDays(1)
        }
        return result.sortedWith(compareBy<ItemInstance> { it.isCompleted }.thenBy { it.occurrenceDate })
    }

    fun parseWeeklyOffDays(csv: String): Set<Int> {
        return csv.split(",").mapNotNull { it.trim().toIntOrNull() }.filter { it in 1..7 }.toSet()
    }

    fun isHoliday(
        date: LocalDate,
        settings: AppSettingsEntity,
        overrides: Map<Long, HolidayOverrideEntity>
    ): Boolean {
        overrides[date.toEpochDay()]?.let { return it.isHoliday }
        return date.dayOfWeek.value in parseWeeklyOffDays(settings.weeklyOffDaysCsv)
    }

    fun baseMorningMinutes(
        date: LocalDate,
        settings: AppSettingsEntity,
        overrides: Map<Long, HolidayOverrideEntity>
    ): Int {
        return if (isHoliday(date, settings, overrides)) settings.holidayAlertMinutes else settings.classDayAlertMinutes
    }

    fun adjustAlertDateTime(
        candidate: LocalDateTime,
        settings: AppSettingsEntity,
        classSlots: List<ClassSlotEntity>,
        overrides: Map<Long, HolidayOverrideEntity>
    ): LocalDateTime {
        var dt = candidate
        // 1. Respect Overnight Quiet Hours
        val startQ = settings.quietStartMinutes
        val endQ = settings.quietEndMinutes
        val curMin = dt.hour * 60 + dt.minute
        val inQuiet = if (startQ > endQ) {
            curMin >= startQ || curMin < endQ
        } else if (startQ < endQ) {
            curMin in startQ until endQ
        } else false

        if (inQuiet) {
            val targetDate = if (startQ > endQ && curMin >= startQ) dt.toLocalDate().plusDays(1) else dt.toLocalDate()
            dt = LocalDateTime.of(targetDate, LocalTime.of(endQ / 60, endQ % 60))
        }

        // 2. Shift past active class slots on Class Days if enabled
        if (settings.delayDuringClass && !isHoliday(dt.toLocalDate(), settings, overrides)) {
            val daySlots = classSlots
                .filter { it.dayOfWeek == dt.dayOfWeek.value }
                .sortedBy { it.startMinutes }
            var changed = true
            var guard = 0
            while (changed && guard < 12) {
                changed = false
                guard++
                val m = dt.hour * 60 + dt.minute
                val overlapping = daySlots.firstOrNull { m in it.startMinutes until it.endMinutes }
                if (overlapping != null) {
                    val endM = overlapping.endMinutes.coerceAtMost(23 * 60 + 59)
                    dt = LocalDateTime.of(dt.toLocalDate(), LocalTime.of(endM / 60, endM % 60))
                    changed = true
                }
            }
        }
        return dt
    }

    fun formatMinutes(minutes: Int): String {
        val clamped = minutes.coerceIn(0, 1439)
        val h24 = clamped / 60
        val m = clamped % 60
        val amPm = if (h24 < 12) "AM" else "PM"
        val h12 = when {
            h24 == 0 -> 12
            h24 > 12 -> h24 - 12
            else -> h24
        }
        return String.format(Locale.US, "%d:%02d %s", h12, m, amPm)
    }

    fun format24h(minutes: Int): String {
        val c = minutes.coerceIn(0, 1439)
        return String.format(Locale.US, "%02d:%02d", c / 60, c % 60)
    }

    fun dayShortName(dayOfWeek: Int): String = when (dayOfWeek) {
        1 -> "MON"
        2 -> "TUE"
        3 -> "WED"
        4 -> "THU"
        5 -> "FRI"
        6 -> "SAT"
        7 -> "SUN"
        else -> "MON"
    }
}

object TimetableJsonCodec {
    private val dayMap = mapOf(
        "MON" to 1, "MONDAY" to 1, "1" to 1,
        "TUE" to 2, "TUESDAY" to 2, "2" to 2,
        "WED" to 3, "WEDNESDAY" to 3, "3" to 3,
        "THU" to 4, "THURSDAY" to 4, "4" to 4,
        "FRI" to 5, "FRIDAY" to 5, "5" to 5,
        "SAT" to 6, "SATURDAY" to 6, "6" to 6,
        "SUN" to 7, "SUNDAY" to 7, "7" to 7
    )

    fun sampleJson(): String = """
        [
          {"day":"MON","subject":"Data Structures","room":"CS-101","start":"09:00","end":"09:50"},
          {"day":"MON","subject":"Linear Algebra","room":"M-204","start":"10:00","end":"10:50"},
          {"day":"TUE","subject":"Python Lab","room":"Lab-2","start":"14:00","end":"16:00"}
        ]
    """.trimIndent()

    fun exportTimetable(slots: List<ClassSlotEntity>): String {
        val arr = JSONArray()
        slots.forEach { s ->
            arr.put(
                JSONObject().apply {
                    put("day", RecurrenceEngine.dayShortName(s.dayOfWeek))
                    put("subject", s.subject)
                    put("room", s.room)
                    put("start", RecurrenceEngine.format24h(s.startMinutes))
                    put("end", RecurrenceEngine.format24h(s.endMinutes))
                }
            )
        }
        return arr.toString(2)
    }

    fun importTimetable(rawJson: String): Result<List<ClassSlotEntity>> = runCatching {
        val arr = JSONArray(rawJson.trim())
        val palette = listOf(0xFF38BDF8L, 0xFF2DD4BFL, 0xFF34D399L, 0xFFF59E0BL, 0xFFFB923CL)
        val out = mutableListOf<ClassSlotEntity>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val dayStr = o.get("day").toString().trim().uppercase()
            val dayNum = dayMap[dayStr] ?: error("Invalid day '$dayStr' at index$i")
            val subject = o.getString("subject").trim()
            val room = o.optString("room", "").trim()
            val start = parseHHMM(o.getString("start"))
            val end = parseHHMM(o.getString("end"))
            require(subject.isNotEmpty() && end > start) { "Invalid slot at index $i" }
            out.add(
                ClassSlotEntity(
                    dayOfWeek = dayNum,
                    subject = subject,
                    room = room,
                    startMinutes = start,
                    endMinutes = end,
                    colorHex = palette[subject.hashCode().and(0x7fffffff) % palette.size]
                )
            )
        }
        out
    }

    private fun parseHHMM(value: String): Int {
        val parts = value.trim().split(":")
        require(parts.size == 2) { "Time must be HH:mm (got '$value')" }
        val h = parts[0].toInt()
        val m = parts[1].toInt()
        require(h in 0..23 && m in 0..59) { "Out-of-range time '$value'" }
        return h * 60 + m
    }
}