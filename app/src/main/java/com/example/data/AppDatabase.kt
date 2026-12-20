package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        DailyAnchorEntity::class,
        AnchorCompletionEntity::class,
        CatchUpItemEntity::class,
        AlarmEntity::class,
        NoteEntity::class,
        ConsistencyEventEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dailyAnchorDao(): DailyAnchorDao
    abstract fun anchorCompletionDao(): AnchorCompletionDao
    abstract fun catchUpDao(): CatchUpDao
    abstract fun alarmDao(): AlarmDao
    abstract fun noteDao(): NoteDao
    abstract fun consistencyEventDao(): ConsistencyEventDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `notes` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `content` TEXT NOT NULL,
                        `tag` TEXT NOT NULL,
                        `accentColor` TEXT NOT NULL,
                        `isPinned` INTEGER NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("ALTER TABLE `alarms` ADD COLUMN `dismissChallenge` TEXT NOT NULL DEFAULT 'MATH'")
                db.execSQL("ALTER TABLE `alarms` ADD COLUMN `challengeDifficulty` INTEGER NOT NULL DEFAULT 1")
                db.execSQL("DROP TABLE IF EXISTS `session_cards`")
                db.execSQL("DROP TABLE IF EXISTS `subject_modules`")
                db.execSQL("DROP TABLE IF EXISTS `subjects`")
                db.execSQL("DROP TABLE IF EXISTS `lab_experiments`")
                db.execSQL("DROP TABLE IF EXISTS `labs`")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "baselayer.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
