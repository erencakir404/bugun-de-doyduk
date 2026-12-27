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
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt

private const val ORB_TEXTURE_PX = 128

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
 * %100 akıcı 120 FPS statik ambiyans arka planı:
 * - Arka planda sürekli `withFrameNanos` döngüsü veya hareketli parçacık çalıştırmaz;
 *   UI iş parçacığı ve GPU yalnızca kullanıcı etkileşiminde uyanır (0 kare düşüşü, 0 ısınma).
 * - Yumuşak orman yeşili / mint / sıcak bal-altın ışık derinliği tek seferde 128x128 dokuya
 *   fırınlanıp `drawWithCache` ile statik olarak çizilir.
 */
@Composable
fun AmbientScreenBackground(
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") paused: Boolean = false
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    val darkOrb1Tex = remember { buildPrebakedOrbBitmap(Color(0xFF228B5B).copy(alpha = 0.28f)) }
    val darkOrb2Tex = remember { buildPrebakedOrbBitmap(Color(0xFF145235).copy(alpha = 0.34f)) }
    val darkOrb3Tex = remember { buildPrebakedOrbBitmap(Color(0xFFEBC274).copy(alpha = 0.10f)) }
    val lightOrb1Tex = remember { buildPrebakedOrbBitmap(Color(0xFF9DD9B9).copy(alpha = 0.36f)) }
    val lightOrb2Tex = remember { buildPrebakedOrbBitmap(Color(0xFFFACCB1).copy(alpha = 0.30f)) }

    Spacer(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val w = size.width
                val h = size.height

                val darkOrb1Dia = (w * 1.50f).roundToInt().coerceAtLeast(1)
                val darkOrb2Dia = (w * 1.40f).roundToInt().coerceAtLeast(1)
                val darkOrb3Dia = (w * 1.05f).roundToInt().coerceAtLeast(1)
                val lightOrb1Dia = (w * 1.50f).roundToInt().coerceAtLeast(1)
                val lightOrb2Dia = (w * 1.45f).roundToInt().coerceAtLeast(1)

                onDrawBehind {
                    if (isDark) {
                        drawImage(
                            image = darkOrb1Tex,
                            dstOffset = IntOffset(
                                (w * 0.85f - darkOrb1Dia * 0.5f).roundToInt(),
                                (h * 0.78f - darkOrb1Dia * 0.5f).roundToInt()
                            ),
                            dstSize = IntSize(darkOrb1Dia, darkOrb1Dia)
                        )
                        drawImage(
                            image = darkOrb2Tex,
                            dstOffset = IntOffset(
                                (w * 0.18f - darkOrb2Dia * 0.5f).roundToInt(),
                                (h * 0.16f - darkOrb2Dia * 0.5f).roundToInt()
                            ),
                            dstSize = IntSize(darkOrb2Dia, darkOrb2Dia)
                        )
                        drawImage(
                            image = darkOrb3Tex,
                            dstOffset = IntOffset(
                                (w * 0.52f - darkOrb3Dia * 0.5f).roundToInt(),
                                (h * 0.48f - darkOrb3Dia * 0.5f).roundToInt()
                            ),
                            dstSize = IntSize(darkOrb3Dia, darkOrb3Dia)
                        )
                    } else {
                        drawImage(
                            image = lightOrb1Tex,
                            dstOffset = IntOffset(
                                (w * 0.16f - lightOrb1Dia * 0.5f).roundToInt(),
                                (h * 0.12f - lightOrb1Dia * 0.5f).roundToInt()
                            ),
                            dstSize = IntSize(lightOrb1Dia, lightOrb1Dia)
                        )
                        drawImage(
                            image = lightOrb2Tex,
                            dstOffset = IntOffset(
                                (w * 0.86f - lightOrb2Dia * 0.5f).roundToInt(),
                                (h * 0.84f - lightOrb2Dia * 0.5f).roundToInt()
                            ),
                            dstSize = IntSize(lightOrb2Dia, lightOrb2Dia)
                        )
                    }
                }
            }
    )
}
