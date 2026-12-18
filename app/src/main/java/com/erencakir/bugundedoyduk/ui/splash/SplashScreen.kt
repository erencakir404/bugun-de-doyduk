package com.erencakir.bugundedoyduk.ui.splash

import android.app.Activity
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.erencakir.bugundedoyduk.R
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SplashScreen(
    onFinished: () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val scale = remember { Animatable(0.84f) }
    val alpha = remember { Animatable(0f) }
    val view = LocalView.current

    // Koyu ve açık tema için ayrı, belirgin ama gözü yormayan akıcı açılış animasyonu
    val infinite = rememberInfiniteTransition(label = "splash_ambient")
    val progress by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "splash_wave"
    )
    val haloPulse by infinite.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.14f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "splash_halo"
    )

    DisposableEffect(view, isDark) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val prevLightStatus = controller?.isAppearanceLightStatusBars
        val prevLightNav = controller?.isAppearanceLightNavigationBars
        controller?.isAppearanceLightStatusBars = !isDark
        controller?.isAppearanceLightNavigationBars = !isDark
        onDispose {
            if (prevLightStatus != null) controller.isAppearanceLightStatusBars = prevLightStatus
            if (prevLightNav != null) controller.isAppearanceLightNavigationBars = prevLightNav
        }
    }

    LaunchedEffect(Unit) {
        alpha.animateTo(1f, animationSpec = tween(380, easing = FastOutSlowInEasing))
    }
    LaunchedEffect(Unit) {
        scale.animateTo(1f, animationSpec = tween(520, easing = FastOutSlowInEasing))
    }
    LaunchedEffect(Unit) {
        delay(1550L)
        onFinished()
    }

    val baseBg = if (isDark) Color(0xFF07100B) else Color(0xFFFAF7F2)
    val titleColor = if (isDark) Color(0xFFF3F8F5) else Color(0xFF1C1917)
    val tagBg = if (isDark) Color(0xFF153827).copy(alpha = 0.90f) else Color(0xFFE2F2E9)
    val tagBorder = if (isDark) Color(0xFF337856) else Color(0xFFAED8C1)
    val tagText = if (isDark) Color(0xFFC8EBD7) else Color(0xFF13462E)
    val copyrightColor = if (isDark) Color.White.copy(alpha = 0.70f) else Color(0xFF6B6560)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(baseBg),
        contentAlignment = Alignment.Center
    ) {
        // Tema-duyarlı doğal hareketli arka plan (Aurora dalgaları + yükselen huzurlu ışık tanecikleri + genişleyen halka)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val rad = (progress * 2.0 * PI).toFloat()
            val dx = cos(rad) * w * 0.14f
            val dy = sin(rad) * h * 0.10f

            if (isDark) {
                // KOYU TEMA: Zümrüt aurora dalgaları + yumuşak ateş böceği ışık tanecikleri
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF228B5B).copy(alpha = 0.52f), Color.Transparent),
                        center = Offset(w * 0.80f + dx, h * 0.74f - dy),
                        radius = w * 0.95f
                    ),
                    radius = w * 0.95f,
                    center = Offset(w * 0.80f + dx, h * 0.74f - dy)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF145235).copy(alpha = 0.62f), Color.Transparent),
                        center = Offset(w * 0.22f - dx, h * 0.24f + dy),
                        radius = w * 0.85f
                    ),
                    radius = w * 0.85f,
                    center = Offset(w * 0.22f - dx, h * 0.24f + dy)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFE06635).copy(alpha = 0.22f), Color.Transparent),
                        center = Offset(w * 0.50f + dy, h * 0.48f - dx),
                        radius = w * 0.60f
                    ),
                    radius = w * 0.60f,
                    center = Offset(w * 0.50f + dy, h * 0.48f - dx)
                )

                // Merkezden dışa doğru yumuşakça genişleyen nefes halkası
                val rippleRadius = w * (0.20f + progress * 0.42f)
                val rippleAlpha = (1f - progress) * 0.32f
                drawCircle(
                    color = Color(0xFF4AD08B).copy(alpha = rippleAlpha),
                    radius = rippleRadius,
                    center = Offset(w * 0.5f, h * 0.47f),
                    style = Stroke(width = 2.5f)
                )

                // Yukarı doğru süzülen 9 doğal ışık taneciği
                for (i in 0 until 9) {
                    val px = w * (0.12f + (i * 0.095f)) + sin(rad + i) * 18f
                    val py = h * ((1.05f - ((progress + i * 0.13f) % 1.0f)) * 0.92f)
                    val pAlpha = (sin(((progress + i * 0.13f) % 1.0f) * PI).toFloat() * 0.55f).coerceIn(0f, 0.55f)
                    drawCircle(
                        color = if (i % 3 == 0) Color(0xFFFFA57A).copy(alpha = pAlpha) else Color(0xFF6AE8A6).copy(alpha = pAlpha),
                        radius = 3.5f + (i % 3) * 2.2f,
                        center = Offset(px, py)
                    )
                }
            } else {
                // AÇIK TEMA: Ferah adaçayı & sıcak şeftali gün ışığı dalgaları + yumuşak botanik tanecikler
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF9DD9B9).copy(alpha = 0.68f), Color.Transparent),
                        center = Offset(w * 0.82f + dx, h * 0.22f + dy),
                        radius = w * 0.90f
                    ),
                    radius = w * 0.90f,
                    center = Offset(w * 0.82f + dx, h * 0.22f + dy)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFACCB1).copy(alpha = 0.66f), Color.Transparent),
                        center = Offset(w * 0.18f - dx, h * 0.78f - dy),
                        radius = w * 0.88f
                    ),
                    radius = w * 0.88f,
                    center = Offset(w * 0.18f - dx, h * 0.78f - dy)
                )

                val rippleRadius = w * (0.20f + progress * 0.40f)
                val rippleAlpha = (1f - progress) * 0.26f
                drawCircle(
                    color = Color(0xFF1B5E3F).copy(alpha = rippleAlpha),
                    radius = rippleRadius,
                    center = Offset(w * 0.5f, h * 0.47f),
                    style = Stroke(width = 2.5f)
                )

                for (i in 0 until 8) {
                    val px = w * (0.14f + (i * 0.10f)) + cos(rad + i) * 16f
                    val py = h * ((1.02f - ((progress + i * 0.15f) % 1.0f)) * 0.90f)
                    val pAlpha = (sin(((progress + i * 0.15f) % 1.0f) * PI).toFloat() * 0.42f).coerceIn(0f, 0.42f)
                    drawCircle(
                        color = if (i % 2 == 0) Color(0xFF1B5E3F).copy(alpha = pAlpha) else Color(0xFFD95326).copy(alpha = pAlpha),
                        radius = 4f + (i % 3) * 2.5f,
                        center = Offset(px, py)
                    )
                }
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .padding(32.dp)
                .scale(scale.value)
                .alpha(alpha.value)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(164.dp)
                        .scale(haloPulse)
                        .clip(CircleShape)
                        .background(
                            if (isDark) Color(0xFF2E9E66).copy(alpha = 0.24f)
                            else Color(0xFF1B5E3F).copy(alpha = 0.14f)
                        )
                )
                Image(
                    painter = painterResource(id = R.drawable.brand_logo),
                    contentDescription = stringResource(R.string.app_name),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(136.dp)
                        .clip(CircleShape)
                        .border(
                            width = 2.dp,
                            color = if (isDark) Color.White.copy(alpha = 0.26f) else Color(0xFF1B5E3F).copy(alpha = 0.28f),
                            shape = CircleShape
                        )
                )
            }
            Spacer(modifier = Modifier.height(22.dp))
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = titleColor
            )
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                shape = CircleShape,
                color = tagBg,
                border = BorderStroke(1.dp, tagBorder)
            ) {
                Text(
                    text = "Yemek ve Tatlı Tarifleri • 12 Market",
                    style = MaterialTheme.typography.labelLarge,
                    color = tagText,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }
        }

        Text(
            text = "© 2026 Bugün de Doyduk\nTüm Hakları Saklıdır — İzinsiz Kopyalanamaz (5846 FSEK)",
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.3.sp,
                lineHeight = 16.sp
            ),
            color = copyrightColor,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 22.dp)
                .alpha(alpha.value)
        )
    }
}
