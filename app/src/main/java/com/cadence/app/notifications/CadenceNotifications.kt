package com.cadence.app.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import androidx.core.app.NotificationCompat
import com.cadence.app.MainActivity
import com.cadence.app.R
import com.cadence.app.data.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

object CadenceAlertConstants {
    const val CHANNEL_ID = "cadence_alerts_v1"
    const val PREFS_NAME = "cadence_scheduled_alarms"
    const val KEY_REQ_CODES = "req_codes"

    const val EXTRA_ITEM_ID = "extra_item_id"
    const val EXTRA_OCC_EPOCH = "extra_occ_epoch"
    const val EXTRA_KIND = "extra_kind"
    const val EXTRA_NOTIF_ID = "extra_notif_id"

    const val KIND_MAIN = 0
    const val KIND_ADVANCE_1D = 1
    const val KIND_ADVANCE_2D = 2
    const val KIND_REPEAT_2H = 3

    const val ACTION_MARK_DONE = "com.cadence.app.ACTION_MARK_DONE"
    const val ACTION_GOT_IT = "com.cadence.app.ACTION_GOT_IT"
}

object NotificationScheduler {

    fun ensureChannel(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val channel = NotificationChannel(
            CadenceAlertConstants.CHANNEL_ID,
            "Cadence Reminders & Events",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Scheduled event reminders, advance alerts, and 2-hour follow-ups"
            setSound(soundUri, attrs)
            enableVibration(true)
        }
        nm.createNotificationChannel(channel)
    }

    fun requestCodeFor(itemId: Long, occEpoch: Long, kind: Int): Int {
        return (itemId * 100003L + occEpoch * 31L + kind).hashCode() and 0x7FFFFFFF
    }

    fun notifIdFor(itemId: Long, occEpoch: Long): Int {
        return (itemId * 9973L + occEpoch).hashCode() and 0x7FFFFFFF
    }

    suspend fun rescheduleAll(context: Context) {
        ensureChannel(context)
        val db = CadenceDatabase.getInstance(context)
        val dao = db.dao()
        val items = dao.getAllItemsOnce()
        val logs = dao.getAllLogsOnce().associateBy { it.itemId to it.occurrenceEpochDay }
        val settings = dao.getSettingsOnce() ?: AppSettingsEntity()
        val classSlots = dao.getAllClassSlotsOnce()
        val overrides = dao.getAllHolidaysOnce().associateBy { it.epochDay }

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val prefs = context.getSharedPreferences(CadenceAlertConstants.PREFS_NAME, Context.MODE_PRIVATE)

        // Cancel all previously tracked alarms
        prefs.getStringSet(CadenceAlertConstants.KEY_REQ_CODES, emptySet())?.forEach { raw ->
            raw.toIntOrNull()?.let { code ->
                val intent = Intent(context, CadenceAlarmReceiver::class.java)
                val pi = PendingIntent.getBroadcast(
                    context, code, intent, PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
                )
                if (pi != null) {
                    alarmManager.cancel(pi)
                    pi.cancel()
                }
            }
        }

        val newCodes = mutableSetOf<String>()
        val now = LocalDateTime.now()
        val today = now.toLocalDate()
        val zone = ZoneId.systemDefault()

        fun schedule(item: CalendarItemEntity, occDate: LocalDate, kind: Int, trigger: LocalDateTime) {
            if (!trigger.isAfter(now.plusSeconds(5))) return
            val code = requestCodeFor(item.id, occDate.toEpochDay(), kind)
            val intent = Intent(context, CadenceAlarmReceiver::class.java).apply {
                putExtra(CadenceAlertConstants.EXTRA_ITEM_ID, item.id)
                putExtra(CadenceAlertConstants.EXTRA_OCC_EPOCH, occDate.toEpochDay())
                putExtra(CadenceAlertConstants.EXTRA_KIND, kind)
            }
            val pi = PendingIntent.getBroadcast(
                context, code, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val millis = trigger.atZone(zone).toInstant().toEpochMilli()
            scheduleExactSafe(alarmManager, millis, pi)
            newCodes.add(code.toString())
        }

        // Schedule next 14 days of occurrences + 2-day/1-day advance alerts
        for (offset in 0L..14L) {
            val date = today.plusDays(offset)
            for (item in items) {
                if (!RecurrenceEngine.occursOn(item, date)) continue
                if (RecurrenceEngine.isCompletedFor(item, date, logs)) continue
                if (date == today && RecurrenceEngine.isSeenFor(item, date, logs)) continue

                val mainTrigger = if (item.timeMinutes != null) {
                    LocalDateTime.of(date, LocalTime.of(item.timeMinutes / 60, item.timeMinutes % 60))
                } else {
                    val m = RecurrenceEngine.baseMorningMinutes(date, settings, overrides)
                    RecurrenceEngine.adjustAlertDateTime(
                        LocalDateTime.of(date, LocalTime.of(m / 60, m % 60)),
                        settings, classSlots, overrides
                    )
                }
                schedule(item, date, CadenceAlertConstants.KIND_MAIN, mainTrigger)

                if (item.advanceAlerts) {
                    listOf(2L to CadenceAlertConstants.KIND_ADVANCE_2D, 1L to CadenceAlertConstants.KIND_ADVANCE_1D)
                        .forEach { (daysBefore, kind) ->
                            val alertDate = date.minusDays(daysBefore)
                            if (!alertDate.isBefore(today)) {
                                val m = RecurrenceEngine.baseMorningMinutes(alertDate, settings, overrides)
                                val adjusted = RecurrenceEngine.adjustAlertDateTime(
                                    LocalDateTime.of(alertDate, LocalTime.of(m / 60, m % 60)),
                                    settings, classSlots, overrides
                                )
                                schedule(item, date, kind, adjusted)
                            }
                        }
                }
            }
        }

        prefs.edit().putStringSet(CadenceAlertConstants.KEY_REQ_CODES, newCodes).apply()
    }

    fun scheduleTwoHourRepeat(
        context: Context,
        itemId: Long,
        occEpoch: Long,
        settings: AppSettingsEntity,
        classSlots: List<ClassSlotEntity>,
        overrides: Map<Long, HolidayOverrideEntity>
    ) {
        if (!settings.repeatEveryTwoHours) return
        val next = RecurrenceEngine.adjustAlertDateTime(
            LocalDateTime.now().plusHours(2),
            settings, classSlots, overrides
        )
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val code = requestCodeFor(itemId, occEpoch, CadenceAlertConstants.KIND_REPEAT_2H)
        val intent = Intent(context, CadenceAlarmReceiver::class.java).apply {
            putExtra(CadenceAlertConstants.EXTRA_ITEM_ID, itemId)
            putExtra(CadenceAlertConstants.EXTRA_OCC_EPOCH, occEpoch)
            putExtra(CadenceAlertConstants.EXTRA_KIND, CadenceAlertConstants.KIND_REPEAT_2H)
        }
        val pi = PendingIntent.getBroadcast(
            context, code, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val millis = next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        scheduleExactSafe(alarmManager, millis, pi)
    }

    fun cancelRepeatAndNotification(context: Context, itemId: Long, occEpoch: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val code = requestCodeFor(itemId, occEpoch, CadenceAlertConstants.KIND_REPEAT_2H)
        val pi = PendingIntent.getBroadcast(
            context, code, Intent(context, CadenceAlarmReceiver::class.java),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            alarmManager.cancel(pi)
            pi.cancel()
        }
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.cancel(notifIdFor(itemId, occEpoch))
    }

    private fun scheduleExactSafe(am: AlarmManager, triggerMillis: Long, pi: PendingIntent) {
        try {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pi)
        } catch (_: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pi)
        }
    }
}

class CadenceAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val itemId = intent.getLongExtra(CadenceAlertConstants.EXTRA_ITEM_ID, -1L)
        val occEpoch = intent.getLongExtra(CadenceAlertConstants.EXTRA_OCC_EPOCH, -1L)
        val kind = intent.getIntExtra(CadenceAlertConstants.EXTRA_KIND, CadenceAlertConstants.KIND_MAIN)
        if (itemId <= 0L || occEpoch <= 0L) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                NotificationScheduler.ensureChannel(context)
                val dao = CadenceDatabase.getInstance(context).dao()
                val item = dao.getItemById(itemId) ?: return@launch
                val occDate = LocalDate.ofEpochDay(occEpoch)
                val logs = dao.getAllLogsOnce().associateBy { it.itemId to it.occurrenceEpochDay }

                if (RecurrenceEngine.isCompletedFor(item, occDate, logs)) return@launch
                if (kind == CadenceAlertConstants.KIND_REPEAT_2H && RecurrenceEngine.isSeenFor(item, occDate, logs)) {
                    return@launch
                }

                val notifId = NotificationScheduler.notifIdFor(itemId, occEpoch)
                val subtitle = when (kind) {
                    CadenceAlertConstants.KIND_ADVANCE_2D -> "Due in 2 days ($occDate)"
                    CadenceAlertConstants.KIND_ADVANCE_1D -> "Due tomorrow ($occDate)"
                    CadenceAlertConstants.KIND_REPEAT_2H -> "Follow-up reminder"
                    else -> item.timeMinutes?.let { RecurrenceEngine.formatMinutes(it) } ?: "Scheduled for today"
                }

                val openIntent = PendingIntent.getActivity(
                    context,
                    notifId,
                    Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                fun actionPendingIntent(action: String, salt: Int): PendingIntent {
                    val i = Intent(context, NotificationActionReceiver::class.java).apply {
                        this.action = action
                        putExtra(CadenceAlertConstants.EXTRA_ITEM_ID, itemId)
                        putExtra(CadenceAlertConstants.EXTRA_OCC_EPOCH, occEpoch)
                        putExtra(CadenceAlertConstants.EXTRA_NOTIF_ID, notifId)
                    }
                    return PendingIntent.getBroadcast(
                        context, notifId + salt, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                }

                val gotItPi = actionPendingIntent(CadenceAlertConstants.ACTION_GOT_IT, 101)
                val builder = NotificationCompat.Builder(context, CadenceAlertConstants.CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_cadence_logo)
                    .setContentTitle(item.title)
                    .setContentText(if (item.notes.isNotBlank()) "$subtitle • ${item.notes}" else subtitle)
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setContentIntent(openIntent)
                    .setDeleteIntent(gotItPi)
                    .setAutoCancel(true)

                if (item.showCheckbox) {
                    builder.addAction(0, "Mark Done", actionPendingIntent(CadenceAlertConstants.ACTION_MARK_DONE, 202))
                }
                builder.addAction(0, "Got It", gotItPi)

                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                nm.notify(notifId, builder.build())

                val settings = dao.getSettingsOnce() ?: AppSettingsEntity()
                val slots = dao.getAllClassSlotsOnce()
                val overrides = dao.getAllHolidaysOnce().associateBy { it.epochDay }
                NotificationScheduler.scheduleTwoHourRepeat(context, itemId, occEpoch, settings, slots, overrides)
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class NotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val itemId = intent.getLongExtra(CadenceAlertConstants.EXTRA_ITEM_ID, -1L)
        val occEpoch = intent.getLongExtra(CadenceAlertConstants.EXTRA_OCC_EPOCH, -1L)
        if (itemId <= 0L || occEpoch <= 0L) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val dao = CadenceDatabase.getInstance(context).dao()
                val item = dao.getItemById(itemId) ?: return@launch
                val existing = dao.getOccurrenceLog(itemId, occEpoch)

                when (intent.action) {
                    CadenceAlertConstants.ACTION_MARK_DONE -> {
                        if (item.recurrence == RecurrenceRule.NONE) {
                            dao.setItemCompleted(itemId, true)
                        }
                        dao.upsertOccurrenceLog(
                            OccurrenceLogEntity(itemId, occEpoch, isCompleted = true, isSeenToday = true)
                        )
                        NotificationScheduler.cancelRepeatAndNotification(context, itemId, occEpoch)
                        NotificationScheduler.rescheduleAll(context)
                    }
                    CadenceAlertConstants.ACTION_GOT_IT -> {
                        dao.upsertOccurrenceLog(
                            OccurrenceLogEntity(
                                itemId = itemId,
                                occurrenceEpochDay = occEpoch,
                                isCompleted = existing?.isCompleted ?: false,
                                isSeenToday = true
                            )
                        )
                        NotificationScheduler.cancelRepeatAndNotification(context, itemId, occEpoch)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    NotificationScheduler.rescheduleAll(context)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}