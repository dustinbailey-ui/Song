package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.AudioTrack
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.math.sin
import kotlin.math.PI
import kotlin.random.Random

data class BackingBeat(
    val id: String,
    val name: String,
    val genre: String,
    val bpm: Int,
    val description: String,
    val iconEmoji: String,
    val scaleName: String
)

class VocalGuideBeatPlayer(private val context: Context) {

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val audioRoutingManager = AudioRoutingManager(context)
    private var audioTrack: AudioTrack? = null
    private var playbackJob: Job? = null
    private val coroutineScope = CoroutineScope(Dispatchers.Default)

    private val _isBeatPlaying = MutableStateFlow(false)
    val isBeatPlaying = _isBeatPlaying.asStateFlow()

    private val _selectedBeat = MutableStateFlow(getAvailableBeats().first())
    val selectedBeat = _selectedBeat.asStateFlow()

    private val _headphonesConnected = MutableStateFlow(false)
    val headphonesConnected = _headphonesConnected.asStateFlow()

    private var _volume: Float = 0.7f
    var volume: Float
        get() = _volume
        set(value) {
            _volume = value
            try {
                audioTrack?.setVolume(value)
            } catch (e: Exception) {
                Log.e("VocalGuideBeatPlayer", "Failed to set volume on AudioTrack", e)
            }
        }

    init {
        checkHeadphoneStatus()
    }

    companion object {
        fun getAvailableBeats(): List<BackingBeat> {
            return listOf(
                BackingBeat(
                    id = "west_coast_hop",
                    name = "West Coast Hop",
                    genre = "Southern Trap / Pop-Rap",
                    bpm = 95,
                    description = "Funky synth bass, high-pitched West Coast leads, and bouncy trap kicks.",
                    iconEmoji = "🌴",
                    scaleName = "A Minor"
                ),
                BackingBeat(
                    id = "acoustic_hick_hop",
                    name = "Acoustic Hick-Hop",
                    genre = "Country Rap",
                    bpm = 130,
                    description = "Sliding roots guitar resonance, fast acoustic banjo rolls, and heavy 808 bumps.",
                    iconEmoji = "🤠",
                    scaleName = "E Pentatonic"
                ),
                BackingBeat(
                    id = "southern_trap_fire",
                    name = "Southern Trap Fire",
                    genre = "Southern Trap",
                    bpm = 140,
                    description = "Super fast double-time rolling hi-hats, booming sub kicks, and brass accents.",
                    iconEmoji = "🔥",
                    scaleName = "C Minor"
                ),
                BackingBeat(
                    id = "outlaw_heavy",
                    name = "Outlaw Grit",
                    genre = "Outlaw Trap / Blues",
                    bpm = 75,
                    description = "Dark slide guitar dobro pluck, deep slow sub-bass, and a heavy pounding stomp.",
                    iconEmoji = "🎸",
                    scaleName = "D Minor"
                ),
                BackingBeat(
                    id = "lofi_study",
                    name = "Lofi Cozy Study",
                    genre = "Lofi Whisper-Rap",
                    bpm = 85,
                    description = "Dusty vinyl crackle, cozy jazz Rhodes keys, and relaxing head-nodding snares.",
                    iconEmoji = "☕",
                    scaleName = "F Major 7"
                ),
                BackingBeat(
                    id = "melodic_rb",
                    name = "Melodic R&B Vibe",
                    genre = "Melodic R&B-Trap",
                    bpm = 120,
                    description = "Lush ambient synth pad chords, smooth vocal glide synths, and rolling sub-bass.",
                    iconEmoji = "🎙️",
                    scaleName = "G Minor"
                )
            )
        }
    }

    fun selectBeat(beat: BackingBeat) {
        _selectedBeat.value = beat
        if (_isBeatPlaying.value) {
            // Restart with the new beat
            stopBeat()
            startBeat()
        }
    }

    /**
     * Checks if headphones or Bluetooth audio devices are connected
     */
    fun checkHeadphoneStatus() {
        val devices = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        var connected = false
        for (device in devices) {
            when (device.type) {
                AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
                AudioDeviceInfo.TYPE_WIRED_HEADSET,
                AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
                AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
                AudioDeviceInfo.TYPE_USB_HEADSET -> {
                    connected = true
                }
            }
        }
        _headphonesConnected.value = connected
    }

    fun startBeat() {
        if (_isBeatPlaying.value) return
        
        // Request audio focus before starting background track/beat
        audioRoutingManager.requestAudioFocus { focusChange ->
            Log.d("VocalGuideBeatPlayer", "AudioFocus change received: $focusChange")
            if (focusChange == AudioManager.AUDIOFOCUS_LOSS || 
                focusChange == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) {
                stopBeat()
            }
        }

        _isBeatPlaying.value = true

        checkHeadphoneStatus() // double check before playing

        playbackJob = coroutineScope.launch {
            synthesizeAndPlayLoop()
        }
    }

    fun stopBeat() {
        _isBeatPlaying.value = false
        playbackJob?.cancel()
        playbackJob = null
        
        try {
            audioTrack?.apply {
                if (playState == AudioTrack.PLAYSTATE_PLAYING) {
                    stop()
                }
                release()
            }
        } catch (e: Exception) {
            Log.e("VocalGuideBeatPlayer", "Error stopping AudioTrack", e)
        } finally {
            audioTrack = null
        }
        
        // Abandon audio focus
        audioRoutingManager.abandonAudioFocus()
    }

    /**
     * Synthesizes audio samples in real-time and streams them to AudioTrack
     */
    private suspend fun synthesizeAndPlayLoop() {
        val sampleRate = 22050 // lower sample rate to be efficient and light
        val bufferSize = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(4096)

        try {
            audioTrack = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(bufferSize)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build().apply {
                    setVolume(_volume)
                }

            // Route background track through Bluetooth output if connected
            audioRoutingManager.routeAudioTrackToBluetooth(audioTrack)
            
            // Isolate microphone from Bluetooth low-fidelity SCO (forces high-fidelity capture on built-in mic/headset)
            audioRoutingManager.isolateMicrophoneForHighFidelity()

            audioTrack?.play()
        } catch (e: Exception) {
            Log.e("VocalGuideBeatPlayer", "Failed to initialize AudioTrack", e)
            _isBeatPlaying.value = false
            return
        }

        val beat = _selectedBeat.value
        val bpm = beat.bpm
        // Calculate step duration (16th notes: 4 steps per beat)
        val stepDurationMs = (60000 / bpm / 4).toLong()
        
        // Define synthesizer parameters based on selected beat scale
        val scaleFrequencies = when (beat.id) {
            "west_coast_hop" -> floatArrayOf(220f, 261.63f, 329.63f, 392f) // A minor chords
            "acoustic_hick_hop" -> floatArrayOf(164.81f, 196f, 246.94f, 293.66f) // E pentatonic / minor
            "southern_trap_fire" -> floatArrayOf(130.81f, 155.56f, 196f, 233.08f) // C minor
            "outlaw_heavy" -> floatArrayOf(146.83f, 174.61f, 220f, 261.63f) // D minor
            "lofi_study" -> floatArrayOf(174.61f, 220f, 261.63f, 349.23f) // F Major 7 chords (F, A, C, E)
            "melodic_rb" -> floatArrayOf(196f, 233.08f, 293.66f, 349.23f) // G minor / 7th
            else -> floatArrayOf(220f, 261.63f, 329.63f, 392f)
        }

        var stepCount = 0
        val pcmBuffer = ShortArray(bufferSize)

        while (_isBeatPlaying.value) {
            val startMs = System.currentTimeMillis()

            // Map current step to synthesizer sounds
            // 16-step sequencer pattern
            val step = stepCount % 16
            
            // Generate backing track sounds for this step (mono channel)
            val stepDurationSamples = (sampleRate * (stepDurationMs / 1000f)).toInt()
            var sampleIdx = 0

            while (sampleIdx < stepDurationSamples) {
                val chunkSamples = (stepDurationSamples - sampleIdx).coerceAtMost(pcmBuffer.size)
                
                for (i in 0 until chunkSamples) {
                    val globalT = sampleIdx + i
                    val tSec = globalT.toDouble() / sampleRate
                    
                    var mixedSample = 0.0

                    // 1. Kick Drum (Synthesized: rapid sine pitch sweep on steps 0, 8, 11 etc)
                    val playKick = when (beat.id) {
                        "southern_trap_fire" -> step == 0 || step == 6 || step == 8 || step == 14
                        "outlaw_heavy" -> step == 0 || step == 8
                        "lofi_study" -> step == 0 || step == 10
                        "west_coast_hop" -> step == 0 || step == 4 || step == 8 || step == 10
                        else -> step == 0 || step == 8 || step == 11
                    }
                    if (playKick) {
                        val duration = 0.15 // 150ms
                        if (tSec < duration) {
                            // rapid exponential pitch sweep down from 150Hz to 40Hz
                            val freq = 40.0 + 110.0 * (1.0 - tSec / duration) * (1.0 - tSec / duration)
                            val amplitude = (1.0 - tSec / duration) * 0.45
                            mixedSample += sin(2.0 * PI * freq * tSec) * amplitude
                        }
                    }

                    // 2. Snare / Clap (Synthesized: white noise burst on steps 4, 12)
                    val playSnare = step == 4 || step == 12
                    if (playSnare) {
                        val duration = 0.12 // 120ms
                        if (tSec < duration) {
                            val amplitude = (1.0 - tSec / duration) * 0.25
                            // White noise approximation
                            val noise = (Random.nextFloat() * 2f - 1f)
                            // Filter noise slightly by blending to give it body
                            mixedSample += noise * amplitude
                        }
                    }

                    // 3. Hi-Hat (Synthesized: short noise clicks)
                    val playHihat = when (beat.id) {
                        "southern_trap_fire" -> step % 2 == 0 || (step % 2 != 0 && Random.nextBoolean()) // rolling hi-hats
                        "lofi_study" -> step % 4 == 2
                        "outlaw_heavy" -> step % 4 == 0
                        else -> step % 2 == 0 // standard tick
                    }
                    if (playHihat) {
                        val duration = 0.02 // 20ms click
                        if (tSec < duration) {
                            val amplitude = (1.0 - tSec / duration) * 0.08
                            val noise = (Random.nextFloat() * 2f - 1f)
                            mixedSample += noise * amplitude
                        }
                    }

                    // 4. Melodic Lead Synth & Chord Pad
                    // Change chord/note every bar or 4 steps
                    val chordRootIdx = (stepCount / 4) % scaleFrequencies.size
                    val rootFreq = scaleFrequencies[chordRootIdx]
                    
                    // Simple chord notes (Root, 3rd or 5th)
                    val note1 = rootFreq
                    val note2 = rootFreq * 1.5f // fifth
                    val note3 = rootFreq * 1.2f // minor/major third approximation
                    
                    // Soft synth pad sound
                    val synthEnvelope = 0.25 // smooth sustained feel
                    val padAmplitude = 0.08
                    mixedSample += (sin(2.0 * PI * note1 * tSec) + sin(2.0 * PI * note2 * tSec) * 0.5 + sin(2.0 * PI * note3 * tSec) * 0.4) * padAmplitude

                    // Lead note (add a catchy rhythm in some beats)
                    val playLead = when (beat.id) {
                        "west_coast_hop" -> step == 2 || step == 6 || step == 10 || step == 14
                        "melodic_rb" -> step == 1 || step == 5 || step == 9 || step == 13
                        else -> false
                    }
                    if (playLead) {
                        val leadDuration = 0.18
                        if (tSec < leadDuration) {
                            val leadFreq = rootFreq * 2.0f // higher octave lead
                            val leadAmp = (1.0 - tSec / leadDuration) * 0.07
                            mixedSample += sin(2.0 * PI * leadFreq * tSec) * leadAmp
                        }
                    }

                    // Clamp to range and convert to short for PCM 16bit
                    val clampedValue = (mixedSample.coerceIn(-1.0, 1.0) * 32767.0).toInt()
                    pcmBuffer[i] = clampedValue.toShort()
                }

                // Write chunk of synthesized audio data to track
                audioTrack?.write(pcmBuffer, 0, chunkSamples)
                sampleIdx += chunkSamples
            }

            stepCount++

            // Precise step clock syncing
            val elapsedMs = System.currentTimeMillis() - startMs
            val sleepTime = stepDurationMs - elapsedMs
            if (sleepTime > 0) {
                delay(sleepTime)
            }
        }
    }
}
