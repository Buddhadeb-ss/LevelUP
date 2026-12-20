package com.example.alarms

import android.Manifest
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.BaseLayerApplication
import com.example.MainActivity
import com.example.R
import com.example.data.AlarmCategory
import com.example.data.DismissChallenge
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val alarmId = intent.getLongExtra(AlarmScheduler.EXTRA_ALARM_ID, 0L)
        val label = intent.getStringExtra(AlarmScheduler.EXTRA_ALARM_LABEL) ?: "LevelUP Alarm"
        val categoryKey = intent.getStringExtra(AlarmScheduler.EXTRA_ALARM_CATEGORY) ?: AlarmCategory.CUSTOM.key
        val snoozeMinutes = intent.getIntExtra(AlarmScheduler.EXTRA_SNOOZE_MINUTES, 10)
        val soundEnabled = intent.getBooleanExtra(AlarmScheduler.EXTRA_SOUND_ENABLED, true)
        val vibrationEnabled = intent.getBooleanExtra(AlarmScheduler.EXTRA_VIBRATION_ENABLED, true)
        val challengeKey = intent.getStringExtra(AlarmScheduler.EXTRA_DISMISS_CHALLENGE) ?: DismissChallenge.MATH.key
        val difficulty = intent.getIntExtra(AlarmScheduler.EXTRA_CHALLENGE_DIFFICULTY, 1)
        val isSnooze = intent.getBooleanExtra(AlarmScheduler.EXTRA_IS_SNOOZE, false)

        val pendingResult = goAsync()
        val app = context.applicationContext as? BaseLayerApplication
        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (app != null && !isSnooze && alarmId > 0L) {
                    val prefs = app.preferencesManager.getOnce()
                    val alarm = app.database.alarmDao().findById(alarmId)
                    if (alarm == null || !alarm.isEnabled || (prefs.examPauseMode && !alarm.keepDuringExamPause)) {
                        return@launch
                    }
                    app.alarmScheduler.schedule(alarm)
                }
                showReminderNotification(
                    context = context,
                    alarmId = alarmId,
                    label = label,
                    category = AlarmCategory.fromKey(categoryKey),
                    snoozeMinutes = snoozeMinutes,
                    soundEnabled = soundEnabled,
                    vibrationEnabled = vibrationEnabled,
                    dismissChallenge = DismissChallenge.fromKey(challengeKey),
                    difficulty = difficulty
                )
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class AlarmActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val alarmId = intent.getLongExtra(AlarmScheduler.EXTRA_ALARM_ID, 0L)
        val notificationId = alarmNotificationId(alarmId)
        NotificationManagerCompat.from(context).cancel(notificationId)

        if (intent.action == AlarmScheduler.ACTION_SNOOZE_ALARM) {
            val label = intent.getStringExtra(AlarmScheduler.EXTRA_ALARM_LABEL) ?: "LevelUP Alarm"
            val category = intent.getStringExtra(AlarmScheduler.EXTRA_ALARM_CATEGORY) ?: AlarmCategory.CUSTOM.key
            val snoozeMinutes = intent.getIntExtra(AlarmScheduler.EXTRA_SNOOZE_MINUTES, 10)
            val soundEnabled = intent.getBooleanExtra(AlarmScheduler.EXTRA_SOUND_ENABLED, true)
            val vibrationEnabled = intent.getBooleanExtra(AlarmScheduler.EXTRA_VIBRATION_ENABLED, true)
            val challengeKey = intent.getStringExtra(AlarmScheduler.EXTRA_DISMISS_CHALLENGE) ?: DismissChallenge.MATH.key
            val difficulty = intent.getIntExtra(AlarmScheduler.EXTRA_CHALLENGE_DIFFICULTY, 1)
            AlarmScheduler(context).scheduleSnooze(
                alarmId = alarmId,
                label = label,
                category = category,
                snoozeMinutes = snoozeMinutes,
                soundEnabled = soundEnabled,
                vibrationEnabled = vibrationEnabled,
                dismissChallenge = challengeKey,
                challengeDifficulty = difficulty
            )
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED
        ) {
            val pendingResult = goAsync()
            val app = context.applicationContext as? BaseLayerApplication
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    if (app != null) {
                        val prefs = app.preferencesManager.getOnce()
                        val alarms = app.database.alarmDao().getAllOnce()
                        app.alarmScheduler.ensureNotificationChannel()
                        app.alarmScheduler.syncAllAlarms(alarms, prefs.examPauseMode)
                    }
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}

fun alarmNotificationId(alarmId: Long): Int = (2000 + (alarmId % 10000)).toInt()

fun showReminderNotification(
    context: Context,
    alarmId: Long,
    label: String,
    category: AlarmCategory,
    snoozeMinutes: Int,
    soundEnabled: Boolean,
    vibrationEnabled: Boolean,
    dismissChallenge: DismissChallenge = DismissChallenge.MATH,
    difficulty: Int = 1
) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) return
    }

    val scheduler = AlarmScheduler(context)
    scheduler.ensureNotificationChannel()

    val openChallengeIntent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
        putExtra(AlarmScheduler.EXTRA_ALARM_LABEL, label)
        putExtra(AlarmScheduler.EXTRA_ALARM_CATEGORY, category.key)
        putExtra(AlarmScheduler.EXTRA_SNOOZE_MINUTES, snoozeMinutes)
        putExtra(AlarmScheduler.EXTRA_SOUND_ENABLED, soundEnabled)
        putExtra(AlarmScheduler.EXTRA_VIBRATION_ENABLED, vibrationEnabled)
        putExtra(AlarmScheduler.EXTRA_DISMISS_CHALLENGE, dismissChallenge.key)
        putExtra(AlarmScheduler.EXTRA_CHALLENGE_DIFFICULTY, difficulty)
    }
    val openChallengePendingIntent = PendingIntent.getActivity(
        context,
        alarmNotificationId(alarmId),
        openChallengeIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    val snoozeIntent = Intent(context, AlarmActionReceiver::class.java).apply {
        action = AlarmScheduler.ACTION_SNOOZE_ALARM
        putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
        putExtra(AlarmScheduler.EXTRA_ALARM_LABEL, label)
        putExtra(AlarmScheduler.EXTRA_ALARM_CATEGORY, category.key)
        putExtra(AlarmScheduler.EXTRA_SNOOZE_MINUTES, snoozeMinutes)
        putExtra(AlarmScheduler.EXTRA_SOUND_ENABLED, soundEnabled)
        putExtra(AlarmScheduler.EXTRA_VIBRATION_ENABLED, vibrationEnabled)
        putExtra(AlarmScheduler.EXTRA_DISMISS_CHALLENGE, dismissChallenge.key)
        putExtra(AlarmScheduler.EXTRA_CHALLENGE_DIFFICULTY, difficulty)
    }
    val snoozePendingIntent = PendingIntent.getBroadcast(
        context,
        alarmNotificationId(alarmId) + 10000,
        snoozeIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    val channelId = if (soundEnabled) AlarmScheduler.CHANNEL_ID else AlarmScheduler.CHANNEL_QUIET_ID
    val hasChallenge = dismissChallenge != DismissChallenge.NONE
    val subtitleText = if (hasChallenge) {
        "LevelUP · Solve ${dismissChallenge.label} to stop"
    } else {
        "LevelUP · ${category.label} Alarm"
    }

    val builder = NotificationCompat.Builder(context, channelId)
        .setSmallIcon(R.drawable.ic_launcher_foreground)
        .setContentTitle(label)
        .setContentText(subtitleText)
        .setPriority(if (soundEnabled) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)
        .setCategory(NotificationCompat.CATEGORY_ALARM)
        .setAutoCancel(!hasChallenge)
        .setOngoing(hasChallenge)
        .setContentIntent(openChallengePendingIntent)
        .addAction(0, "${context.getString(R.string.action_snooze)} ${snoozeMinutes}m", snoozePendingIntent)

    if (hasChallenge) {
        builder.addAction(0, context.getString(R.string.action_solve_to_stop), openChallengePendingIntent)
    } else {
        val dismissIntent = Intent(context, AlarmActionReceiver::class.java).apply {
            action = AlarmScheduler.ACTION_DISMISS_ALARM
            putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
        }
        val dismissPendingIntent = PendingIntent.getBroadcast(
            context,
            alarmNotificationId(alarmId) + 20000,
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        builder.addAction(0, context.getString(R.string.action_dismiss), dismissPendingIntent)
    }

    if (!vibrationEnabled) {
        builder.setVibrate(longArrayOf(0L))
    }

    try {
        NotificationManagerCompat.from(context).notify(alarmNotificationId(alarmId), builder.build())
    } catch (_: SecurityException) {
        // Ignored safely if user revoked notifications
    }
}
