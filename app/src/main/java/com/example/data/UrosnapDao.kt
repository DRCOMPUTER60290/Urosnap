package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface UrosnapDao {

    @Query("SELECT * FROM voiding_entries ORDER BY timestampMillis DESC, id DESC")
    fun observeAllEntries(): Flow<List<VoidingEntryEntity>>

    @Query("SELECT * FROM voiding_entries ORDER BY timestampMillis DESC, id DESC")
    suspend fun getAllEntriesOnce(): List<VoidingEntryEntity>

    @Query("SELECT COUNT(*) FROM voiding_entries WHERE source = :source")
    suspend fun countBySource(source: String): Int

    @Query("SELECT COUNT(*) FROM voiding_entries")
    suspend fun countAllEntries(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntry(entry: VoidingEntryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntries(entries: List<VoidingEntryEntity>): List<Long>

    @Update
    suspend fun updateEntry(entry: VoidingEntryEntity)

    @Query("DELETE FROM voiding_entries WHERE id = :id")
    suspend fun deleteEntryById(id: Long)

    @Query("DELETE FROM voiding_entries WHERE source = :source")
    suspend fun deleteBySource(source: String)

    @Query("DELETE FROM voiding_entries")
    suspend fun deleteAllEntries()

    @Query("SELECT * FROM reminders ORDER BY hour ASC, minute ASC, id ASC")
    fun observeAllReminders(): Flow<List<ReminderEntity>>

    @Query("SELECT * FROM reminders WHERE id = :id LIMIT 1")
    suspend fun getReminderById(id: Long): ReminderEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReminder(reminder: ReminderEntity): Long

    @Update
    suspend fun updateReminder(reminder: ReminderEntity)

    @Query("DELETE FROM reminders WHERE id = :id")
    suspend fun deleteReminderById(id: Long)

    @Query("DELETE FROM reminders")
    suspend fun deleteAllReminders()
}
