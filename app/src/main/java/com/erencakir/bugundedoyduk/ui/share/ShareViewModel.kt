package com.erencakir.bugundedoyduk.ui.share

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.erencakir.bugundedoyduk.data.auth.AuthRepository
import com.erencakir.bugundedoyduk.data.model.EquipmentType
import com.erencakir.bugundedoyduk.data.model.RecipeCategory
import com.erencakir.bugundedoyduk.data.model.UserProfile
import com.erencakir.bugundedoyduk.data.network.ConnectivityObserver
import com.erencakir.bugundedoyduk.data.remote.CommunityResult
import com.erencakir.bugundedoyduk.data.repository.RecipeRepository
import com.erencakir.bugundedoyduk.domain.RecipeValidator
import com.erencakir.bugundedoyduk.domain.ShareFormDraft
import com.erencakir.bugundedoyduk.domain.ValidationResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ShareUiState(
    val draft: ShareFormDraft = ShareFormDraft(),
    val currentUser: UserProfile? = null,
    val voiceNotePath: String = "",
    val isOnline: Boolean = true,
    val isCloudConfigured: Boolean = false,
    val isSubmitting: Boolean = false,
    val validationErrors: List<String> = emptyList(),
    val submitError: String? = null,
    val successMessage: String? = null
) {
    val canSubmit: Boolean
        get() = (!isCloudConfigured || isOnline) && !isSubmitting
}

class ShareViewModel(
    private val repository: RecipeRepository,
    private val connectivityObserver: ConnectivityObserver,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val draftFlow = MutableStateFlow(ShareFormDraft())
    private val voiceNotePathFlow = MutableStateFlow("")
    private val isSubmittingFlow = MutableStateFlow(false)
    private val validationErrorsFlow = MutableStateFlow<List<String>>(emptyList())
    private val submitErrorFlow = MutableStateFlow<String?>(null)
    private val successMessageFlow = MutableStateFlow<String?>(null)

    val uiState: StateFlow<ShareUiState> = combine(
        combine(draftFlow, voiceNotePathFlow, authRepository.currentUser) { d, v, u -> Triple(d, v, u) },
        connectivityObserver.isOnline,
        isSubmittingFlow,
        validationErrorsFlow,
        combine(submitErrorFlow, successMessageFlow) { err, ok -> err to ok }
    ) { (draft, voicePath, user), isOnline, isSubmitting, valErrors, (submitErr, successMsg) ->
        val resolvedDraft = if (draft.authorName.isBlank() && user != null) {
            draft.copy(authorName = user.displayName)
        } else {
            draft
        }
        ShareUiState(
            draft = resolvedDraft,
            currentUser = user,
            voiceNotePath = voicePath,
            isOnline = isOnline,
            isCloudConfigured = repository.isCommunityConfigured,
            isSubmitting = isSubmitting,
            validationErrors = valErrors,
            submitError = submitErr,
            successMessage = successMsg
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ShareUiState(isCloudConfigured = repository.isCommunityConfigured)
    )

    fun onTitleChange(value: String) = updateDraft { it.copy(title = value) }
    fun onDescriptionChange(value: String) = updateDraft { it.copy(description = value) }
    fun onAuthorNameChange(value: String) = updateDraft { it.copy(authorName = value) }
    fun onEquipmentChange(value: EquipmentType) = updateDraft { it.copy(equipment = value) }
    fun onCategoryChange(value: RecipeCategory) = updateDraft { it.copy(category = value) }
    fun onIngredientsChange(value: String) = updateDraft { it.copy(ingredientsText = value) }
    fun onStepsChange(value: String) = updateDraft { it.copy(stepsText = value) }
    fun onPortionsChange(value: String) = updateDraft { it.copy(portionsText = value) }
    fun onPrepMinutesChange(value: String) = updateDraft { it.copy(prepMinutesText = value) }
    fun onProteinChange(value: String) = updateDraft { it.copy(proteinGramsText = value) }
    fun onKcalChange(value: String) = updateDraft { it.copy(kcalText = value) }

    fun appendSpokenStep(spoken: String) {
        val cleaned = spoken.trim()
        if (cleaned.isBlank()) return
        updateDraft { current ->
            val updatedSteps = if (current.stepsText.isBlank()) cleaned else "${current.stepsText.trimEnd()}\n$cleaned"
            current.copy(stepsText = updatedSteps)
        }
    }

    fun appendSpokenIngredient(spoken: String) {
        val cleaned = spoken.trim()
        if (cleaned.isBlank()) return
        updateDraft { current ->
            val updated = if (current.ingredientsText.isBlank()) cleaned else "${current.ingredientsText.trimEnd()}\n$cleaned"
            current.copy(ingredientsText = updated)
        }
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

    private fun updateDraft(transform: (ShareFormDraft) -> ShareFormDraft) {
        draftFlow.update(transform)
        validationErrorsFlow.value = emptyList()
        submitErrorFlow.value = null
    }

    fun submit() {
        if (repository.isCommunityConfigured && !connectivityObserver.isCurrentlyOnline()) {
            submitErrorFlow.value = "İnternet bağlantısı yok. Çevrimiçi olduğunda tekrar dene."
            return
        }
        if (!isSubmittingFlow.compareAndSet(expect = false, update = true)) return

        val currentUser = authRepository.currentUser.value
        val draftToValidate = draftFlow.value.let { d ->
            if (d.authorName.isBlank() && currentUser != null) d.copy(authorName = currentUser.displayName) else d
        }

        when (val validation = RecipeValidator.validate(draftToValidate)) {
            is ValidationResult.Invalid -> {
                validationErrorsFlow.value = validation.errors
                isSubmittingFlow.value = false
            }
            is ValidationResult.Valid -> {
                validationErrorsFlow.value = emptyList()
                submitErrorFlow.value = null
                val recipeToSave = validation.recipe.copy(
                    authorUid = currentUser?.uid.orEmpty(),
                    voiceNotePath = voiceNotePathFlow.value
                )
                viewModelScope.launch {
                    try {
                        when (val result = repository.shareRecipe(recipeToSave)) {
                            is CommunityResult.Success -> {
                                draftFlow.value = ShareFormDraft()
                                voiceNotePathFlow.value = ""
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

    companion object {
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
