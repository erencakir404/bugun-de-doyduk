package com.erencakir.bugundedoyduk.ui.share

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.erencakir.bugundedoyduk.data.model.EquipmentType
import com.erencakir.bugundedoyduk.data.model.RecipeCategory
import com.erencakir.bugundedoyduk.data.voice.VoiceGuideManager
import com.erencakir.bugundedoyduk.data.voice.VoiceRecorderHelper
import com.erencakir.bugundedoyduk.ui.components.visual

private enum class DictationTarget { TITLE, DESCRIPTION, INGREDIENTS, STEPS }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShareScreen(
    viewModel: ShareViewModel,
    voiceGuideManager: VoiceGuideManager,
    onSharedSuccessfully: () -> Unit,
    onNavigateToProfile: () -> Unit
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isPlayingVoice by voiceGuideManager.isSpeaking.collectAsStateWithLifecycle()
    val draft = uiState.draft
    val snackbarHostState = remember { SnackbarHostState() }

    val recorder = remember { VoiceRecorderHelper(context) }
    var isRecordingNote by remember { mutableStateOf(false) }
    var voiceFeedback by remember { mutableStateOf<String?>(null) }
    var activeTarget by remember { mutableStateOf(DictationTarget.STEPS) }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (spoken.isNotBlank()) {
                when (activeTarget) {
                    DictationTarget.TITLE -> viewModel.onTitleChange(spoken)
                    DictationTarget.DESCRIPTION -> viewModel.onDescriptionChange(spoken)
                    DictationTarget.INGREDIENTS -> viewModel.appendSpokenIngredient(spoken)
                    DictationTarget.STEPS -> viewModel.appendSpokenStep(spoken)
                }
                voiceFeedback = "Sesle eklendi: \"$spoken\""
            }
        }
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            recorder.startRecording("voice_notes", "recipe_note")
                .onSuccess {
                    isRecordingNote = true
                    voiceFeedback = "Kendi sesinle tarif anlatımı kaydediliyor… Bitirmek için tekrar dokun."
                }
                .onFailure { voiceFeedback = "Mikrofon başlatılamadı." }
        } else {
            voiceFeedback = "Ses kaydı için mikrofon izni gerekli."
        }
    }

    fun startDictation(target: DictationTarget, prompt: String) {
        activeTarget = target
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "tr-TR")
            putExtra(RecognizerIntent.EXTRA_PROMPT, prompt)
        }
        runCatching { speechLauncher.launch(intent) }
            .onFailure { voiceFeedback = "Bu cihazda sesli yazma servisi bulunamadı." }
    }

    DisposableEffect(Unit) {
        onDispose {
            if (recorder.isRecording) recorder.cancelRecording()
            voiceGuideManager.stop()
        }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
        focusedBorderColor = MaterialTheme.colorScheme.primary
    )

    LaunchedEffect(uiState.successMessage) {
        val message = uiState.successMessage
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearSuccessMessage()
            onSharedSuccessfully()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column {
                Text(
                    text = "Tarif Paylaş",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Yazarak veya mikrofonla konuşarak kendi KYK tarifini topluluğa ekle",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Konuşarak Tarif Anlat + Ses Kaydı Kartı
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Konuşarak Tarif Anlat (Mikrofon)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { startDictation(DictationTarget.STEPS, "Tarif adımını söyleyin (ör. Muzu çatalla ezip süt ekleyin)") },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Adım Söyle", maxLines = 1)
                        }

                        OutlinedButton(
                            onClick = {
                                if (isRecordingNote) {
                                    val saved = recorder.stopRecording()
                                    isRecordingNote = false
                                    if (saved != null) {
                                        viewModel.onVoiceNoteRecorded(saved.absolutePath)
                                        voiceFeedback = "Sesli anlatım tarife eklendi! Dinleyebilir veya paylaşabilirsin."
                                    } else {
                                        voiceFeedback = "Ses kaydı çok kısa oldu."
                                    }
                                } else {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) {
                                        recorder.startRecording("voice_notes", "recipe_note")
                                            .onSuccess {
                                                isRecordingNote = true
                                                voiceFeedback = "Kendi sesinle tarif anlatımı kaydediliyor…"
                                            }
                                            .onFailure { voiceFeedback = "Mikrofon başlatılamadı." }
                                    } else {
                                        micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (isRecordingNote) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(if (isRecordingNote) "Kaydı Bitir" else "Ses Kaydet", maxLines = 1)
                        }
                    }

                    if (uiState.voiceNotePath.isNotBlank()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = {
                                    if (isPlayingVoice) voiceGuideManager.stop()
                                    else voiceGuideManager.playLocalFile(uiState.voiceNotePath)
                                },
                                shape = CircleShape
                            ) {
                                Icon(
                                    imageVector = if (isPlayingVoice) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (isPlayingVoice) "Durdur" else "Ses Kaydını Dinle")
                            }
                            IconButton(onClick = {
                                voiceGuideManager.stop()
                                viewModel.clearVoiceNote()
                            }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Ses kaydını sil")
                            }
                        }
                    }

                    voiceFeedback?.let { fb ->
                        Text(
                            text = fb,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

            if (uiState.currentUser == null) {
                Surface(
                    onClick = onNavigateToProfile,
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Profilinle paylaşmak için e-posta ile giriş yapabilirsin (isteğe bağlı)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "Giriş",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            if (uiState.validationErrors.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        uiState.validationErrors.forEach { err ->
                            Text(
                                text = "• $err",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }

            uiState.submitError?.let { err ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            OutlinedTextField(
                value = draft.title,
                onValueChange = viewModel::onTitleChange,
                label = { Text("Tarif Başlığı (3–80 karakter)") },
                trailingIcon = {
                    IconButton(onClick = { startDictation(DictationTarget.TITLE, "Tarif başlığını söyleyin") }) {
                        Icon(Icons.Rounded.Mic, contentDescription = "Başlığı konuşarak yaz", tint = MaterialTheme.colorScheme.primary)
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = draft.description,
                onValueChange = viewModel::onDescriptionChange,
                label = { Text("Kısa Açıklama") },
                trailingIcon = {
                    IconButton(onClick = { startDictation(DictationTarget.DESCRIPTION, "Tarifi kısaca anlatın") }) {
                        Icon(Icons.Rounded.Mic, contentDescription = "Açıklamayı konuşarak yaz", tint = MaterialTheme.colorScheme.primary)
                    }
                },
                maxLines = 3,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = draft.authorName,
                onValueChange = viewModel::onAuthorNameChange,
                label = { Text("Paylaşan Adı") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            Text(text = "Kategori", style = MaterialTheme.typography.titleMedium)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RecipeCategory.entries.forEach { cat ->
                    val selected = draft.category == cat
                    Surface(
                        onClick = { viewModel.onCategoryChange(cat) },
                        shape = CircleShape,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Text(
                            text = cat.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            Text(text = "Ekipman (Yurt Kurallarına Uygun)", style = MaterialTheme.typography.titleMedium)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EquipmentType.entries.forEach { eq ->
                    val selected = draft.equipment == eq
                    val vis = eq.visual()
                    Surface(
                        onClick = { viewModel.onEquipmentChange(eq) },
                        shape = CircleShape,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = vis.icon,
                                contentDescription = null,
                                tint = if (selected) MaterialTheme.colorScheme.onPrimary else vis.gradientStart,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = vis.shortLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = draft.ingredientsText,
                onValueChange = viewModel::onIngredientsChange,
                label = { Text("Malzemeler (Her satır: Ad, Miktar, Birim)") },
                placeholder = { Text("Süt, 200, ml\nYulaf ezmesi, 60, g\nMuz, 1, adet") },
                trailingIcon = {
                    IconButton(onClick = { startDictation(DictationTarget.INGREDIENTS, "Malzeme söyleyin (ör. Süt, 200, ml)") }) {
                        Icon(Icons.Rounded.Mic, contentDescription = "Malzeme ekle", tint = MaterialTheme.colorScheme.primary)
                    }
                },
                minLines = 3,
                maxLines = 6,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = draft.stepsText,
                onValueChange = viewModel::onStepsChange,
                label = { Text("Hazırlanış Adımları (Satır satır)") },
                placeholder = { Text("Yulafı kaseye alın\nKaynar su ekleyip 4 dk bekleyin") },
                trailingIcon = {
                    IconButton(onClick = { startDictation(DictationTarget.STEPS, "Hazırlanış adımını söyleyin") }) {
                        Icon(Icons.Rounded.Mic, contentDescription = "Adım ekle", tint = MaterialTheme.colorScheme.primary)
                    }
                },
                minLines = 3,
                maxLines = 6,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = draft.portionsText,
                    onValueChange = viewModel::onPortionsChange,
                    label = { Text("Porsiyon") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = draft.prepMinutesText,
                    onValueChange = viewModel::onPrepMinutesChange,
                    label = { Text("Süre (dk)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = draft.proteinGramsText,
                    onValueChange = viewModel::onProteinChange,
                    label = { Text("Protein (g)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = draft.kcalText,
                    onValueChange = viewModel::onKcalChange,
                    label = { Text("Kalori (kcal)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors,
                    modifier = Modifier.weight(1f)
                )
            }

            Button(
                onClick = viewModel::submit,
                enabled = uiState.canSubmit,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                if (uiState.isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text("Toplulukla Paylaş", style = MaterialTheme.typography.titleMedium)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
