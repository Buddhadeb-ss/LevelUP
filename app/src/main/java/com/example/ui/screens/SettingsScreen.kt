package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.PauseCircle
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.DailyAnchorEntity
import com.example.ui.BaseLayerUiState
import com.example.ui.WeekDayStat
import com.example.ui.components.BaseCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalBaseLayerColors
import com.example.util.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun SettingsScreen(
    state: BaseLayerUiState,
    onSetExamPauseMode: (Boolean) -> Unit,
    onSetAccentPreset: (String) -> Unit,
    onSetDefaultSnooze: (Int) -> Unit,
    onSaveAnchor: (DailyAnchorEntity) -> Unit,
    onDeleteAnchor: (DailyAnchorEntity) -> Unit,
    onExportBackupJson: suspend () -> String,
    onImportBackupJson: (String) -> Unit,
    onResetToDefaults: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = LocalBaseLayerColors.current
    val isPaused = state.preferences.examPauseMode

    var showResetConfirm by remember { mutableStateOf(false) }
    var editingAnchor by remember { mutableStateOf<DailyAnchorEntity?>(null) }
    var showAnchorSheet by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val json = onExportBackupJson()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { stream ->
                            stream.write(json.toByteArray(Charsets.UTF_8))
                        }
                    }
                    onNotify("Backup exported cleanly to JSON")
                } catch (e: Exception) {
                    onNotify("Export failed: ${e.message ?: "unknown error"}")
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val raw = withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                    }
                    if (raw.isNullOrBlank()) {
                        onNotify("Selected file was empty")
                    } else {
                        onImportBackupJson(raw)
                    }
                } catch (e: Exception) {
                    onNotify("Import failed: ${e.message ?: "unknown error"}")
                }
            }
        }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .testTag("settings_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column {
                    Text("Stats & Settings", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        text = "LevelUP · 100% local & private, zero login",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            }

            item {
                BaseCard(
                    containerColor = if (isPaused) colors.examPauseBg else MaterialTheme.colorScheme.surfaceContainer,
                    borderColor = if (isPaused) colors.examPauseBorder else colors.cardBorderStrong,
                    borderWidth = if (isPaused) 1.5.dp else 1.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            Icons.Outlined.PauseCircle,
                            contentDescription = "Pause Mode",
                            tint = if (isPaused) colors.amber else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(30.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Pause Mode",
                                style = MaterialTheme.typography.titleLarge,
                                color = if (isPaused) colors.amber else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Freezes your habit streak & weekend catch-up queue and silences non-essential alarms during exams or rest.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                        Switch(
                            checked = isPaused,
                            onCheckedChange = onSetExamPauseMode,
                            modifier = Modifier.testTag("settings_exam_pause_switch")
                        )
                    }
                }
            }

            item { SectionHeader(title = "Weekly Overview") }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatTile(
                        value = "${state.totalHabitCompletionsThisWeek}",
                        label = "Actions\nThis Week",
                        sub = "Mon–Sun log",
                        accent = colors.emerald,
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        value = "${state.notes.size}",
                        label = "Saved\nNotes",
                        sub = "${state.pinnedNotes.size} pinned",
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        value = "${if (isPaused) state.preferences.gymStreakFrozenValue else state.preferences.gymStreakCount}d",
                        label = if (isPaused) "Streak\n(Frozen)" else "Current\nStreak",
                        sub = if (isPaused) "Paused" else "Active",
                        accent = if (isPaused) colors.amber else colors.emerald,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                BaseCard {
                    Text("7-Day Consistency Grid", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Tracks completed habits, catch-ups, solved alarms & new notes",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        state.weekGridStats.forEach { stat ->
                            ConsistencyDayCell(stat = stat, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            item { SectionHeader(title = "Customization") }

            item {
                BaseCard {
                    Text("App Accent Color", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AccentPreset.entries.forEach { preset ->
                            val selected = state.preferences.accentPreset == preset.key
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) preset.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) preset.primary else colors.cardBorder
                                ),
                                onClick = { onSetAccentPreset(preset.key) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(56.dp)
                                    .testTag("accent_${preset.key}")
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clip(CircleShape)
                                            .background(preset.primary)
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = preset.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) preset.primary else colors.textSecondary
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    Text("Default Snooze Duration", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(5, 10, 15).forEach { mins ->
                            FilterChip(
                                selected = state.preferences.defaultSnoozeMinutes == mins,
                                onClick = { onSetDefaultSnooze(mins) },
                                label = { Text("$mins min") }
                            )
                        }
                    }
                }
            }

            item {
                BaseCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Manage Daily Habits (${state.anchors.size})", style = MaterialTheme.typography.titleSmall)
                        TextButton(
                            onClick = {
                                editingAnchor = null
                                showAnchorSheet = true
                            },
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text("Add")
                        }
                    }
                    state.anchors.forEach { anchor ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    editingAnchor = anchor
                                    showAnchorSheet = true
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(anchor.title, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    DateUtils.formatTime12h(anchor.hour, anchor.minute),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textMuted
                                )
                            }
                            IconButton(onClick = { onDeleteAnchor(anchor) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete habit", tint = colors.textMuted, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            item { SectionHeader(title = "Data Safety & JSON Backup") }

            item {
                BaseCard {
                    Text(
                        text = "Export a complete JSON backup of your notes, alarms, habits, catch-up queue, and stats — or restore anytime.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                exportLauncher.launch("levelup_backup_${DateUtils.todayIso()}.json")
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("export_json_button")
                        ) {
                            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Export JSON")
                        }
                        OutlinedButton(
                            onClick = {
                                importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("import_json_button")
                        ) {
                            Icon(Icons.Outlined.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Import JSON")
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val json = onExportBackupJson()
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "application/json"
                                    putExtra(Intent.EXTRA_SUBJECT, "LevelUP Backup ${DateUtils.todayIso()}")
                                    putExtra(Intent.EXTRA_TEXT, json)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Share LevelUP Backup JSON"))
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Share JSON Snapshot")
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { showResetConfirm = true },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.rose),
                        border = BorderStroke(1.dp, colors.roseBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("reset_defaults_button")
                    ) {
                        Icon(Icons.Outlined.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Reset to Defaults")
                    }
                }
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Reset LevelUP to Defaults?") },
            text = {
                Text("This clears all your notes, alarms, habits, and stats and restores starter data. Export a JSON backup first if you want to keep anything.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetConfirm = false
                        onResetToDefaults()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = colors.rose)
                ) { Text("Reset All") }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("Cancel") }
            }
        )
    }

    if (showAnchorSheet) {
        AnchorEditorSheet(
            initial = editingAnchor,
            onDismiss = { showAnchorSheet = false },
            onSave = {
                onSaveAnchor(it)
                showAnchorSheet = false
            },
            onDelete = editingAnchor?.let { existing ->
                {
                    onDeleteAnchor(existing)
                    showAnchorSheet = false
                }
            }
        )
    }
}

@Composable
private fun StatTile(
    value: String,
    label: String,
    sub: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    BaseCard(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        borderColor = accent.copy(alpha = 0.35f)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium.copy(fontFamily = JetBrainsMonoFontFamily),
            color = accent
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Medium
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = sub,
            style = MaterialTheme.typography.labelSmall,
            color = LocalBaseLayerColors.current.textMuted
        )
    }
}

@Composable
private fun ConsistencyDayCell(
    stat: WeekDayStat,
    modifier: Modifier = Modifier
) {
    val colors = LocalBaseLayerColors.current
    val fill = when {
        stat.count >= 3 -> colors.emerald
        stat.count == 2 -> colors.emerald.copy(alpha = 0.65f)
        stat.count == 1 -> colors.emerald.copy(alpha = 0.32f)
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = fill,
            border = BorderStroke(
                width = if (stat.isToday) 1.5.dp else 1.dp,
                color = if (stat.isToday) MaterialTheme.colorScheme.primary else colors.cardBorder
            ),
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = if (stat.count > 0) "${stat.count}" else "·",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (stat.count >= 2) Color(0xFF032318) else MaterialTheme.colorScheme.onSurface
                )
            }
        }
        Text(
            text = stat.dayLabel,
            style = MaterialTheme.typography.labelSmall,
            color = if (stat.isToday) MaterialTheme.colorScheme.primary else colors.textMuted,
            fontWeight = if (stat.isToday) FontWeight.Bold else FontWeight.Medium
        )
    }
}
