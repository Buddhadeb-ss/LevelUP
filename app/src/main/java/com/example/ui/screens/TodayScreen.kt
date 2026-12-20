package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.NoteAlt
import androidx.compose.material.icons.outlined.PauseCircle
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.ScheduleSend
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Weekend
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AlarmEntity
import com.example.data.AnchorType
import com.example.data.CatchUpItemEntity
import com.example.data.CatchUpTargetDay
import com.example.data.DailyAnchorEntity
import com.example.data.DismissChallenge
import com.example.data.NoteEntity
import com.example.ui.BaseLayerUiState
import com.example.ui.components.BaseCard
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.ExamPausePill
import com.example.ui.components.ProgressRing
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusTagChip
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalBaseLayerColors
import com.example.util.DateUtils

@Composable
fun TodayScreen(
    state: BaseLayerUiState,
    onToggleExamPause: () -> Unit,
    onToggleAnchor: (DailyAnchorEntity) -> Unit,
    onSaveAnchor: (DailyAnchorEntity) -> Unit,
    onDeleteAnchor: (DailyAnchorEntity) -> Unit,
    onMoveAnchorToWeekend: (DailyAnchorEntity) -> Unit,
    onToggleCatchUp: (CatchUpItemEntity) -> Unit,
    onRescheduleCatchUp: (CatchUpItemEntity, CatchUpTargetDay) -> Unit,
    onDeleteCatchUp: (CatchUpItemEntity) -> Unit,
    onOpenNote: (Long?) -> Unit,
    onOpenAlarms: () -> Unit,
    onPreviewAlarm: (AlarmEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalBaseLayerColors.current
    val isPaused = state.preferences.examPauseMode
    var showAddAnchorSheet by remember { mutableStateOf(false) }
    var editingAnchor by remember { mutableStateOf<DailyAnchorEntity?>(null) }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .testTag("today_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                TodayHeaderSection(
                    dateLabel = DateUtils.formatDisplayHeader(state.todayIso),
                    isPaused = isPaused,
                    gymStreak = if (isPaused) state.preferences.gymStreakFrozenValue else state.preferences.gymStreakCount,
                    completedAnchors = state.todayCompletions.size,
                    totalAnchors = state.anchors.size,
                    completionFraction = state.dailyCompletionFraction,
                    notesCount = state.notes.size,
                    onTogglePause = onToggleExamPause
                )
            }

            item {
                AnimatedVisibility(
                    visible = isPaused,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    BaseCard(
                        containerColor = colors.examPauseBg,
                        borderColor = colors.examPauseBorder,
                        modifier = Modifier.testTag("pause_active_banner")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                Icons.Outlined.PauseCircle,
                                contentDescription = "Pause Mode",
                                tint = colors.amber,
                                modifier = Modifier.size(28.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Pause Mode Active", style = MaterialTheme.typography.titleMedium, color = colors.amber)
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "Gym streak (${state.preferences.gymStreakFrozenValue}d) & Weekend Catch-Up are safely frozen. Non-essential alarms are silenced.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Daily Anchors & Habit Tracker
            item {
                SectionHeader(
                    title = "Daily Anchors & Habits",
                    subtitle = "${state.todayCompletions.size} of ${state.anchors.size} completed today",
                    trailing = {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("add_anchor_button"),
                            onClick = {
                                editingAnchor = null
                                showAddAnchorSheet = true
                            }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "Add Habit", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Add Habit", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                )
            }

            items(state.anchors, key = { "anchor_${it.id}" }) { anchor ->
                val isDone = state.todayCompletions.contains(anchor.id)
                DailyAnchorCard(
                    anchor = anchor,
                    isDone = isDone,
                    onToggle = { onToggleAnchor(anchor) },
                    onMoveToWeekend = { onMoveAnchorToWeekend(anchor) },
                    onEdit = {
                        editingAnchor = anchor
                        showAddAnchorSheet = true
                    }
                )
            }

            // Quick Pinned Notes Strip
            item {
                QuickNotesCard(
                    pinnedNotes = state.pinnedNotes.ifEmpty { state.notes.take(2) },
                    hasPinned = state.pinnedNotes.isNotEmpty(),
                    onOpenNote = { id -> onOpenNote(id) },
                    onNewNote = { onOpenNote(-1L) }
                )
            }

            // Next Alarm Quick Strip
            item {
                val next = state.nextEnabledAlarm
                BaseCard(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    borderColor = colors.cardBorderStrong,
                    onClick = onOpenAlarms
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.Alarm, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                            Column {
                                Text(
                                    text = if (next != null) DateUtils.formatTime12h(next.hour, next.minute) else "No active alarm",
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (next != null) {
                                        val ch = DismissChallenge.fromKey(next.dismissChallenge)
                                        "${next.label} · ${if (ch == DismissChallenge.NONE) "Simple stop" else ch.label}"
                                    } else "Tap to set an alarm with Math or Tile unlock",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (next != null) {
                            TextButton(
                                onClick = { onPreviewAlarm(next) },
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("Test")
                            }
                        }
                    }
                }
            }

            // Calm Weekend Catch-Up Queue
            if (!isPaused) {
                item {
                    SectionHeader(
                        title = "Weekend Catch-Up Queue",
                        subtitle = if (state.pendingCatchUpCount == 0) {
                            "Clear — skipped habits rest calmly here"
                        } else {
                            "${state.pendingCatchUpCount} item${if (state.pendingCatchUpCount == 1) "" else "s"} waiting for Sat / Sun"
                        },
                        trailing = {
                            Icon(Icons.Rounded.Weekend, contentDescription = null, tint = colors.amber, modifier = Modifier.size(20.dp))
                        }
                    )
                }

                if (state.catchUpItems.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            title = "Weekend queue is clear",
                            description = "Skipped habits land here gently instead of showing harsh overdue warnings.",
                            icon = { Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = colors.emerald, modifier = Modifier.size(30.dp)) }
                        )
                    }
                } else {
                    items(state.catchUpItems, key = { "catchup_${it.id}" }) { item ->
                        CatchUpItemCard(
                            item = item,
                            onToggleDone = { onToggleCatchUp(item) },
                            onSelectDay = { day -> onRescheduleCatchUp(item, day) },
                            onDelete = { onDeleteCatchUp(item) }
                        )
                    }
                }
            }
        }
    }

    if (showAddAnchorSheet) {
        AnchorEditorSheet(
            initial = editingAnchor,
            onDismiss = { showAddAnchorSheet = false },
            onSave = { anchor ->
                onSaveAnchor(anchor)
                showAddAnchorSheet = false
            },
            onDelete = editingAnchor?.let { existing ->
                {
                    onDeleteAnchor(existing)
                    showAddAnchorSheet = false
                }
            }
        )
    }
}

@Composable
private fun TodayHeaderSection(
    dateLabel: String,
    isPaused: Boolean,
    gymStreak: Int,
    completedAnchors: Int,
    totalAnchors: Int,
    completionFraction: Float,
    notesCount: Int,
    onTogglePause: () -> Unit
) {
    val colors = LocalBaseLayerColors.current
    val gradient = Brush.linearGradient(
        colors = listOf(
            if (isPaused) colors.examPauseBg else MaterialTheme.colorScheme.surfaceContainerHigh,
            MaterialTheme.colorScheme.surfaceContainer
        )
    )
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        border = BorderStroke(1.dp, if (isPaused) colors.examPauseBorder else colors.cardBorderStrong),
        color = Color.Transparent,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .background(gradient)
                .padding(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "LevelUP",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "$dateLabel · Notes, Alarms & Habits",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
                ExamPausePill(isExamPause = isPaused, onToggle = onTogglePause)
            }

            Spacer(Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                val pct = (completionFraction * 100).toInt()
                ProgressRing(
                    progress = completionFraction,
                    label = "$pct%",
                    activeColor = if (isPaused) colors.amber else MaterialTheme.colorScheme.primary
                )

                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, if (isPaused) colors.amberBorder else colors.cardBorder),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Rounded.LocalFireDepartment,
                                contentDescription = "Gym streak",
                                tint = if (isPaused) colors.amber else colors.emerald,
                                modifier = Modifier.size(16.dp)
                            )
                            Column {
                                Text(
                                    text = "${gymStreak}d",
                                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (isPaused) "Frozen" else "Streak",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textMuted,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, colors.cardBorder),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Outlined.NoteAlt,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Column {
                                Text(
                                    text = "$completedAnchors/$totalAnchors",
                                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "$notesCount notes",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textMuted,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickNotesCard(
    pinnedNotes: List<NoteEntity>,
    hasPinned: Boolean,
    onOpenNote: (Long) -> Unit,
    onNewNote: () -> Unit
) {
    val colors = LocalBaseLayerColors.current
    BaseCard(
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        borderColor = colors.cardBorderStrong
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    imageVector = if (hasPinned) Icons.Outlined.PushPin else Icons.Outlined.NoteAlt,
                    contentDescription = null,
                    tint = if (hasPinned) colors.amber else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (hasPinned) "Pinned Notes" else "Recent Notes",
                    style = MaterialTheme.typography.titleMedium
                )
            }
            TextButton(onClick = onNewNote, modifier = Modifier.height(48.dp)) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(2.dp))
                Text("New Note")
            }
        }

        if (pinnedNotes.isEmpty()) {
            Text(
                text = "Tap New Note to write down anything you want to remember.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )
        } else {
            Spacer(Modifier.height(6.dp))
            pinnedNotes.take(2).forEachIndexed { idx, note ->
                if (idx > 0) {
                    Spacer(Modifier.height(8.dp))
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, colors.cardBorder),
                    onClick = { onOpenNote(note.id) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = note.title.ifBlank { "Untitled Note" },
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (note.content.isNotBlank()) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = note.content,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyAnchorCard(
    anchor: DailyAnchorEntity,
    isDone: Boolean,
    onToggle: () -> Unit,
    onMoveToWeekend: () -> Unit,
    onEdit: () -> Unit
) {
    val colors = LocalBaseLayerColors.current
    val borderColor = if (isDone) colors.emerald.copy(alpha = 0.55f) else colors.cardBorder
    val bgColor = if (isDone) colors.emeraldDim.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surfaceContainer

    BaseCard(
        containerColor = bgColor,
        borderColor = borderColor,
        onClick = onEdit,
        modifier = Modifier.testTag("anchor_card_${anchor.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            IconButton(
                onClick = onToggle,
                modifier = Modifier.testTag("anchor_toggle_${anchor.id}")
            ) {
                Icon(
                    imageVector = if (isDone) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = if (isDone) "Mark incomplete" else "Mark completed",
                    tint = if (isDone) colors.emerald else colors.textSecondary,
                    modifier = Modifier.size(28.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (anchor.anchorType == AnchorType.GYM.key) {
                        Icon(
                            Icons.Outlined.FitnessCenter,
                            contentDescription = null,
                            tint = if (isDone) colors.emerald else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = anchor.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (anchor.subtitle.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = anchor.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Outlined.AccessTime, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(13.dp))
                    Text(
                        text = DateUtils.formatTime12h(anchor.hour, anchor.minute),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted
                    )
                    if (anchor.tracksGymStreak) {
                        StatusTagChip(
                            text = "Streak",
                            foreground = colors.emerald,
                            background = colors.emeraldDim
                        )
                    }
                }
            }

            if (!isDone && (anchor.autoRolloverToWeekend || anchor.anchorType == AnchorType.RECAP.key)) {
                IconButton(
                    onClick = onMoveToWeekend,
                    modifier = Modifier.testTag("anchor_move_weekend_${anchor.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ScheduleSend,
                        contentDescription = "Move to Weekend Catch-Up",
                        tint = colors.amber,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CatchUpItemCard(
    item: CatchUpItemEntity,
    onToggleDone: () -> Unit,
    onSelectDay: (CatchUpTargetDay) -> Unit,
    onDelete: () -> Unit
) {
    val colors = LocalBaseLayerColors.current
    val day = CatchUpTargetDay.fromKey(item.targetDay)
    BaseCard(
        containerColor = if (item.isCompleted) MaterialTheme.colorScheme.surfaceContainerLow else colors.amberDim.copy(alpha = 0.5f),
        borderColor = if (item.isCompleted) colors.cardBorder else colors.amberBorder
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onToggleDone) {
                Icon(
                    imageVector = if (item.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = "Toggle catch-up complete",
                    tint = if (item.isCompleted) colors.emerald else colors.amber,
                    modifier = Modifier.size(24.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    textDecoration = if (item.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                )
                Text(
                    text = "From ${DateUtils.formatShortDate(item.originDateIso)} · ${item.subtitle.ifBlank { "Calm weekend review" }}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove catch-up item", tint = colors.textMuted, modifier = Modifier.size(20.dp))
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(start = 12.dp)
        ) {
            listOf(CatchUpTargetDay.SAT, CatchUpTargetDay.SUN).forEach { target ->
                FilterChip(
                    selected = day == target,
                    onClick = { onSelectDay(target) },
                    label = { Text(target.label, style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = colors.amber.copy(alpha = 0.22f),
                        selectedLabelColor = colors.amber
                    )
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnchorEditorSheet(
    initial: DailyAnchorEntity?,
    onDismiss: () -> Unit,
    onSave: (DailyAnchorEntity) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var subtitle by remember { mutableStateOf(initial?.subtitle ?: "") }
    var hour by remember { mutableIntStateOf(initial?.hour ?: 18) }
    var minute by remember { mutableIntStateOf(initial?.minute ?: 0) }
    var tracksGym by remember { mutableStateOf(initial?.tracksGymStreak ?: false) }
    var autoRollover by remember { mutableStateOf(initial?.autoRolloverToWeekend ?: true) }
    var confirmDelete by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (initial == null) "Add Daily Habit" else "Edit Daily Habit",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Habit Title") },
                placeholder = { Text("e.g., 20-Min Walk or Reading") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("anchor_title_input")
            )

            OutlinedTextField(
                value = subtitle,
                onValueChange = { subtitle = it },
                label = { Text("Cue / Short Note") },
                placeholder = { Text("Trigger right after...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Target Time", style = MaterialTheme.typography.titleSmall)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.height(48.dp),
                        onClick = { hour = (hour + 23) % 24 }
                    ) { Box(Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) { Text("-1h") } }
                    Text(
                        text = DateUtils.formatTime12h(hour, minute),
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.height(48.dp),
                        onClick = { hour = (hour + 1) % 24 }
                    ) { Box(Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) { Text("+1h") } }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.height(48.dp),
                        onClick = { minute = (minute + 15) % 60 }
                    ) { Box(Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) { Text("+15m") } }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Roll skipped day to Weekend Queue", style = MaterialTheme.typography.bodyMedium)
                    Text("Calmly moves missed days to Sat/Sun", style = MaterialTheme.typography.bodySmall, color = LocalBaseLayerColors.current.textSecondary)
                }
                Switch(checked = autoRollover, onCheckedChange = { autoRollover = it })
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Count toward Streak", style = MaterialTheme.typography.bodyMedium)
                    Text("Freezes automatically in Pause Mode", style = MaterialTheme.typography.bodySmall, color = LocalBaseLayerColors.current.textSecondary)
                }
                Switch(checked = tracksGym, onCheckedChange = { tracksGym = it })
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (onDelete != null) {
                    TextButton(
                        onClick = { confirmDelete = true },
                        colors = ButtonDefaults.textButtonColors(contentColor = LocalBaseLayerColors.current.rose),
                        modifier = Modifier.height(48.dp)
                    ) { Text("Delete") }
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) { Text("Cancel") }
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            onSave(
                                (initial ?: DailyAnchorEntity(title = title.trim())).copy(
                                    title = title.trim(),
                                    subtitle = subtitle.trim(),
                                    hour = hour,
                                    minute = minute,
                                    tracksGymStreak = tracksGym,
                                    autoRolloverToWeekend = autoRollover,
                                    anchorType = when {
                                        tracksGym -> AnchorType.GYM.key
                                        autoRollover -> AnchorType.RECAP.key
                                        else -> AnchorType.CUSTOM.key
                                    }
                                )
                            )
                        }
                    },
                    enabled = title.isNotBlank(),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("save_anchor_button")
                ) { Text("Save") }
            }
        }
    }

    if (confirmDelete && onDelete != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete Habit?") },
            text = { Text("This will remove \"${initial?.title}\" and its completion history.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        onDelete()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = LocalBaseLayerColors.current.rose)
                ) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } }
        )
    }
}
