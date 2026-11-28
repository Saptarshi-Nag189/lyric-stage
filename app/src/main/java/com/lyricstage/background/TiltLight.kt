package com.lyricstage.background

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * The direction the light falls on the glass from, in screen space (y down), as a unit
 * vector. At rest it is the top-left light the glass has always had; tilting the phone
 * swings it, the way Apple's glass catches the room as the phone moves. The rim light of
 * the panels and the lyric letters and the glints on the ripples all read it.
 *
 * Reads of [direction] inside a draw block redraw that block when it moves, and it only
 * moves for a real change, so a phone lying still costs nothing. The sensor listens only
 * while something holds it ([acquire] / [release]).
 */
object TiltLight : SensorEventListener {
    val BASE = Offset(-0.62f, -0.78f)

    /** The light direction now; [BASE] whenever the sensor is off. */
    val direction = mutableStateOf(BASE)

    private var manager: SensorManager? = null
    private var users = 0
    private var angle = 0f
    private var published = 0f

    fun acquire(context: Context) {
        users++
        if (users > 1) return
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager ?: return
        val sensor = sm.getDefaultSensor(Sensor.TYPE_GRAVITY) ?: sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) ?: return
        manager = sm
        sm.registerListener(this, sensor, SensorManager.SENSOR_DELAY_UI)
    }

    fun release() {
        if (users == 0) return
        users--
        if (users > 0) return
        manager?.unregisterListener(this)
        manager = null
        angle = 0f
        published = 0f
        direction.value = BASE
    }

    override fun onSensorChanged(event: SensorEvent) {
        // rolling the phone left or right (gravity along its x axis) swings the light round
        // the rim, by up to about 40 degrees either way; a low-pass keeps it from shivering
        val gx = (event.values[0] / SensorManager.GRAVITY_EARTH).coerceIn(-1f, 1f)
        val target = -gx * MAX_SWING
        angle += (target - angle) * SMOOTHING
        if (abs(angle - published) < MIN_STEP) return
        published = angle
        val c = cos(angle)
        val s = sin(angle)
        direction.value = Offset(BASE.x * c - BASE.y * s, BASE.x * s + BASE.y * c)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private const val MAX_SWING = 0.7f
    private const val SMOOTHING = 0.15f
    private const val MIN_STEP = 0.01f
}

/**
 * Holds the tilt sensor while [enabled] and the app is in front: glass on, battery saver
 * off, reduce motion off. Anything else leaves the light fixed at [TiltLight.BASE].
 */
@Composable
fun TiltLightEffect(enabled: Boolean) {
    val context = LocalContext.current
    val resumed by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val on = enabled && resumed.isAtLeast(Lifecycle.State.RESUMED)
    DisposableEffect(on) {
        if (on) TiltLight.acquire(context.applicationContext)
        onDispose { if (on) TiltLight.release() }
    }
}
