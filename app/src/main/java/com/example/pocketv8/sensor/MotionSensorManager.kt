package com.example.pocketv8.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * IMU -> speed/throttle estimator.
 *
 * Input:  TYPE_LINEAR_ACCELERATION (gravity already removed by the OS), per-axis low-passed.
 *
 * Model: an **intensity envelope follower** (NOT an integral of |a|).
 *   Integrating the acceleration *magnitude* is a one-way ratchet: deceleration also
 *   has |a| > 0, so v only ever rises and only falls via a gated idle decay — which is
 *   exactly the bug where "speed stays maxed until you stop for several seconds". Instead
 *   we track how hard the phone is moving *right now*:
 *     - fast ATTACK when motion increases   (rev rises instantly)
 *     - slower RELEASE when motion eases    (winds down smoothly when you slow down / stop)
 *   Release uses a real time constant so the feel is identical regardless of sensor rate.
 *
 * Output is delivered on the SensorManager thread.
 * Speed/throttle stay in [0, MAX_SPEED] / [0, 1] — the C++ synth contract is unchanged.
 */
class MotionSensorManager(
    context: Context,
    private val onMotion: (speed: Float, throttle: Float) -> Unit
) : SensorEventListener {

    private val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val sensor: Sensor? =
        sm.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION)

    // low-pass state (one pole per axis)
    private var ax = 0f
    private var ay = 0f
    private var az = 0f

    private var lastNanos: Long = 0L

    // intensity envelope, normalized 0..1 (this IS the throttle)
    private var env = 0f

    fun start() {
        sensor?.let { sm.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) }
        // No LINEAR_ACCELERATION? onMotion never fires; engine simply idles.
    }

    fun stop() {
        sm.unregisterListener(this)
        env = 0f
        lastNanos = 0L
        // Push a final zero so the UI/synth settle immediately on Stop.
        onMotion(0f, 0f)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    override fun onSensorChanged(event: SensorEvent) {
        val t = event.timestamp
        if (lastNanos == 0L) { lastNanos = t; return }
        val dt = (t - lastNanos) * 1e-9f // seconds
        lastNanos = t
        if (dt <= 0f || dt > 0.5f) return // skip bad samples / gaps after resume

        // (1) low-pass each axis: y += (x - y) * alpha
        val a = LOWPASS_ALPHA
        ax += (event.values[0] - ax) * a
        ay += (event.values[1] - ay) * a
        az += (event.values[2] - az) * a

        // (2) instantaneous motion intensity (m/s^2), with a small dead zone to reject
        //     hand tremor / holding noise so a still phone reads as truly idle.
        val aMag = sqrt(ax * ax + ay * ay + az * az)
        val norm = ((aMag - DEAD) / (ACCEL_FULL - DEAD)).coerceIn(0f, 1f)
        val target = norm.pow(POWER_CURVE) // shaping: more response in the low end

        // (3) envelope follower: fast attack, slower release (frame-rate independent).
        val tau = if (target > env) TAU_ATTACK else TAU_RELEASE
        val k = 1f - exp(-dt / tau)
        env += (target - env) * k

        val speed = env * MAX_SPEED
        onMotion(speed, env)
    }

    companion object {
        // --- tunables (sized for shaking a phone; tweak by ear) ---
        private const val LOWPASS_ALPHA = 0.30f // input weight; smaller = smoother/laggier
        private const val DEAD          = 0.5f  // m/s^2 below this => idle (rejects tremor)
        private const val ACCEL_FULL    = 8.0f  // m/s^2 that maps to full speed
        private const val POWER_CURVE   = 0.7f  // <1 => more sensitive at low motion
        private const val TAU_ATTACK    = 0.06f // s — how fast throttle rises
        private const val TAU_RELEASE   = 0.45f // s — how fast it winds down when easing
        private const val MAX_SPEED     = 20f   // spec: 0..20 m/s
    }
}
