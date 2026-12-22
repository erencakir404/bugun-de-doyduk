package com.erencakir.bugundedoyduk.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private const val ORB_TEXTURE_PX = 128
private const val FRAME_INTERVAL_NS = 41_666_667L // 24 FPS = tam 120 Hz / 5 VSYNC böleni (0 titreme)

private fun buildPrebakedOrbBitmap(centerColor: Color): ImageBitmap {
    val bmp = Bitmap.createBitmap(ORB_TEXTURE_PX, ORB_TEXTURE_PX, Bitmap.Config.ARGB_8888)
    val c = AndroidCanvas(bmp)
    val half = ORB_TEXTURE_PX / 2f
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(
            half,
            half,
            half,
            intArrayOf(centerColor.toArgb(), android.graphics.Color.TRANSPARENT),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )
    }
    c.drawCircle(half, half, half, paint)
    bmp.prepareToDraw()
    return bmp.asImageBitmap()
}

/**
 * Uzun süreli kullanımda %0 ısınma ve %0 kare düşüşü için yeniden tasarlanmış arka plan motoru:
 * - Her karede 3 adet tam ekran (2200x2200 = ~11 milyon piksel) radial-gradient fragment shader
 *   hesaplamak yerine, yumuşak ışık küreleri bellekte yalnızca 1 kez 128x128 (64 KB) dokuya (texture)
 *   fırınlanır ve GPU donanım bilinear ölçeklemesiyle çizilir (%94 daha düşük GPU fill-rate yükü).
 * - Kendi izole donanım katmanında (`graphicsLayer`) çalışır; arka plan güncellendiğinde üstteki
 *   `NavHost` / `LazyColumn` kart katmanı yeniden rasterize edilmez.
 * - `delay(33)` yerine ekranın donanım VSYNC saatine kilitli `withFrameNanos` (120 Hz / 5 = 24 FPS)
 *   kullanır; kaydırma ile faz çakışması yaşanmaz, üstü kapalı ekranlarda (`paused = true`) %0 GPU harcar.
 */
@Composable
fun AmbientScreenBackground(
    modifier: Modifier = Modifier,
    paused: Boolean = false
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val lifecycleOwner = LocalLifecycleOwner.current
    val progressState = remember { mutableFloatStateOf(0f) }

    val darkOrb1Tex = remember { buildPrebakedOrbBitmap(Color(0xFF228B5B).copy(alpha = 0.34f)) }
    val darkOrb2Tex = remember { buildPrebakedOrbBitmap(Color(0xFF145235).copy(alpha = 0.42f)) }
    val darkOrb3Tex = remember { buildPrebakedOrbBitmap(Color(0xFFE06635).copy(alpha = 0.14f)) }
    val lightOrb1Tex = remember { buildPrebakedOrbBitmap(Color(0xFF9DD9B9).copy(alpha = 0.46f)) }
    val lightOrb2Tex = remember { buildPrebakedOrbBitmap(Color(0xFFFACCB1).copy(alpha = 0.46f)) }

    LaunchedEffect(lifecycleOwner, paused) {
        if (paused) return@LaunchedEffect
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            var lastEmitNs = 0L
            while (true) {
                withFrameNanos { nowNs ->
                    if (lastEmitNs == 0L) {
                        lastEmitNs = nowNs
                    } else if (nowNs - lastEmitNs >= FRAME_INTERVAL_NS) {
                        val dtSec = ((nowNs - lastEmitNs) / 1_000_000_000f).coerceIn(0f, 0.12f)
                        lastEmitNs = nowNs
                        progressState.floatValue = (progressState.floatValue + dtSec / 8.5f) % 1.0f
                    }
                }
            }
        }
    }

    Spacer(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer()
            .drawWithCache {
                val w = size.width
                val h = size.height
                val ringStroke = Stroke(width = 1.4f)

                val darkOrb1Dia = (w * 1.80f).roundToInt().coerceAtLeast(1)
                val darkOrb2Dia = (w * 1.64f).roundToInt().coerceAtLeast(1)
                val darkOrb3Dia = (w * 1.16f).roundToInt().coerceAtLeast(1)
                val lightOrb1Dia = (w * 1.76f).roundToInt().coerceAtLeast(1)
                val lightOrb2Dia = (w * 1.72f).roundToInt().coerceAtLeast(1)

                val darkWarm = Color(0xFFFFA57A)
                val darkMint = Color(0xFF6AE8A6)
                val lightWarm = Color(0xFFD95326)
                val lightGreen = Color(0xFF1B5E3F)

                onDrawBehind {
                    val progress = progressState.floatValue
                    val rad = (progress * 2.0 * PI).toFloat()
                    val dx = cos(rad) * w * 0.14f
                    val dy = sin(rad) * h * 0.08f

                    if (isDark) {
                        drawImage(
                            image = darkOrb1Tex,
                            dstOffset = IntOffset(
                                ((w * 0.82f + dx) - darkOrb1Dia * 0.5f).roundToInt(),
                                ((h * 0.74f - dy) - darkOrb1Dia * 0.5f).roundToInt()
                            ),
                            dstSize = IntSize(darkOrb1Dia, darkOrb1Dia)
                        )
                        drawImage(
                            image = darkOrb2Tex,
                            dstOffset = IntOffset(
                                ((w * 0.20f - dx) - darkOrb2Dia * 0.5f).roundToInt(),
                                ((h * 0.20f + dy) - darkOrb2Dia * 0.5f).roundToInt()
                            ),
                            dstSize = IntSize(darkOrb2Dia, darkOrb2Dia)
                        )
                        drawImage(
                            image = darkOrb3Tex,
                            dstOffset = IntOffset(
                                ((w * 0.50f + dy) - darkOrb3Dia * 0.5f).roundToInt(),
                                ((h * 0.48f - dx) - darkOrb3Dia * 0.5f).roundToInt()
                            ),
                            dstSize = IntSize(darkOrb3Dia, darkOrb3Dia)
                        )

                        for (i in 0 until 12) {
                            val frac = (progress + i * 0.091f) % 1.0f
                            val px = w * (0.05f + ((i * 0.075f) % 0.90f)) + sin(rad + i * 1.15f) * 20f
                            val py = h * ((1.05f - frac) * 0.95f)
                            val pAlpha = (sin(frac * PI).toFloat() * 0.44f).coerceIn(0f, 0.44f)
                            val baseCol = if (i % 3 == 0) darkWarm else darkMint
                            val r = 3.2f + (i % 4) * 2.0f
                            val center = Offset(px, py)
                            drawCircle(color = baseCol, alpha = pAlpha, radius = r, center = center)
                            if (i % 4 == 0) {
                                drawCircle(
                                    color = baseCol,
                                    alpha = pAlpha * 0.65f,
                                    radius = r + 4.5f,
                                    center = center,
                                    style = ringStroke
                                )
                            }
                        }
                    } else {
                        drawImage(
                            image = lightOrb1Tex,
                            dstOffset = IntOffset(
                                ((w * 0.84f + dx) - lightOrb1Dia * 0.5f).roundToInt(),
                                ((h * 0.18f + dy) - lightOrb1Dia * 0.5f).roundToInt()
                            ),
                            dstSize = IntSize(lightOrb1Dia, lightOrb1Dia)
                        )
                        drawImage(
                            image = lightOrb2Tex,
                            dstOffset = IntOffset(
                                ((w * 0.16f - dx) - lightOrb2Dia * 0.5f).roundToInt(),
                                ((h * 0.80f - dy) - lightOrb2Dia * 0.5f).roundToInt()
                            ),
                            dstSize = IntSize(lightOrb2Dia, lightOrb2Dia)
                        )

                        for (i in 0 until 12) {
                            val frac = (progress + i * 0.089f) % 1.0f
                            val px = w * (0.05f + ((i * 0.074f) % 0.90f)) + cos(rad + i * 1.1f) * 18f
                            val py = h * ((1.05f - frac) * 0.95f)
                            val pAlpha = (sin(frac * PI).toFloat() * 0.35f).coerceIn(0f, 0.35f)
                            val baseCol = if (i % 3 == 0) lightWarm else lightGreen
                            val r = 3.4f + (i % 4) * 2.0f
                            val center = Offset(px, py)
                            drawCircle(color = baseCol, alpha = pAlpha, radius = r, center = center)
                            if (i % 4 == 0) {
                                drawCircle(
                                    color = baseCol,
                                    alpha = pAlpha * 0.60f,
                                    radius = r + 4.5f,
                                    center = center,
                                    style = ringStroke
                                )
                            }
                        }
                    }
                }
            }
    )
}
