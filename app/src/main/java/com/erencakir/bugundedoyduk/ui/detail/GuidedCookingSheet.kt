package com.erencakir.bugundedoyduk.ui.detail

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Scale
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.erencakir.bugundedoyduk.data.model.Recipe
import com.erencakir.bugundedoyduk.data.voice.Ai33VoiceClient
import com.erencakir.bugundedoyduk.data.voice.HandsFreeVoiceListener
import com.erencakir.bugundedoyduk.data.voice.VoiceBargeInDetector
import com.erencakir.bugundedoyduk.data.voice.VoiceGuideManager
import com.erencakir.bugundedoyduk.domain.CookingVoiceCommand
import com.erencakir.bugundedoyduk.domain.ParsedVoiceCommand
import com.erencakir.bugundedoyduk.domain.RecipeNarrator
import com.erencakir.bugundedoyduk.domain.StepTimerParser
import com.erencakir.bugundedoyduk.domain.TurkishText
import com.erencakir.bugundedoyduk.domain.VoiceCommandParser
import com.erencakir.bugundedoyduk.ui.components.naturalPressScale
import com.erencakir.bugundedoyduk.ui.theme.DarkOnPrimary
import com.erencakir.bugundedoyduk.ui.theme.DarkPrimary
import com.erencakir.bugundedoyduk.ui.theme.LightSecondary
import com.erencakir.bugundedoyduk.ui.theme.MonoTextStyle
import com.erencakir.bugundedoyduk.ui.theme.StudioBorder
import com.erencakir.bugundedoyduk.ui.theme.StudioEnd
import com.erencakir.bugundedoyduk.ui.theme.StudioOnSurface
import com.erencakir.bugundedoyduk.ui.theme.StudioOnSurfaceVariant
import com.erencakir.bugundedoyduk.ui.theme.StudioStart
import com.erencakir.bugundedoyduk.ui.theme.StudioSurface
import com.erencakir.bugundedoyduk.ui.theme.StudioSurfaceHigh
import com.erencakir.bugundedoyduk.ui.theme.SuccessGreen
import com.erencakir.bugundedoyduk.ui.theme.Terracotta
import com.erencakir.bugundedoyduk.ui.theme.tabular
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.max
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
    val context = LocalContext.current
    val hostView = LocalView.current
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
    var autoAdvance by remember { mutableStateOf(false) }
    var showAllStepsSheet by remember { mutableStateOf(false) }
    var selectedSpeed by remember {
        mutableFloatStateOf(
            speedOptions.minByOrNull { abs(it - voiceSettings.ai33Speed) } ?: 1.0f
        )
    }
    var voiceCommandFeedback by remember { mutableStateOf<String?>(null) }

    val activeStep = guidedSteps[currentStep]
    val sentences = remember(activeStep.writtenText) {
        RecipeNarrator.splitIntoKaraokeSentences(activeStep.writtenText)
            .ifEmpty { listOf(activeStep.writtenText) }
    }
    val sentenceWordLists = remember(sentences) {
        sentences.map { s -> s.split(Regex("\\s+")).filter { it.isNotEmpty() } }
    }
    val totalWordsInStep = remember(sentenceWordLists) {
        sentenceWordLists.sumOf { it.size }.coerceAtLeast(1)
    }

    var sentenceIdx by remember(currentStep) { mutableIntStateOf(0) }
    var wordIdx by remember(currentStep) { mutableIntStateOf(0) }
    var estimatedElapsedSec by remember(currentStep) { mutableIntStateOf(0) }
    val estimatedTotalSec = remember(totalWordsInStep, selectedSpeed) {
        max(5, ((totalWordsInStep * 0.45f) / selectedSpeed).toInt())
    }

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

    fun speakIngredientsList() {
        val announcement = RecipeNarrator.buildIngredientsAnnouncement(recipe)
        voiceGuideManager.speak(announcement, speedOverride = selectedSpeed)
    }

    // Yemek yaparken telefona dokunmadan sesli komutları yöneten sürekli dinleyici
    val listenerHolder = remember(recipe.id) { arrayOfNulls<HandsFreeVoiceListener>(1) }
    val latestCommandHandler by rememberUpdatedState<(ParsedVoiceCommand) -> Unit> { parsed ->
        when (parsed.command) {
            CookingVoiceCommand.NEXT_STEP -> {
                if (currentStep < guidedSteps.lastIndex) {
                    val nextIdx = currentStep + 1
                    currentStep = nextIdx
                    voiceCommandFeedback = "✓ \"${parsed.matchedPhrase}\" → Adım ${nextIdx + 1}"
                } else {
                    voiceCommandFeedback = "✓ Zaten son adımdasın!"
                    voiceGuideManager.speak(
                        "Zaten son adımdasın. Afiyet olsun.",
                        speedOverride = selectedSpeed
                    )
                }
            }
            CookingVoiceCommand.PREVIOUS_STEP -> {
                if (currentStep > 0) {
                    val prevIdx = currentStep - 1
                    currentStep = prevIdx
                    voiceCommandFeedback = "✓ \"${parsed.matchedPhrase}\" → Adım ${prevIdx + 1}"
                } else {
                    voiceCommandFeedback = "✓ İlk adımdasın — tekrar okunuyor"
                    speakStep(0, selectedSpeed)
                }
            }
            CookingVoiceCommand.REPEAT_STEP -> {
                sentenceIdx = 0
                wordIdx = 0
                estimatedElapsedSec = 0
                speakStep(currentStep, selectedSpeed)
                voiceCommandFeedback = "✓ \"${parsed.matchedPhrase}\" → Adım ${currentStep + 1} tekrarlanıyor"
            }
            CookingVoiceCommand.READ_INGREDIENTS -> {
                speakIngredientsList()
                voiceCommandFeedback = "✓ \"${parsed.matchedPhrase}\" → Malzeme listesi okunuyor"
            }
            CookingVoiceCommand.PAUSE_OR_STOP -> {
                voiceGuideManager.stop()
                voiceCommandFeedback = "✓ \"${parsed.matchedPhrase}\" → Durduruldu (Seni dinliyorum)"
            }
            CookingVoiceCommand.RESUME_PLAY -> {
                voiceGuideManager.togglePauseResume { speakStep(currentStep, selectedSpeed) }
                voiceCommandFeedback = "✓ \"${parsed.matchedPhrase}\" → Oynatılıyor"
            }
            CookingVoiceCommand.START_TIMER -> {
                val timer = activeStep.detectedTimer
                if (timer != null) {
                    if (remainingSeconds == 0) remainingSeconds = timer.seconds
                    timerRunning = true
                    voiceCommandFeedback = "✓ Zamanlayıcı başlatıldı (${StepTimerParser.formatClock(remainingSeconds)})"
                    voiceGuideManager.speak(
                        "${timer.label} için zamanlayıcı başlatıldı.",
                        speedOverride = selectedSpeed
                    )
                } else {
                    voiceCommandFeedback = "Bu adımda zamanlayıcı bulunmuyor"
                    voiceGuideManager.speak(
                        "Bu adımda zamanlayıcı bulunmuyor.",
                        speedOverride = selectedSpeed
                    )
                }
            }
            CookingVoiceCommand.STOP_HANDS_FREE -> {
                listenerHolder[0]?.setEnabled(false)
                voiceCommandFeedback = "✓ Eller serbest sesli dinleme kapatıldı"
            }
            CookingVoiceCommand.EXIT_GUIDE -> {
                voiceGuideManager.stop()
                listenerHolder[0]?.setEnabled(false)
                onDismiss()
            }
        }
    }

    val handsFreeListener = remember(recipe.id) {
        HandsFreeVoiceListener(context) { parsed ->
            latestCommandHandler(parsed)
        }.also { listenerHolder[0] = it }
    }

    val handsFreeEnabled by handsFreeListener.isEnabled.collectAsStateWithLifecycle()
    val handsFreeListening by handsFreeListener.isListening.collectAsStateWithLifecycle()
    val handsFreeRms by handsFreeListener.rmsLevel.collectAsStateWithLifecycle()
    val handsFreePartial by handsFreeListener.partialTranscript.collectAsStateWithLifecycle()
    val handsFreeStatus by handsFreeListener.statusText.collectAsStateWithLifecycle()
    val handsFreeError by handsFreeListener.errorMessage.collectAsStateWithLifecycle()

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            handsFreeListener.setEnabled(true)
            voiceCommandFeedback = "✓ Eller serbest aktif — \"Sonraki adım\", \"Tekrarla\", \"Malzemeleri oku\" diyebilirsin"
        } else {
            voiceCommandFeedback = "Mikrofon izni verilmedi. Alttaki komut düğmeleriyle de yönetebilirsin."
        }
    }

    // Yemek yaparken ekran kapanmasın (keepScreenOn)
    DisposableEffect(hostView) {
        val previous = hostView.keepScreenOn
        hostView.keepScreenOn = true
        onDispose { hostView.keepScreenOn = previous }
    }

    // Varsayılan olarak Bas-Konuş (mikrofon kendiliğinden açılıp ortam sesini komut sanmaz);
    // kullanıcı elleri ıslakken tek dokunuşla "Eller Serbest" modunu açabilir.
    // Eller serbest açıkken adım okunurken konuşulursa Barge-In anında sesi kesip komutu dinler!
    val appForDuck = remember(context) { context.applicationContext as? com.erencakir.bugundedoyduk.BugundeDoydukApp }
    val kitchenBargeIn = remember(recipe.id) {
        VoiceBargeInDetector(context) {
            voiceGuideManager.stop()
            handsFreeListener.listenNow()
        }
    }
    LaunchedEffect(isSpeaking, isLoadingAudio, handsFreeEnabled) {
        handsFreeListener.setPlaybackActive(isSpeaking || isLoadingAudio)
        appForDuck?.container?.ambientMusicEngine?.setDucked(isSpeaking || isLoadingAudio || handsFreeEnabled)
    }
    LaunchedEffect(isSpeaking, handsFreeEnabled, handsFreeListening) {
        if (handsFreeEnabled && isSpeaking && !handsFreeListening) {
            kitchenBargeIn.start()
        } else {
            kitchenBargeIn.stop()
        }
    }
    DisposableEffect(appForDuck, kitchenBargeIn) {
        onDispose {
            kitchenBargeIn.stop()
            appForDuck?.container?.ambientMusicEngine?.setDucked(false)
        }
    }

    LaunchedEffect(currentStep) {
        sentenceIdx = 0
        wordIdx = 0
        estimatedElapsedSec = 0
        speakStep(currentStep, selectedSpeed)
    }

    // Sync Karaoke words with real MP3 playback progress when available
    LaunchedEffect(positionMs, durationMs, currentStep) {
        if (durationMs > 0 && sentenceWordLists.isNotEmpty()) {
            val fraction = (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 0.999f)
            var globalTarget = (fraction * totalWordsInStep).toInt().coerceIn(0, totalWordsInStep - 1)
            for (sIdx in sentenceWordLists.indices) {
                val count = sentenceWordLists[sIdx].size
                if (globalTarget < count || sIdx == sentenceWordLists.lastIndex) {
                    sentenceIdx = sIdx
                    wordIdx = globalTarget.coerceIn(0, (count - 1).coerceAtLeast(0))
                    break
                }
                globalTarget -= count
            }
        }
    }

    // Timed Karaoke progression fallback when using device TTS (durationMs == 0)
    LaunchedEffect(isSpeaking, durationMs, currentStep, selectedSpeed) {
        if (isSpeaking && durationMs == 0 && sentenceWordLists.isNotEmpty()) {
            val stepDelayMs = (420L / selectedSpeed).toLong().coerceIn(220L, 680L)
            while (isSpeaking && durationMs == 0) {
                delay(stepDelayMs)
                val wordsInCurrent = sentenceWordLists.getOrNull(sentenceIdx)?.size ?: 1
                if (wordIdx + 1 < wordsInCurrent) {
                    wordIdx += 1
                } else if (sentenceIdx + 1 < sentenceWordLists.size) {
                    sentenceIdx += 1
                    wordIdx = 0
                }
            }
        }
    }

    // Estimated elapsed seconds ticker for TTS fallback
    LaunchedEffect(isSpeaking, durationMs, currentStep) {
        if (isSpeaking && durationMs == 0) {
            while (isSpeaking && durationMs == 0) {
                delay(1000L)
                estimatedElapsedSec = (estimatedElapsedSec + 1).coerceAtMost(estimatedTotalSec)
            }
        }
    }

    // Step countdown timer
    LaunchedEffect(timerRunning, remainingSeconds) {
        if (timerRunning && remainingSeconds > 0) {
            delay(1000L)
            remainingSeconds -= 1
            if (remainingSeconds == 0) {
                timerRunning = false
                voiceGuideManager.speak(
                    "Süre doldu! Bir sonraki adıma geçebilirsin.",
                    speedOverride = selectedSpeed
                )
            }
        }
    }

    DisposableEffect(handsFreeListener) {
        onDispose {
            handsFreeListener.release()
            voiceGuideManager.stop()
        }
    }

    // Tek seferlik sistem konuşma diyaloğu yedeği (SpeechRecognizer servisi olmayan cihazlar için)
    val voiceCommandLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                .orEmpty()
            val parsed = VoiceCommandParser.parse(matches, isPartial = false)
            if (parsed != null) {
                latestCommandHandler(parsed)
            } else {
                val spoken = matches.firstOrNull().orEmpty()
                voiceCommandFeedback = "Anlaşılan: \"$spoken\" (Sonraki adım / Tekrarla / Malzemeleri oku)"
            }
        }
    }

    val isHandsFreeWaitingOrListening = handsFreeEnabled && !(isSpeaking || isLoadingAudio)
    val voiceChipLabel = if (isHandsFreeWaitingOrListening) "● Dinliyor" else "Eller Serbest"

    val displayElapsedClock = if (durationMs > 0) {
        StepTimerParser.formatClock(positionMs / 1000)
    } else {
        StepTimerParser.formatClock(estimatedElapsedSec)
    }
    val displayTotalClock = if (durationMs > 0) {
        StepTimerParser.formatClock(durationMs / 1000)
    } else {
        StepTimerParser.formatClock(estimatedTotalSec)
    }

    val blockDialogScreenshots = com.erencakir.bugundedoyduk.ui.security.LocalShouldBlockScreenshots.current
    Dialog(
        onDismissRequest = {
            voiceGuideManager.stop()
            onDismiss()
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            securePolicy = if (blockDialogScreenshots) {
                androidx.compose.ui.window.SecureFlagPolicy.SecureOn
            } else {
                androidx.compose.ui.window.SecureFlagPolicy.Inherit
            }
        )
    ) {
        com.erencakir.bugundedoyduk.ui.security.SecureChildWindowEffect()
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(StudioStart, StudioEnd)
                    )
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // =========================================================================
                // TOP BAR: Back + Step Counter + Active Voice Chip + Segmented Progress
                // =========================================================================
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                            color = StudioSurface,
                            border = BorderStroke(1.dp, StudioBorder),
                            modifier = Modifier
                                .size(40.dp)
                                .naturalPressScale(0.92f)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Rehberden çık",
                                    tint = StudioOnSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 8.dp)
                        ) {
                            Text(
                                text = "Adım ${currentStep + 1} / ${guidedSteps.size}",
                                style = MaterialTheme.typography.titleSmall.tabular(),
                                fontWeight = FontWeight.Bold,
                                color = StudioOnSurface
                            )
                            Text(
                                text = recipe.title,
                                style = MaterialTheme.typography.bodySmall,
                                color = StudioOnSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Surface(
                            onClick = {
                                if (handsFreeEnabled) {
                                    handsFreeListener.setEnabled(false)
                                } else if (handsFreeListener.hasAudioPermission()) {
                                    handsFreeListener.setEnabled(true)
                                } else {
                                    audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            shape = CircleShape,
                            color = if (isHandsFreeWaitingOrListening) SuccessGreen else StudioSurfaceHigh,
                            border = BorderStroke(
                                1.dp,
                                if (isHandsFreeWaitingOrListening) Color.White.copy(alpha = 0.35f) else StudioBorder
                            ),
                            modifier = Modifier.naturalPressScale(0.94f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                if (isLoadingAudio) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(13.dp),
                                        strokeWidth = 1.8.dp,
                                        color = DarkPrimary
                                    )
                                } else {
                                    Icon(
                                        imageVector = if (isHandsFreeWaitingOrListening) Icons.Rounded.Mic else Icons.Rounded.GraphicEq,
                                        contentDescription = null,
                                        tint = if (isHandsFreeWaitingOrListening) Color.White else DarkPrimary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                                Text(
                                    text = voiceChipLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isHandsFreeWaitingOrListening) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isHandsFreeWaitingOrListening) Color.White else StudioOnSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Segmented Step Progress Bar (Mint active segments)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        guidedSteps.forEachIndexed { idx, _ ->
                            val segColor by animateColorAsState(
                                targetValue = if (idx <= currentStep) DarkPrimary else StudioSurfaceHigh,
                                animationSpec = tween(durationMillis = 180),
                                label = "step_seg_$idx"
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(6.dp)
                                    .clip(CircleShape)
                                    .background(segColor)
                                    .clickable { currentStep = idx }
                            )
                        }
                    }
                }

                // =========================================================================
                // MIDDLE SCROLLABLE STUDIO BODY (Card + Waveform + Play Controls + Speed)
                // =========================================================================
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Main Elevated Translucent Step Card
                    AnimatedContent(
                        targetState = activeStep,
                        transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(150)) },
                        label = "studio_step_card"
                    ) { step ->
                        val stepBadgeTime = detectedTimer?.let {
                            if (it.seconds >= 60) "${it.seconds / 60} dk" else "${it.seconds} sn"
                        } ?: "${max(1, recipe.prepMinutes / guidedSteps.size.coerceAtLeast(1))} dk"

                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = StudioSurface,
                            border = BorderStroke(1.dp, StudioBorder),
                            shadowElevation = 6.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                // Step Header
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(LightSecondary),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "${step.stepNumber}",
                                                style = MaterialTheme.typography.labelMedium.tabular(),
                                                color = Color.White
                                            )
                                        }
                                        Text(
                                            text = step.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = StudioOnSurface,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(8.dp))

                                    Surface(
                                        shape = CircleShape,
                                        color = StudioSurfaceHigh
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Schedule,
                                                contentDescription = null,
                                                tint = StudioOnSurfaceVariant,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = stepBadgeTime,
                                                style = MonoTextStyle,
                                                color = StudioOnSurfaceVariant
                                            )
                                        }
                                    }
                                }

                                // Exact Gram / ML / Pinch Ingredient Chips
                                if (step.relevantIngredients.isNotEmpty()) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        step.relevantIngredients.take(6).forEach { ing ->
                                            val unitNorm = TurkishText.normalize(ing.unit)
                                            val leadingIcon = when (unitNorm) {
                                                "g", "gr", "kg" -> Icons.Rounded.Scale
                                                "ml", "l", "lt" -> Icons.Rounded.WaterDrop
                                                else -> null
                                            }
                                            val iconTint = if (leadingIcon == Icons.Rounded.Scale) Terracotta else DarkPrimary

                                            Surface(
                                                shape = CircleShape,
                                                color = StudioSurfaceHigh,
                                                border = BorderStroke(1.dp, StudioBorder)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                ) {
                                                    if (leadingIcon != null) {
                                                        Icon(
                                                            imageVector = leadingIcon,
                                                            contentDescription = null,
                                                            tint = iconTint,
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                    }
                                                    Text(
                                                        text = RecipeNarrator.formatCompactChip(ing),
                                                        style = MaterialTheme.typography.labelMedium.tabular(),
                                                        color = if (leadingIcon != null) StudioOnSurface else StudioOnSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // Single-Sentence Karaoke Display (Stitch exact design)
                                val safeSentenceIdx = sentenceIdx.coerceIn(0, (sentenceWordLists.size - 1).coerceAtLeast(0))
                                val currentWords = sentenceWordLists.getOrElse(safeSentenceIdx) { emptyList() }
                                val karaokeAnnotated = buildAnnotatedString {
                                    currentWords.forEachIndexed { idx, word ->
                                        if (idx > 0) append(" ")
                                        val isSpoken = idx <= wordIdx || !isSpeaking && idx == 0
                                        withStyle(
                                            SpanStyle(
                                                color = if (isSpoken) Color.White else StudioOnSurfaceVariant
                                            )
                                        ) {
                                            append(word)
                                        }
                                    }
                                }

                                Column(
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            sentenceIdx = (safeSentenceIdx + 1) % sentences.size
                                            wordIdx = 0
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Cümle ${safeSentenceIdx + 1} / ${sentences.size}",
                                            style = MonoTextStyle,
                                            color = DarkPrimary
                                        )

                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            sentences.indices.forEach { dotIdx ->
                                                val isActiveDot = dotIdx == safeSentenceIdx
                                                val dotWidth by animateDpAsState(
                                                    targetValue = if (isActiveDot) 16.dp else 6.dp,
                                                    animationSpec = tween(durationMillis = 120),
                                                    label = "sentence_dot_$dotIdx"
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .width(dotWidth)
                                                        .height(6.dp)
                                                        .clip(CircleShape)
                                                        .background(if (isActiveDot) DarkPrimary else StudioSurfaceHigh)
                                                        .clickable {
                                                            sentenceIdx = dotIdx
                                                            wordIdx = 0
                                                        }
                                                )
                                            }
                                        }
                                    }

                                    Text(
                                        text = karaokeAnnotated,
                                        style = MaterialTheme.typography.headlineSmall.copy(
                                            fontSize = 22.sp,
                                            lineHeight = 31.sp
                                        )
                                    )
                                }

                                // Interactive Countdown Timer if step mentions a duration
                                if (detectedTimer != null) {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = StudioSurfaceHigh,
                                        border = BorderStroke(1.dp, Terracotta.copy(alpha = 0.65f))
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
                                                    tint = Terracotta,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                                Text(
                                                    text = StepTimerParser.formatClock(remainingSeconds),
                                                    style = MonoTextStyle.copy(fontSize = 16.sp),
                                                    color = StudioOnSurface
                                                )
                                            }
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Surface(
                                                    onClick = {
                                                        if (remainingSeconds == 0) {
                                                            remainingSeconds = detectedTimer.seconds
                                                        }
                                                        timerRunning = !timerRunning
                                                    },
                                                    shape = CircleShape,
                                                    color = Terracotta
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
                                                        tint = StudioOnSurface,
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

                    // 2. BÖLÜM — SESLİ KOMUT ALANI (Adım kartının hemen altında)
                    HandsFreeCommandCard(
                        enabled = handsFreeEnabled,
                        listening = handsFreeListening,
                        isSpeaking = isSpeaking || isLoadingAudio,
                        rmsLevel = handsFreeRms,
                        statusText = handsFreeError ?: handsFreeStatus,
                        partialTranscript = handsFreePartial,
                        commandFeedback = voiceCommandFeedback,
                        onToggleHandsFree = {
                            if (handsFreeEnabled) {
                                handsFreeListener.setEnabled(false)
                            } else if (handsFreeListener.hasAudioPermission()) {
                                handsFreeListener.setEnabled(true)
                            } else {
                                audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        onQuickVoiceAction = { cmd ->
                            latestCommandHandler(ParsedVoiceCommand(cmd, cmd.displayLabel))
                        }
                    )
                }

                // =========================================================================
                // SABİT ALT DOCK — SPOTIFY TARZI SES OYNATICI + ÖNCEKİ / MİKROFON / SONRAKİ + OTO GEÇİŞ
                // (Uzun tarif adımlarında bile kaydırmadan tek başparmakla her kontrol anında erişilebilir!)
                // =========================================================================
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    HorizontalDivider(color = StudioBorder)

                    // Kompakt Spotify tarzı oynatıcı satırı (-10sn • Oynat/Duraklat • +10sn • Hız)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "$displayElapsedClock / $displayTotalClock",
                            style = MonoTextStyle,
                            color = StudioOnSurfaceVariant
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Surface(
                                onClick = {
                                    if (durationMs > 0) {
                                        voiceGuideManager.seekBy(-10_000)
                                    } else {
                                        sentenceIdx = (sentenceIdx - 1 + sentences.size) % sentences.size
                                        wordIdx = 0
                                    }
                                },
                                shape = CircleShape,
                                color = StudioSurfaceHigh,
                                border = BorderStroke(1.dp, StudioBorder),
                                modifier = Modifier
                                    .size(44.dp)
                                    .naturalPressScale(0.92f)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Replay10,
                                        contentDescription = "10 saniye geri sar",
                                        tint = StudioOnSurface,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            Surface(
                                onClick = {
                                    voiceGuideManager.togglePauseResume { speakStep(currentStep, selectedSpeed) }
                                },
                                shape = CircleShape,
                                color = DarkPrimary,
                                shadowElevation = 6.dp,
                                modifier = Modifier
                                    .size(58.dp)
                                    .naturalPressScale(0.91f)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (isLoadingAudio) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(24.dp),
                                            color = DarkOnPrimary,
                                            strokeWidth = 2.5.dp
                                        )
                                    } else {
                                        Icon(
                                            imageVector = if (isSpeaking) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                            contentDescription = if (isSpeaking) "Duraklat" else "Oynat",
                                            tint = DarkOnPrimary,
                                            modifier = Modifier.size(30.dp)
                                        )
                                    }
                                }
                            }

                            Surface(
                                onClick = {
                                    if (durationMs > 0) {
                                        voiceGuideManager.seekBy(10_000)
                                    } else {
                                        sentenceIdx = (sentenceIdx + 1) % sentences.size
                                        wordIdx = 0
                                    }
                                },
                                shape = CircleShape,
                                color = StudioSurfaceHigh,
                                border = BorderStroke(1.dp, StudioBorder),
                                modifier = Modifier
                                    .size(44.dp)
                                    .naturalPressScale(0.92f)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Forward10,
                                        contentDescription = "10 saniye ileri sar",
                                        tint = StudioOnSurface,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        // Hız döngü hapı (0.8x -> 1.0x -> 1.25x -> 1.5x)
                        Surface(
                            onClick = {
                                val curIdx = speedOptions.indexOfFirst { abs(it - selectedSpeed) < 0.05f }.coerceAtLeast(0)
                                val nextSpd = speedOptions[(curIdx + 1) % speedOptions.size]
                                selectedSpeed = nextSpd
                                ai33VoiceClient.saveSettings(
                                    voiceSettings.copy(ai33Speed = nextSpd, ttsRate = nextSpd)
                                )
                                speakStep(currentStep, nextSpd)
                            },
                            shape = CircleShape,
                            color = StudioSurfaceHigh,
                            border = BorderStroke(1.dp, StudioBorder),
                            modifier = Modifier.naturalPressScale(0.93f)
                        ) {
                            Text(
                                text = "${selectedSpeed}x",
                                style = MaterialTheme.typography.labelMedium.tabular(),
                                fontWeight = FontWeight.Bold,
                                color = DarkPrimary,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                            )
                        }
                    }

                    // Step Prev / Voice Command / Next compact strip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = { if (currentStep > 0) currentStep -= 1 },
                            enabled = currentStep > 0,
                            shape = CircleShape,
                            color = StudioSurface,
                            border = BorderStroke(1.dp, StudioBorder),
                            modifier = Modifier
                                .weight(1f)
                                .naturalPressScale(0.95f)
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = null,
                                    tint = if (currentStep > 0) StudioOnSurface else StudioOnSurfaceVariant.copy(alpha = 0.4f),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Önceki",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (currentStep > 0) StudioOnSurface else StudioOnSurfaceVariant.copy(alpha = 0.4f)
                                )
                            }
                        }

                        Surface(
                            onClick = {
                                voiceGuideManager.stop()
                                if (!handsFreeListener.hasAudioPermission()) {
                                    audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                } else if (handsFreeListener.isAvailable) {
                                    handsFreeListener.listenNow()
                                } else {
                                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                        putExtra(RecognizerIntent.EXTRA_LANGUAGE, "tr-TR")
                                        putExtra(RecognizerIntent.EXTRA_PROMPT, "\"Sonraki adım\", \"Tekrarla\" veya \"Malzemeleri oku\" deyin")
                                    }
                                    runCatching { voiceCommandLauncher.launch(intent) }
                                        .onFailure { voiceCommandFeedback = "Bu cihazda sesli komut servisi bulunamadı." }
                                }
                            },
                            shape = CircleShape,
                            color = if (handsFreeListening) SuccessGreen else StudioSurface,
                            border = BorderStroke(
                                1.5.dp,
                                if (handsFreeListening) Color.White.copy(alpha = 0.7f) else StudioBorder
                            ),
                            modifier = Modifier
                                .size(44.dp)
                                .naturalPressScale(0.92f)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (handsFreeEnabled) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                                    contentDescription = "Eller serbest sesli komut",
                                    tint = if (handsFreeListening) Color.White else DarkPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Surface(
                            onClick = {
                                if (currentStep < guidedSteps.lastIndex) {
                                    currentStep += 1
                                } else {
                                    appForDuck?.container?.savingsScorecardStore?.recordRecipeCooked(recipe.id)
                                    voiceGuideManager.stop()
                                    onDismiss()
                                }
                            },
                            shape = CircleShape,
                            color = StudioSurfaceHigh,
                            border = BorderStroke(1.dp, StudioBorder),
                            modifier = Modifier
                                .weight(1.25f)
                                .naturalPressScale(0.95f)
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (currentStep < guidedSteps.lastIndex) "Sonraki Adım" else "Tarifi Bitir",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = StudioOnSurface
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    tint = DarkPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { autoAdvance = !autoAdvance }
                                .padding(vertical = 4.dp)
                        ) {
                            StudioPillToggle(checked = autoAdvance)
                            Text(
                                text = "Oto Geçiş",
                                style = MaterialTheme.typography.labelLarge,
                                color = StudioOnSurface
                            )
                        }

                        Surface(
                            onClick = { showAllStepsSheet = true },
                            shape = CircleShape,
                            color = StudioSurfaceHigh,
                            border = BorderStroke(1.dp, StudioBorder),
                            modifier = Modifier.naturalPressScale(0.95f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                                    contentDescription = null,
                                    tint = StudioOnSurface,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Tüm Yazılı Adımlar",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = StudioOnSurface
                                )
                            }
                        }
                    }
                }
            }

            // =========================================================================
            // ALL WRITTEN STEPS DARK STUDIO SHEET OVERLAY (Matches Stitch #steps-sheet)
            // =========================================================================
            if (showAllStepsSheet) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(StudioEnd.copy(alpha = 0.82f))
                        .clickable { showAllStepsSheet = false }
                        .padding(16.dp),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = StudioSurface,
                        border = BorderStroke(1.dp, StudioBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .clickable(enabled = false) {}
                    ) {
                        Column(
                            modifier = Modifier
                                .padding(20.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Tüm Yazılı Adımlar",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = StudioOnSurface
                                )
                                Surface(
                                    onClick = { showAllStepsSheet = false },
                                    shape = CircleShape,
                                    color = StudioSurfaceHigh,
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Kapat",
                                            tint = StudioOnSurface,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            guidedSteps.forEachIndexed { idx, step ->
                                val isActive = idx == currentStep
                                Surface(
                                    onClick = {
                                        currentStep = idx
                                        showAllStepsSheet = false
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isActive) StudioSurfaceHigh else StudioSurfaceHigh.copy(alpha = 0.50f),
                                    border = if (isActive) BorderStroke(1.dp, Terracotta) else null,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "${step.stepNumber}. ${step.writtenText}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isActive) FontWeight.Medium else FontWeight.Normal,
                                        color = if (isActive) StudioOnSurface else StudioOnSurfaceVariant,
                                        modifier = Modifier.padding(12.dp)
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HandsFreeCommandCard(
    enabled: Boolean,
    listening: Boolean,
    isSpeaking: Boolean,
    rmsLevel: Float,
    statusText: String,
    partialTranscript: String,
    commandFeedback: String?,
    onToggleHandsFree: () -> Unit,
    onQuickVoiceAction: (CookingVoiceCommand) -> Unit
) {
    val activelyListening = listening || (enabled && !isSpeaking)
    val badgeBg by animateColorAsState(
        targetValue = when {
            activelyListening -> SuccessGreen
            enabled && isSpeaking -> Terracotta
            else -> StudioSurfaceHigh
        },
        animationSpec = tween(200),
        label = "hf_badge_bg"
    )
    val badgeLabel = when {
        activelyListening -> "● Dinliyor..."
        enabled && isSpeaking -> "Okuyor..."
        else -> "Aç"
    }
    val micRingSize by animateDpAsState(
        targetValue = if (activelyListening) (38.dp + (rmsLevel * 8f).dp) else 38.dp,
        animationSpec = tween(90),
        label = "hf_rms_ring"
    )

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = StudioSurface,
        border = BorderStroke(
            width = if (activelyListening) 1.5.dp else 1.dp,
            color = if (activelyListening) SuccessGreen else StudioBorder
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier.size(44.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(micRingSize)
                                .clip(CircleShape)
                                .background(
                                    if (activelyListening) SuccessGreen.copy(alpha = 0.28f)
                                    else StudioSurfaceHigh
                                )
                        )
                        Surface(
                            onClick = onToggleHandsFree,
                            shape = CircleShape,
                            color = if (activelyListening) SuccessGreen else if (enabled) Terracotta else StudioSurfaceHigh,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (enabled) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                                    contentDescription = "Eller serbest dinleme",
                                    tint = if (enabled) Color.White else StudioOnSurfaceVariant,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Eller Serbest Sesli Komut",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = StudioOnSurface
                        )
                        Text(
                            text = if (partialTranscript.isNotBlank() && activelyListening) {
                                "Duyulan: \"$partialTranscript\""
                            } else {
                                statusText
                            },
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, lineHeight = 19.sp),
                            fontWeight = if (activelyListening) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (activelyListening) Color(0xFF9DF0BE) else StudioOnSurfaceVariant,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                Surface(
                    onClick = onToggleHandsFree,
                    shape = CircleShape,
                    color = badgeBg,
                    modifier = Modifier.naturalPressScale(0.94f)
                ) {
                    Text(
                        text = badgeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (badgeBg == DarkPrimary) DarkOnPrimary else Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            if (commandFeedback != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = StudioSurfaceHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = commandFeedback,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.5.sp, lineHeight = 18.sp),
                        fontWeight = FontWeight.SemiBold,
                        color = Terracotta,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            // Söylenebilir (ve dokunulabilir) ana Türkçe sesli komutlar
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val quickCommands = listOf(
                    CookingVoiceCommand.NEXT_STEP to "\"Sonraki adım\"",
                    CookingVoiceCommand.REPEAT_STEP to "\"Tekrarla\"",
                    CookingVoiceCommand.READ_INGREDIENTS to "\"Malzemeleri oku\"",
                    CookingVoiceCommand.PREVIOUS_STEP to "\"Önceki adım\""
                )
                quickCommands.forEach { (cmd, label) ->
                    Surface(
                        onClick = { onQuickVoiceAction(cmd) },
                        shape = CircleShape,
                        color = StudioSurfaceHigh,
                        border = BorderStroke(1.dp, StudioBorder),
                        modifier = Modifier.naturalPressScale(0.94f)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp),
                            fontWeight = FontWeight.SemiBold,
                            color = StudioOnSurface,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioPillToggle(checked: Boolean) {
    val trackColor by animateColorAsState(
        targetValue = if (checked) DarkPrimary else StudioSurfaceHigh,
        animationSpec = tween(durationMillis = 120),
        label = "toggle_track"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 20.dp else 0.dp,
        animationSpec = tween(durationMillis = 120),
        label = "toggle_thumb"
    )
    Box(
        modifier = Modifier
            .width(44.dp)
            .height(24.dp)
            .clip(CircleShape)
            .background(trackColor)
            .padding(2.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(20.dp)
                .clip(CircleShape)
                .background(if (checked) DarkOnPrimary else StudioOnSurfaceVariant)
        )
    }
}

@Composable
private fun StudioAudioWaveform(isActive: Boolean) {
    val phaseState = remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    LaunchedEffect(isActive) {
        if (!isActive) {
            phaseState.floatValue = 0f
            return@LaunchedEffect
        }
        var lastNs = 0L
        while (true) {
            androidx.compose.runtime.withFrameNanos { nowNs ->
                if (lastNs == 0L) {
                    lastNs = nowNs
                } else if (nowNs - lastNs >= 33_333_333L) {
                    val dt = ((nowNs - lastNs) / 1_000_000_000f).coerceIn(0f, 0.12f)
                    lastNs = nowNs
                    phaseState.floatValue = (phaseState.floatValue + dt * 5.236f) % (Math.PI * 2.0).toFloat()
                }
            }
        }
    }

    val baseHeights = remember { intArrayOf(16, 28, 20, 36, 24, 40, 28, 20, 32, 24, 36, 16, 28, 20, 32, 16) }
    val terracottaMask = remember { booleanArrayOf(false, false, true, true, false, true, false, false, true, false, false, true, false, false, true, false) }

    androidx.compose.foundation.Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(40.dp)
    ) {
        val phase = phaseState.floatValue
        val barW = 4.dp.toPx()
        val gap = 5.dp.toPx()
        val count = baseHeights.size
        val totalW = count * barW + (count - 1) * gap
        val startX = (size.width - totalW) * 0.5f
        val centerY = size.height * 0.5f
        val corner = androidx.compose.ui.geometry.CornerRadius(barW * 0.5f, barW * 0.5f)
        for (i in 0 until count) {
            val scaleY = if (isActive) {
                (0.35f + 0.65f * abs(sin(phase + i * 0.42f))).coerceIn(0.35f, 1f)
            } else {
                0.35f
            }
            val barH = baseHeights[i].dp.toPx() * scaleY
            val color = if (terracottaMask[i]) Terracotta else DarkPrimary
            drawRoundRect(
                color = color,
                topLeft = androidx.compose.ui.geometry.Offset(startX + i * (barW + gap), centerY - barH * 0.5f),
                size = androidx.compose.ui.geometry.Size(barW, barH),
                cornerRadius = corner
            )
        }
    }
}
