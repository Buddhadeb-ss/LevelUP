package com.example.alarms

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import com.example.R
import com.example.data.AlarmEntity
import com.example.data.DismissChallenge
import com.example.data.RepeatMode
import com.example.util.DateUtils
import java.util.Calendar

class AlarmScheduler(private val context: Context) {

    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val audioAttrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.alarm_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.alarm_channel_desc)
                enableVibration(true)
                setSound(soundUri, audioAttrs)
            }
            manager.createNotificationChannel(channel)

            val quietChannel = NotificationChannel(
                CHANNEL_QUIET_ID,
                "${context.getString(R.string.alarm_channel_name)} (Silent)",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Silent scheduled reminders"
                enableVibration(true)
                setSound(null, null)
            }
            manager.createNotificationChannel(quietChannel)
        }
    }

    fun syncAllAlarms(alarms: List<AlarmEntity>, examPauseMode: Boolean) {
        alarms.forEach { alarm ->
            val shouldRun = alarm.isEnabled && (!examPauseMode || alarm.keepDuringExamPause)
            if (shouldRun) {
                schedule(alarm)
            } else {
                cancel(alarm.id)
            }
        }
    }

    fun schedule(alarm: AlarmEntity) {
        val triggerAt = computeNextTriggerMillis(alarm) ?: return
        val pendingIntent = buildTriggerPendingIntent(alarm)
        scheduleInternal(triggerAt, pendingIntent)
    }

    fun scheduleSnooze(
        alarmId: Long,
        label: String,
        category: String,
        snoozeMinutes: Int,
        soundEnabled: Boolean,
        vibrationEnabled: Boolean,
        dismissChallenge: String = DismissChallenge.MATH.key,
        challengeDifficulty: Int = 1
    ) {
        val triggerAt = System.currentTimeMillis() + (snoozeMinutes * 60_000L)
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = ACTION_TRIGGER_ALARM
            putExtra(EXTRA_ALARM_ID, alarmId)
            putExtra(EXTRA_ALARM_LABEL, label)
            putExtra(EXTRA_ALARM_CATEGORY, category)
            putExtra(EXTRA_SNOOZE_MINUTES, snoozeMinutes)
            putExtra(EXTRA_SOUND_ENABLED, soundEnabled)
            putExtra(EXTRA_VIBRATION_ENABLED, vibrationEnabled)
            putExtra(EXTRA_DISMISS_CHALLENGE, dismissChallenge)
            putExtra(EXTRA_CHALLENGE_DIFFICULTY, challengeDifficulty)
            putExtra(EXTRA_IS_SNOOZE, true)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            (alarmId.toInt() * 10) + 7,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleInternal(triggerAt, pi)
    }

    fun cancel(alarmId: Long) {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = ACTION_TRIGGER_ALARM
        }
        val pi = PendingIntent.getBroadcast(
            context,
            alarmId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pi)
    }

    private fun scheduleInternal(triggerAtMillis: Long, pendingIntent: PendingIntent) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
                } else {
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
                }
            } else {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        }
    }

    private fun buildTriggerPendingIntent(alarm: AlarmEntity): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = ACTION_TRIGGER_ALARM
            putExtra(EXTRA_ALARM_ID, alarm.id)
            putExtra(EXTRA_ALARM_LABEL, alarm.label)
            putExtra(EXTRA_ALARM_CATEGORY, alarm.category)
            putExtra(EXTRA_SNOOZE_MINUTES, alarm.snoozeMinutes)
            putExtra(EXTRA_SOUND_ENABLED, alarm.soundEnabled)
            putExtra(EXTRA_VIBRATION_ENABLED, alarm.vibrationEnabled)
            putExtra(EXTRA_DISMISS_CHALLENGE, alarm.dismissChallenge)
            putExtra(EXTRA_CHALLENGE_DIFFICULTY, alarm.challengeDifficulty)
            putExtra(EXTRA_IS_SNOOZE, false)
        }
        return PendingIntent.getBroadcast(
            context,
            alarm.id.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun computeNextTriggerMillis(alarm: AlarmEntity, nowMillis: Long = System.currentTimeMillis()): Long? {
        val now = Calendar.getInstance().apply { timeInMillis = nowMillis }
        return if (alarm.repeatMode == RepeatMode.INTERVAL_DAYS.key) {
            val step = alarm.intervalDays.coerceAtLeast(1)
            val anchorIso = alarm.intervalAnchorDateIso.ifBlank { DateUtils.todayIso() }
            val candidate = DateUtils.parseIsoToCalendar(anchorIso).apply {
                set(Calendar.HOUR_OF_DAY, alarm.hour)
                set(Calendar.MINUTE, alarm.minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            var safety = 0
            while (candidate.timeInMillis <= now.timeInMillis + 5_000L && safety < 1000) {
                candidate.add(Calendar.DAY_OF_YEAR, step)
                safety++
            }
            candidate.timeInMillis
        } else {
            val mask = if (alarm.weeklyDaysMask == 0) 127 else alarm.weeklyDaysMask
            val candidate = Calendar.getInstance().apply {
                timeInMillis = nowMillis
                set(Calendar.HOUR_OF_DAY, alarm.hour)
                set(Calendar.MINUTE, alarm.minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            for (dayOffset in 0..7) {
                val monIdx = DateUtils.calendarDayToMonIndex(candidate.get(Calendar.DAY_OF_WEEK))
                val matchesDay = (mask and (1 shl monIdx)) != 0
                if (matchesDay && candidate.timeInMillis > now.timeInMillis + 5_000L) {
                    return candidate.timeInMillis
                }
                candidate.add(Calendar.DAY_OF_YEAR, 1)
            }
            null
        }
    }

    companion object {
        const val CHANNEL_ID = "levelup_alarms_high"
        const val CHANNEL_QUIET_ID = "levelup_alarms_quiet"
        const val ACTION_TRIGGER_ALARM = "com.example.levelup.ACTION_TRIGGER_ALARM"
        const val ACTION_SNOOZE_ALARM = "com.example.levelup.ACTION_SNOOZE_ALARM"
        const val ACTION_DISMISS_ALARM = "com.example.levelup.ACTION_DISMISS_ALARM"

        const val EXTRA_ALARM_ID = "extra_alarm_id"
        const val EXTRA_ALARM_LABEL = "extra_alarm_label"
        const val EXTRA_ALARM_CATEGORY = "extra_alarm_category"
        const val EXTRA_SNOOZE_MINUTES = "extra_snooze_minutes"
        const val EXTRA_SOUND_ENABLED = "extra_sound_enabled"
        const val EXTRA_VIBRATION_ENABLED = "extra_vibration_enabled"
        const val EXTRA_DISMISS_CHALLENGE = "extra_dismiss_challenge"
        const val EXTRA_CHALLENGE_DIFFICULTY = "extra_challenge_difficulty"
        const val EXTRA_IS_SNOOZE = "extra_is_snooze"
    }
}
