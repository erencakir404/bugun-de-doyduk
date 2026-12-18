package com.erencakir.bugundedoyduk.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Açılış ekranındaki doğal, gözü dinlendiren aurora dalgaları + yukarı süzülen
 * yumuşak ışık taneciklerinin tüm uygulama ekranlarının arka planına uyarlanmış hâli.
 * Yalnızca arka arayüzde (kartların ve butonların arkasında) akıcı şekilde çalışır.
 */
@Composable
fun AmbientScreenBackground(modifier: Modifier = Modifier) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val infinite = rememberInfiniteTransition(label = "screen_splash_ambient")
    val progress by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "screen_splash_wave"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val rad = (progress * 2.0 * PI).toFloat()
        val dx = cos(rad) * w * 0.14f
        val dy = sin(rad) * h * 0.08f

        if (isDark) {
            // KOYU TEMA: Açılış ekranındaki zümrüt aurora dalgaları + yükselen huzurlu ışık tanecikleri
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF228B5B).copy(alpha = 0.34f), Color.Transparent),
                    center = Offset(w * 0.82f + dx, h * 0.74f - dy),
                    radius = w * 0.90f
                ),
                radius = w * 0.90f,
                center = Offset(w * 0.82f + dx, h * 0.74f - dy)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF145235).copy(alpha = 0.42f), Color.Transparent),
                    center = Offset(w * 0.20f - dx, h * 0.20f + dy),
                    radius = w * 0.82f
                ),
                radius = w * 0.82f,
                center = Offset(w * 0.20f - dx, h * 0.20f + dy)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFE06635).copy(alpha = 0.14f), Color.Transparent),
                    center = Offset(w * 0.50f + dy, h * 0.48f - dx),
                    radius = w * 0.58f
                ),
                radius = w * 0.58f,
                center = Offset(w * 0.50f + dy, h * 0.48f - dx)
            )

            for (i in 0 until 16) {
                val frac = (progress + i * 0.091f) % 1.0f
                val px = w * (0.05f + ((i * 0.062f) % 0.90f)) + sin(rad + i * 1.15f) * 20f
                val py = h * ((1.05f - frac) * 0.95f)
                val pAlpha = (sin(frac * PI).toFloat() * 0.46f).coerceIn(0f, 0.46f)
                val col = if (i % 3 == 0) Color(0xFFFFA57A).copy(alpha = pAlpha) else Color(0xFF6AE8A6).copy(alpha = pAlpha)
                val r = 3.2f + (i % 4) * 2.1f
                drawCircle(color = col, radius = r, center = Offset(px, py))
                if (i % 4 == 0) {
                    drawCircle(
                        color = col.copy(alpha = pAlpha * 0.65f),
                        radius = r + 4.5f,
                        center = Offset(px, py),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.4f)
                    )
                }
            }
        } else {
            // AÇIK TEMA: Açılış ekranındaki ferah adaçayı & sıcak şeftali gün ışığı dalgaları + yumuşak tanecikler
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF9DD9B9).copy(alpha = 0.46f), Color.Transparent),
                    center = Offset(w * 0.84f + dx, h * 0.18f + dy),
                    radius = w * 0.88f
                ),
                radius = w * 0.88f,
                center = Offset(w * 0.84f + dx, h * 0.18f + dy)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFACCB1).copy(alpha = 0.46f), Color.Transparent),
                    center = Offset(w * 0.16f - dx, h * 0.80f - dy),
                    radius = w * 0.86f
                ),
                radius = w * 0.86f,
                center = Offset(w * 0.16f - dx, h * 0.80f - dy)
            )

            for (i in 0 until 16) {
                val frac = (progress + i * 0.089f) % 1.0f
                val px = w * (0.05f + ((i * 0.061f) % 0.90f)) + cos(rad + i * 1.1f) * 18f
                val py = h * ((1.05f - frac) * 0.95f)
                val pAlpha = (sin(frac * PI).toFloat() * 0.36f).coerceIn(0f, 0.36f)
                val col = if (i % 3 == 0) Color(0xFFD95326).copy(alpha = pAlpha) else Color(0xFF1B5E3F).copy(alpha = pAlpha)
                val r = 3.4f + (i % 4) * 2.1f
                drawCircle(color = col, radius = r, center = Offset(px, py))
                if (i % 4 == 0) {
                    drawCircle(
                        color = col.copy(alpha = pAlpha * 0.60f),
                        radius = r + 4.5f,
                        center = Offset(px, py),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.4f)
                    )
                }
            }
        }
    }
}
