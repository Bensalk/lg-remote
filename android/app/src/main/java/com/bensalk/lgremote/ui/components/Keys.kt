package com.bensalk.lgremote.ui.components

import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bensalk.lgremote.ui.theme.Lg
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** Whether buttons vibrate. Set at the top of the app from settings. */
val LocalHaptics = staticCompositionLocalOf { true }

fun View.tick(enabled: Boolean) {
    if (enabled) performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
}

/**
 * A remote control button. Press feedback, vibration, and optional
 * repeat-while-held (for volume, channel and arrows, like a real remote).
 */
@Composable
fun RemoteKey(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    shape: Shape = CircleShape,
    color: Color = Lg.Key,
    pressedColor: Color = Lg.KeyPressed,
    repeat: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val view = LocalView.current
    val haptics = LocalHaptics.current
    val scope = rememberCoroutineScope()
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (pressed) 0.92f else 1f, label = "keyScale")
    val click by rememberUpdatedState(onClick)
    val longClick by rememberUpdatedState(onLongClick)
    val hasLong = onLongClick != null

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(if (pressed) pressedColor else color)
            .semantics {
                role = Role.Button
                if (label != null) contentDescription = label
            }
            .pointerInput(repeat, hasLong) {
                detectTapGestures(
                    onPress = {
                        pressed = true
                        var job: Job? = null
                        if (repeat) {
                            job = scope.launch {
                                view.tick(haptics)
                                click()
                                delay(420)
                                while (isActive) {
                                    click()
                                    delay(110)
                                }
                            }
                        }
                        tryAwaitRelease()
                        job?.cancel()
                        pressed = false
                    },
                    onTap = {
                        if (!repeat) {
                            view.tick(haptics)
                            click()
                        }
                    },
                    onLongPress = if (hasLong && !repeat) {
                        {
                            view.tick(haptics)
                            longClick?.invoke()
                        }
                    } else {
                        null
                    },
                )
            },
        contentAlignment = Alignment.Center,
        content = content,
    )
}

/** Round button with an icon. */
@Composable
fun IconKey(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    iconSize: Dp = 24.dp,
    color: Color = Lg.Key,
    pressedColor: Color = Lg.KeyPressed,
    tint: Color = Lg.Text,
    repeat: Boolean = false,
) {
    RemoteKey(
        onClick = onClick,
        modifier = modifier.size(size),
        label = label,
        color = color,
        pressedColor = pressedColor,
        repeat = repeat,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(iconSize))
    }
}

/** Round button with short text, e.g. "123". */
@Composable
fun TextKey(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    fontSize: TextUnit = 15.sp,
    shape: Shape = CircleShape,
    color: Color = Lg.Key,
    repeat: Boolean = false,
    label: String = text,
) {
    RemoteKey(
        onClick = onClick,
        modifier = modifier.size(size),
        label = label,
        shape = shape,
        color = color,
        repeat = repeat,
    ) {
        Text(text, color = Lg.Text, fontSize = fontSize, fontWeight = FontWeight.SemiBold)
    }
}
