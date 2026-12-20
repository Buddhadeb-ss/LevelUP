package com.example.data

import androidx.room.withTransaction
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

@JsonClass(generateAdapter = true)
data class LevelUpBackup(
    val schemaVersion: Int = 2,
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val preferences: AppPreferences = AppPreferences(),
    val dailyAnchors: List<DailyAnchorEntity> = emptyList(),
    val anchorCompletions: List<AnchorCompletionEntity> = emptyList(),
    val catchUpItems: List<CatchUpItemEntity> = emptyList(),
    val alarms: List<AlarmEntity> = emptyList(),
    val notes: List<NoteEntity> = emptyList(),
    val consistencyEvents: List<ConsistencyEventEntity> = emptyList()
)

class BackupManager(
    private val db: AppDatabase,
    private val prefs: PreferencesManager
) {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val adapter = moshi.adapter(LevelUpBackup::class.java).indent("  ")

    suspend fun exportJson(): String {
        val snapshot = LevelUpBackup(
            schemaVersion = 2,
            exportedAtMillis = System.currentTimeMillis(),
            preferences = prefs.getOnce(),
            dailyAnchors = db.dailyAnchorDao().getAllOnce(),
            anchorCompletions = db.anchorCompletionDao().getAllOnce(),
            catchUpItems = db.catchUpDao().getAllOnce(),
            alarms = db.alarmDao().getAllOnce(),
            notes = db.noteDao().getAllOnce(),
            consistencyEvents = db.consistencyEventDao().getAllOnce()
        )
        return adapter.toJson(snapshot)
    }

    suspend fun importJson(rawJson: String): Result<LevelUpBackup> {
        return try {
            val backup = adapter.fromJson(rawJson)
                ?: return Result.failure(IllegalArgumentException("Backup file is empty or unreadable."))
            if (backup.schemaVersion > 2) {
                return Result.failure(IllegalArgumentException("Unsupported backup version ${backup.schemaVersion}."))
            }
            db.withTransaction {
                db.consistencyEventDao().deleteAll()
                db.noteDao().deleteAll()
                db.alarmDao().deleteAll()
                db.catchUpDao().deleteAll()
                db.anchorCompletionDao().deleteAll()
                db.dailyAnchorDao().deleteAll()

                if (backup.dailyAnchors.isNotEmpty()) db.dailyAnchorDao().insertAll(backup.dailyAnchors)
                if (backup.anchorCompletions.isNotEmpty()) db.anchorCompletionDao().insertAll(backup.anchorCompletions)
                if (backup.catchUpItems.isNotEmpty()) db.catchUpDao().insertAll(backup.catchUpItems)
                if (backup.alarms.isNotEmpty()) db.alarmDao().insertAll(backup.alarms)
                if (backup.notes.isNotEmpty()) db.noteDao().insertAll(backup.notes)
                if (backup.consistencyEvents.isNotEmpty()) db.consistencyEventDao().insertAll(backup.consistencyEvents)
            }
            prefs.restoreAll(backup.preferences.copy(hasSeeded = true))
            Result.success(backup)
        } catch (e: Exception) {
            Result.failure(IllegalArgumentException("Invalid LevelUP backup JSON: ${e.message ?: "parse error"}"))
        }
    }
}
