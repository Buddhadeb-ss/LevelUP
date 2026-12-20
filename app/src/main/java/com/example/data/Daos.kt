package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface DailyAnchorDao {
    @Query("SELECT * FROM daily_anchors ORDER BY sortOrder ASC, id ASC")
    fun observeAll(): Flow<List<DailyAnchorEntity>>

    @Query("SELECT * FROM daily_anchors ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllOnce(): List<DailyAnchorEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(anchor: DailyAnchorEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(anchors: List<DailyAnchorEntity>)

    @Update
    suspend fun update(anchor: DailyAnchorEntity)

    @Delete
    suspend fun delete(anchor: DailyAnchorEntity)

    @Query("DELETE FROM daily_anchors")
    suspend fun deleteAll()
}

@Dao
interface AnchorCompletionDao {
    @Query("SELECT * FROM anchor_completions WHERE dateIso = :dateIso")
    fun observeByDate(dateIso: String): Flow<List<AnchorCompletionEntity>>

    @Query("SELECT * FROM anchor_completions")
    suspend fun getAllOnce(): List<AnchorCompletionEntity>

    @Query("SELECT * FROM anchor_completions WHERE anchorId = :anchorId AND dateIso = :dateIso LIMIT 1")
    suspend fun find(anchorId: Long, dateIso: String): AnchorCompletionEntity?

    @Query("SELECT dateIso FROM anchor_completions WHERE anchorId IN (SELECT id FROM daily_anchors WHERE tracksGymStreak = 1) ORDER BY dateIso DESC")
    suspend fun getGymCompletionDatesDesc(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(completion: AnchorCompletionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(completions: List<AnchorCompletionEntity>)

    @Query("DELETE FROM anchor_completions WHERE anchorId = :anchorId AND dateIso = :dateIso")
    suspend fun delete(anchorId: Long, dateIso: String)

    @Query("DELETE FROM anchor_completions")
    suspend fun deleteAll()
}

@Dao
interface CatchUpDao {
    @Query("SELECT * FROM catchup_items ORDER BY isCompleted ASC, targetDay ASC, originDateIso DESC")
    fun observeAll(): Flow<List<CatchUpItemEntity>>

    @Query("SELECT * FROM catchup_items ORDER BY originDateIso DESC")
    suspend fun getAllOnce(): List<CatchUpItemEntity>

    @Query("SELECT COUNT(*) FROM catchup_items WHERE sourceAnchorId = :anchorId AND originDateIso = :originDateIso")
    suspend fun countForAnchorDate(anchorId: Long, originDateIso: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: CatchUpItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<CatchUpItemEntity>)

    @Update
    suspend fun update(item: CatchUpItemEntity)

    @Delete
    suspend fun delete(item: CatchUpItemEntity)

    @Query("DELETE FROM catchup_items")
    suspend fun deleteAll()
}

@Dao
interface AlarmDao {
    @Query("SELECT * FROM alarms ORDER BY hour ASC, minute ASC, id ASC")
    fun observeAll(): Flow<List<AlarmEntity>>

    @Query("SELECT * FROM alarms ORDER BY hour ASC, minute ASC, id ASC")
    suspend fun getAllOnce(): List<AlarmEntity>

    @Query("SELECT * FROM alarms WHERE id = :id LIMIT 1")
    suspend fun findById(id: Long): AlarmEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(alarm: AlarmEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(alarms: List<AlarmEntity>)

    @Update
    suspend fun update(alarm: AlarmEntity)

    @Delete
    suspend fun delete(alarm: AlarmEntity)

    @Query("DELETE FROM alarms")
    suspend fun deleteAll()
}

@Dao
interface NoteDao {
    @Query("SELECT * FROM notes ORDER BY isPinned DESC, updatedAtMillis DESC, id DESC")
    fun observeAll(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes ORDER BY isPinned DESC, updatedAtMillis DESC, id DESC")
    suspend fun getAllOnce(): List<NoteEntity>

    @Query("SELECT * FROM notes WHERE id = :id LIMIT 1")
    suspend fun findById(id: Long): NoteEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(note: NoteEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(notes: List<NoteEntity>)

    @Update
    suspend fun update(note: NoteEntity)

    @Delete
    suspend fun delete(note: NoteEntity)

    @Query("DELETE FROM notes")
    suspend fun deleteAll()
}

@Dao
interface ConsistencyEventDao {
    @Query("SELECT * FROM consistency_events ORDER BY dateIso DESC, createdAtMillis DESC")
    fun observeAll(): Flow<List<ConsistencyEventEntity>>

    @Query("SELECT * FROM consistency_events ORDER BY dateIso DESC")
    suspend fun getAllOnce(): List<ConsistencyEventEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(event: ConsistencyEventEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(events: List<ConsistencyEventEntity>)

    @Query("DELETE FROM consistency_events")
    suspend fun deleteAll()
}
