package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "voice_profiles")
data class VoiceProfile(
    @PrimaryKey val voiceId: String,
    val profileName: String,
    val styleTag: String = "Country Rap",
    val localFilePath: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)
