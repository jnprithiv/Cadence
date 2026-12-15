package com.cadence.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY id ASC")
    fun observeAll(): Flow<List<CategoryEntity>>

    @Query("SELECT COUNT(*) FROM categories")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(category: CategoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(categories: List<CategoryEntity>)

    @Update
    suspend fun update(category: CategoryEntity)

    @Delete
    suspend fun delete(category: CategoryEntity)
}

@Dao
interface CalendarItemDao {
    @Query("SELECT * FROM calendar_items ORDER BY dateEpochDay ASC, startTimeMinutes ASC")
    fun observeAll(): Flow<List<CalendarItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: CalendarItemEntity): Long

    @Update
    suspend fun update(item: CalendarItemEntity)

    @Delete
    suspend fun delete(item: CalendarItemEntity)
}

@Dao
interface OccurrenceCompletionDao {
    @Query("SELECT * FROM occurrence_completions")
    fun observeAll(): Flow<List<OccurrenceCompletionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: OccurrenceCompletionEntity)

    @Query("DELETE FROM occurrence_completions WHERE itemId = :itemId AND occurrenceEpochDay = :epochDay")
    suspend fun delete(itemId: Long, epochDay: Long)
}
