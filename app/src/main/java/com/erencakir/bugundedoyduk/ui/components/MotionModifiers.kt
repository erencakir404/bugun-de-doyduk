package com.erencakir.bugundedoyduk.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.translate
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.PointerInputModifierNode
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

private val PressSpringSpec = spring<Float>(
    dampingRatio = Spring.DampingRatioMediumBouncy,
    stiffness = Spring.StiffnessMediumLow
)

/**
 * Doğal, göz yormayan yaylı (spring) dokunma animasyonu + tok, hoş dokunma sesi & hafif titreşim.
 *
 * Yüksek performanslı `ModifierNodeElement` mimarisi:
 * - `Modifier.composed` alt-bileşim maliyeti yoktur (100+ kart/butonda kaydırma sırasında 0 ms ek yük).
 * - Boşta coroutine bekletmez; yalnızca gerçek dokunuşta `placeWithLayer` (GPU katmanı) ölçekler.
 * - Parmak kaydırılırsa (scroll) dokunma sesi kesinlikle çalmaz.
 */
fun Modifier.naturalPressScale(pressedScale: Float = 0.96f): Modifier =
    this then NaturalPressScaleElement(pressedScale)

private data class NaturalPressScaleElement(
    val pressedScale: Float
) : ModifierNodeElement<NaturalPressScaleNode>() {
    override fun create(): NaturalPressScaleNode = NaturalPressScaleNode(pressedScale)

    override fun update(node: NaturalPressScaleNode) {
        node.pressedScale = pressedScale
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "naturalPressScale"
        properties["pressedScale"] = pressedScale
    }
}

private class NaturalPressScaleNode(
    var pressedScale: Float
) : Modifier.Node(),
    LayoutModifierNode,
    PointerInputModifierNode,
    CompositionLocalConsumerModifierNode {

    private val scaleAnim = Animatable(1f)
    private var animJob: Job? = null
    private var activePointerId: PointerId? = null
    private var downPosition: Offset = Offset.Zero
    private var dragged: Boolean = false

    private fun animateScaleTo(target: Float) {
        if (!isAttached) return
        if (scaleAnim.targetValue == target) return
        animJob?.cancel()
        animJob = coroutineScope.launch {
            scaleAnim.animateTo(target, animationSpec = PressSpringSpec)
        }
    }

    override fun MeasureScope.measure(
        measurable: Measurable,
        constraints: Constraints
    ): MeasureResult {
        val placeable = measurable.measure(constraints)
        return layout(placeable.width, placeable.height) {
            placeable.placeWithLayer(0, 0) {
                val s = scaleAnim.value
                scaleX = s
                scaleY = s
            }
        }
    }

    override fun onPointerEvent(
        pointerEvent: PointerEvent,
        pass: PointerEventPass,
        bounds: IntSize
    ) {
        if (pass != PointerEventPass.Initial) return
        val changes = pointerEvent.changes

        val currentId = activePointerId
        if (currentId == null) {
            val down = changes.firstOrNull { it.pressed && !it.previousPressed } ?: return
            activePointerId = down.id
            downPosition = down.position
            dragged = false
            animateScaleTo(pressedScale)
            return
        }

        val change = changes.firstOrNull { it.id == currentId }
        if (change == null) {
            activePointerId = null
            dragged = false
            animateScaleTo(1f)
            return
        }

        if (!dragged) {
            val touchSlop = currentValueOf(LocalViewConfiguration).touchSlop
            if ((change.position - downPosition).getDistance() > touchSlop) {
                dragged = true
                animateScaleTo(1f)
            }
        }

        if (!change.pressed) {
            val wasTap = !dragged
            activePointerId = null
            dragged = false
            animateScaleTo(1f)
            if (wasTap && isAttached) {
                UiSoundEngine.playButtonTap(currentValueOf(LocalContext))
                currentValueOf(LocalView).performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            }
        }
    }

    override fun onCancelPointerInput() {
        activePointerId = null
        dragged = false
        animateScaleTo(1f)
    }

    override fun onDetach() {
        animJob?.cancel()
        animJob = null
        activePointerId = null
        dragged = false
    }
}

/**
 * Kök pencere düzeyinde sıfır-tahsisli (0 recomposition) buton dokunma sesi yakalayıcısı:
 * - Parmak kaydırıldığında (`distance > touchSlop`) ASLA ses çıkarmaz.
 * - Boş arka plana dokunulduğunda (`!change.isConsumed`) ASLA ses çıkarmaz.
 * - Yalnızca gerçek bir tıklanabilir bileşen (`Button`, `FilterChip`, `Tab`, `IconButton`, `Switch` vb.)
 *   tıklamayı tükettiğinde (`PointerEventPass.Final` + `change.isConsumed`) dokunma sesi çalar;
 *   `UiSoundEngine` 68 ms debounce sayesinde `.naturalPressScale()` olan butonlarda çift çalmaz.
 */
fun Modifier.consumedTapSound(): Modifier = this then ConsumedTapSoundElement

private data object ConsumedTapSoundElement : ModifierNodeElement<ConsumedTapSoundNode>() {
    override fun create(): ConsumedTapSoundNode = ConsumedTapSoundNode()
    override fun update(node: ConsumedTapSoundNode) = Unit
    override fun InspectorInfo.inspectableProperties() {
        name = "consumedTapSound"
    }
}

private class ConsumedTapSoundNode :
    Modifier.Node(),
    PointerInputModifierNode,
    CompositionLocalConsumerModifierNode {

    private var activeId: PointerId? = null
    private var downPos: Offset = Offset.Zero
    private var dragged: Boolean = false

    override fun onPointerEvent(
        pointerEvent: PointerEvent,
        pass: PointerEventPass,
        bounds: IntSize
    ) {
        val changes = pointerEvent.changes
        if (pass == PointerEventPass.Initial) {
            if (activeId == null) {
                val down = changes.firstOrNull { it.pressed && !it.previousPressed } ?: return
                activeId = down.id
                downPos = down.position
                dragged = false
            } else {
                val ch = changes.firstOrNull { it.id == activeId } ?: return
                if (!dragged) {
                    val slop = currentValueOf(LocalViewConfiguration).touchSlop
                    if ((ch.position - downPos).getDistance() > slop) {
                        dragged = true
                    }
                }
            }
            return
        }

        if (pass == PointerEventPass.Final) {
            val id = activeId ?: return
            val ch = changes.firstOrNull { it.id == id }
            if (ch == null) {
                activeId = null
                dragged = false
                return
            }
            if (!ch.pressed) {
                val shouldPlay = !dragged && ch.isConsumed && isAttached
                activeId = null
                dragged = false
                if (shouldPlay) {
                    UiSoundEngine.playButtonTap(currentValueOf(LocalContext))
                }
            }
        }
    }

    override fun onCancelPointerInput() {
        activeId = null
        dragged = false
    }
}

/**
 * Ana aksiyon butonları üzerinde yumuşakça kayan doğal ışık dalgalanması (sheen wave).
 * Sürekli 30 FPS döngü yerine VSYNC uyumlu 1.1 sn geçiş + 2.8 sn dinlenme aralığıyla boşta %0 CPU/GPU harcar.
 */
fun Modifier.gentleButtonWave(tint: Color = Color.White): Modifier = composed {
    val lifecycleOwner = LocalLifecycleOwner.current
    val shiftState = remember { mutableFloatStateOf(-1.0f) }
    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                var startNs = 0L
                while (true) {
                    var done = false
                    androidx.compose.runtime.withFrameNanos { nowNs ->
                        if (startNs == 0L) startNs = nowNs
                        val t = ((nowNs - startNs) / 1_150_000_000f).coerceIn(0f, 1f)
                        shiftState.floatValue = -0.6f + t * 2.2f
                        if (t >= 1f) done = true
                    }
                    if (done) break
                }
                shiftState.floatValue = -1.0f
                delay(2_800L)
            }
        }
    }
    this.drawWithCache {
        val bandWidth = size.width * 0.70f
        val sheenBrush = Brush.linearGradient(
            colors = listOf(Color.Transparent, tint.copy(alpha = 0.16f), Color.Transparent),
            start = Offset(0f, 0f),
            end = Offset(bandWidth, size.height)
        )
        onDrawWithContent {
            drawContent()
            val s = shiftState.floatValue
            if (s > -0.75f && s < 1.65f) {
                val leftOffset = size.width * s - bandWidth * 0.5f
                translate(left = leftOffset) {
                    drawRect(brush = sheenBrush, size = size.copy(width = bandWidth))
                }
            }
        }
    }
}
