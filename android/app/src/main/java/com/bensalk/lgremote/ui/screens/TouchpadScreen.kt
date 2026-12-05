package com.bensalk.lgremote.ui.screens

import android.app.Activity
import android.content.Context
import android.content.pm.ActivityInfo
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Mouse
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bensalk.lgremote.tv.TvManager
import com.bensalk.lgremote.ui.components.IconKey
import com.bensalk.lgremote.ui.components.LocalHaptics
import com.bensalk.lgremote.ui.components.TextKey
import com.bensalk.lgremote.ui.components.tick
import com.bensalk.lgremote.ui.theme.Lg
import kotlin.math.roundToInt

/** Collects small finger/phone movements and sends whole pixels to the TV. */
private class Mover(private val send: (Int, Int) -> Unit) {
    private var restX = 0f
    private var restY = 0f
    fun add(dx: Float, dy: Float) {
        restX += dx
        restY += dy
        val x = restX.roundToInt()
        val y = restY.roundToInt()
        if (x != 0 || y != 0) {
            restX -= x
            restY -= y
            send(x, y)
        }
    }
}

/**
 * Touchpad, like the Magic Remote pointer:
 *  - Touchpad: drag a finger to move the TV pointer, tap to click.
 *  - Point with phone: hold the pad and move the phone (uses the gyroscope).
 * The strip on the right scrolls, like the Magic Remote wheel.
 */
@Composable
fun TouchpadScreen() {
    val context = LocalContext.current
    val view = LocalView.current
    val haptics = LocalHaptics.current
    val settings by TvManager.settings.collectAsState()
    val speed = settings.pointerSpeed
    val sensorManager = remember { context.getSystemService(Context.SENSOR_SERVICE) as SensorManager }
    val gyro = remember { sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE) }
    var airMode by remember { mutableStateOf(false) }
    var pointing by remember { mutableStateOf(false) }
    val mover = remember { Mover { x, y -> TvManager.move(x, y) } }
    val scroller = remember { Mover { _, y -> TvManager.scroll(y) } }

    // Landscape orientation while this screen is visible (if the setting is on).
    val activity = remember { context as? Activity }
    DisposableEffect(settings.landscapeTouchpad) {
        if (settings.landscapeTouchpad) {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }
        onDispose {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    // Gyroscope pointing, only while the pad is held.
    DisposableEffect(airMode, pointing, speed) {
        if (!airMode || !pointing || gyro == null) return@DisposableEffect onDispose { }
        var last = 0L
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                if (last != 0L) {
                    val dt = (event.timestamp - last) / 1_000_000_000f
                    // Turning left/right moves the pointer sideways, tilting moves it up/down.
                    val gain = 1400f * speed * dt
                    mover.add(-event.values[2] * gain, -event.values[0] * gain)
                }
                last = event.timestamp
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
        sensorManager.registerListener(listener, gyro, SensorManager.SENSOR_DELAY_GAME)
        onDispose { sensorManager.unregisterListener(listener) }
    }

    Column(
        Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FilterChip(
                selected = !airMode,
                onClick = { airMode = false },
                label = { Text("Touchpad") },
                leadingIcon = { Icon(Icons.Filled.Mouse, null, Modifier.size(18.dp)) },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Lg.Red),
            )
            FilterChip(
                selected = airMode,
                onClick = { airMode = true },
                enabled = gyro != null,
                label = { Text(if (gyro != null) "Point with phone" else "No gyroscope") },
                leadingIcon = { Icon(Icons.Filled.ScreenRotation, null, Modifier.size(18.dp)) },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Lg.Red),
            )
        }
        Spacer(Modifier.height(12.dp))

        Row(Modifier.fillMaxWidth().weight(1f)) {
            // The pad
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(if (pointing) Lg.KeyPressed else Lg.Surface, RoundedCornerShape(28.dp))
                    .pointerInput(airMode) {
                        detectTapGestures(
                            onPress = {
                                if (airMode) {
                                    pointing = true
                                    tryAwaitRelease()
                                    pointing = false
                                }
                            },
                            onTap = {
                                view.tick(haptics)
                                TvManager.click()
                            },
                            // While pointing with the phone, a long hold must not click on release.
                            onLongPress = if (airMode) {
                                { }
                            } else {
                                null
                            },
                        )
                    }
                    .pointerInput(airMode, speed) {
                        if (!airMode) {
                            detectDragGestures { change, drag ->
                                change.consume()
                                mover.add(drag.x * speed, drag.y * speed)
                            }
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    if (airMode) {
                        if (pointing) "Move your phone to point" else "Hold here and move your phone.\nTap to click."
                    } else {
                        "Slide to move the pointer.\nTap to click."
                    },
                    color = Lg.Faint,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(Modifier.width(10.dp))
            // Scroll strip (Magic Remote wheel)
            Box(
                Modifier
                    .width(52.dp)
                    .fillMaxHeight()
                    .background(Lg.Surface, RoundedCornerShape(26.dp))
                    .pointerInput(Unit) {
                        detectVerticalDragGestures { change, amount ->
                            change.consume()
                            scroller.add(0f, -amount / 6f)
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Filled.UnfoldMore, null, tint = Lg.Faint)
                    Text("Scroll", color = Lg.Faint, fontSize = 10.sp, fontWeight = FontWeight.Medium)
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            IconKey(Icons.AutoMirrored.Filled.ArrowBack, "Back", { TvManager.button("BACK") })
            TextKey("OK", { TvManager.button("ENTER") }, size = 56.dp)
            IconKey(Icons.Filled.Home, "Home", { TvManager.button("HOME") })
        }
        Spacer(Modifier.height(6.dp))
    }
}
