package com.linshi.ypxt

import android.content.Context
import android.media.AudioManager
import android.util.Log
import expo.modules.kotlin.Promise
import expo.modules.kotlin.modules.Module
import expo.modules.kotlin.modules.ModuleDefinition
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/**
 * Module implementing a simple API to select the appropriate audio device for a
 * conference call.
 *
 * Audio calls should use [AudioRouterModule.AUDIO_CALL], which uses the
 * builtin earpiece, wired headset or bluetooth headset. The builtin earpiece is
 * the default audio device.
 *
 * Video calls should should use [AudioRouterModule.VIDEO_CALL], which uses
 * the builtin speaker, earpiece, wired headset or bluetooth headset. The
 * builtin speaker is the default audio device.
 *
 * Before a call has started and after it has ended the
 * [AudioRouterModule.DEFAULT] mode should be used.
 */
class AudioRouterModule : Module() {

    /**
     * [AudioManager] instance used to interact with the Android audio
     * subsystem.
     */
    private val audioManager: AudioManager by lazy {
        appContext.reactContext?.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }

    private var audioDeviceHandler: AudioDeviceHandlerInterface? = null

    /**
     * Audio mode currently in use.
     */
    private var mode = -1

    /**
     * List of currently available audio devices.
     */
    private var availableDevices: MutableSet<String> = HashSet()

    /**
     * Currently selected device.
     */
    private var selectedDevice: String? = null

    override fun definition() = ModuleDefinition {
        Name("AudioRouter")

        Constants(
            "DEFAULT" to DEFAULT,
            "AUDIO_CALL" to AUDIO_CALL,
            "VIDEO_CALL" to VIDEO_CALL
        )

        OnCreate {
            runInAudioThread {
                setAudioDeviceHandler()
            }
        }

        OnDestroy {
            audioDeviceHandler?.stop()
        }

        AsyncFunction("setMode") { mode: Int, promise: Promise ->
            if (mode < DEFAULT || mode > VIDEO_CALL) {
                promise.reject("setMode", "Invalid audio mode $mode", null)
                return@AsyncFunction
            }

            appContext.activityProvider?.currentActivity?.let { activity ->
                if (mode == DEFAULT) {
                    activity.volumeControlStream = AudioManager.USE_DEFAULT_STREAM_TYPE
                } else {
                    activity.volumeControlStream = AudioManager.STREAM_VOICE_CALL
                }
            }

            runInAudioThread {
                val success = try {
                    updateAudioRoute(mode, false)
                } catch (e: Throwable) {
                    Log.e(TAG, "Failed to update audio route for mode: $mode", e)
                    false
                }

                if (success) {
                    this@AudioRouterModule.mode = mode
                    promise.resolve(null)
                } else {
                    promise.reject("setMode", "Failed to set audio mode to $mode", null)
                }
            }
        }
    }

    private fun setAudioDeviceHandler() {
        audioDeviceHandler?.stop()
        audioDeviceHandler = AudioDeviceHandlerGeneric(audioManager)
        audioDeviceHandler?.start(this)
    }

    /**
     * Helper function to run operations on a dedicated thread.
     */
    fun runInAudioThread(runnable: Runnable) {
        executor.execute(runnable)
    }

    /**
     * Updates the audio route for the given mode.
     *
     * @param mode the audio mode to be used when computing the audio route.
     * @return true if the audio route was updated successfully; false, otherwise.
     */
    private fun updateAudioRoute(mode: Int, force: Boolean): Boolean {
        Log.i(TAG, "Update audio route for mode: $mode")

        if (audioDeviceHandler?.setMode(mode) == false) {
            return false
        }

        if (mode == DEFAULT) {
            selectedDevice = null
            return true
        }

        val bluetoothAvailable = availableDevices.contains(DEVICE_BLUETOOTH)
        val headsetAvailable = availableDevices.contains(DEVICE_HEADPHONES)

        // Pick the desired device based on what's available and the mode.
        val audioDevice = when {
            bluetoothAvailable -> DEVICE_BLUETOOTH
            headsetAvailable -> DEVICE_HEADPHONES
            else -> DEVICE_SPEAKER
        }

        // If the previously selected device and the current default one
        // match, do nothing.
        if (!force && selectedDevice != null && selectedDevice == audioDevice) {
            return true
        }

        selectedDevice = audioDevice
        Log.i(TAG, "Selected audio device: $audioDevice")

        audioDeviceHandler?.setAudioRoute(audioDevice)

        return true
    }

    /**
     * Gets the currently selected audio device.
     *
     * @return The selected audio device.
     */
    fun getSelectedDevice(): String? = selectedDevice

    /**
     * Resets the current device selection.
     */
    fun resetSelectedDevice() {
        selectedDevice = null
    }

    /**
     * Adds a new device to the list of available devices.
     *
     * @param device The new device.
     */
    fun addDevice(device: String) {
        availableDevices.add(device)
        resetSelectedDevice()
    }

    /**
     * Removes a device from the list of available devices.
     *
     * @param device The old device to the removed.
     */
    fun removeDevice(device: String) {
        availableDevices.remove(device)
        resetSelectedDevice()
    }

    /**
     * Replaces the current list of available devices with a new one.
     *
     * @param devices The new devices list.
     */
    fun replaceDevices(devices: Set<String>) {
        availableDevices = devices.toMutableSet()
        resetSelectedDevice()
    }

    /**
     * Re-sets the current audio route. Needed when devices changes have happened.
     */
    fun updateAudioRoute() {
        if (mode != -1) {
            updateAudioRoute(mode, false)
        }
    }

    /**
     * Re-sets the current audio route. Needed when focus is lost and regained.
     */
    fun resetAudioRoute() {
        if (mode != -1) {
            updateAudioRoute(mode, true)
        }
    }

    /**
     * Interface for the modules implementing the actual audio device management.
     */
    interface AudioDeviceHandlerInterface {
        /**
         * Start detecting audio device changes.
         * @param audioRouterModule Reference to the main [AudioRouterModule].
         */
        fun start(audioRouterModule: AudioRouterModule)

        /**
         * Stop audio device detection.
         */
        fun stop()

        /**
         * Set the appropriate route for the given audio device.
         *
         * @param device Audio device for which the route must be set.
         */
        fun setAudioRoute(device: String)

        /**
         * Set the given audio mode.
         *
         * @param mode The new audio mode to be used.
         * @return Whether the operation was successful or not.
         */
        fun setMode(mode: Int): Boolean
    }

    companion object {
        /**
         * Constants representing the audio mode.
         * - DEFAULT: Used before and after every call. It represents the default
         *   audio routing scheme.
         * - AUDIO_CALL: Used for audio only calls. It will use the earpiece by
         *   default, unless a wired or Bluetooth headset is connected.
         * - VIDEO_CALL: Used for video calls. It will use the speaker by default,
         *   unless a wired or Bluetooth headset is connected.
         */
        const val DEFAULT = 0
        const val AUDIO_CALL = 1
        const val VIDEO_CALL = 2

        /**
         * The [Log] tag [AudioRouterModule] is to log messages with.
         */
        private const val TAG = "AudioRouter"

        /**
         * Audio device types.
         */
        const val DEVICE_BLUETOOTH = "BLUETOOTH"
        const val DEVICE_EARPIECE = "EARPIECE"
        const val DEVICE_HEADPHONES = "HEADPHONES"
        const val DEVICE_SPEAKER = "SPEAKER"

        /**
         * [ExecutorService] for running all audio operations on a dedicated
         * thread.
         */
        private val executor: ExecutorService = Executors.newSingleThreadExecutor()
    }
}
