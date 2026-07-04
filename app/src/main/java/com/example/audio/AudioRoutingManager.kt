package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.AudioTrack
import android.media.MediaPlayer
import android.os.Build
import android.util.Log

class AudioRoutingManager(private val context: Context) {

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var audioFocusRequest: AudioFocusRequest? = null
    private var onFocusChangeListener: AudioManager.OnAudioFocusChangeListener? = null

    /**
     * Requests AudioFocus for recording/playback.
     * Uses modern AudioFocusRequest for Android O (API 26) and above,
     * and fallback deprecated requestAudioFocus for older versions.
     */
    fun requestAudioFocus(
        onFocusChange: (Int) -> Unit
    ): Boolean {
        Log.d("AudioRoutingManager", "Requesting AudioFocus...")
        onFocusChangeListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
            Log.d("AudioRoutingManager", "AudioFocus changed: $focusChange")
            onFocusChange(focusChange)
        }

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAcceptsDelayedFocusGain(true)
                .setOnAudioFocusChangeListener(onFocusChangeListener!!)
                .build()
            
            audioFocusRequest = focusRequest
            val result = audioManager.requestAudioFocus(focusRequest)
            result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        } else {
            @Suppress("DEPRECATION")
            val result = audioManager.requestAudioFocus(
                onFocusChangeListener,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN_TRANSIENT
            )
            result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        }
    }

    /**
     * Releases/Abandons AudioFocus.
     */
    fun abandonAudioFocus() {
        Log.d("AudioRoutingManager", "Abandoning AudioFocus...")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            audioFocusRequest?.let {
                audioManager.abandonAudioFocusRequest(it)
            }
            audioFocusRequest = null
        } else {
            onFocusChangeListener?.let {
                @Suppress("DEPRECATION")
                audioManager.abandonAudioFocus(it)
            }
        }
        onFocusChangeListener = null
    }

    /**
     * Finds connected Bluetooth audio output devices (A2DP or SCO).
     */
    fun getBluetoothOutputDevice(): AudioDeviceInfo? {
        val devices = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        for (device in devices) {
            if (device.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                device.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO) {
                Log.d("AudioRoutingManager", "Found Bluetooth output device: ${device.productName} (Type: ${device.type})")
                return device
            }
        }
        return null
    }

    /**
     * Finds built-in mic or wired headset mic for high-fidelity capture,
     * specifically isolating from low-fidelity Bluetooth SCO.
     */
    fun getHighFidelityInputDevice(): AudioDeviceInfo? {
        val devices = audioManager.getDevices(AudioManager.GET_DEVICES_INPUTS)
        // Prefer wired headset first (has direct proximity mic)
        for (device in devices) {
            if (device.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                device.type == AudioDeviceInfo.TYPE_USB_HEADSET) {
                Log.d("AudioRoutingManager", "Found wired high-fidelity input device: ${device.productName}")
                return device
            }
        }
        // Then prefer built-in mic
        for (device in devices) {
            if (device.type == AudioDeviceInfo.TYPE_BUILTIN_MIC) {
                Log.d("AudioRoutingManager", "Found built-in high-fidelity input device: ${device.productName}")
                return device
            }
        }
        return null
    }

    /**
     * Ensures Bluetooth SCO is OFF to prevent microphone degradation to 8kHz/16kHz mono.
     * This isolates the microphone to high-fidelity capture.
     */
    fun isolateMicrophoneForHighFidelity() {
        try {
            if (audioManager.isBluetoothScoOn) {
                Log.d("AudioRoutingManager", "Disabling Bluetooth SCO to preserve microphone fidelity...")
                audioManager.stopBluetoothSco()
                audioManager.isBluetoothScoOn = false
            }
            // Ensure speakerphone is off for isolated headset/mic recording
            audioManager.isSpeakerphoneOn = false
        } catch (e: Exception) {
            Log.e("AudioRoutingManager", "Error isolating microphone", e)
        }
    }

    /**
     * Routes the specified AudioTrack to Bluetooth output if connected.
     */
    fun routeAudioTrackToBluetooth(track: AudioTrack?): Boolean {
        if (track == null) return false
        val btDevice = getBluetoothOutputDevice()
        return if (btDevice != null) {
            Log.d("AudioRoutingManager", "Routing AudioTrack to Bluetooth: ${btDevice.productName}")
            val success = track.setPreferredDevice(btDevice)
            Log.d("AudioRoutingManager", "AudioTrack routing success: $success")
            success
        } else {
            Log.d("AudioRoutingManager", "No Bluetooth device found, playing through default audio track routing")
            false
        }
    }

    /**
     * Routes the specified MediaPlayer to Bluetooth output if connected.
     */
    fun routeMediaPlayerToBluetooth(player: MediaPlayer?): Boolean {
        if (player == null) return false
        val btDevice = getBluetoothOutputDevice()
        return if (btDevice != null) {
            Log.d("AudioRoutingManager", "Routing MediaPlayer to Bluetooth: ${btDevice.productName}")
            val success = player.setPreferredDevice(btDevice)
            Log.d("AudioRoutingManager", "MediaPlayer routing success: $success")
            success
        } else {
            Log.d("AudioRoutingManager", "No Bluetooth device found, playing through default media player routing")
            false
        }
    }
}
