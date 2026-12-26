package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CloneDao {
    @Query("SELECT * FROM clones ORDER BY isPinned DESC, lastLaunchedAt DESC, createdAt DESC")
    fun observeAll(): Flow<List<CloneEntity>>

    @Query("SELECT * FROM clones")
    suspend fun getAllOnce(): List<CloneEntity>

    @Query("SELECT * FROM clones WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): CloneEntity?

    @Query("SELECT slotNumber FROM clones WHERE engineType = 'WEB_SANDBOX' AND slotNumber > 0")
    suspend fun getUsedSlots(): List<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CloneEntity)

    @Update
    suspend fun update(entity: CloneEntity)

    @Query("UPDATE clones SET storageBytes = :bytes WHERE id = :id")
    suspend fun updateStorage(id: String, bytes: Long)

    @Query("UPDATE clones SET launchCount = launchCount + 1, lastLaunchedAt = :timestamp, lastError = NULL WHERE id = :id")
    suspend fun markLaunched(id: String, timestamp: Long)

    @Query("UPDATE clones SET lastError = :error WHERE id = :id")
    suspend fun setError(id: String, error: String?)

    @Query("DELETE FROM clones WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM clones")
    suspend fun deleteAll()
}

@Dao
interface CloneLogDao {
    @Query("SELECT * FROM clone_logs ORDER BY timestamp DESC LIMIT 120")
    fun observeRecent(): Flow<List<CloneLogEntity>>

    @Insert
    suspend fun insert(log: CloneLogEntity)

    @Query("DELETE FROM clone_logs")
    suspend fun clear()
}
