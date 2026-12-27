package com.nerdflanders.simpletodo.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.Query
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Dao
interface ReminderDao {
    @Query("SELECT * FROM reminders ORDER BY dueAt ASC, id ASC")
    fun observeAll(): Flow<List<Reminder>>

    @Query("SELECT * FROM reminders WHERE id = :id")
    suspend fun find(id: Long): Reminder?

    @Query("SELECT * FROM reminders WHERE completed = 0 AND notified = 0")
    suspend fun pending(): List<Reminder>

    @Insert
    suspend fun insert(reminder: Reminder): Long

    @Query("UPDATE reminders SET completed = 1 WHERE id = :id")
    suspend fun complete(id: Long)

    @Query("UPDATE reminders SET notified = 1 WHERE id = :id")
    suspend fun markNotified(id: Long)

    @Query("DELETE FROM reminders WHERE id = :id")
    suspend fun delete(id: Long)
}

@Database(entities = [Reminder::class], version = 1, exportSchema = true)
abstract class ReminderDatabase : RoomDatabase() {
    abstract fun reminders(): ReminderDao
}
