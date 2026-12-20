package com.example.data

import com.example.alarms.AlarmScheduler
import com.example.util.DateUtils
import kotlinx.coroutines.flow.Flow

class BaseLayerRepository(
    private val db: AppDatabase,
    private val prefs: PreferencesManager,
    private val alarmScheduler: AlarmScheduler
) {
    private val backupManager = BackupManager(db, prefs)

    val preferencesFlow: Flow<AppPreferences> = prefs.preferencesFlow
    val anchorsFlow: Flow<List<DailyAnchorEntity>> = db.dailyAnchorDao().observeAll()
    val catchUpFlow: Flow<List<CatchUpItemEntity>> = db.catchUpDao().observeAll()
    val alarmsFlow: Flow<List<AlarmEntity>> = db.alarmDao().observeAll()
    val notesFlow: Flow<List<NoteEntity>> = db.noteDao().observeAll()
    val consistencyEventsFlow: Flow<List<ConsistencyEventEntity>> = db.consistencyEventDao().observeAll()

    fun observeCompletionsForDate(dateIso: String): Flow<List<AnchorCompletionEntity>> =
        db.anchorCompletionDao().observeByDate(dateIso)

    suspend fun initializeAndRollover() {
        StarterDataSeeder.seedIfEmpty(db, prefs)
        performCatchUpRolloverIfNeeded()
        val p = prefs.getOnce()
        alarmScheduler.ensureNotificationChannel()
        alarmScheduler.syncAllAlarms(db.alarmDao().getAllOnce(), p.examPauseMode)
    }

    suspend fun performCatchUpRolloverIfNeeded() {
        val currentPrefs = prefs.getOnce()
        val today = DateUtils.todayIso()
        val last = currentPrefs.lastRolloverDateIso
        if (last.isBlank()) {
            prefs.setLastRolloverDate(today)
            return
        }
        if (last == today) return

        if (!currentPrefs.examPauseMode) {
            val missedDates = DateUtils.datesBetweenExclusiveStartInclusiveEnd(last, DateUtils.isoFromOffsetDays(-1, today))
            val recapAnchors = db.dailyAnchorDao().getAllOnce().filter { it.autoRolloverToWeekend }
            for (day in missedDates) {
                if (DateUtils.isWeekend(day)) continue
                for (anchor in recapAnchors) {
                    val completed = db.anchorCompletionDao().find(anchor.id, day) != null
                    val alreadyQueued = db.catchUpDao().countForAnchorDate(anchor.id, day) > 0
                    if (!completed && !alreadyQueued) {
                        db.catchUpDao().insert(
                            CatchUpItemEntity(
                                title = "${anchor.title} (${DateUtils.formatShortDate(day)})",
                                subtitle = "Rolled over gently from earlier this week",
                                sourceAnchorId = anchor.id,
                                originDateIso = day,
                                targetDay = CatchUpTargetDay.SAT.key,
                                isCompleted = false
                            )
                        )
                    }
                }
            }
            recomputeAndSaveGymStreak(today)
        }
        prefs.setLastRolloverDate(today)
    }

    suspend fun recomputeAndSaveGymStreak(todayIso: String = DateUtils.todayIso()) {
        val p = prefs.getOnce()
        if (p.examPauseMode) return
        val dates = db.anchorCompletionDao().getGymCompletionDatesDesc().toSet()
        var streak = 0
        var cursor = todayIso
        if (!dates.contains(cursor)) {
            cursor = DateUtils.isoFromOffsetDays(-1, todayIso)
        }
        while (dates.contains(cursor)) {
            streak++
            cursor = DateUtils.isoFromOffsetDays(-1, cursor)
        }
        prefs.setGymStreakCount(streak)
    }

    // ---- Preferences / Pause Mode ----
    suspend fun setExamPauseMode(enabled: Boolean) {
        val current = prefs.getOnce()
        val freezeValue = current.gymStreakCount
        prefs.setExamPauseMode(enabled, freezeValue)
        val alarms = db.alarmDao().getAllOnce()
        alarmScheduler.syncAllAlarms(alarms, enabled)
    }

    suspend fun setAccentPreset(key: String) = prefs.setAccentPreset(key)

    suspend fun setDefaultSnoozeMinutes(minutes: Int) = prefs.setDefaultSnoozeMinutes(minutes)

    // ---- Daily Anchors / Habits ----
    suspend fun toggleAnchorCompletion(anchor: DailyAnchorEntity, dateIso: String = DateUtils.todayIso()) {
        val existing = db.anchorCompletionDao().find(anchor.id, dateIso)
        if (existing != null) {
            db.anchorCompletionDao().delete(anchor.id, dateIso)
        } else {
            db.anchorCompletionDao().insert(AnchorCompletionEntity(anchor.id, dateIso))
            val eventType = if (anchor.anchorType == AnchorType.RECAP.key) "RECAP" else "ANCHOR"
            db.consistencyEventDao().insert(ConsistencyEventEntity(dateIso = dateIso, eventType = eventType, refId = anchor.id))
        }
        if (anchor.tracksGymStreak) {
            recomputeAndSaveGymStreak(dateIso)
        }
    }

    suspend fun saveAnchor(anchor: DailyAnchorEntity) {
        if (anchor.id == 0L) {
            val nextSort = db.dailyAnchorDao().getAllOnce().size
            db.dailyAnchorDao().insert(anchor.copy(sortOrder = nextSort))
        } else {
            db.dailyAnchorDao().update(anchor)
        }
    }

    suspend fun deleteAnchor(anchor: DailyAnchorEntity) {
        db.dailyAnchorDao().delete(anchor)
    }

    // ---- Weekend Catch-Up Queue ----
    suspend fun moveAnchorToWeekendCatchUp(anchor: DailyAnchorEntity, dateIso: String = DateUtils.todayIso()): Boolean {
        val already = db.catchUpDao().countForAnchorDate(anchor.id, dateIso) > 0
        if (already) return false
        db.catchUpDao().insert(
            CatchUpItemEntity(
                title = "${anchor.title} (${DateUtils.formatShortDate(dateIso)})",
                subtitle = "Saved for calm weekend consolidation",
                sourceAnchorId = anchor.id,
                originDateIso = dateIso,
                targetDay = CatchUpTargetDay.SAT.key,
                isCompleted = false
            )
        )
        return true
    }

    suspend fun toggleCatchUpCompleted(item: CatchUpItemEntity) {
        val newState = !item.isCompleted
        db.catchUpDao().update(item.copy(isCompleted = newState))
        if (newState) {
            db.consistencyEventDao().insert(
                ConsistencyEventEntity(dateIso = DateUtils.todayIso(), eventType = "CATCHUP", refId = item.id)
            )
        }
    }

    suspend fun rescheduleCatchUpDay(item: CatchUpItemEntity, targetDay: CatchUpTargetDay) {
        db.catchUpDao().update(item.copy(targetDay = targetDay.key))
    }

    suspend fun deleteCatchUpItem(item: CatchUpItemEntity) = db.catchUpDao().delete(item)

    // ---- Alarms ----
    suspend fun saveAlarm(alarm: AlarmEntity) {
        val currentPrefs = prefs.getOnce()
        val finalAlarm = if (alarm.id == 0L) {
            val id = db.alarmDao().insert(
                alarm.copy(
                    intervalAnchorDateIso = alarm.intervalAnchorDateIso.ifBlank { DateUtils.todayIso() }
                )
            )
            alarm.copy(id = id)
        } else {
            db.alarmDao().update(alarm)
            alarm
        }
        val shouldSchedule = finalAlarm.isEnabled && (!currentPrefs.examPauseMode || finalAlarm.keepDuringExamPause)
        if (shouldSchedule) alarmScheduler.schedule(finalAlarm) else alarmScheduler.cancel(finalAlarm.id)
    }

    suspend fun toggleAlarmEnabled(alarm: AlarmEntity, enabled: Boolean) {
        saveAlarm(alarm.copy(isEnabled = enabled))
    }

    suspend fun toggleAlarmKeepInExamPause(alarm: AlarmEntity, keep: Boolean) {
        saveAlarm(alarm.copy(keepDuringExamPause = keep))
    }

    suspend fun deleteAlarm(alarm: AlarmEntity) {
        alarmScheduler.cancel(alarm.id)
        db.alarmDao().delete(alarm)
    }

    suspend fun findAlarmById(id: Long): AlarmEntity? = db.alarmDao().findById(id)

    suspend fun scheduleAlarmSnooze(alarm: AlarmEntity) {
        alarmScheduler.scheduleSnooze(
            alarmId = alarm.id,
            label = alarm.label,
            category = alarm.category,
            snoozeMinutes = alarm.snoozeMinutes,
            soundEnabled = alarm.soundEnabled,
            vibrationEnabled = alarm.vibrationEnabled,
            dismissChallenge = alarm.dismissChallenge,
            challengeDifficulty = alarm.challengeDifficulty
        )
    }

    suspend fun recordAlarmChallengeSolved(alarmId: Long) {
        db.consistencyEventDao().insert(
            ConsistencyEventEntity(dateIso = DateUtils.todayIso(), eventType = "ALARM_SOLVED", refId = alarmId)
        )
    }

    // ---- Freeform Notes ----
    suspend fun saveNote(note: NoteEntity): Long {
        val now = System.currentTimeMillis()
        return if (note.id == 0L) {
            val id = db.noteDao().insert(note.copy(createdAtMillis = now, updatedAtMillis = now))
            db.consistencyEventDao().insert(
                ConsistencyEventEntity(dateIso = DateUtils.todayIso(), eventType = "NOTE", refId = id)
            )
            id
        } else {
            db.noteDao().update(note.copy(updatedAtMillis = now))
            note.id
        }
    }

    suspend fun toggleNotePin(note: NoteEntity) {
        db.noteDao().update(note.copy(isPinned = !note.isPinned))
    }

    suspend fun deleteNote(note: NoteEntity) {
        db.noteDao().delete(note)
    }

    // ---- Backup & Reset ----
    suspend fun exportBackupJson(): String = backupManager.exportJson()

    suspend fun importBackupJson(rawJson: String): Result<LevelUpBackup> {
        val result = backupManager.importJson(rawJson)
        if (result.isSuccess) {
            val p = prefs.getOnce()
            alarmScheduler.syncAllAlarms(db.alarmDao().getAllOnce(), p.examPauseMode)
        }
        return result
    }

    suspend fun resetToDefaults() {
        val oldAlarms = db.alarmDao().getAllOnce()
        oldAlarms.forEach { alarmScheduler.cancel(it.id) }
        StarterDataSeeder.seedFreshDefaults(db, prefs)
        val p = prefs.getOnce()
        alarmScheduler.syncAllAlarms(db.alarmDao().getAllOnce(), p.examPauseMode)
    }
}
