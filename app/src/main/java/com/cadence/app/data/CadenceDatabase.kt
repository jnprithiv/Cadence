package com.cadence.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        CategoryEntity::class,
        CalendarItemEntity::class,
        OccurrenceCompletionEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class CadenceDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun calendarItemDao(): CalendarItemDao
    abstract fun occurrenceCompletionDao(): OccurrenceCompletionDao

    companion object {
        @Volatile
        private var INSTANCE: CadenceDatabase? = null

        fun getInstance(context: Context): CadenceDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    CadenceDatabase::class.java,
                    "cadence.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
