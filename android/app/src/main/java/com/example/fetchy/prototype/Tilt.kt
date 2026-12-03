package com.example.fetchy.prototype

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView

/**
 * The tilt of the phone, from -1 to 1 on each axis, around the way it was held when the view opened.
 * [x]: left side down is negative, right side down is positive. [y]: top edge away is negative, towards the person positive.
 * Without a gravity sensor (emulator, some tablets) it stays at 0 and [available] is false: every view also works by touch.
 */
@Stable
class Tilt {
    var x by mutableFloatStateOf(0f)
    var y by mutableFloatStateOf(0f)
    var available by mutableStateOf(false)

    internal var rawRoll = 0f
    internal var rawPitch = 0f
    internal var neutralRoll: Float? = null
    internal var neutralPitch: Float? = null

    /** Takes the current way of holding the phone as flat. */
    fun recenter() {
        neutralRoll = rawRoll
        neutralPitch = rawPitch
        x = 0f
        y = 0f
    }
}

/** A fixed tilt for previews and screenshots; null on the phone, where the sensor is read. */
val LocalTiltOverride = staticCompositionLocalOf<Tilt?> { null }

/** Reads gravity while the view is on screen, and stops when it leaves. */
@Composable
fun rememberTilt(): Tilt {
    LocalTiltOverride.current?.let { return it }
    val context = LocalContext.current
    val tilt = remember { Tilt() }
    DisposableEffect(Unit) {
        val manager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val sensor = manager.getDefaultSensor(Sensor.TYPE_GRAVITY) ?: manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val (gx, gy, gz) = Triple(event.values[0], event.values[1], event.values[2])
                tilt.rawRoll = TiltMath.rollDegrees(gx, gy, gz)
                tilt.rawPitch = TiltMath.pitchDegrees(gx, gy, gz)
                if (tilt.neutralRoll == null) tilt.recenter()
                tilt.x = TiltMath.smooth(tilt.x, TiltMath.normalise(tilt.rawRoll, tilt.neutralRoll ?: 0f))
                tilt.y = TiltMath.smooth(tilt.y, TiltMath.normalise(tilt.rawPitch, tilt.neutralPitch ?: 0f))
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        if (sensor != null) {
            tilt.available = true
            manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
        }
        onDispose { manager.unregisterListener(listener) }
    }
    return tilt
}

/** Short vibrations, to feel the notches of the dial and the drops in the tray. Through the view: no permission needed. */
class Haptics(private val view: View) {
    /** A light tick, as a notch under the finger. */
    fun tick() {
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }

    /** A firmer click, for a page turned or a photo dropped. */
    fun click() {
        view.performHapticFeedback(
            if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.VIRTUAL_KEY,
        )
    }
}

@Composable
fun rememberHaptics(): Haptics {
    val view = LocalView.current
    return remember(view) { Haptics(view) }
}
