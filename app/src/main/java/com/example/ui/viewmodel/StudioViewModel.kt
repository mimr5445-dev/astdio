package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.CinemaAiRepository
import com.example.data.ai.PlaceholderCinemaAiRepository
import com.example.data.ai.VisualGenerationOutcome
import com.example.data.local.FilmProjectEntity
import com.example.data.local.FullProductionBible
import com.example.data.local.ScriptSceneEntity
import com.example.data.local.StudioDatabase
import com.example.data.repository.ProjectRepository
import com.example.media.StudioVoiceManager
import com.example.media.VoiceCaptureState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface StudioGenerationState {
    data object Idle : StudioGenerationState
    data class Synthesizing(val stageLabel: String) : StudioGenerationState
    data class Created(val projectId: Long) : StudioGenerationState
    data class Error(val message: String) : StudioGenerationState
}

sealed interface SceneExpansionState {
    data object Idle : SceneExpansionState
    data object Loading : SceneExpansionState
    data class Error(val message: String) : SceneExpansionState
}

class StudioViewModel(application: Application) : AndroidViewModel(application) {

    private val database = StudioDatabase.getInstance(application)
    private val projectRepository = ProjectRepository(database.studioDao(), application)
    private val aiRepository: CinemaAiRepository = PlaceholderCinemaAiRepository()
    private val voiceManager = StudioVoiceManager(application)

    val isPlaceholderAiMode: Boolean = aiRepository.isPlaceholderMode

    private val _promptText = MutableStateFlow("")
    val promptText: StateFlow<String> = _promptText.asStateFlow()

    private val _selectedGenre = MutableStateFlow("دراما ملحمية")
    val selectedGenre: StateFlow<String> = _selectedGenre.asStateFlow()

    private val _selectedAspectRatio = MutableStateFlow("2.39:1")
    val selectedAspectRatio: StateFlow<String> = _selectedAspectRatio.asStateFlow()

    private val _generationState = MutableStateFlow<StudioGenerationState>(StudioGenerationState.Idle)
    val generationState: StateFlow<StudioGenerationState> = _generationState.asStateFlow()

    private val _vaultSearchQuery = MutableStateFlow("")
    val vaultSearchQuery: StateFlow<String> = _vaultSearchQuery.asStateFlow()

    private val _selectedProjectId = MutableStateFlow<Long?>(null)

    private val _visualNotices = MutableStateFlow<Map<String, String>>(emptyMap())
    val visualNotices: StateFlow<Map<String, String>> = _visualNotices.asStateFlow()

    private val _sceneExpansionState = MutableStateFlow<SceneExpansionState>(SceneExpansionState.Idle)
    val sceneExpansionState: StateFlow<SceneExpansionState> = _sceneExpansionState.asStateFlow()

    val voiceState: StateFlow<VoiceCaptureState> = voiceManager.voiceState
    val speakingSceneId: StateFlow<Long?> = voiceManager.speakingSceneId

    val filteredProjects: StateFlow<List<FilmProjectEntity>> = combine(
        projectRepository.observeAllProjects(),
        _vaultSearchQuery
    ) { projects, query ->
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            projects
        } else {
            projects.filter { project ->
                project.title.contains(trimmed, ignoreCase = true) ||
                    project.originalPrompt.contains(trimmed, ignoreCase = true) ||
                    project.genre.contains(trimmed, ignoreCase = true)
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    val selectedProjectBible: StateFlow<FullProductionBible?> = _selectedProjectId
        .flatMapLatest { id ->
            if (id == null) flowOf(null) else projectRepository.observeProductionBible(id)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    fun updatePrompt(value: String) {
        _promptText.value = value
        if (_generationState.value is StudioGenerationState.Error) {
            _generationState.value = StudioGenerationState.Idle
        }
    }

    fun selectGenre(genre: String) {
        _selectedGenre.value = genre
    }

    fun selectAspectRatio(ratio: String) {
        _selectedAspectRatio.value = ratio
    }

    fun updateVaultSearch(query: String) {
        _vaultSearchQuery.value = query
    }

    fun selectProject(projectId: Long) {
        _selectedProjectId.value = projectId
    }

    fun consumeCreatedNavigation() {
        if (_generationState.value is StudioGenerationState.Created) {
            _generationState.value = StudioGenerationState.Idle
        }
    }

    fun startWhisperCapture() {
        val basePrompt = _promptText.value.trim()
        voiceManager.startWhisperCapture(
            onPartialResult = { partial ->
                _promptText.value = if (basePrompt.isEmpty()) partial else "$basePrompt $partial"
            },
            onFinalResult = { finalText ->
                _promptText.value = if (basePrompt.isEmpty()) finalText else "$basePrompt $finalText"
            }
        )
    }

    fun stopWhisperCapture() {
        voiceManager.stopWhisperCapture()
    }

    fun clearVoiceError() {
        voiceManager.clearVoiceError()
    }

    fun generateProductionBible() {
        val prompt = _promptText.value.trim()
        if (prompt.isEmpty()) {
            _generationState.value = StudioGenerationState.Error(
                "اكتب فكرتك أو اهمس بها أولاً ليبدأ الاستوديو بالتجسيد."
            )
            return
        }

        voiceManager.stopWhisperCapture()
        viewModelScope.launch {
            _generationState.value = StudioGenerationState.Synthesizing("تهيئة الاستوديو…")
            try {
                val draft = aiRepository.synthesizeProductionBible(
                    prompt = prompt,
                    genre = _selectedGenre.value,
                    aspectRatio = _selectedAspectRatio.value,
                    onStageProgress = { stage ->
                        _generationState.value = StudioGenerationState.Synthesizing(stage)
                    }
                )
                val newProjectId = projectRepository.saveProductionBible(
                    project = draft.project,
                    characters = draft.characters,
                    environments = draft.environments,
                    scenes = draft.scenes,
                    shots = draft.shots
                )
                _selectedProjectId.value = newProjectId
                _generationState.value = StudioGenerationState.Created(newProjectId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _generationState.value = StudioGenerationState.Error(
                    e.localizedMessage ?: "تعذر إنشاء ملف الإنتاج."
                )
            }
        }
    }

    fun requestConceptVisual(assetKey: String, imagePrompt: String, aspectRatio: String) {
        viewModelScope.launch {
            try {
                when (val outcome = aiRepository.requestConceptVisual(imagePrompt, aspectRatio)) {
                    is VisualGenerationOutcome.RequiresFirebase -> {
                        _visualNotices.value = _visualNotices.value + (assetKey to outcome.message)
                    }
                    is VisualGenerationOutcome.Error -> {
                        _visualNotices.value = _visualNotices.value + (assetKey to outcome.message)
                    }
                    is VisualGenerationOutcome.Ready -> {
                        _visualNotices.value = _visualNotices.value - assetKey
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _visualNotices.value = _visualNotices.value + (
                    assetKey to (e.localizedMessage ?: "تعذر توليد اللوحة البصرية.")
                )
            }
        }
    }

    fun attachCharacterImage(characterId: Long, projectId: Long, uri: Uri) {
        viewModelScope.launch {
            projectRepository.attachCharacterVisual(characterId, projectId, uri)
            _visualNotices.value = _visualNotices.value - "char_$characterId"
        }
    }

    fun attachEnvironmentImage(environmentId: Long, projectId: Long, uri: Uri) {
        viewModelScope.launch {
            projectRepository.attachEnvironmentVisual(environmentId, projectId, uri)
            _visualNotices.value = _visualNotices.value - "env_$environmentId"
        }
    }

    fun attachShotImage(shotId: Long, projectId: Long, uri: Uri) {
        viewModelScope.launch {
            projectRepository.attachShotVisual(shotId, projectId, uri)
            _visualNotices.value = _visualNotices.value - "shot_$shotId"
        }
    }

    fun expandScene(scene: ScriptSceneEntity, projectTitle: String, instruction: String, onDone: () -> Unit) {
        if (instruction.isBlank()) return
        viewModelScope.launch {
            _sceneExpansionState.value = SceneExpansionState.Loading
            try {
                val updated = aiRepository.expandScene(scene, projectTitle, instruction)
                projectRepository.updateScene(updated)
                _sceneExpansionState.value = SceneExpansionState.Idle
                onDone()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _sceneExpansionState.value = SceneExpansionState.Error(
                    e.localizedMessage ?: "تعذر تطوير المشهد."
                )
            }
        }
    }

    fun resetSceneExpansionError() {
        _sceneExpansionState.value = SceneExpansionState.Idle
    }

    fun toggleSceneTableRead(scene: ScriptSceneEntity) {
        val textToRead = buildString {
            append(scene.heading)
            append(". ")
            append(scene.actionDescription)
            append(". ")
            append(scene.dialogueBlock)
        }
        voiceManager.toggleSceneTableRead(scene.id, textToRead)
    }

    fun stopTableRead() {
        voiceManager.stopTableRead()
    }

    fun deleteProject(projectId: Long) {
        viewModelScope.launch {
            projectRepository.deleteProject(projectId)
            if (_selectedProjectId.value == projectId) {
                _selectedProjectId.value = null
            }
        }
    }

    fun formatBibleForShare(bible: FullProductionBible): String =
        projectRepository.formatForExport(bible)

    override fun onCleared() {
        super.onCleared()
        voiceManager.release()
    }
}
