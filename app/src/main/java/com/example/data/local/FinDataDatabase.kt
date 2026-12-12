package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        LessonEntity::class,
        LessonProgressEntity::class,
        StreakStateEntity::class,
        CheckedRedFlagEntity::class,
        TrackExerciseProgressEntity::class,
        MentorMessageEntity::class,
        VerifiedSourceCacheEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class FinDataDatabase : RoomDatabase() {
    abstract fun lessonDao(): LessonDao
    abstract fun progressDao(): ProgressDao
    abstract fun streakDao(): StreakDao
    abstract fun checkedRedFlagDao(): CheckedRedFlagDao
    abstract fun trackExerciseProgressDao(): TrackExerciseProgressDao
    abstract fun mentorMessageDao(): MentorMessageDao
    abstract fun verifiedSourceCacheDao(): VerifiedSourceCacheDao

    companion object {
        @Volatile
        private var INSTANCE: FinDataDatabase? = null

        val MIGRATION_3_4: Migration = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `track_exercise_progress` (
                        `exerciseId` TEXT NOT NULL,
                        `trackId` TEXT NOT NULL,
                        `stage` TEXT NOT NULL,
                        `completed` INTEGER NOT NULL,
                        `attempts` INTEGER NOT NULL,
                        `hintsUsed` INTEGER NOT NULL,
                        `bestCode` TEXT,
                        `completedAt` INTEGER,
                        PRIMARY KEY(`exerciseId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `mentor_messages` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `sessionId` TEXT NOT NULL,
                        `role` TEXT NOT NULL,
                        `rawPrompt` TEXT NOT NULL,
                        `structuredResponseJson` TEXT,
                        `verificationTier` TEXT,
                        `citationsJson` TEXT,
                        `sqlVerified` INTEGER NOT NULL,
                        `savedLessonId` TEXT,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_mentor_messages_sessionId` ON `mentor_messages` (`sessionId`)"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `verified_source_cache` (
                        `queryHash` TEXT NOT NULL,
                        `normalizedQuery` TEXT NOT NULL,
                        `answerJson` TEXT NOT NULL,
                        `groundingMetadataJson` TEXT,
                        `fetchedAt` INTEGER NOT NULL,
                        `expiresAt` INTEGER NOT NULL,
                        PRIMARY KEY(`queryHash`)
                    )
                    """.trimIndent()
                )
                ensureRagTables(db)
            }
        }

        internal fun isFts5Supported(db: SupportSQLiteDatabase): Boolean {
            return runCatching {
                db.query("PRAGMA compile_options").use { cursor ->
                    while (cursor.moveToNext()) {
                        if (cursor.getString(0).equals("ENABLE_FTS5", ignoreCase = true)) {
                            return@runCatching true
                        }
                    }
                    false
                }
            }.getOrDefault(false)
        }

        internal fun hasFts5Table(db: SupportSQLiteDatabase): Boolean {
            return runCatching {
                db.query(
                    "SELECT 1 FROM sqlite_master WHERE type = 'table' AND name = 'kb_chunks_fts' LIMIT 1"
                ).use { cursor ->
                    cursor.moveToFirst()
                }
            }.getOrDefault(false)
        }

        internal fun ensureRagTables(db: SupportSQLiteDatabase) {
            // Only create FTS5 virtual table when SQLite was compiled with ENABLE_FTS5 (avoids E/SQLiteLog aborts on stock Android)
            if (isFts5Supported(db)) {
                runCatching {
                    db.execSQL(
                        """
                        CREATE VIRTUAL TABLE IF NOT EXISTS kb_chunks_fts USING fts5(
                            chunkId UNINDEXED,
                            sourceLessonId UNINDEXED,
                            title,
                            body,
                            tags,
                            tokenize='unicode61 remove_diacritics 2'
                        )
                        """.trimIndent()
                    )
                }
            }
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS kb_chunks_plain (
                    chunkId TEXT NOT NULL PRIMARY KEY,
                    sourceLessonId TEXT NOT NULL,
                    title TEXT NOT NULL,
                    body TEXT NOT NULL,
                    tags TEXT NOT NULL
                )
                """.trimIndent()
            )
        }

        private val databaseCallback = object : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                ensureRagTables(db)
            }
        }

        fun getInstance(context: Context): FinDataDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FinDataDatabase::class.java,
                    "findata_gym.db"
                )
                    .addMigrations(MIGRATION_3_4)
                    .addCallback(databaseCallback)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
