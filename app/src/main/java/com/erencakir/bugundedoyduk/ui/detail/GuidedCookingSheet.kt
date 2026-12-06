package com.erencakir.bugundedoyduk.ui.detail

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.erencakir.bugundedoyduk.data.model.Recipe
import com.erencakir.bugundedoyduk.data.voice.Ai33VoiceClient
import com.erencakir.bugundedoyduk.data.voice.VoiceGuideManager
import com.erencakir.bugundedoyduk.domain.RecipeNarrator
import com.erencakir.bugundedoyduk.domain.StepTimerParser
import com.erencakir.bugundedoyduk.domain.TurkishText
import com.erencakir.bugundedoyduk.ui.theme.VoiceStudioAccent
import com.erencakir.bugundedoyduk.ui.theme.VoiceStudioBottom
import com.erencakir.bugundedoyduk.ui.theme.VoiceStudioTop
import kotlinx.coroutines.delay
import kotlin.math.sin

private val speedOptions = listOf(0.8f, 1.0f, 1.25f, 1.5f)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GuidedCookingSheet(
    recipe: Recipe,
    perPortionKcal: Int = recipe.kcal,
    voiceGuideManager: VoiceGuideManager,
    ai33VoiceClient: Ai33VoiceClient,
    onDismiss: () -> Unit
) {
    val voiceSettings by ai33VoiceClient.settings.collectAsStateWithLifecycle()
    val isSpeaking by voiceGuideManager.isSpeaking.collectAsStateWithLifecycle()
    val isLoadingAudio by voiceGuideManager.isLoadingAudio.collectAsStateWithLifecycle()
    val positionMs by voiceGuideManager.positionMs.collectAsStateWithLifecycle()
    val durationMs by voiceGuideManager.durationMs.collectAsStateWithLifecycle()
    val voiceStatus by voiceGuideManager.statusMessage.collectAsStateWithLifecycle()

    val guidedSteps = remember(recipe.id, recipe.steps, recipe.ingredients, perPortionKcal) {
        RecipeNarrator.buildGuidedSteps(recipe, perPortionKcal)
    }
    var currentStep by remember { mutableIntStateOf(0) }
    var autoAdvance by remember { mutableStateOf(true) }
    var showFullWrittenList by remember { mutableStateOf(false) }
    var selectedSpeed by remember {
        mutableFloatStateOf(
            speedOptions.minByOrNull { kotlin.math.abs(it - voiceSettings.ai33Speed) } ?: 1.0f
        )
    }
    var voiceCommandFeedback by remember { mutableStateOf<String?>(null) }

    val activeStep = guidedSteps[currentStep]
    val detectedTimer = activeStep.detectedTimer
    var remainingSeconds by remember(currentStep) {
        mutableIntStateOf(detectedTimer?.seconds ?: 0)
    }
    var timerRunning by remember(currentStep) { mutableStateOf(false) }

    fun speakStep(stepIndex: Int = currentStep, speed: Float = selectedSpeed) {
        val target = guidedSteps[stepIndex]
        voiceGuideManager.speak(target.spokenText, speedOverride = speed) {
            if (autoAdvance && stepIndex < guidedSteps.lastIndex) {
                currentStep = stepIndex + 1
            }
        }
    }

    LaunchedEffect(currentStep) {
        speakStep(currentStep, selectedSpeed)
    }

    LaunchedEffect(timerRunning, remainingSeconds) {
        if (timerRunning && remainingSeconds > 0) {
            delay(1000L)
            remainingSeconds -= 1
            if (remainingSeconds == 0) {
                timerRunning = false
                voiceGuideManager.speak("Süre doldu! Bir sonraki adıma geçebilirsin.", speedOverride = selectedSpeed)
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose { voiceGuideManager.stop() }
    }

    val voiceCommandLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                .orEmpty()
            val norm = TurkishText.normalize(spoken)
            when {
                norm.contains("sonraki") || norm.contains("ileri") || norm.contains("devam") -> {
                    if (currentStep < guidedSteps.lastIndex) {
                        currentStep += 1
                        voiceCommandFeedback = "Komut: Sonraki adım"
                    } else {
                        voiceCommandFeedback = "Zaten son adımdasın!"
                    }
                }
                norm.contains("onceki") || norm.contains("önceki") || norm.contains("geri") -> {
                    if (currentStep > 0) {
                        currentStep -= 1
                        voiceCommandFeedback = "Komut: Önceki adım"
                    }
                }
                norm.contains("tekrar") || norm.contains("oku") -> {
                    speakStep()
                    voiceCommandFeedback = "Komut: Tekrar okunuyor"
                }
                norm.contains("dur") || norm.contains("sus") -> {
                    voiceGuideManager.stop()
                    voiceCommandFeedback = "Komut: Ses durduruldu"
                }
                else -> {
                    voiceCommandFeedback = "Anlaşılan: \"$spoken\" (Sonraki / Önceki / Tekrar / Dur)"
                }
            }
        }
    }

    val progress by animateFloatAsState(
        targetValue = (currentStep + 1).toFloat() / guidedSteps.size.toFloat(),
        label = "step_progress"
    )

    Dialog(
        onDismissRequest = {
            voiceGuideManager.stop()
            onDismiss()
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(VoiceStudioTop, VoiceStudioBottom, Color(0xFF0A1712))
                    )
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Üst çubuk
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = {
                            voiceGuideManager.stop()
                            onDismiss()
                        },
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.12f),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Close, contentDescription = "Kapat", tint = Color.White)
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f).padding(horizontal = 8.dp)) {
                        Text(
                            text = "Sesli Tarif",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = recipe.title,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.72f),
                            maxLines = 1
                        )
                    }

                    Surface(
                        onClick = { showFullWrittenList = !showFullWrittenList },
                        shape = CircleShape,
                        color = if (showFullWrittenList) VoiceStudioAccent else Color.White.copy(alpha = 0.12f),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.FormatListNumbered,
                                contentDescription = "Tüm adımları yazılı gör",
                                tint = if (showFullWrittenList) Color(0xFF0B2118) else Color.White
                            )
                        }
                    }
                }

                // Aktif ses motoru rozeti
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, VoiceStudioAccent.copy(alpha = 0.35f)),
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Icon(
                            imageVector = if (voiceSettings.useAi33 && voiceSettings.isAi33Configured) {
                                Icons.Rounded.AutoAwesome
                            } else {
                                Icons.Rounded.GraphicEq
                            },
                            contentDescription = null,
                            tint = VoiceStudioAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (voiceSettings.useAi33 && voiceSettings.isAi33Configured) {
                                "AI33 • ${voiceSettings.voiceName.ifBlank { "Seçili Ses" }}"
                            } else {
                                "Türkçe Sesli Rehber"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White
                        )
                        if (isLoadingAudio) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(13.dp),
                                strokeWidth = 1.8.dp,
                                color = VoiceStudioAccent
                            )
                        }
                    }
                }

                // Adım ilerleme göstergesi
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${activeStep.stepNumber} / ${guidedSteps.size} • ${activeStep.title}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = VoiceStudioAccent
                        )
                        Text(
                            text = "%${((currentStep + 1) * 100) / guidedSteps.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.7f)
                        )
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        color = VoiceStudioAccent,
                        trackColor = Color.White.copy(alpha = 0.14f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape)
                    )
                }

                // Canlı ses dalgası görselleştiricisi
                AudioWaveformVisualizer(isActive = isSpeaking || isLoadingAudio)

                if (showFullWrittenList) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color.White.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            guidedSteps.forEachIndexed { idx, step ->
                                val isActive = idx == currentStep
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${step.stepNumber}. ${step.title}",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isActive) VoiceStudioAccent else Color.White
                                        )
                                        TextButton(onClick = {
                                            currentStep = idx
                                            speakStep(idx, selectedSpeed)
                                        }) {
                                            Text("Dinle", color = VoiceStudioAccent)
                                        }
                                    }
                                    Text(
                                        text = step.writtenText,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White.copy(alpha = 0.85f)
                                    )
                                }
                                if (idx < guidedSteps.lastIndex) {
                                    HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                                }
                            }
                        }
                    }
                } else {
                    // AnimatedContent ile akıcı adım geçişi + tam gramaj rozetleri
                    AnimatedContent(
                        targetState = activeStep,
                        transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(180)) },
                        label = "guided_step_card"
                    ) { step ->
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = Color.White.copy(alpha = 0.09f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (step.relevantIngredients.isNotEmpty()) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        step.relevantIngredients.forEach { ing ->
                                            Surface(
                                                shape = CircleShape,
                                                color = VoiceStudioAccent.copy(alpha = 0.22f)
                                            ) {
                                                Text(
                                                    text = RecipeNarrator.formatCompactChip(ing),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = Color(0xFFD9F7E8),
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                Text(
                                    text = step.writtenText,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontSize = 18.sp,
                                        lineHeight = 27.sp
                                    ),
                                    color = Color.White
                                )

                                if (detectedTimer != null) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = Color(0xFFE98253).copy(alpha = 0.22f),
                                        border = BorderStroke(1.dp, Color(0xFFE98253).copy(alpha = 0.5f))
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Timer,
                                                    contentDescription = null,
                                                    tint = Color(0xFFFFC1A3)
                                                )
                                                Text(
                                                    text = StepTimerParser.formatClock(remainingSeconds),
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White
                                                )
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Surface(
                                                    onClick = {
                                                        if (remainingSeconds == 0) {
                                                            remainingSeconds = detectedTimer.seconds
                                                        }
                                                        timerRunning = !timerRunning
                                                    },
                                                    shape = CircleShape,
                                                    color = Color(0xFFE98253)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = if (timerRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                                            contentDescription = null,
                                                            tint = Color.White,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                        Text(
                                                            text = if (timerRunning) "Duraklat" else "Başlat",
                                                            style = MaterialTheme.typography.labelMedium,
                                                            color = Color.White
                                                        )
                                                    }
                                                }
                                                IconButton(
                                                    onClick = {
                                                        timerRunning = false
                                                        remainingSeconds = detectedTimer.seconds
                                                    },
                                                    modifier = Modifier.size(32.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Replay,
                                                        contentDescription = "Sıfırla",
                                                        tint = Color.White,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Ses ilerleme süresi (MP3 çalarken)
                if (durationMs > 0) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = StepTimerParser.formatClock(positionMs / 1000),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.7f)
                        )
                        Text(
                            text = StepTimerParser.formatClock(durationMs / 1000),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.7f)
                        )
                    }
                }

                // Büyük Oynat/Duraklat + 10 sn Geri / 10 sn İleri kontrolleri
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = { voiceGuideManager.seekBy(-10_000) },
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.12f),
                        modifier = Modifier.size(52.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Replay10,
                                contentDescription = "10 saniye geri",
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }

                    Surface(
                        onClick = {
                            voiceGuideManager.togglePauseResume { speakStep(currentStep, selectedSpeed) }
                        },
                        shape = CircleShape,
                        color = VoiceStudioAccent,
                        shadowElevation = 6.dp,
                        modifier = Modifier.size(72.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isLoadingAudio) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(28.dp),
                                    color = Color(0xFF0A2218),
                                    strokeWidth = 3.dp
                                )
                            } else {
                                Icon(
                                    imageVector = if (isSpeaking) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (isSpeaking) "Duraklat" else "Oynat",
                                    tint = Color(0xFF0A2218),
                                    modifier = Modifier.size(36.dp)
                                )
                            }
                        }
                    }

                    Surface(
                        onClick = { voiceGuideManager.seekBy(10_000) },
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.12f),
                        modifier = Modifier.size(52.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Forward10,
                                contentDescription = "10 saniye ileri",
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }

                // Hız seçimi: 0.8x • 1.0x • 1.25x • 1.5x
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Hız:",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.75f),
                        modifier = Modifier.padding(end = 8.dp)
                    )
                    speedOptions.forEach { spd ->
                        val active = kotlin.math.abs(selectedSpeed - spd) < 0.05f
                        Surface(
                            onClick = {
                                selectedSpeed = spd
                                ai33VoiceClient.saveSettings(
                                    voiceSettings.copy(ai33Speed = spd, ttsRate = spd)
                                )
                                speakStep(currentStep, spd)
                            },
                            shape = CircleShape,
                            color = if (active) VoiceStudioAccent else Color.White.copy(alpha = 0.10f),
                            modifier = Modifier.padding(horizontal = 3.dp)
                        ) {
                            Text(
                                text = "${spd}x",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) Color(0xFF0A2218) else Color.White,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                voiceStatus?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.labelSmall,
                        color = VoiceStudioAccent.copy(alpha = 0.9f),
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                }
                voiceCommandFeedback?.let { cmd ->
                    Text(
                        text = cmd,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFFFC1A3),
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                }

                // Önceki / Sonraki Adım büyük butonları
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { if (currentStep > 0) currentStep -= 1 },
                        enabled = currentStep > 0,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        modifier = Modifier
                            .weight(0.9f)
                            .height(52.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Önceki")
                    }

                    Button(
                        onClick = {
                            if (currentStep < guidedSteps.lastIndex) {
                                currentStep += 1
                            } else {
                                voiceGuideManager.stop()
                                onDismiss()
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF2B5B47),
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1.4f)
                            .height(52.dp)
                    ) {
                        Text(
                            text = if (currentStep < guidedSteps.lastIndex) "Sonraki Adım" else "Tarifi Bitir",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }

                // Sesli Komut + Otomatik Geçiş (Ekran kilitliyken dinleme destekli)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            voiceGuideManager.stop()
                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "tr-TR")
                                putExtra(RecognizerIntent.EXTRA_PROMPT, "\"Sonraki\", \"Önceki\", \"Tekrar\" veya \"Dur\" deyin")
                            }
                            runCatching { voiceCommandLauncher.launch(intent) }
                                .onFailure { voiceCommandFeedback = "Bu cihazda sesli komut servisi bulunamadı." }
                        },
                        shape = CircleShape,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                    ) {
                        Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Sesli Komut", style = MaterialTheme.typography.labelMedium)
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Oto geç",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                        Switch(
                            checked = autoAdvance,
                            onCheckedChange = { autoAdvance = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color(0xFF0A2218),
                                checkedTrackColor = VoiceStudioAccent
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun AudioWaveformVisualizer(isActive: Boolean) {
    val infiniteTransition = rememberInfiniteTransition(label = "wave")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2.0).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val barCount = 28
        for (i in 0 until barCount) {
            val envelope = sin((i.toDouble() / (barCount - 1)) * Math.PI).toFloat().coerceAtLeast(0.18f)
            val animated = if (isActive) {
                (0.35f + 0.65f * kotlin.math.abs(sin(phase + i * 0.45f))).coerceIn(0.2f, 1f)
            } else {
                0.24f
            }
            val heightDp = (8f + 32f * envelope * animated).dp
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(heightDp)
                    .clip(CircleShape)
                    .background(
                        if (isActive) VoiceStudioAccent else Color.White.copy(alpha = 0.22f)
                    )
            )
        }
    }
}
