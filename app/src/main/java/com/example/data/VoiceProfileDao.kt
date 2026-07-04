package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface VoiceProfileDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProfile(profile: VoiceProfile)

    @Query("SELECT * FROM voice_profiles ORDER BY timestamp DESC")
    fun getAllProfiles(): Flow<List<VoiceProfile>>

    @Query("DELETE FROM voice_profiles WHERE voiceId = :voiceId")
    suspend fun deleteProfile(voiceId: String)
}
