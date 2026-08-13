package com.example.pocketv8.audio

/**
 * Thin JNI bridge to the native Oboe engine (libpocketv8.so).
 *
 * All real-time wavetable synthesis happens in C++ (cpp/oboe_synth.cpp). Kotlin only
 * owns engine lifetime and forwards control parameters. [setPreset] and
 * [setSpeedThrottle] may be called from any thread — the native callback reads them
 * atomically, so preset switches take effect without restarting the audio stream.
 *
 * EXTENSION POINTS (kept stable so the C++ core can be swapped later):
 *  - Replace the wavetable synth with Superpowered SDK behind the same native interface.
 *  - Move engine ownership into [AudioForegroundService] for background playback.
 */
class AudioEngine {

    // --- native ---
    private external fun nativeCreateEngine(): Boolean
    private external fun nativeStart(): Boolean
    private external fun nativeStop(): Boolean
    private external fun nativeSetPreset(presetId: Int)
    private external fun nativeSetSpeedThrottle(speed: Float, throttle: Float)
    private external fun nativeDestroy()

    fun create(): Boolean = nativeCreateEngine()
    fun start(): Boolean = nativeStart()
    fun stop(): Boolean = nativeStop()
    fun setPreset(presetId: Int) = nativeSetPreset(presetId)
    fun setSpeedThrottle(speed: Float, throttle: Float) =
        nativeSetSpeedThrottle(speed, throttle)
    fun destroy() = nativeDestroy()

    /**
     * In-app purchase hook (placeholder). When premium is unlocked the native engine
     * could e.g. enable extra presets, remove the banner, or raise output gain.
     * Wire this to BillingClient once premium features are defined.
     */
    fun setPremiumMode(enabled: Boolean) {
        // TODO: billing integration + native call-through once premium features exist.
    }

    companion object {
        init {
            System.loadLibrary("pocketv8")
        }
    }
}
