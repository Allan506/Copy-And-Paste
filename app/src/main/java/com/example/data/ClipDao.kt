package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ClipDao {
    @Query("SELECT * FROM clips WHERE userId = :userId ORDER BY isPinned DESC, createdAtMillis DESC")
    fun observeClips(userId: String): Flow<List<ClipEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClip(clip: ClipEntity)

    @Query("DELETE FROM clips WHERE id = :clipId")
    suspend fun deleteClip(clipId: String)

    @Query("UPDATE clips SET isPinned = :isPinned WHERE id = :clipId")
    suspend fun updatePinned(clipId: String, isPinned: Boolean)

    @Query("UPDATE clips SET aiSummary = :summary WHERE id = :clipId")
    suspend fun updateAiSummary(clipId: String, summary: String)

    @Query("DELETE FROM clips WHERE userId = :userId")
    suspend fun clearUserClips(userId: String)
}
