package com.erencakir.bugundedoyduk.ui.share

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.erencakir.bugundedoyduk.data.auth.AuthRepository
import com.erencakir.bugundedoyduk.data.model.EquipmentType
import com.erencakir.bugundedoyduk.data.model.IngredientItem
import com.erencakir.bugundedoyduk.data.model.Recipe
import com.erencakir.bugundedoyduk.data.model.RecipeCategory
import com.erencakir.bugundedoyduk.data.model.RecipeSource
import com.erencakir.bugundedoyduk.data.model.UserProfile
import com.erencakir.bugundedoyduk.data.network.ConnectivityObserver
import com.erencakir.bugundedoyduk.data.remote.CommunityResult
import com.erencakir.bugundedoyduk.data.repository.RecipeRepository
import com.erencakir.bugundedoyduk.domain.RecipeDraftGenerator
import com.erencakir.bugundedoyduk.domain.RecipeDuplicateDetector
import com.erencakir.bugundedoyduk.domain.RecipeFilter
import com.erencakir.bugundedoyduk.domain.RecipeSectionDraft
import com.erencakir.bugundedoyduk.domain.RecipeTools
import com.erencakir.bugundedoyduk.domain.RecipeValidator
import com.erencakir.bugundedoyduk.domain.ShareFormDraft
import com.erencakir.bugundedoyduk.domain.ValidationResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ShareUiState(
    val draft: ShareFormDraft = ShareFormDraft(),
    val aiPrompt: String = "6 kişilik ton balıklı, peynirli ayran soslu yurt dürümü",
    val sections: List<RecipeSectionDraft> = emptyList(),
    val expandedSectionIndex: Int = 1,
    val currentUser: UserProfile? = null,
    val voiceNotePath: String = "",
    val photoBase64: String = "",
    val selectedSafetyTags: Set<String> = emptySet(),
    val isOnline: Boolean = true,
    val isCloudConfigured: Boolean = false,
    val isSubmitting: Boolean = false,
    val validationErrors: List<String> = emptyList(),
    val submitError: String? = null,
    val successMessage: String? = null,
    val infoMessage: String? = null
) {
    val canSubmit: Boolean
        get() = (!isCloudConfigured || isOnline) && !isSubmitting
}

class ShareViewModel(
    private val repository: RecipeRepository,
    private val connectivityObserver: ConnectivityObserver,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val initialGenerated = RecipeDraftGenerator.defaultShowcaseDraft()

    private val aiPromptFlow = MutableStateFlow("6 kişilik ton balıklı, peynirli ayran soslu yurt dürümü")
    private val sectionsFlow = MutableStateFlow(initialGenerated.sections)
    private val expandedSectionFlow = MutableStateFlow(1)
    private val draftFlow = MutableStateFlow(buildShareDraftFromGenerated(initialGenerated))
    private val voiceNotePathFlow = MutableStateFlow("")
    private val photoBase64Flow = MutableStateFlow("")
    private val safetyTagsFlow = MutableStateFlow<Set<String>>(emptySet())
    private val isSubmittingFlow = MutableStateFlow(false)
    private val validationErrorsFlow = MutableStateFlow<List<String>>(emptyList())
    private val submitErrorFlow = MutableStateFlow<String?>(null)
    private val successMessageFlow = MutableStateFlow<String?>(null)
    private val infoMessageFlow = MutableStateFlow<String?>(null)

    private val editorMetaFlow = combine(
        aiPromptFlow,
        sectionsFlow,
        expandedSectionFlow,
        infoMessageFlow,
        combine(photoBase64Flow, safetyTagsFlow) { photo, tags -> photo to tags }
    ) { prompt, sections, expandedIdx, infoMsg, (photoB64, safetyTags) ->
        EditorMeta(prompt, sections, expandedIdx, infoMsg, photoB64, safetyTags)
    }

    val uiState: StateFlow<ShareUiState> = combine(
        combine(draftFlow, voiceNotePathFlow, authRepository.currentUser) { d, v, u -> Triple(d, v, u) },
        editorMetaFlow,
        connectivityObserver.isOnline,
        isSubmittingFlow,
        combine(validationErrorsFlow, submitErrorFlow, successMessageFlow) { valErr, subErr, ok ->
            Triple(valErr, subErr, ok)
        }
    ) { (draft, voicePath, user), editor, isOnline, isSubmitting, (valErrors, submitErr, successMsg) ->
        val resolvedDraft = if (draft.authorName.isBlank() && user != null) {
            draft.copy(authorName = user.displayName)
        } else {
            draft
        }
        ShareUiState(
            draft = resolvedDraft,
            aiPrompt = editor.aiPrompt,
            sections = editor.sections,
            expandedSectionIndex = editor.expandedIndex,
            currentUser = user,
            voiceNotePath = voicePath,
            photoBase64 = editor.photoBase64,
            selectedSafetyTags = editor.safetyTags,
            isOnline = isOnline,
            isCloudConfigured = repository.isCommunityConfigured,
            isSubmitting = isSubmitting,
            validationErrors = valErrors,
            submitError = submitErr,
            successMessage = successMsg,
            infoMessage = editor.infoMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ShareUiState(
            draft = buildShareDraftFromGenerated(initialGenerated),
            sections = initialGenerated.sections,
            expandedSectionIndex = 1,
            isCloudConfigured = repository.isCommunityConfigured
        )
    )

    fun onAiPromptChange(value: String) {
        aiPromptFlow.value = value
    }

    fun onGenerateFromPrompt() {
        val generated = RecipeDraftGenerator.generateFromPrompt(aiPromptFlow.value)
        sectionsFlow.value = generated.sections
        expandedSectionFlow.value = if (generated.sections.size > 1) 1 else 0
        draftFlow.value = buildShareDraftFromGenerated(
            generated = generated,
            authorName = draftFlow.value.authorName
        )
        validationErrorsFlow.value = emptyList()
        submitErrorFlow.value = null
        infoMessageFlow.value = "${generated.sections.size} bölümlü sesli tarif taslağı kuruldu!"
    }

    fun onTitleChange(value: String) = updateDraft { it.copy(title = value) }
    fun onDescriptionChange(value: String) = updateDraft { it.copy(description = value) }
    fun onPhotoSelected(base64: String) {
        photoBase64Flow.value = base64
        infoMessageFlow.value = "Kendi tabağının fotoğrafı eklendi!"
    }
    fun onClearPhoto() {
        photoBase64Flow.value = ""
        infoMessageFlow.value = "Malzemelerden otomatik görsele dönüldü."
    }

    fun onToggleSafetyTag(tag: String) {
        safetyTagsFlow.update { current ->
            if (tag in current) {
                current - tag
            } else if (tag == "Alerjen İçermez") {
                setOf(tag)
            } else {
                (current - "Alerjen İçermez") + tag
            }
        }
        validationErrorsFlow.value = emptyList()
        submitErrorFlow.value = null
    }
    fun onAuthorNameChange(value: String) = updateDraft { it.copy(authorName = value) }
    fun onEquipmentChange(value: EquipmentType) = updateDraft { it.copy(equipment = value) }
    fun onCategoryChange(value: RecipeCategory) = updateDraft { it.copy(category = value) }
    fun onIngredientsChange(value: String) = updateDraft { it.copy(ingredientsText = value) }
    fun onStepsChange(value: String) = updateDraft { it.copy(stepsText = value) }
    fun onPortionsChange(value: String) = updateDraft { it.copy(portionsText = value) }
    fun onPrepMinutesChange(value: String) = updateDraft { it.copy(prepMinutesText = value) }
    fun onProteinChange(value: String) = updateDraft { it.copy(proteinGramsText = value) }
    fun onKcalChange(value: String) = updateDraft { it.copy(kcalText = value) }

    fun onAdjustPortions(delta: Int) {
        val current = draftFlow.value.portionsText.toIntOrNull() ?: 1
        val next = (current + delta).coerceIn(1, 12)
        updateDraft { it.copy(portionsText = next.toString()) }
    }

    fun onCycleEquipment() {
        val entries = EquipmentType.entries
        val nextIdx = (entries.indexOf(draftFlow.value.equipment) + 1) % entries.size
        onEquipmentChange(entries[nextIdx])
    }

    fun onToggleExpandSection(index: Int) {
        expandedSectionFlow.value = if (expandedSectionFlow.value == index) -1 else index
    }

    fun onAddSection() {
        val nextNumber = sectionsFlow.value.size + 1
        val newSection = RecipeSectionDraft(
            title = "Yeni Bölüm $nextNumber",
            minutes = 2,
            ingredients = emptyList(),
            sentencesText = ""
        )
        val updated = sectionsFlow.value + newSection
        sectionsFlow.value = updated
        expandedSectionFlow.value = updated.lastIndex
        syncDraftFromSections(updated)
    }

    fun onRemoveSection(index: Int) {
        val current = sectionsFlow.value
        if (current.size <= 1 || index !in current.indices) return
        val updated = current.toMutableList().apply { removeAt(index) }
        sectionsFlow.value = updated
        expandedSectionFlow.value = expandedSectionFlow.value.coerceAtMost(updated.lastIndex)
        syncDraftFromSections(updated)
    }

    fun onUpdateSectionTitle(index: Int, title: String) {
        updateSection(index) { it.copy(title = title) }
    }

    fun onUpdateSectionSentences(index: Int, sentencesText: String) {
        updateSection(index) { it.copy(sentencesText = sentencesText) }
    }

    fun onAdjustSectionMinutes(index: Int, delta: Int) {
        updateSection(index) { it.copy(minutes = (it.minutes + delta).coerceIn(1, 60)) }
    }

    fun onAddIngredientToSection(index: Int, name: String, amountText: String, unit: String) {
        val cleanName = name.trim()
        val amount = amountText.trim().replace(',', '.').toDoubleOrNull() ?: 1.0
        val cleanUnit = unit.trim().ifBlank { "g" }
        if (cleanName.isBlank() || amount <= 0.0) return
        updateSection(index) { sec ->
            sec.copy(ingredients = sec.ingredients + IngredientItem(cleanName, amount, cleanUnit))
        }
    }

    fun onRemoveIngredientFromSection(sectionIndex: Int, ingredientIndex: Int) {
        updateSection(sectionIndex) { sec ->
            if (ingredientIndex !in sec.ingredients.indices) sec
            else sec.copy(ingredients = sec.ingredients.toMutableList().apply { removeAt(ingredientIndex) })
        }
    }

    fun appendSpokenStep(spoken: String) {
        val cleaned = spoken.trim()
        if (cleaned.isBlank()) return
        val targetIdx = expandedSectionFlow.value.takeIf { it in sectionsFlow.value.indices }
            ?: sectionsFlow.value.lastIndex.coerceAtLeast(0)
        if (targetIdx in sectionsFlow.value.indices) {
            updateSection(targetIdx) { sec ->
                val sentence = if (cleaned.endsWith(".") || cleaned.endsWith("!") || cleaned.endsWith("?")) {
                    cleaned
                } else {
                    "$cleaned."
                }
                val merged = if (sec.sentencesText.isBlank()) sentence else "${sec.sentencesText.trim()} $sentence"
                sec.copy(sentencesText = merged)
            }
        }
    }

    fun appendSpokenIngredient(spoken: String) {
        val cleaned = spoken.trim()
        if (cleaned.isBlank()) return
        val targetIdx = expandedSectionFlow.value.takeIf { it in sectionsFlow.value.indices } ?: 0
        val parsed = RecipeValidator.parseIngredients(cleaned)
        if (targetIdx in sectionsFlow.value.indices && parsed.isNotEmpty()) {
            updateSection(targetIdx) { sec ->
                sec.copy(ingredients = sec.ingredients + parsed)
            }
        }
    }

    fun onSaveLocalDraft() {
        syncDraftFromSections(sectionsFlow.value)
        infoMessageFlow.value = "Taslak kaydedildi • İstediğin an Sesli Rehberde deneyebilir veya paylaşabilirsin."
    }

    fun clearInfoMessage() {
        infoMessageFlow.value = null
    }

    fun buildPreviewRecipe(): Recipe {
        val draft = uiState.value.draft
        val sections = sectionsFlow.value
        val allIngredients = sections.flatMap { it.ingredients }
            .ifEmpty { RecipeValidator.parseIngredients(draft.ingredientsText) }
        val stepStrings = sections
            .filter { it.sentencesText.isNotBlank() || it.title.isNotBlank() }
            .map { sec ->
                val body = sec.sentencesText.trim().ifBlank { "${sec.title} aşamasını tamamlayın." }
                if (sec.title.isNotBlank()) "${sec.title.trim()} :: $body" else body
            }
            .ifEmpty { listOf("Tüm malzemeleri birleştirip servis edin.") }

        val portions = draft.portionsText.toIntOrNull()?.coerceIn(1, 12) ?: 1
        val prepMin = sections.sumOf { it.minutes }.coerceAtLeast(draft.prepMinutesText.toIntOrNull() ?: 5)
        val protein = draft.proteinGramsText.toIntOrNull() ?: 15
        val kcal = draft.kcalText.toIntOrNull() ?: 350

        return Recipe(
            id = "preview_draft",
            title = draft.title.trim().ifBlank { "Taslak Tarifim" },
            description = draft.description.trim(),
            ingredients = allIngredients,
            steps = stepStrings,
            equipment = draft.equipment,
            category = draft.category,
            portions = portions,
            prepMinutes = prepMin,
            proteinGrams = protein,
            kcal = kcal,
            isSporcu = protein >= RecipeFilter.SPORCU_MIN_PROTEIN_G,
            source = RecipeSource.COMMUNITY,
            authorName = draft.authorName.ifBlank { "KYK Öğrencisi" },
            voiceNotePath = voiceNotePathFlow.value,
            createdAt = System.currentTimeMillis()
        )
    }

    fun onVoiceNoteRecorded(path: String) {
        voiceNotePathFlow.value = path
    }

    fun clearVoiceNote() {
        voiceNotePathFlow.value = ""
    }

    fun clearSuccessMessage() {
        successMessageFlow.value = null
    }

    private fun updateSection(index: Int, transform: (RecipeSectionDraft) -> RecipeSectionDraft) {
        val current = sectionsFlow.value
        if (index !in current.indices) return
        val updated = current.toMutableList().apply { this[index] = transform(this[index]) }
        sectionsFlow.value = updated
        syncDraftFromSections(updated)
    }

    private fun syncDraftFromSections(sections: List<RecipeSectionDraft>) {
        val ingLines = sections.flatMap { it.ingredients }.joinToString("\n") { ing ->
            val amt = if (ing.amount % 1.0 == 0.0) ing.amount.toInt().toString() else ing.amount.toString()
            "${ing.name}, $amt, ${ing.unit}"
        }
        val stepLines = sections
            .filter { it.sentencesText.isNotBlank() }
            .joinToString("\n") { sec ->
                if (sec.title.isNotBlank()) "${sec.title.trim()} :: ${sec.sentencesText.trim()}"
                else sec.sentencesText.trim()
            }
        val totalMinutes = sections.sumOf { it.minutes }.coerceAtLeast(1)
        updateDraft {
            it.copy(
                ingredientsText = ingLines,
                stepsText = stepLines,
                prepMinutesText = totalMinutes.toString()
            )
        }
    }

    private fun updateDraft(transform: (ShareFormDraft) -> ShareFormDraft) {
        draftFlow.update(transform)
        validationErrorsFlow.value = emptyList()
        submitErrorFlow.value = null
    }

    fun submit() {
        syncDraftFromSections(sectionsFlow.value)
        if (repository.isCommunityConfigured && !connectivityObserver.isCurrentlyOnline()) {
            submitErrorFlow.value = "İnternet bağlantısı yok. Çevrimiçi olduğunda tekrar dene."
            return
        }
        if (!isSubmittingFlow.compareAndSet(expect = false, update = true)) return

        val currentUser = authRepository.currentUser.value
        val draftToValidate = draftFlow.value.let { d ->
            if (d.authorName.isBlank() && currentUser != null) d.copy(authorName = currentUser.displayName) else d
        }

        val chosenSafetyTags = safetyTagsFlow.value
        if (chosenSafetyTags.isEmpty()) {
            validationErrorsFlow.value = listOf(
                "Gıda güvenliği için en az 1 alerjen / risk etiketi seçmelisin (ör. Gluten, Süt veya Alerjen İçermez)."
            )
            isSubmittingFlow.value = false
            return
        }

        when (val validation = RecipeValidator.validate(draftToValidate)) {
            is ValidationResult.Invalid -> {
                validationErrorsFlow.value = validation.errors
                isSubmittingFlow.value = false
            }
            is ValidationResult.Valid -> {
                validationErrorsFlow.value = emptyList()
                submitErrorFlow.value = null
                val taggedDescription = RecipeTools.appendSafetyTagsToDescription(
                    description = validation.recipe.description,
                    selectedTags = chosenSafetyTags
                ).take(395)
                val recipeToSave = validation.recipe.copy(
                    description = taggedDescription,
                    authorUid = currentUser?.uid.orEmpty(),
                    voiceNotePath = voiceNotePathFlow.value,
                    photoBase64 = photoBase64Flow.value
                )
                viewModelScope.launch {
                    try {
                        // Özgünlük denetimi: daha önce paylaşılmış veya %80+ aynı malzemeli tarifleri kesin engelle
                        val existingRecipes = runCatching {
                            val local = repository.observeCatalogRecipes().first().map { it.recipe }
                            val community = repository.observeCommunityRecipes().first().map { it.recipe }
                            local + community
                        }.getOrDefault(emptyList())
                        val dup = RecipeDuplicateDetector.checkDuplicate(
                            candidateTitle = recipeToSave.title,
                            candidateIngredients = recipeToSave.ingredients,
                            existingRecipes = existingRecipes
                        )
                        if (dup.isDuplicate) {
                            submitErrorFlow.value = dup.reason
                                ?: "Bu tarif daha önce paylaşılmış. Yalnızca özgün yeni tarifler kabul edilir."
                            return@launch
                        }
                        when (val result = repository.shareRecipe(recipeToSave)) {
                            is CommunityResult.Success -> {
                                val reset = RecipeDraftGenerator.defaultShowcaseDraft()
                                sectionsFlow.value = reset.sections
                                expandedSectionFlow.value = 1
                                draftFlow.value = buildShareDraftFromGenerated(reset)
                                voiceNotePathFlow.value = ""
                                photoBase64Flow.value = ""
                                safetyTagsFlow.value = emptySet()
                                successMessageFlow.value = "Tarifin toplulukla paylaşıldı!"
                            }
                            is CommunityResult.Error -> {
                                submitErrorFlow.value = result.message
                            }
                            CommunityResult.NotConfigured -> {
                                submitErrorFlow.value = "Paylaşım henüz yapılandırılmadı."
                            }
                        }
                    } finally {
                        isSubmittingFlow.value = false
                    }
                }
            }
        }
    }

    private data class EditorMeta(
        val aiPrompt: String,
        val sections: List<RecipeSectionDraft>,
        val expandedIndex: Int,
        val infoMessage: String?,
        val photoBase64: String,
        val safetyTags: Set<String>
    )

    companion object {
        private fun buildShareDraftFromGenerated(
            generated: com.erencakir.bugundedoyduk.domain.GeneratedRecipeDraft,
            authorName: String = ""
        ): ShareFormDraft {
            val ingLines = generated.sections.flatMap { it.ingredients }.joinToString("\n") { ing ->
                val amt = if (ing.amount % 1.0 == 0.0) ing.amount.toInt().toString() else ing.amount.toString()
                "${ing.name}, $amt, ${ing.unit}"
            }
            val stepLines = generated.sections
                .filter { it.sentencesText.isNotBlank() }
                .joinToString("\n") { sec ->
                    if (sec.title.isNotBlank()) "${sec.title.trim()} :: ${sec.sentencesText.trim()}"
                    else sec.sentencesText.trim()
                }
            return ShareFormDraft(
                title = generated.title,
                description = generated.description,
                authorName = authorName,
                equipment = generated.equipment,
                category = generated.category,
                ingredientsText = ingLines,
                stepsText = stepLines,
                portionsText = generated.portions.toString(),
                prepMinutesText = generated.prepMinutes.toString(),
                proteinGramsText = generated.proteinGrams.toString(),
                kcalText = generated.kcal.toString()
            )
        }

        fun factory(
            repository: RecipeRepository,
            connectivityObserver: ConnectivityObserver,
            authRepository: AuthRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                ShareViewModel(repository, connectivityObserver, authRepository) as T
        }
    }
}
