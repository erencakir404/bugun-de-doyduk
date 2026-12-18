package com.erencakir.bugundedoyduk.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView

/**
 * Doğal, göz yormayan yaylı (spring) dokunma animasyonu + tok, hoş dokunma sesi & hafif titreşim.
 */
fun Modifier.naturalPressScale(pressedScale: Float = 0.96f): Modifier = composed {
    var pressed by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val view = LocalView.current
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "natural_press_scale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    val up = waitForUpOrCancellation()
                    pressed = false
                    // Yalnızca gerçek buton tıklamasında ses çal; ekran kaydırma (scroll/drag) hareketinde ses çalma!
                    if (up != null) {
                        val dragDistance = (up.position - down.position).getDistance()
                        if (dragDistance < viewConfiguration.touchSlop) {
                            UiSoundEngine.playButtonTap(context)
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        }
                    }
                }
            }
        }
}

/**
 * Ana aksiyon butonları üzerinde yumuşakça kayan doğal ışık dalgalanması (sheen wave).
 */
fun Modifier.gentleButtonWave(tint: Color = Color.White): Modifier = composed {
    val infinite = rememberInfiniteTransition(label = "btn_wave")
    val shift by infinite.animateFloat(
        initialValue = -0.6f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "btn_wave_shift"
    )
    this.drawWithContent {
        drawContent()
        val startX = size.width * shift
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    tint.copy(alpha = 0.16f),
                    Color.Transparent
                ),
                start = Offset(startX - size.width * 0.35f, 0f),
                end = Offset(startX + size.width * 0.35f, size.height)
            )
        )
    }
}
