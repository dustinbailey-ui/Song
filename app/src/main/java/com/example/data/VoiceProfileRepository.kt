package com.example.data

import kotlinx.coroutines.flow.Flow

class VoiceProfileRepository(private val voiceProfileDao: VoiceProfileDao) {
    val allProfiles: Flow<List<VoiceProfile>> = voiceProfileDao.getAllProfiles()

    suspend fun insertProfile(profile: VoiceProfile) {
        voiceProfileDao.insertProfile(profile)
    }

    suspend fun deleteProfile(voiceId: String) {
        voiceProfileDao.deleteProfile(voiceId)
    }
}
