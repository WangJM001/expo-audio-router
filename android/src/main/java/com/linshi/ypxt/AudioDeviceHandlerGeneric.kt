package com.linshi.ypxt

import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.util.Log

/**
 * [AudioRouterModule.AudioDeviceHandlerInterface] module implementing device handling for
 * all post-M Android versions. This handler can be used on any Android versions >= M, but by
 * default it's only used on versions < O, since versions >= O use ConnectionService, but it
 * can be disabled.
 */
class AudioDeviceHandlerGeneric(
    private val audioManager: AudioManager
) : AudioRouterModule.AudioDeviceHandlerInterface, AudioManager.OnAudioFocusChangeListener {

    /**
     * Reference to the main [AudioRouterModule].
     */
    private lateinit var module: AudioRouterModule

    /**
     * Indicator that we have lost audio focus.
     */
    private var audioFocusLost = false

    /**
     * [Runnable] for running audio device detection in the audio thread.
     * This is only used on Android >= M.
     */
    private val onAudioDeviceChangeRunner = Runnable {
        val devices = HashSet<String>()
        val deviceInfos = audioManager.getDevices(AudioManager.GET_DEVICES_ALL)

        for (info in deviceInfos) {
            when (info.type) {
                AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> devices.add(AudioRouterModule.DEVICE_BLUETOOTH)
                AudioDeviceInfo.TYPE_BUILTIN_EARPIECE -> devices.add(AudioRouterModule.DEVICE_EARPIECE)
                AudioDeviceInfo.TYPE_BUILTIN_SPEAKER,
                AudioDeviceInfo.TYPE_HDMI -> devices.add(AudioRouterModule.DEVICE_SPEAKER)
                AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
                AudioDeviceInfo.TYPE_WIRED_HEADSET,
                TYPE_HEARING_AID,
                TYPE_USB_HEADSET -> devices.add(AudioRouterModule.DEVICE_HEADPHONES)
            }
        }

        module.replaceDevices(devices)

        Log.i(TAG, "Available audio devices: $devices")

        module.updateAudioRoute()
    }

    private val audioDeviceCallback = object : android.media.AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<AudioDeviceInfo>) {
            Log.d(TAG, "Audio devices added")
            onAudioDeviceChange()
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<AudioDeviceInfo>) {
            Log.d(TAG, "Audio devices removed")
            onAudioDeviceChange()
        }
    }

    /**
     * Helper method to trigger an audio route update when devices change. It
     * makes sure the operation is performed on the audio thread.
     */
    private fun onAudioDeviceChange() {
        module.runInAudioThread(onAudioDeviceChangeRunner)
    }

    /**
     * [AudioManager.OnAudioFocusChangeListener] interface method. Called
     * when the audio focus of the system is updated.
     *
     * @param focusChange - The type of focus change.
     */
    override fun onAudioFocusChange(focusChange: Int) {
        module.runInAudioThread {
            when (focusChange) {
                AudioManager.AUDIOFOCUS_GAIN -> {
                    Log.d(TAG, "Audio focus gained")
                    // Some other application potentially stole our audio focus
                    // temporarily. Restore our mode.
                    if (audioFocusLost) {
                        module.resetAudioRoute()
                    }
                    audioFocusLost = false
                }
                AudioManager.AUDIOFOCUS_LOSS,
                AudioManager.AUDIOFOCUS_LOSS_TRANSIENT,
                AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                    Log.d(TAG, "Audio focus lost")
                    audioFocusLost = true
                }
            }
        }
    }

    /**
     * Helper method to set the output route to a Bluetooth device.
     *
     * @param enabled true if Bluetooth should use used, false otherwise.
     */
    private fun setBluetoothAudioRoute(enabled: Boolean) {
        if (enabled) {
            audioManager.startBluetoothSco()
            audioManager.isBluetoothScoOn = true
        } else {
            audioManager.isBluetoothScoOn = false
            audioManager.stopBluetoothSco()
        }
    }

    override fun start(audioRouterModule: AudioRouterModule) {
        Log.i(TAG, "Using $TAG as the audio device handler")

        module = audioRouterModule

        // Setup runtime device change detection.
        audioManager.registerAudioDeviceCallback(audioDeviceCallback, null)

        // Do an initial detection.
        onAudioDeviceChange()
    }

    override fun stop() {
        audioManager.unregisterAudioDeviceCallback(audioDeviceCallback)
    }

    override fun setAudioRoute(device: String) {
        // Turn speaker on / off
        audioManager.isSpeakerphoneOn = device == AudioRouterModule.DEVICE_SPEAKER

        // Turn bluetooth on / off
        setBluetoothAudioRoute(device == AudioRouterModule.DEVICE_BLUETOOTH)
    }

    override fun setMode(mode: Int): Boolean {
        if (mode == AudioRouterModule.DEFAULT) {
            audioFocusLost = false
            audioManager.mode = AudioManager.MODE_NORMAL
            audioManager.abandonAudioFocus(this)
            audioManager.isSpeakerphoneOn = false
            setBluetoothAudioRoute(false)

            return true
        }

        audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
        audioManager.isMicrophoneMute = false

        val gotFocus = audioManager.requestAudioFocus(
            AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .setAcceptsDelayedFocusGain(true)
                .setOnAudioFocusChangeListener(this)
                .build()
        )

        if (gotFocus == AudioManager.AUDIOFOCUS_REQUEST_FAILED) {
            Log.w(TAG, "Audio focus request failed")
            return false
        }

        return true
    }

    companion object {
        private val TAG = AudioDeviceHandlerGeneric::class.java.simpleName

        /**
         * Constant defining a Hearing Aid. Only available on API level >= 28.
         * The value of: AudioDeviceInfo.TYPE_HEARING_AID
         */
        private const val TYPE_HEARING_AID = 23

        /**
         * Constant defining a USB headset. Only available on API level >= 26.
         * The value of: AudioDeviceInfo.TYPE_USB_HEADSET
         */
        private const val TYPE_USB_HEADSET = 22
    }
}
