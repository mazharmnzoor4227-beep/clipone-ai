package com.clipone.app.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ClipDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(clip: ClipEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(clips: List<ClipEntity>)

    @Query("SELECT * FROM clips ORDER BY createdAt DESC")
    fun all(): Flow<List<ClipEntity>>

    @Query("SELECT * FROM clips WHERE jobId = :jobId")
    suspend fun forJob(jobId: String): List<ClipEntity>

    @Query("SELECT * FROM clips WHERE id = :id")
    suspend fun byId(id: String): ClipEntity?

    @Query("DELETE FROM clips WHERE id = :id")
    suspend fun delete(id: String)
}

@Dao
interface JobDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(job: JobEntity)

    @Query("SELECT * FROM jobs ORDER BY createdAt DESC")
    fun all(): Flow<List<JobEntity>>

    @Query("SELECT * FROM jobs WHERE id = :id")
    suspend fun byId(id: String): JobEntity?

    @Query("DELETE FROM jobs WHERE id = :id")
    suspend fun delete(id: String)
}
