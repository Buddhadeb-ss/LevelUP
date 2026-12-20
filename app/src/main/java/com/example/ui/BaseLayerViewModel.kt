package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.AlarmEntity
import com.example.data.AnchorCompletionEntity
import com.example.data.AppPreferences
import com.example.data.BaseLayerRepository
import com.example.data.CatchUpItemEntity
import com.example.data.CatchUpTargetDay
import com.example.data.ConsistencyEventEntity
import com.example.data.DailyAnchorEntity
import com.example.data.NoteEntity
import com.example.util.DateUtils
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class WeekDayStat(
    val dayLabel: String,
    val dateIso: String,
    val count: Int,
    val isToday: Boolean
)

data class ActiveAlarmChallenge(
    val alarmId: Long,
    val label: String,
    val categoryKey: String,
    val snoozeMinutes: Int,
    val soundEnabled: Boolean,
    val vibrationEnabled: Boolean,
    val challengeKey: String,
    val difficulty: Int,
    val isPreview: Boolean = false
)

data class BaseLayerUiState(
    val isLoaded: Boolean = false,
    val todayIso: String = DateUtils.todayIso(),
    val preferences: AppPreferences = AppPreferences(),
    val anchors: List<DailyAnchorEntity> = emptyList(),
    val todayCompletions: Set<Long> = emptySet(),
    val catchUpItems: List<CatchUpItemEntity> = emptyList(),
    val alarms: List<AlarmEntity> = emptyList(),
    val notes: List<NoteEntity> = emptyList(),
    val consistencyEvents: List<ConsistencyEventEntity> = emptyList(),
    val activeChallenge: ActiveAlarmChallenge? = null
) {
    val pinnedNotes: List<NoteEntity>
        get() = notes.filter { it.isPinned }

    val availableNoteTags: List<String>
        get() = notes.map { it.tag.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
            .sorted()

    val pendingCatchUpCount: Int
        get() = catchUpItems.count { !it.isCompleted }

    val activeAlarmsCount: Int
        get() = alarms.count { it.isEnabled && (!preferences.examPauseMode || it.keepDuringExamPause) }

    val nextEnabledAlarm: AlarmEntity?
        get() = alarms.firstOrNull { it.isEnabled && (!preferences.examPauseMode || it.keepDuringExamPause) }

    val totalHabitCompletionsThisWeek: Int
        get() = weekGridStats.sumOf { it.count }

    val dailyCompletionFraction: Float
        get() = if (anchors.isEmpty()) 0f else (todayCompletions.size.toFloat() / anchors.size.toFloat()).coerceIn(0f, 1f)

    val weekGridStats: List<WeekDayStat>
        get() {
            val countsByDate = consistencyEvents.groupingBy { it.dateIso }.eachCount()
            return DateUtils.currentWeekDates(todayIso).map { (label, iso) ->
                WeekDayStat(
                    dayLabel = label,
                    dateIso = iso,
                    count = countsByDate[iso] ?: 0,
                    isToday = iso == todayIso
                )
            }
        }
}

private data class CoreBundle(
    val prefs: AppPreferences,
    val anchors: List<DailyAnchorEntity>,
    val completions: List<AnchorCompletionEntity>,
    val catchUp: List<CatchUpItemEntity>,
    val alarms: List<AlarmEntity>
)

@OptIn(ExperimentalCoroutinesApi::class)
class BaseLayerViewModel(private val repository: BaseLayerRepository) : ViewModel() {

    private val _todayIso = MutableStateFlow(DateUtils.todayIso())
    private val _activeChallenge = MutableStateFlow<ActiveAlarmChallenge?>(null)
    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val completionsFlow = _todayIso.flatMapLatest { today ->
        repository.observeCompletionsForDate(today)
    }

    private val coreFlow = combine(
        repository.preferencesFlow,
        repository.anchorsFlow,
        completionsFlow,
        repository.catchUpFlow,
        repository.alarmsFlow
    ) { prefs, anchors, completions, catchUp, alarms ->
        CoreBundle(prefs, anchors, completions, catchUp, alarms)
    }

    val uiState: StateFlow<BaseLayerUiState> = combine(
        _todayIso,
        coreFlow,
        repository.notesFlow,
        repository.consistencyEventsFlow,
        _activeChallenge
    ) { todayIso, core, notes, events, activeChallenge ->
        BaseLayerUiState(
            isLoaded = true,
            todayIso = todayIso,
            preferences = core.prefs,
            anchors = core.anchors,
            todayCompletions = core.completions.map { it.anchorId }.toSet(),
            catchUpItems = core.catchUp,
            alarms = core.alarms,
            notes = notes,
            consistencyEvents = events,
            activeChallenge = activeChallenge
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = BaseLayerUiState()
    )

    init {
        viewModelScope.launch {
            repository.initializeAndRollover()
            _todayIso.value = DateUtils.todayIso()
        }
    }

    fun onAppResume() {
        viewModelScope.launch {
            val today = DateUtils.todayIso()
            _todayIso.value = today
            repository.performCatchUpRolloverIfNeeded()
        }
    }

    private fun toast(msg: String) {
        _messages.tryEmit(msg)
    }

    // ---- Pause Mode & Preferences ----
    fun toggleExamPauseMode() {
        val next = !uiState.value.preferences.examPauseMode
        setExamPauseMode(next)
    }

    fun setExamPauseMode(enabled: Boolean) {
        viewModelScope.launch {
            repository.setExamPauseMode(enabled)
            toast(
                if (enabled) "Pause Mode ON — streaks frozen, non-essential alarms silenced"
                else "Active Mode resumed — alarms restored"
            )
        }
    }

    fun setAccentPreset(key: String) {
        viewModelScope.launch { repository.setAccentPreset(key) }
    }

    fun setDefaultSnoozeMinutes(minutes: Int) {
        viewModelScope.launch {
            repository.setDefaultSnoozeMinutes(minutes)
            toast("Default snooze set to ${minutes} min")
        }
    }

    // ---- Daily Anchors / Habits ----
    fun toggleAnchor(anchor: DailyAnchorEntity) {
        viewModelScope.launch {
            repository.toggleAnchorCompletion(anchor, _todayIso.value)
        }
    }

    fun saveAnchor(anchor: DailyAnchorEntity) {
        viewModelScope.launch {
            repository.saveAnchor(anchor)
            toast(if (anchor.id == 0L) "Habit added" else "Habit updated")
        }
    }

    fun deleteAnchor(anchor: DailyAnchorEntity) {
        viewModelScope.launch {
            repository.deleteAnchor(anchor)
            toast("Habit removed")
        }
    }

    // ---- Weekend Catch-Up ----
    fun moveAnchorToWeekend(anchor: DailyAnchorEntity) {
        viewModelScope.launch {
            val added = repository.moveAnchorToWeekendCatchUp(anchor, _todayIso.value)
            toast(if (added) "Moved calmly to Weekend Catch-Up" else "Already in Weekend Catch-Up")
        }
    }

    fun toggleCatchUp(item: CatchUpItemEntity) {
        viewModelScope.launch { repository.toggleCatchUpCompleted(item) }
    }

    fun rescheduleCatchUp(item: CatchUpItemEntity, day: CatchUpTargetDay) {
        viewModelScope.launch {
            repository.rescheduleCatchUpDay(item, day)
            toast("Moved to ${day.label}")
        }
    }

    fun deleteCatchUp(item: CatchUpItemEntity) {
        viewModelScope.launch { repository.deleteCatchUpItem(item) }
    }

    // ---- Alarms & Interactive Dismiss Challenges ----
    fun saveAlarm(alarm: AlarmEntity) {
        viewModelScope.launch {
            repository.saveAlarm(alarm)
            toast(if (alarm.id == 0L) "Alarm scheduled" else "Alarm updated")
        }
    }

    fun toggleAlarmEnabled(alarm: AlarmEntity, enabled: Boolean) {
        viewModelScope.launch {
            repository.toggleAlarmEnabled(alarm, enabled)
            toast(if (enabled) "${alarm.label} enabled" else "${alarm.label} paused")
        }
    }

    fun toggleAlarmKeepInExamPause(alarm: AlarmEntity, keep: Boolean) {
        viewModelScope.launch {
            repository.toggleAlarmKeepInExamPause(alarm, keep)
        }
    }

    fun deleteAlarm(alarm: AlarmEntity) {
        viewModelScope.launch {
            repository.deleteAlarm(alarm)
            toast("Alarm deleted")
        }
    }

    fun triggerAlarmChallenge(challenge: ActiveAlarmChallenge) {
        _activeChallenge.value = challenge
    }

    fun previewAlarmChallenge(alarm: AlarmEntity) {
        _activeChallenge.value = ActiveAlarmChallenge(
            alarmId = alarm.id,
            label = alarm.label,
            categoryKey = alarm.category,
            snoozeMinutes = alarm.snoozeMinutes,
            soundEnabled = alarm.soundEnabled,
            vibrationEnabled = alarm.vibrationEnabled,
            challengeKey = alarm.dismissChallenge,
            difficulty = alarm.challengeDifficulty,
            isPreview = true
        )
    }

    fun completeActiveAlarmChallenge() {
        val current = _activeChallenge.value
        _activeChallenge.value = null
        if (current != null && !current.isPreview) {
            viewModelScope.launch {
                repository.recordAlarmChallengeSolved(current.alarmId)
            }
            toast("Alarm stopped! Nice work.")
        } else if (current != null) {
            toast("Challenge cleared!")
        }
    }

    fun snoozeActiveAlarm() {
        val current = _activeChallenge.value ?: return
        _activeChallenge.value = null
        if (!current.isPreview) {
            viewModelScope.launch {
                val alarm = repository.findAlarmById(current.alarmId)
                if (alarm != null) {
                    repository.scheduleAlarmSnooze(alarm)
                }
            }
        }
        toast("Snoozed for ${current.snoozeMinutes} min")
    }

    // ---- Freeform Notes ----
    fun saveNote(note: NoteEntity) {
        viewModelScope.launch {
            repository.saveNote(note)
            toast(if (note.id == 0L) "Note saved" else "Note updated")
        }
    }

    fun toggleNotePin(note: NoteEntity) {
        viewModelScope.launch {
            repository.toggleNotePin(note)
        }
    }

    fun deleteNote(note: NoteEntity) {
        viewModelScope.launch {
            repository.deleteNote(note)
            toast("Note deleted")
        }
    }

    // ---- Backup & Reset ----
    suspend fun exportBackupJson(): String = repository.exportBackupJson()

    fun importBackupJson(rawJson: String) {
        viewModelScope.launch {
            val result = repository.importBackupJson(rawJson)
            result.onSuccess {
                toast("Backup restored successfully")
            }.onFailure { err ->
                toast(err.message ?: "Failed to restore backup")
            }
        }
    }

    fun notifyMessage(msg: String) = toast(msg)

    fun resetToDefaults() {
        viewModelScope.launch {
            repository.resetToDefaults()
            toast("Reset to default LevelUP starter data")
        }
    }

    class Factory(private val repository: BaseLayerRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return BaseLayerViewModel(repository) as T
        }
    }
}
