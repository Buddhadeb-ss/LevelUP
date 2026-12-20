package com.example.data

import androidx.room.withTransaction
import com.example.util.DateUtils

object StarterDataSeeder {

    suspend fun seedIfEmpty(db: AppDatabase, prefs: PreferencesManager) {
        val currentPrefs = prefs.getOnce()
        val hasAnchors = db.dailyAnchorDao().getAllOnce().isNotEmpty()
        val hasNotes = db.noteDao().getAllOnce().isNotEmpty()

        if (!currentPrefs.hasSeeded && !hasAnchors && !hasNotes) {
            seedFreshDefaults(db, prefs)
        } else if (!hasNotes) {
            // Friendly starter notes after upgrading from v1
            seedStarterNotesOnly(db)
        }
    }

    private suspend fun seedStarterNotesOnly(db: AppDatabase) {
        val now = System.currentTimeMillis()
        db.noteDao().insertAll(
            listOf(
                NoteEntity(
                    title = "Welcome to LevelUP Notes",
                    content = "Write and keep anything you want here — ideas, study summaries, grocery lists, formulas, links, or random thoughts.\n\n☐ Tap any note to edit freely\n☐ Pin your favorites to keep them on top\n☐ Pick a color strip or add any tag",
                    tag = "Personal",
                    accentColor = NoteAccent.EMERALD.key,
                    isPinned = true,
                    createdAtMillis = now - 3600_000L,
                    updatedAtMillis = now - 600_000L
                ),
                NoteEntity(
                    title = "Quick Exam Checklist",
                    content = "☐ Revise key theorems & edge cases\n☐ Charge calculator & pack extra pen\n☐ Sleep at least 7 hours before morning paper",
                    tag = "Study",
                    accentColor = NoteAccent.AMBER.key,
                    isPinned = true,
                    createdAtMillis = now - 7200_000L,
                    updatedAtMillis = now - 1800_000L
                ),
                NoteEntity(
                    title = "Weekend Ideas & Goals",
                    content = "• Clean up desk & organize workspace\n• Long walk or outdoor cardio\n• Try cooking a new high-protein dinner",
                    tag = "Ideas",
                    accentColor = NoteAccent.CYAN.key,
                    isPinned = false,
                    createdAtMillis = now - 86400_000L,
                    updatedAtMillis = now - 86400_000L
                )
            )
        )
    }

    suspend fun seedFreshDefaults(db: AppDatabase, prefs: PreferencesManager) {
        val today = DateUtils.todayIso()
        val yesterday = DateUtils.isoFromOffsetDays(-1, today)
        val twoDaysAgo = DateUtils.isoFromOffsetDays(-2, today)
        val threeDaysAgo = DateUtils.isoFromOffsetDays(-3, today)
        val fourDaysAgo = DateUtils.isoFromOffsetDays(-4, today)

        db.withTransaction {
            db.consistencyEventDao().deleteAll()
            db.noteDao().deleteAll()
            db.alarmDao().deleteAll()
            db.catchUpDao().deleteAll()
            db.anchorCompletionDao().deleteAll()
            db.dailyAnchorDao().deleteAll()

            // 1. Starter Daily Anchors / Habits
            val gymId = db.dailyAnchorDao().insert(
                DailyAnchorEntity(
                    title = "Gym Right After College",
                    subtitle = "No sitting down at desk before workout",
                    hour = 17,
                    minute = 30,
                    iconKey = "gym",
                    anchorType = AnchorType.GYM.key,
                    tracksGymStreak = true,
                    autoRolloverToWeekend = false,
                    sortOrder = 0
                )
            )
            val recapId = db.dailyAnchorDao().insert(
                DailyAnchorEntity(
                    title = "5-Min Post-Class Recap",
                    subtitle = "Jot down key takeaways in Notes",
                    hour = 19,
                    minute = 45,
                    iconKey = "recap",
                    anchorType = AnchorType.RECAP.key,
                    tracksGymStreak = false,
                    autoRolloverToWeekend = true,
                    sortOrder = 1
                )
            )
            val waterId = db.dailyAnchorDao().insert(
                DailyAnchorEntity(
                    title = "Read 15 Pages Before Sleep",
                    subtitle = "Phone on silent across the room",
                    hour = 22,
                    minute = 15,
                    iconKey = "book",
                    anchorType = AnchorType.CUSTOM.key,
                    tracksGymStreak = false,
                    autoRolloverToWeekend = false,
                    sortOrder = 2
                )
            )

            listOf(fourDaysAgo, threeDaysAgo, twoDaysAgo, yesterday).forEach { day ->
                db.anchorCompletionDao().insert(AnchorCompletionEntity(gymId, day))
                db.consistencyEventDao().insert(ConsistencyEventEntity(dateIso = day, eventType = "ANCHOR", refId = gymId))
            }
            listOf(fourDaysAgo, twoDaysAgo).forEach { day ->
                db.anchorCompletionDao().insert(AnchorCompletionEntity(recapId, day))
                db.consistencyEventDao().insert(ConsistencyEventEntity(dateIso = day, eventType = "RECAP", refId = recapId))
            }
            db.anchorCompletionDao().insert(AnchorCompletionEntity(waterId, yesterday))
            db.consistencyEventDao().insert(ConsistencyEventEntity(dateIso = yesterday, eventType = "ANCHOR", refId = waterId))

            // 2. Calm Weekend Catch-Up Queue
            db.catchUpDao().insertAll(
                listOf(
                    CatchUpItemEntity(
                        title = "5-Min Post-Class Recap (Earlier this week)",
                        subtitle = "Skipped gently · catch up calmly on Saturday",
                        sourceAnchorId = recapId,
                        originDateIso = threeDaysAgo,
                        targetDay = CatchUpTargetDay.SAT.key,
                        isCompleted = false
                    )
                )
            )

            // 3. Starter Alarms with Interactive Dismiss Challenges
            db.alarmDao().insertAll(
                listOf(
                    AlarmEntity(
                        label = "Morning Wake Up",
                        hour = 7,
                        minute = 0,
                        repeatMode = RepeatMode.WEEKLY_DAYS.key,
                        weeklyDaysMask = 31, // Mon-Fri
                        soundEnabled = true,
                        vibrationEnabled = true,
                        snoozeMinutes = 5,
                        category = AlarmCategory.WAKE.key,
                        isEnabled = true,
                        keepDuringExamPause = true,
                        dismissChallenge = DismissChallenge.TILES.key,
                        challengeDifficulty = 1
                    ),
                    AlarmEntity(
                        label = "Leave for Gym (Post-College)",
                        hour = 17,
                        minute = 15,
                        repeatMode = RepeatMode.WEEKLY_DAYS.key,
                        weeklyDaysMask = 31, // Mon-Fri
                        soundEnabled = true,
                        vibrationEnabled = true,
                        snoozeMinutes = 10,
                        category = AlarmCategory.GYM.key,
                        isEnabled = true,
                        keepDuringExamPause = false,
                        dismissChallenge = DismissChallenge.MATH.key,
                        challengeDifficulty = 1
                    ),
                    AlarmEntity(
                        label = "Evening Recap & Notes",
                        hour = 19,
                        minute = 45,
                        repeatMode = RepeatMode.WEEKLY_DAYS.key,
                        weeklyDaysMask = 127, // Every day
                        soundEnabled = true,
                        vibrationEnabled = true,
                        snoozeMinutes = 10,
                        category = AlarmCategory.RECAP.key,
                        isEnabled = true,
                        keepDuringExamPause = false,
                        dismissChallenge = DismissChallenge.RANDOM.key,
                        challengeDifficulty = 1
                    ),
                    AlarmEntity(
                        label = "Weekend Deep Reset",
                        hour = 10,
                        minute = 30,
                        repeatMode = RepeatMode.WEEKLY_DAYS.key,
                        weeklyDaysMask = (1 shl 5) or (1 shl 6), // Sat/Sun
                        soundEnabled = true,
                        vibrationEnabled = false,
                        snoozeMinutes = 15,
                        category = AlarmCategory.HABIT.key,
                        isEnabled = true,
                        keepDuringExamPause = false,
                        dismissChallenge = DismissChallenge.MATH.key,
                        challengeDifficulty = 2
                    )
                )
            )

            // 4. Freeform Starter Notes
            seedStarterNotesOnly(db)
        }

        prefs.restoreAll(
            AppPreferences(
                examPauseMode = false,
                accentPreset = "emerald",
                defaultSnoozeMinutes = 10,
                gymStreakCount = 4,
                gymStreakFrozenValue = 4,
                lastRolloverDateIso = today,
                hasSeeded = true
            )
        )
    }
}
