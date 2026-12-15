package com.cadence.app.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

object RecurrenceRule {
    const val NONE = "NONE"
    const val DAILY = "DAILY"
    const val CUSTOM_DAYS = "CUSTOM_DAYS"
    const val WEEKLY = "WEEKLY"
    const val MONTHLY = "MONTHLY"
}

@Entity(tableName = "tags")
data class TagEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val colorHex: Long,
    val isVisible: Boolean = true
)

@Entity(
    tableName = "calendar_items",
    foreignKeys = [
        ForeignKey(
            entity = TagEntity::class,
            parentColumns = ["id"],
            childColumns = ["tagId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("tagId")]
)
data class CalendarItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val notes: String = "",
    val dateEpochDay: Long,
    val timeMinutes: Int? = null,
    val durationMinutes: Int = 60,
    val tagId: Long? = null,
    val priority: Int = 1, // 0 = Low, 1 = Med, 2 = High
    val recurrence: String = RecurrenceRule.NONE,
    val recurrenceIntervalDays: Int = 1,
    val showCheckbox: Boolean = false,
    val advanceAlerts: Boolean = false,
    val isCompleted: Boolean = false
)

@Entity(
    tableName = "occurrence_logs",
    primaryKeys = ["itemId", "occurrenceEpochDay"],
    foreignKeys = [
        ForeignKey(
            entity = CalendarItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["itemId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("itemId")]
)
data class OccurrenceLogEntity(
    val itemId: Long,
    val occurrenceEpochDay: Long,
    val isCompleted: Boolean = false,
    val isSeenToday: Boolean = false
)

@Entity(tableName = "class_slots")
data class ClassSlotEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dayOfWeek: Int, // 1 = Mon .. 7 = Sun
    val subject: String,
    val room: String = "",
    val startMinutes: Int,
    val endMinutes: Int,
    val colorHex: Long = 0xFF38BDF8L
)

@Entity(tableName = "holiday_overrides")
data class HolidayOverrideEntity(
    @PrimaryKey val epochDay: Long,
    val isHoliday: Boolean,
    val label: String = ""
)

@Entity(tableName = "app_settings")
data class AppSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val classDayAlertMinutes: Int = 480,   // 8:00 AM
    val holidayAlertMinutes: Int = 600,    // 10:00 AM
    val repeatEveryTwoHours: Boolean = true,
    val quietStartMinutes: Int = 1320,     // 10:00 PM
    val quietEndMinutes: Int = 480,        // 8:00 AM
    val delayDuringClass: Boolean = true,
    val weeklyOffDaysCsv: String = "7"     // Sunday off; all unspecified days = Class Day
)

@Dao
interface CadenceDao {
    @Query("SELECT * FROM calendar_items ORDER BY dateEpochDay ASC, timeMinutes ASC")
    fun observeAllItems(): Flow<List<CalendarItemEntity>>

    @Query("SELECT * FROM calendar_items")
    suspend fun getAllItemsOnce(): List<CalendarItemEntity>

    @Query("SELECT * FROM calendar_items WHERE id = :id")
    suspend fun getItemById(id: Long): CalendarItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertItem(item: CalendarItemEntity): Long

    @Delete
    suspend fun deleteItem(item: CalendarItemEntity)

    @Query("UPDATE calendar_items SET isCompleted = :completed WHERE id = :id")
    suspend fun setItemCompleted(id: Long, completed: Boolean)

    @Query("SELECT * FROM tags ORDER BY name ASC")
    fun observeTags(): Flow<List<TagEntity>>

    @Query("SELECT * FROM tags")
    suspend fun getAllTagsOnce(): List<TagEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTag(tag: TagEntity): Long

    @Query("UPDATE tags SET isVisible = :visible WHERE id = :id")
    suspend fun setTagVisibility(id: Long, visible: Boolean)

    @Delete
    suspend fun deleteTag(tag: TagEntity)

    @Query("SELECT * FROM occurrence_logs")
    fun observeOccurrenceLogs(): Flow<List<OccurrenceLogEntity>>

    @Query("SELECT * FROM occurrence_logs")
    suspend fun getAllLogsOnce(): List<OccurrenceLogEntity>

    @Query("SELECT * FROM occurrence_logs WHERE itemId = :itemId AND occurrenceEpochDay = :epochDay")
    suspend fun getOccurrenceLog(itemId: Long, epochDay: Long): OccurrenceLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOccurrenceLog(log: OccurrenceLogEntity)

    @Query("SELECT * FROM class_slots ORDER BY dayOfWeek ASC, startMinutes ASC")
    fun observeClassSlots(): Flow<List<ClassSlotEntity>>

    @Query("SELECT * FROM class_slots ORDER BY dayOfWeek ASC, startMinutes ASC")
    suspend fun getAllClassSlotsOnce(): List<ClassSlotEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertClassSlot(slot: ClassSlotEntity): Long

    @Delete
    suspend fun deleteClassSlot(slot: ClassSlotEntity)

    @Query("DELETE FROM class_slots")
    suspend fun clearClassSlots()

    @Transaction
    suspend fun replaceAllClassSlots(slots: List<ClassSlotEntity>) {
        clearClassSlots()
        slots.forEach { upsertClassSlot(it) }
    }

    @Query("SELECT * FROM holiday_overrides ORDER BY epochDay ASC")
    fun observeHolidayOverrides(): Flow<List<HolidayOverrideEntity>>

    @Query("SELECT * FROM holiday_overrides")
    suspend fun getAllHolidaysOnce(): List<HolidayOverrideEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHolidayOverride(override: HolidayOverrideEntity)

    @Delete
    suspend fun deleteHolidayOverride(override: HolidayOverrideEntity)

    @Query("SELECT * FROM app_settings WHERE id = 1")
    fun observeSettings(): Flow<AppSettingsEntity?>

    @Query("SELECT * FROM app_settings WHERE id = 1")
    suspend fun getSettingsOnce(): AppSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: AppSettingsEntity)
}

@Database(
    entities = [
        TagEntity::class,
        CalendarItemEntity::class,
        OccurrenceLogEntity::class,
        ClassSlotEntity::class,
        HolidayOverrideEntity::class,
        AppSettingsEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class CadenceDatabase : RoomDatabase() {
    abstract fun dao(): CadenceDao

    companion object {
        @Volatile
        private var INSTANCE: CadenceDatabase? = null

        fun getInstance(context: Context): CadenceDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    CadenceDatabase::class.java,
                    "cadence.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}