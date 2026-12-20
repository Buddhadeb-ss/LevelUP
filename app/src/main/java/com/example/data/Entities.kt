package com.example.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.squareup.moshi.JsonClass

enum class AnchorType(val key: String) {
    GYM("GYM"),
    RECAP("RECAP"),
    CUSTOM("CUSTOM")
}

enum class RepeatMode(val key: String) {
    WEEKLY_DAYS("WEEKLY_DAYS"),
    INTERVAL_DAYS("INTERVAL_DAYS")
}

enum class AlarmCategory(val key: String, val label: String) {
    GYM("GYM", "Gym"),
    WAKE("WAKE", "Wake Up"),
    RECAP("RECAP", "Study"),
    HABIT("HABIT", "Habit"),
    CUSTOM("CUSTOM", "Custom");

    companion object {
        fun fromKey(key: String): AlarmCategory = when (key) {
            "RETAKE", "LAB" -> RECAP
            else -> entries.firstOrNull { it.key == key } ?: CUSTOM
        }
    }
}

enum class DismissChallenge(val key: String, val label: String, val shortLabel: String) {
    NONE("NONE", "Simple Dismiss", "Off"),
    MATH("MATH", "Math Addition", "Math"),
    TILES("TILES", "Choose the Tiles", "Tiles"),
    RANDOM("RANDOM", "Random (Math / Tiles)", "Random");

    companion object {
        fun fromKey(key: String): DismissChallenge = entries.firstOrNull { it.key == key } ?: MATH
    }
}

enum class NoteAccent(val key: String, val label: String) {
    SLATE("slate", "Slate"),
    EMERALD("emerald", "Emerald"),
    AMBER("amber", "Amber"),
    CYAN("cyan", "Cyan"),
    ROSE("rose", "Rose"),
    INDIGO("indigo", "Indigo");

    companion object {
        fun fromKey(key: String): NoteAccent = entries.firstOrNull { it.key == key } ?: SLATE
    }
}

enum class CatchUpTargetDay(val key: String, val label: String) {
    UNASSIGNED("UNASSIGNED", "Unscheduled"),
    SAT("SAT", "Saturday"),
    SUN("SUN", "Sunday");

    companion object {
        fun fromKey(key: String): CatchUpTargetDay = entries.firstOrNull { it.key == key } ?: SAT
    }
}

@JsonClass(generateAdapter = true)
@Entity(tableName = "daily_anchors")
data class DailyAnchorEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val subtitle: String = "",
    val hour: Int = 18,
    val minute: Int = 0,
    val iconKey: String = "check",
    val anchorType: String = AnchorType.CUSTOM.key,
    val tracksGymStreak: Boolean = false,
    val autoRolloverToWeekend: Boolean = false,
    val sortOrder: Int = 0
)

@JsonClass(generateAdapter = true)
@Entity(
    tableName = "anchor_completions",
    primaryKeys = ["anchorId", "dateIso"],
    foreignKeys = [
        ForeignKey(
            entity = DailyAnchorEntity::class,
            parentColumns = ["id"],
            childColumns = ["anchorId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class AnchorCompletionEntity(
    val anchorId: Long,
    val dateIso: String,
    val completedAtMillis: Long = System.currentTimeMillis()
)

@JsonClass(generateAdapter = true)
@Entity(
    tableName = "catchup_items",
    indices = [Index(value = ["sourceAnchorId", "originDateIso"], unique = false)]
)
data class CatchUpItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val subtitle: String = "",
    val sourceAnchorId: Long? = null,
    val originDateIso: String,
    val targetDay: String = CatchUpTargetDay.SAT.key,
    val isCompleted: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@JsonClass(generateAdapter = true)
@Entity(tableName = "alarms")
data class AlarmEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String,
    val hour: Int,
    val minute: Int,
    val repeatMode: String = RepeatMode.WEEKLY_DAYS.key,
    /** Bitmask for Mon=1<<0 .. Sun=1<<6. Default Mon-Fri = 31 */
    val weeklyDaysMask: Int = 31,
    val intervalDays: Int = 2,
    val intervalAnchorDateIso: String = "",
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val snoozeMinutes: Int = 10,
    val category: String = AlarmCategory.CUSTOM.key,
    val isEnabled: Boolean = true,
    val keepDuringExamPause: Boolean = false,
    val dismissChallenge: String = DismissChallenge.MATH.key,
    val challengeDifficulty: Int = 1 // 1 = Easy, 2 = Medium
)

@JsonClass(generateAdapter = true)
@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String = "",
    val content: String = "",
    val tag: String = "Personal",
    val accentColor: String = NoteAccent.SLATE.key,
    val isPinned: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@JsonClass(generateAdapter = true)
@Entity(tableName = "consistency_events")
data class ConsistencyEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateIso: String,
    val eventType: String,
    val refId: Long = 0,
    val createdAtMillis: Long = System.currentTimeMillis()
)
