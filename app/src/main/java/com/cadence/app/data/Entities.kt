package com.cadence.app.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val colorHex: Long,
    val isVisible: Boolean = true
)

@Entity(
    tableName = "calendar_items",
    indices = [Index("dateEpochDay"), Index("categoryId")]
)
data class CalendarItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val notes: String = "",
    val itemType: String = ItemType.EVENT.name,
    val dateEpochDay: Long,
    val startTimeMinutes: Int,
    val endTimeMinutes: Int? = null,
    val categoryId: Long,
    val priority: String = Priority.MEDIUM.name,
    val showCheckbox: Boolean = false,
    val recurrenceType: String = RecurrenceType.NONE.name,
    val recurrenceIntervalDays: Int = 1,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "occurrence_completions",
    primaryKeys = ["itemId", "occurrenceEpochDay"],
    foreignKeys = [
        ForeignKey(
            entity = CalendarItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["itemId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("itemId"), Index("occurrenceEpochDay")]
)
data class OccurrenceCompletionEntity(
    val itemId: Long,
    val occurrenceEpochDay: Long,
    val isCompleted: Boolean = true,
    val acknowledgedAtMillis: Long = System.currentTimeMillis()
)
