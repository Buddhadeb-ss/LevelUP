package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.PauseCircle
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.AlarmCategory
import com.example.data.AlarmEntity
import com.example.data.DismissChallenge
import com.example.data.RepeatMode
import com.example.ui.BaseLayerUiState
import com.example.ui.components.BaseCard
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.ExamPausePill
import com.example.ui.components.StatusTagChip
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalBaseLayerColors
import com.example.util.DateUtils

@Composable
fun AlarmsScreen(
    state: BaseLayerUiState,
    onToggleExamPause: () -> Unit,
    onSaveAlarm: (AlarmEntity) -> Unit,
    onToggleAlarm: (AlarmEntity, Boolean) -> Unit,
    onToggleKeepInExamPause: (AlarmEntity, Boolean) -> Unit,
    onPreviewChallenge: (AlarmEntity) -> Unit,
    onDeleteAlarm: (AlarmEntity) -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = LocalBaseLayerColors.current
    val isExamPause = state.preferences.examPauseMode

    var showEditor by remember { mutableStateOf(false) }
    var editingAlarm by remember { mutableStateOf<AlarmEntity?>(null) }
    var hasNotificationPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            } else true
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted
        onNotify(if (granted) "Notifications enabled for alarms" else "Notifications denied — enable in system settings")
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .testTag("alarms_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Alarms", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            text = "${state.activeAlarmsCount} active · Solve Math or Tiles to dismiss",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                    ExamPausePill(isExamPause = isExamPause, onToggle = onToggleExamPause)
                }
            }

            if (!hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                item {
                    BaseCard(
                        containerColor = colors.amberDim,
                        borderColor = colors.amberBorder
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Outlined.NotificationsOff, contentDescription = null, tint = colors.amber)
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Enable Notifications", style = MaterialTheme.typography.titleSmall, color = colors.amber)
                                Text(
                                    "Needed so LevelUP can alert you when an alarm goes off.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Button(
                                onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                                modifier = Modifier.height(48.dp)
                            ) { Text("Allow") }
                        }
                    }
                }
            }

            if (isExamPause) {
                item {
                    BaseCard(
                        containerColor = colors.examPauseBg,
                        borderColor = colors.examPauseBorder
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Outlined.PauseCircle, contentDescription = null, tint = colors.amber)
                            Text(
                                text = "Pause Mode is ON. Non-essential alarms are silenced automatically unless marked \"Keep active in Pause Mode\".",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            editingAlarm = null
                            showEditor = true
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("add_alarm_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add Alarm")
                    }
                    OutlinedButton(
                        onClick = {
                            val demo = state.alarms.firstOrNull { it.dismissChallenge != DismissChallenge.NONE.key }
                                ?: AlarmEntity(
                                    id = 998L,
                                    label = "Challenge Preview",
                                    hour = 7,
                                    minute = 0,
                                    dismissChallenge = DismissChallenge.TILES.key,
                                    challengeDifficulty = 1,
                                    soundEnabled = true,
                                    vibrationEnabled = true
                                )
                            onPreviewChallenge(demo)
                        },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("preview_challenge_button")
                    ) {
                        Icon(Icons.Rounded.GridView, contentDescription = "Try alarm challenge", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Try Challenge")
                    }
                }
            }

            if (state.alarms.isEmpty()) {
                item {
                    EmptyStatePanel(
                        title = "No alarms yet",
                        description = "Set wake-up or habit alarms that make you solve quick math or tap matching tiles to stop.",
                        icon = { Icon(Icons.Outlined.Alarm, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp)) },
                        actionLabel = "Add Alarm",
                        onAction = {
                            editingAlarm = null
                            showEditor = true
                        }
                    )
                }
            } else {
                items(state.alarms, key = { it.id }) { alarm ->
                    val silencedByPause = isExamPause && !alarm.keepDuringExamPause
                    AlarmCard(
                        alarm = alarm,
                        silencedByPause = silencedByPause,
                        onToggleEnabled = { enabled ->
                            if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            onToggleAlarm(alarm, enabled)
                        },
                        onToggleKeepPause = { onToggleKeepInExamPause(alarm, it) },
                        onPreview = { onPreviewChallenge(alarm) },
                        onEdit = {
                            editingAlarm = alarm
                            showEditor = true
                        },
                        onDelete = { onDeleteAlarm(alarm) }
                    )
                }
            }
        }
    }

    if (showEditor) {
        AlarmEditorSheet(
            initial = editingAlarm,
            defaultSnoozeMinutes = state.preferences.defaultSnoozeMinutes,
            onDismiss = { showEditor = false },
            onSave = { updated ->
                if (updated.isEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                onSaveAlarm(updated)
                showEditor = false
            },
            onDelete = editingAlarm?.let { existing ->
                {
                    onDeleteAlarm(existing)
                    showEditor = false
                }
            }
        )
    }
}

@Composable
private fun AlarmCard(
    alarm: AlarmEntity,
    silencedByPause: Boolean,
    onToggleEnabled: (Boolean) -> Unit,
    onToggleKeepPause: (Boolean) -> Unit,
    onPreview: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = LocalBaseLayerColors.current
    val category = AlarmCategory.fromKey(alarm.category)
    val challenge = DismissChallenge.fromKey(alarm.dismissChallenge)
    val challengeColor = when (challenge) {
        DismissChallenge.MATH -> colors.amber
        DismissChallenge.TILES -> colors.emerald
        DismissChallenge.RANDOM -> MaterialTheme.colorScheme.primary
        DismissChallenge.NONE -> colors.textMuted
    }
    val cardAlpha = if (silencedByPause) 0.58f else if (alarm.isEnabled) 1f else 0.72f

    BaseCard(
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        borderColor = if (silencedByPause) colors.amberBorder.copy(alpha = 0.6f)
        else if (alarm.isEnabled) colors.cardBorderStrong else colors.cardBorder,
        onClick = onEdit,
        modifier = Modifier
            .alpha(cardAlpha)
            .testTag("alarm_card_${alarm.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = DateUtils.formatTime12h(alarm.hour, alarm.minute),
                    style = MaterialTheme.typography.displaySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = if (alarm.isEnabled && !silencedByPause) MaterialTheme.colorScheme.onSurface else colors.textSecondary
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = alarm.label,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Switch(
                checked = alarm.isEnabled,
                onCheckedChange = onToggleEnabled,
                modifier = Modifier.testTag("alarm_switch_${alarm.id}")
            )
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatusTagChip(
                text = when (challenge) {
                    DismissChallenge.NONE -> "Simple stop"
                    else -> "Task: ${challenge.shortLabel}${if (alarm.challengeDifficulty >= 2) " • Hard" else ""}"
                },
                foreground = challengeColor,
                background = challengeColor.copy(alpha = 0.14f),
                border = challengeColor.copy(alpha = 0.35f)
            )
            StatusTagChip(
                text = repeatSummary(alarm),
                foreground = colors.textSecondary,
                background = MaterialTheme.colorScheme.surfaceContainerHigh
            )
            StatusTagChip(
                text = category.label,
                foreground = colors.textSecondary,
                background = MaterialTheme.colorScheme.surfaceContainerHigh
            )
            if (alarm.soundEnabled) {
                Icon(Icons.Outlined.VolumeUp, contentDescription = "Sound on", tint = colors.textMuted, modifier = Modifier.size(16.dp))
            }
            if (alarm.vibrationEnabled) {
                Icon(Icons.Outlined.Vibration, contentDescription = "Vibration on", tint = colors.textMuted, modifier = Modifier.size(16.dp))
            }
        }

        Spacer(Modifier.height(10.dp))
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(colors.cardBorder))
        Spacer(Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TextButton(
                onClick = onPreview,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("alarm_test_ring_${alarm.id}")
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Test Ring")
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (silencedByPause) "Paused" else "Keep in Pause",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (silencedByPause) colors.amber else colors.textSecondary
                )
                Spacer(Modifier.width(6.dp))
                Switch(
                    checked = alarm.keepDuringExamPause,
                    onCheckedChange = onToggleKeepPause,
                    modifier = Modifier.testTag("alarm_exam_keep_${alarm.id}")
                )
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Outlined.DeleteOutline,
                        contentDescription = "Delete alarm",
                        tint = colors.textMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

private fun repeatSummary(alarm: AlarmEntity): String {
    return if (alarm.repeatMode == RepeatMode.INTERVAL_DAYS.key) {
        "Every ${alarm.intervalDays}d"
    } else {
        val days = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
        val selected = days.indices.filter { (alarm.weeklyDaysMask and (1 shl it)) != 0 }
        when (selected) {
            listOf(0, 1, 2, 3, 4) -> "Mon–Fri"
            listOf(5, 6) -> "Sat–Sun"
            listOf(0, 1, 2, 3, 4, 5, 6) -> "Every day"
            emptyList<Int>() -> "Once"
            else -> selected.joinToString(", ") { days[it] }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AlarmEditorSheet(
    initial: AlarmEntity?,
    defaultSnoozeMinutes: Int,
    onDismiss: () -> Unit,
    onSave: (AlarmEntity) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var label by remember { mutableStateOf(initial?.label ?: "") }
    var hour by remember { mutableIntStateOf(initial?.hour ?: 7) }
    var minute by remember { mutableIntStateOf(initial?.minute ?: 0) }
    var showTimePickerDialog by remember { mutableStateOf(false) }

    var repeatMode by remember { mutableStateOf(initial?.repeatMode ?: RepeatMode.WEEKLY_DAYS.key) }
    var daysMask by remember { mutableIntStateOf(initial?.weeklyDaysMask ?: 31) }
    var intervalDays by remember { mutableIntStateOf(initial?.intervalDays ?: 2) }
    var soundEnabled by remember { mutableStateOf(initial?.soundEnabled ?: true) }
    var vibrationEnabled by remember { mutableStateOf(initial?.vibrationEnabled ?: true) }
    var snoozeMinutes by remember { mutableIntStateOf(initial?.snoozeMinutes ?: defaultSnoozeMinutes) }
    var category by remember { mutableStateOf(AlarmCategory.fromKey(initial?.category ?: AlarmCategory.WAKE.key)) }
    var dismissChallenge by remember { mutableStateOf(DismissChallenge.fromKey(initial?.dismissChallenge ?: DismissChallenge.MATH.key)) }
    var difficulty by remember { mutableIntStateOf(initial?.challengeDifficulty ?: 1) }
    var keepInPause by remember { mutableStateOf(initial?.keepDuringExamPause ?: false) }

    val dayLabels = listOf("M", "T", "W", "T", "F", "S", "S")

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (initial == null) "New Alarm" else "Edit Alarm",
                style = MaterialTheme.typography.titleLarge
            )

            OutlinedTextField(
                value = label,
                onValueChange = { label = it },
                label = { Text("Alarm Label") },
                placeholder = { Text("e.g., Morning Wake Up") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("alarm_label_input")
            )

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, LocalBaseLayerColors.current.cardBorderStrong),
                onClick = { showTimePickerDialog = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Trigger Time", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = DateUtils.formatTime12h(hour, minute),
                        style = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // Dismiss Challenge picker
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Dismiss Challenge (work to stop)", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DismissChallenge.entries.forEach { ch ->
                        FilterChip(
                            selected = dismissChallenge == ch,
                            onClick = { dismissChallenge = ch },
                            label = { Text(ch.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }
                if (dismissChallenge != DismissChallenge.NONE) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = difficulty == 1,
                            onClick = { difficulty = 1 },
                            label = { Text(if (dismissChallenge == DismissChallenge.TILES) "Easy (3×3 · 4 tiles)" else "Easy (2 quick sums)") }
                        )
                        FilterChip(
                            selected = difficulty == 2,
                            onClick = { difficulty = 2 },
                            label = { Text(if (dismissChallenge == DismissChallenge.TILES) "Hard (4×4 · 5 tiles)" else "Hard (3 sums)") }
                        )
                    }
                }
            }

            // Category chips
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Category", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AlarmCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label) }
                        )
                    }
                }
            }

            // Repeat mode selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Repeat Schedule", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = repeatMode == RepeatMode.WEEKLY_DAYS.key,
                        onClick = { repeatMode = RepeatMode.WEEKLY_DAYS.key },
                        label = { Text("Weekly Days") }
                    )
                    FilterChip(
                        selected = repeatMode == RepeatMode.INTERVAL_DAYS.key,
                        onClick = { repeatMode = RepeatMode.INTERVAL_DAYS.key },
                        label = { Text("Interval") }
                    )
                }

                if (repeatMode == RepeatMode.WEEKLY_DAYS.key) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        dayLabels.forEachIndexed { idx, dLabel ->
                            val selected = (daysMask and (1 shl idx)) != 0
                            Surface(
                                shape = CircleShape,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else LocalBaseLayerColors.current.cardBorderStrong
                                ),
                                onClick = { daysMask = daysMask xor (1 shl idx) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = dLabel,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(2, 3, 4, 7).forEach { days ->
                            FilterChip(
                                selected = intervalDays == days,
                                onClick = { intervalDays = days },
                                label = { Text("Every ${days}d") }
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Snooze Duration", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(5, 10, 15).forEach { mins ->
                        FilterChip(
                            selected = snoozeMinutes == mins,
                            onClick = { snoozeMinutes = mins },
                            label = { Text("$mins min") }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Alarm Sound", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = soundEnabled, onCheckedChange = { soundEnabled = it })
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Vibration", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = vibrationEnabled, onCheckedChange = { vibrationEnabled = it })
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Keep active in Pause Mode", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        "Always ring even when Pause Mode is ON",
                        style = MaterialTheme.typography.bodySmall,
                        color = LocalBaseLayerColors.current.textSecondary
                    )
                }
                Switch(checked = keepInPause, onCheckedChange = { keepInPause = it })
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (onDelete != null) {
                    TextButton(
                        onClick = onDelete,
                        colors = ButtonDefaults.textButtonColors(contentColor = LocalBaseLayerColors.current.rose),
                        modifier = Modifier.height(48.dp)
                    ) { Text("Delete") }
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) { Text("Cancel") }
                Button(
                    onClick = {
                        if (label.isNotBlank()) {
                            onSave(
                                (initial ?: AlarmEntity(label = label.trim(), hour = hour, minute = minute)).copy(
                                    label = label.trim(),
                                    hour = hour,
                                    minute = minute,
                                    repeatMode = repeatMode,
                                    weeklyDaysMask = if (daysMask == 0) 31 else daysMask,
                                    intervalDays = intervalDays,
                                    soundEnabled = soundEnabled,
                                    vibrationEnabled = vibrationEnabled,
                                    snoozeMinutes = snoozeMinutes,
                                    category = category.key,
                                    dismissChallenge = dismissChallenge.key,
                                    challengeDifficulty = difficulty,
                                    keepDuringExamPause = keepInPause
                                )
                            )
                        }
                    },
                    enabled = label.isNotBlank(),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("save_alarm_button")
                ) { Text("Save Alarm") }
            }
        }
    }

    if (showTimePickerDialog) {
        val pickerState = rememberTimePickerState(
            initialHour = hour,
            initialMinute = minute,
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { showTimePickerDialog = false },
            title = { Text("Select Time") },
            text = {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    TimePicker(state = pickerState)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    hour = pickerState.hour
                    minute = pickerState.minute
                    showTimePickerDialog = false
                }) { Text("Set Time") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePickerDialog = false }) { Text("Cancel") }
            }
        )
    }
}
