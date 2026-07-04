package com.example.audio

import android.content.Context
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.util.Log
import java.io.File
import java.io.FileOutputStream

class AndroidAudioRecorder(private val context: Context) {

    private var recorder: MediaRecorder? = null
    private var player: MediaPlayer? = null
    private val audioRoutingManager = AudioRoutingManager(context)

    private var _playbackVolume: Float = 1.0f
    var playbackVolume: Float
        get() = _playbackVolume
        set(value) {
            _playbackVolume = value
            try {
                player?.setVolume(value, value)
            } catch (e: Exception) {
                Log.e("AndroidAudioRecorder", "Failed to set volume on MediaPlayer", e)
            }
        }

    private fun createRecorder(): MediaRecorder {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
    }

    fun startRecording(outputFile: File) {
        try {
            stopRecording() // ensure any previous recorder is released
            
            // Isolate microphone and turn off low-fidelity Bluetooth SCO
            audioRoutingManager.isolateMicrophoneForHighFidelity()
            
            createRecorder().apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(128000)
                setAudioSamplingRate(44100)
                setOutputFile(FileOutputStream(outputFile).fd)

                // On API 28+, explicitly direct input capture to built-in mic or wired headset for max fidelity
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    audioRoutingManager.getHighFidelityInputDevice()?.let { inputDevice ->
                        Log.d("AndroidAudioRecorder", "Setting high-fidelity input device: ${inputDevice.productName}")
                        setPreferredDevice(inputDevice)
                    }
                }

                prepare()
                start()
                recorder = this
            }
        } catch (e: Exception) {
            Log.e("AndroidAudioRecorder", "Failed to start recording", e)
        }
    }

    fun stopRecording() {
        try {
            recorder?.apply {
                stop()
                reset()
                release()
            }
        } catch (e: Exception) {
            Log.e("AndroidAudioRecorder", "Error stopping recorder", e)
        } finally {
            recorder = null
        }
    }

    fun startPlayback(file: File, onComplete: () -> Unit) {
        try {
            stopPlayback()
            
            // Request audio focus before starting voice playback
            audioRoutingManager.requestAudioFocus { focusChange ->
                if (focusChange == AudioManager.AUDIOFOCUS_LOSS || 
                    focusChange == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) {
                    stopPlayback()
                }
            }

            player = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                prepare()
                setVolume(_playbackVolume, _playbackVolume)
                setOnCompletionListener {
                    onComplete()
                    stopPlayback()
                }
                
                // Route voice playback to Bluetooth if connected
                audioRoutingManager.routeMediaPlayerToBluetooth(this)
                
                start()
            }
        } catch (e: Exception) {
            Log.e("AndroidAudioRecorder", "Failed to start playback", e)
        }
    }

    fun stopPlayback() {
        try {
            player?.apply {
                if (isPlaying) {
                    stop()
                }
                release()
            }
        } catch (e: Exception) {
            Log.e("AndroidAudioRecorder", "Error stopping playback", e)
        } finally {
            player = null
            audioRoutingManager.abandonAudioFocus()
        }
    }
}
