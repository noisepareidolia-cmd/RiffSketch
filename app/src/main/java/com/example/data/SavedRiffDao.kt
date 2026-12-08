package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SavedRiffDao {
    @Query("SELECT * FROM saved_riffs WHERE isDraft = 0 ORDER BY updatedAtMs DESC")
    fun observeSavedRiffs(): Flow<List<SavedRiffEntity>>

    @Query("SELECT * FROM saved_riffs WHERE isDraft = 1 LIMIT 1")
    suspend fun getDraft(): SavedRiffEntity?

    @Query("SELECT * FROM saved_riffs WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): SavedRiffEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: SavedRiffEntity): Long

    @Query("DELETE FROM saved_riffs WHERE id = :id")
    suspend fun deleteById(id: Long)
}
