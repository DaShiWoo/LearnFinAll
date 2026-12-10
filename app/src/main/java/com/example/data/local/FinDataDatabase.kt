package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        LessonEntity::class,
        LessonProgressEntity::class,
        StreakStateEntity::class,
        CheckedRedFlagEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class FinDataDatabase : RoomDatabase() {
    abstract fun lessonDao(): LessonDao
    abstract fun progressDao(): ProgressDao
    abstract fun streakDao(): StreakDao
    abstract fun checkedRedFlagDao(): CheckedRedFlagDao

    companion object {
        @Volatile
        private var INSTANCE: FinDataDatabase? = null

        fun getInstance(context: Context): FinDataDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FinDataDatabase::class.java,
                    "findata_gym.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
