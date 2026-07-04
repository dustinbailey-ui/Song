package com.example.ui

import android.app.Application
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import com.example.audio.AudioRoutingManager
import androidx.lifecycle.viewModelScope
import com.example.audio.AndroidAudioRecorder
import com.example.audio.VocalGuideBeatPlayer
import com.example.data.AppDatabase
import com.example.data.VoiceProfile
import com.example.data.VoiceProfileRepository
import com.example.network.GeminiRepository
import com.example.network.LyricGenerationResult
import com.example.network.VocalAnalysisResult
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

sealed interface AnalysisUiState {
    object Idle : AnalysisUiState
    object Loading : AnalysisUiState
    data class Success(val result: VocalAnalysisResult) : AnalysisUiState
    data class Error(val message: String) : AnalysisUiState
}

sealed interface LyricUiState {
    object Idle : LyricUiState
    object Loading : LyricUiState
    data class Success(val result: LyricGenerationResult) : LyricUiState
    data class Error(val message: String) : LyricUiState
}

data class GenreInfo(
    val name: String,
    val description: String,
    val iconEmoji: String,
    val characteristic: String
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val context = application.applicationContext
    private val database = AppDatabase.getDatabase(context)
    private val repository = VoiceProfileRepository(database.voiceProfileDao())
    private val audioRecorder = AndroidAudioRecorder(context)
    private val geminiRepository = GeminiRepository()
    private val audioRoutingManager = AudioRoutingManager(context)
    
    // Vocal guide beat player for headphones playback
    val vocalGuideBeatPlayer = VocalGuideBeatPlayer(context)

    // Volume Mixer States
    val bluetoothTrackVolume = MutableStateFlow(0.7f)
    val micGainValue = MutableStateFlow(0.8f)

    init {
        viewModelScope.launch {
            bluetoothTrackVolume.collect { vol ->
                vocalGuideBeatPlayer.volume = vol
                try {
                    backgroundMediaPlayer?.setVolume(vol, vol)
                } catch (e: Exception) {
                    Log.e("MainViewModel", "Error setting background track volume", e)
                }
            }
        }
        viewModelScope.launch {
            micGainValue.collect { gain ->
                audioRecorder.playbackVolume = gain
            }
        }
    }

    // Database voice profiles
    val voiceProfiles: StateFlow<List<VoiceProfile>> = repository.allProfiles
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // UI Input States
    val artistName = MutableStateFlow("")
    val selectedGenre = MutableStateFlow("Country Rap (Hick-Hop)")

    // Audio recording state
    private val _isRecording = MutableStateFlow(false)
    val isRecording = _isRecording.asStateFlow()
    
    val playBeatDuringRecording = MutableStateFlow(true)

    // Local background track states
    val backgroundTrackUri = MutableStateFlow<Uri?>(null)
    val backgroundTrackName = MutableStateFlow<String?>(null)
    val isBackgroundTrackPlaying = MutableStateFlow(false)
    val playBackgroundTrackDuringRecording = MutableStateFlow(false)

    private var backgroundMediaPlayer: MediaPlayer? = null

    private val _recordingDurationSecs = MutableStateFlow(0)
    val recordingDurationSecs = _recordingDurationSecs.asStateFlow()

    private val _recordedFile = MutableStateFlow<File?>(null)
    val recordedFile = _recordedFile.asStateFlow()

    // Audio playback state
    private val _isPlaying = MutableStateFlow(false)
    val isPlaying = _isPlaying.asStateFlow()

    // Gemini API states
    private val _analysisState = MutableStateFlow<AnalysisUiState>(AnalysisUiState.Idle)
    val analysisState = _analysisState.asStateFlow()

    private val _lyricState = MutableStateFlow<LyricUiState>(LyricUiState.Idle)
    val lyricState = _lyricState.asStateFlow()

    private val _morningSongState = MutableStateFlow<LyricUiState>(LyricUiState.Idle)
    val morningSongState = _morningSongState.asStateFlow()

    private val _activeSongPrompt = MutableStateFlow("")
    val activeSongPrompt = _activeSongPrompt.asStateFlow()

    // Predefined Genres list
    val availableGenres = listOf(
        GenreInfo(
            name = "Country Rap (Hick-Hop)",
            description = "A cougar of acoustic banjos, rural storytelling, and heavy 808 trap hits.",
            iconEmoji = "🤠",
            characteristic = "130 BPM • Sliding Acoustic Melodies • Snappy Snare Drums"
        ),
        GenreInfo(
            name = "Outlaw Trap",
            description = "Dark, gritty country themes matched with slow, crushing sub-bass and slide guitars.",
            iconEmoji = "🎸",
            characteristic = "75 BPM • Heavy Distorted Bass • Resonant Dobro"
        ),
        GenreInfo(
            name = "Folk Hip-Hop",
            description = "Gentle storytelling, warm acoustic chord progressions, and organic boom-bap rhythm.",
            iconEmoji = "🪵",
            characteristic = "90 BPM • Soft Snap Claps • Warm Plucked Guitar"
        ),
        GenreInfo(
            name = "Delta Blues-Rap",
            description = "Expressive smoky slide-guitar riffs, classic harmonica, and a slow, heavy pulse.",
            iconEmoji = "💨",
            characteristic = "80 BPM • Muddy Resonator • Distorted Kick"
        ),
        GenreInfo(
            name = "Southern Trap",
            description = "Energetic, fast-paced hi-hat rolls, brass horns, and rapid-fire lyric delivery.",
            iconEmoji = "🔥",
            characteristic = "140 BPM • Rolling Hi-Hats • Aggressive Horn Stabs"
        ),
        GenreInfo(
            name = "Rock-Rap",
            description = "High intensity, crunching electric guitar riffs, and heavy acoustic drums.",
            iconEmoji = "⚡",
            characteristic = "120 BPM • Distortion Guitar • Overdriven Snare"
        ),
        GenreInfo(
            name = "Indie Pop-Rap",
            description = "Sweet, bouncy synthesizer melodies, crisp claps, and uplifting melodic choruses.",
            iconEmoji = "🌟",
            characteristic = "110 BPM • Melodic Synths • Upbeat Swings"
        ),
        GenreInfo(
            name = "Cyberpunk Synthwave-Rap",
            description = "Futuristic synthesized basslines, bright retro neon leads, and robotic vocoded vocal style.",
            iconEmoji = "🌌",
            characteristic = "115 BPM • Neon Synths • Robotic Vocoder"
        ),
        GenreInfo(
            name = "Lofi Whisper-Rap",
            description = "Extremely relaxing, soft study-beat jazz chords with intimate, quiet whispered flow.",
            iconEmoji = "☕",
            characteristic = "85 BPM • Breathy Flow • Cozy Jazz Chords"
        ),
        GenreInfo(
            name = "Melodic R&B-Trap",
            description = "Polished, rich vocal runs paired with heavy reverb, auto-tuned hooks, and rolling sub-bass.",
            iconEmoji = "🎙️",
            characteristic = "125 BPM • Auto-Tune Hooks • Ambient 808s"
        )
    )

    private var durationJob: Job? = null

    fun startRecording() {
        if (_isRecording.value) return
        stopPlayback()
        _analysisState.value = AnalysisUiState.Idle

        // Start backing beat in ear buds/headphones if enabled
        if (playBeatDuringRecording.value) {
            vocalGuideBeatPlayer.startBeat()
        }

        // Start local backing track if enabled
        if (playBackgroundTrackDuringRecording.value) {
            startBackgroundTrack()
        }

        // Create random file in cache dir
        val file = File(context.cacheDir, "vocal_${System.currentTimeMillis()}.mp4")
        _recordedFile.value = file
        audioRecorder.startRecording(file)
        _isRecording.value = true
        _recordingDurationSecs.value = 0

        durationJob = viewModelScope.launch {
            while (_isRecording.value) {
                delay(1000)
                _recordingDurationSecs.value += 1
            }
        }
    }

    fun stopRecording() {
        if (!_isRecording.value) return
        audioRecorder.stopRecording()
        vocalGuideBeatPlayer.stopBeat()
        stopBackgroundTrack()
        _isRecording.value = false
        durationJob?.cancel()
        durationJob = null
    }

    fun startPlayback() {
        val file = _recordedFile.value ?: return
        if (_isPlaying.value) return
        _isPlaying.value = true
        audioRecorder.startPlayback(file) {
            _isPlaying.value = false
        }
    }

    fun stopPlayback() {
        if (!_isPlaying.value) return
        audioRecorder.stopPlayback()
        _isPlaying.value = false
    }

    fun setBackgroundTrack(uri: Uri, name: String) {
        stopBackgroundTrack()
        backgroundTrackUri.value = uri
        backgroundTrackName.value = name
    }

    fun startBackgroundTrack() {
        val uri = backgroundTrackUri.value ?: return
        if (isBackgroundTrackPlaying.value) return
        try {
            // Request audio focus before starting background track
            audioRoutingManager.requestAudioFocus { focusChange ->
                Log.d("MainViewModel", "Background track AudioFocus change: $focusChange")
                if (focusChange == AudioManager.AUDIOFOCUS_LOSS || 
                    focusChange == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) {
                    stopBackgroundTrack()
                }
            }

            backgroundMediaPlayer?.release()
            backgroundMediaPlayer = MediaPlayer().apply {
                setDataSource(context, uri)
                prepare()
                isLooping = true
                
                // Route background track to Bluetooth if available
                audioRoutingManager.routeMediaPlayerToBluetooth(this)
                // Isolate microphone for high-fidelity vocal capture
                audioRoutingManager.isolateMicrophoneForHighFidelity()

                start()
            }
            isBackgroundTrackPlaying.value = true
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun stopBackgroundTrack() {
        try {
            backgroundMediaPlayer?.stop()
            backgroundMediaPlayer?.release()
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            backgroundMediaPlayer = null
            isBackgroundTrackPlaying.value = false
            // Abandon audio focus
            audioRoutingManager.abandonAudioFocus()
        }
    }

    fun clearBackgroundTrack() {
        stopBackgroundTrack()
        backgroundTrackUri.value = null
        backgroundTrackName.value = null
    }

    fun runVoiceAnalysis() {
        val file = _recordedFile.value
        val name = artistName.value.ifBlank { "Unknown Artist" }
        if (file == null || !file.exists()) {
            _analysisState.value = AnalysisUiState.Error("Please record a voice sample first.")
            return
        }

        _analysisState.value = AnalysisUiState.Loading
        viewModelScope.launch {
            try {
                val result = geminiRepository.analyzeVoice(file, name)
                _analysisState.value = AnalysisUiState.Success(result)
                // Auto-set the recommended genre
                selectedGenre.value = result.recommendedGenre
            } catch (e: Exception) {
                _analysisState.value = AnalysisUiState.Error(e.localizedMessage ?: "Failed to analyze vocal characteristics.")
            }
        }
    }

    fun applyRecommendation(genre: String) {
        selectedGenre.value = genre
    }

    fun saveVoiceProfile() {
        val name = artistName.value.ifBlank { "Unnamed Artist" }
        val genre = selectedGenre.value
        val filePath = _recordedFile.value?.absolutePath
        val uniqueId = "voice_" + System.currentTimeMillis()

        viewModelScope.launch {
            repository.insertProfile(
                VoiceProfile(
                    voiceId = uniqueId,
                    profileName = name,
                    styleTag = genre,
                    localFilePath = filePath
                )
            )
            // Reset state
            artistName.value = ""
            _recordedFile.value = null
            _analysisState.value = AnalysisUiState.Idle
        }
    }

    fun deleteProfile(voiceId: String) {
        viewModelScope.launch {
            repository.deleteProfile(voiceId)
        }
    }

    fun generateLyricsForProfile(profile: VoiceProfile, userPrompt: String) {
        _activeSongPrompt.value = userPrompt
        _lyricState.value = LyricUiState.Loading

        viewModelScope.launch {
            try {
                val result = geminiRepository.generateLyrics(
                    artistName = profile.profileName,
                    genre = profile.styleTag,
                    prompt = userPrompt
                )
                _lyricState.value = LyricUiState.Success(result)
            } catch (e: Exception) {
                _lyricState.value = LyricUiState.Error(e.localizedMessage ?: "Failed to compose song track lyrics.")
            }
        }
    }

    fun playMockProfileRecording(profile: VoiceProfile) {
        val path = profile.localFilePath ?: return
        val file = File(path)
        if (file.exists()) {
            _recordedFile.value = file
            startPlayback()
        }
    }

    fun clearLyricState() {
        _lyricState.value = LyricUiState.Idle
        _activeSongPrompt.value = ""
    }

    fun generateMorningSong(profile: VoiceProfile, weather: String, events: List<String>, notes: String) {
        _morningSongState.value = LyricUiState.Loading
        viewModelScope.launch {
            try {
                val eventsSummary = if (events.isEmpty()) "No scheduled events (relaxing day!)" else events.joinToString("; ")
                val notesSummary = if (notes.isBlank()) "Keep shining and stay positive." else notes
                
                val promptText = """
                    Write a custom "Morning Song" or "Day's Beginning Song" specifically themed around:
                    - Current Weather: $weather
                    - Calendar Schedule / Today's Events: $eventsSummary
                    - Daily Notes or Headlines: $notesSummary
                    
                    The song MUST be custom-tailored to the voice profile named '${profile.profileName}' in the style of '${profile.styleTag}'.
                    Ensure the verses and chorus creatively weave in these actual daily details, transforming a schedule and the weather into a highly motivating, rhythmic flow to start the day.
                """.trimIndent()

                val result = geminiRepository.generateLyrics(
                    artistName = profile.profileName,
                    genre = profile.styleTag,
                    prompt = promptText
                )
                _morningSongState.value = LyricUiState.Success(result)
            } catch (e: Exception) {
                _morningSongState.value = LyricUiState.Error(e.localizedMessage ?: "Failed to generate morning song.")
            }
        }
    }

    fun clearMorningSongState() {
        _morningSongState.value = LyricUiState.Idle
    }

    override fun onCleared() {
        super.onCleared()
        audioRecorder.stopRecording()
        audioRecorder.stopPlayback()
        vocalGuideBeatPlayer.stopBeat()
        stopBackgroundTrack()
    }
}
