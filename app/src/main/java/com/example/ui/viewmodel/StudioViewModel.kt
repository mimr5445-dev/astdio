package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.ai.CinemaAiRepository
import com.example.data.ai.PlaceholderCinemaAiRepository
import com.example.data.ai.VisualGenerationOutcome
import com.example.data.local.FilmProjectEntity
import com.example.data.local.FullProductionBible
import com.example.data.local.ScriptSceneEntity
import com.example.data.local.StudioDatabase
import com.example.data.repository.ProjectRepository
import com.example.data.repository.VisualAssetType
import com.example.export.ExportFormat
import com.example.export.ExportedFile
import com.example.export.ProductionBibleExporter
import com.example.media.StudioVoiceManager
import com.example.media.VoiceCaptureState
import com.example.util.ArabicFormatters
import java.io.File
import java.text.Collator
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class VaultSortOrder {
    NEWEST,
    OLDEST,
    TITLE_ASC
}

data class VaultProjectItem(
    val project: FilmProjectEntity,
    val sceneCount: Int,
    val shotCount: Int,
    val characterCount: Int,
    val totalDurationSeconds: Int,
    val coverImagePath: String?
)

sealed interface StudioGenerationState {
    data object Idle : StudioGenerationState
    data class Synthesizing(val stageLabel: String, val stepIndex: Int = 0) : StudioGenerationState
    data class Created(val projectId: Long) : StudioGenerationState
    data class Error(val message: String) : StudioGenerationState
}

sealed interface SceneExpansionState {
    data object Idle : SceneExpansionState
    data object Loading : SceneExpansionState
    data class Error(val message: String) : SceneExpansionState
}

sealed interface ExportUiState {
    data object Idle : ExportUiState
    data class Exporting(val format: ExportFormat) : ExportUiState
    data class Ready(val exportedFile: ExportedFile) : ExportUiState
    data class Error(val message: String) : ExportUiState
}

class StudioViewModel(application: Application) : AndroidViewModel(application) {

    private val database = StudioDatabase.getInstance(application)
    private val projectRepository = ProjectRepository(database.studioDao(), application)
    private val aiRepository: CinemaAiRepository = PlaceholderCinemaAiRepository()
    private val voiceManager = StudioVoiceManager(application)
    private val arabicCollator = Collator.getInstance(Locale.forLanguageTag("ar")).apply {
        strength = Collator.PRIMARY
    }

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

    private val _vaultGenreFilter = MutableStateFlow<String?>(null)
    val vaultGenreFilter: StateFlow<String?> = _vaultGenreFilter.asStateFlow()

    private val _vaultSortOrder = MutableStateFlow(VaultSortOrder.NEWEST)
    val vaultSortOrder: StateFlow<VaultSortOrder> = _vaultSortOrder.asStateFlow()

    private val _selectedProjectId = MutableStateFlow<Long?>(null)

    private val _visualNotices = MutableStateFlow<Map<String, String>>(emptyMap())
    val visualNotices: StateFlow<Map<String, String>> = _visualNotices.asStateFlow()

    private val _loadingVisualKeys = MutableStateFlow<Set<String>>(emptySet())
    val loadingVisualKeys: StateFlow<Set<String>> = _loadingVisualKeys.asStateFlow()

    private val _sceneExpansionState = MutableStateFlow<SceneExpansionState>(SceneExpansionState.Idle)
    val sceneExpansionState: StateFlow<SceneExpansionState> = _sceneExpansionState.asStateFlow()

    private val _exportState = MutableStateFlow<ExportUiState>(ExportUiState.Idle)
    val exportState: StateFlow<ExportUiState> = _exportState.asStateFlow()

    private val _userMessage = MutableStateFlow<String?>(null)
    val userMessage: StateFlow<String?> = _userMessage.asStateFlow()

    val voiceState: StateFlow<VoiceCaptureState> = voiceManager.voiceState
    val voiceRmsLevel: StateFlow<Float> = voiceManager.voiceRmsLevel
    val speakingSceneId: StateFlow<Long?> = voiceManager.speakingSceneId
    val ttsSpeechRate: StateFlow<Float> = voiceManager.speechRate
    val ttsError: StateFlow<String?> = voiceManager.ttsError

    private val allVaultItems: StateFlow<List<VaultProjectItem>> = projectRepository
        .observeAllProductionBibles()
        .map { bibles -> bibles.map { it.toVaultItem() } }
        .flowOn(Dispatchers.IO)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val totalProjectsCount: StateFlow<Int> = allVaultItems
        .map { it.size }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0
        )

    val latestProject: StateFlow<FilmProjectEntity?> = allVaultItems
        .map { items -> items.firstOrNull()?.project }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    val availableVaultGenres: StateFlow<List<String>> = allVaultItems
        .map { items -> items.map { it.project.genre }.distinct() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val filteredVaultItems: StateFlow<List<VaultProjectItem>> = combine(
        allVaultItems,
        _vaultSearchQuery,
        _vaultGenreFilter,
        _vaultSortOrder
    ) { items, query, genreFilter, sortOrder ->
        val trimmed = query.trim()
        val filtered = items.filter { item ->
            val project = item.project
            val matchesGenre = genreFilter == null || project.genre == genreFilter
            val matchesQuery = trimmed.isEmpty() ||
                project.title.contains(trimmed, ignoreCase = true) ||
                project.originalPrompt.contains(trimmed, ignoreCase = true) ||
                project.logline.contains(trimmed, ignoreCase = true) ||
                project.genre.contains(trimmed, ignoreCase = true)
            matchesGenre && matchesQuery
        }
        when (sortOrder) {
            VaultSortOrder.NEWEST -> filtered.sortedByDescending { it.project.updatedAt }
            VaultSortOrder.OLDEST -> filtered.sortedBy { it.project.updatedAt }
            VaultSortOrder.TITLE_ASC -> filtered.sortedWith { a, b ->
                arabicCollator.compare(a.project.title, b.project.title)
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

    init {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { ProductionBibleExporter.cleanupExpiredExports(getApplication()) }
        }
    }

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

    fun updateVaultGenreFilter(genre: String?) {
        _vaultGenreFilter.value = genre
    }

    fun updateVaultSortOrder(order: VaultSortOrder) {
        _vaultSortOrder.value = order
    }

    fun clearVaultFilters() {
        _vaultSearchQuery.value = ""
        _vaultGenreFilter.value = null
    }

    fun selectProject(projectId: Long) {
        if (_selectedProjectId.value != projectId) {
            _visualNotices.value = emptyMap()
            _loadingVisualKeys.value = emptySet()
            _selectedProjectId.value = projectId
        }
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

    fun setTtsSpeechRate(rate: Float) {
        voiceManager.setSpeechRate(rate)
    }

    fun clearTtsError() {
        voiceManager.clearTtsError()
    }

    fun postUserMessage(message: String) {
        _userMessage.value = message
    }

    fun consumeUserMessage() {
        _userMessage.value = null
    }

    fun generateProductionBible() {
        if (_generationState.value is StudioGenerationState.Synthesizing) return
        val prompt = _promptText.value.trim()
        if (prompt.isEmpty()) {
            _generationState.value = StudioGenerationState.Error(
                getApplication<Application>().getString(R.string.studio_empty_prompt_error)
            )
            return
        }

        voiceManager.stopWhisperCapture()
        viewModelScope.launch {
            var step = 0
            _generationState.value = StudioGenerationState.Synthesizing("تهيئة الاستوديو…", stepIndex = 0)
            try {
                val draft = aiRepository.synthesizeProductionBible(
                    prompt = prompt,
                    genre = _selectedGenre.value,
                    aspectRatio = _selectedAspectRatio.value,
                    onStageProgress = { stage ->
                        step = (step + 1).coerceAtMost(3)
                        _generationState.value = StudioGenerationState.Synthesizing(stage, stepIndex = step)
                    }
                )
                val newProjectId = projectRepository.saveProductionBible(
                    project = draft.project,
                    characters = draft.characters,
                    environments = draft.environments,
                    scenes = draft.scenes,
                    shots = draft.shots
                )
                _visualNotices.value = emptyMap()
                _loadingVisualKeys.value = emptySet()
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

    fun requestConceptVisual(
        type: VisualAssetType,
        entityId: Long,
        projectId: Long,
        imagePrompt: String,
        aspectRatio: String
    ) {
        val assetKey = type.assetKey(entityId)
        if (assetKey in _loadingVisualKeys.value) return
        viewModelScope.launch {
            _loadingVisualKeys.value = _loadingVisualKeys.value + assetKey
            try {
                when (val outcome = aiRepository.requestConceptVisual(imagePrompt, aspectRatio)) {
                    is VisualGenerationOutcome.RequiresFirebase -> {
                        _visualNotices.value = _visualNotices.value + (assetKey to outcome.message)
                    }
                    is VisualGenerationOutcome.Error -> {
                        _visualNotices.value = _visualNotices.value + (assetKey to outcome.message)
                    }
                    is VisualGenerationOutcome.Ready -> {
                        projectRepository.saveVisualPath(type, entityId, projectId, outcome.localFilePath)
                        _visualNotices.value = _visualNotices.value - assetKey
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _visualNotices.value = _visualNotices.value + (
                    assetKey to (e.localizedMessage ?: "تعذر توليد اللوحة البصرية.")
                )
            } finally {
                _loadingVisualKeys.value = _loadingVisualKeys.value - assetKey
            }
        }
    }

    fun dismissVisualNotice(assetKey: String) {
        _visualNotices.value = _visualNotices.value - assetKey
    }

    fun attachCharacterImage(characterId: Long, projectId: Long, uri: Uri) {
        attachImageInternal(VisualAssetType.CHARACTER, characterId) {
            projectRepository.attachCharacterVisual(characterId, projectId, uri)
        }
    }

    fun attachEnvironmentImage(environmentId: Long, projectId: Long, uri: Uri) {
        attachImageInternal(VisualAssetType.ENVIRONMENT, environmentId) {
            projectRepository.attachEnvironmentVisual(environmentId, projectId, uri)
        }
    }

    fun attachShotImage(shotId: Long, projectId: Long, uri: Uri) {
        attachImageInternal(VisualAssetType.SHOT, shotId) {
            projectRepository.attachShotVisual(shotId, projectId, uri)
        }
    }

    private fun attachImageInternal(
        type: VisualAssetType,
        entityId: Long,
        block: suspend () -> String?
    ) {
        val assetKey = type.assetKey(entityId)
        val app = getApplication<Application>()
        viewModelScope.launch {
            val savedPath = block()
            if (savedPath != null) {
                _visualNotices.value = _visualNotices.value - assetKey
                _userMessage.value = app.getString(R.string.bible_photo_attached_snackbar)
            } else {
                _userMessage.value = app.getString(R.string.bible_photo_error_snackbar)
            }
        }
    }

    fun removeCharacterImage(characterId: Long, projectId: Long) {
        viewModelScope.launch {
            projectRepository.removeCharacterVisual(characterId, projectId)
            _userMessage.value = getApplication<Application>().getString(R.string.bible_photo_removed_snackbar)
        }
    }

    fun removeEnvironmentImage(environmentId: Long, projectId: Long) {
        viewModelScope.launch {
            projectRepository.removeEnvironmentVisual(environmentId, projectId)
            _userMessage.value = getApplication<Application>().getString(R.string.bible_photo_removed_snackbar)
        }
    }

    fun removeShotImage(shotId: Long, projectId: Long) {
        viewModelScope.launch {
            projectRepository.removeShotVisual(shotId, projectId)
            _userMessage.value = getApplication<Application>().getString(R.string.bible_photo_removed_snackbar)
        }
    }

    fun expandScene(scene: ScriptSceneEntity, projectTitle: String, instruction: String, onDone: () -> Unit) {
        if (instruction.isBlank() || _sceneExpansionState.value is SceneExpansionState.Loading) return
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
        val app = getApplication<Application>()
        viewModelScope.launch {
            projectRepository.deleteProject(projectId)
            if (_selectedProjectId.value == projectId) {
                voiceManager.stopTableRead()
                _selectedProjectId.value = null
            }
            // Clear active genre filter if no remaining projects match it
            val currentFilter = _vaultGenreFilter.value
            if (currentFilter != null) {
                val stillExists = allVaultItems.value.any {
                    it.project.id != projectId && it.project.genre == currentFilter
                }
                if (!stillExists) {
                    _vaultGenreFilter.value = null
                }
            }
            _userMessage.value = app.getString(R.string.vault_deleted_snackbar)
        }
    }

    fun formatBibleForShare(bible: FullProductionBible): String =
        projectRepository.formatForExport(bible)

    fun exportBible(bible: FullProductionBible, format: ExportFormat) {
        if (_exportState.value is ExportUiState.Exporting) return
        val app = getApplication<Application>()
        viewModelScope.launch {
            _exportState.value = ExportUiState.Exporting(format)
            try {
                val exported = withContext(Dispatchers.IO) {
                    ProductionBibleExporter.exportToFile(app, bible, format)
                }
                _exportState.value = ExportUiState.Ready(exported)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _exportState.value = ExportUiState.Error(
                    e.localizedMessage ?: app.getString(R.string.export_error_generic)
                )
            }
        }
    }

    fun consumeExportState() {
        _exportState.value = ExportUiState.Idle
    }

    private fun FullProductionBible.toVaultItem(): VaultProjectItem {
        val sortedShots = shots.sortedWith(
            compareBy<com.example.data.local.StoryboardShotEntity> {
                ArabicFormatters.extractShotSortKey(it.shotNumber)
            }.thenBy { it.id }
        )
        val candidatePaths = sequence {
            environments.forEach { yield(it.localImagePath) }
            sortedShots.forEach { yield(it.localImagePath) }
            characters.forEach { yield(it.localImagePath) }
        }
        val cover = candidatePaths.firstOrNull { path ->
            !path.isNullOrBlank() && File(path).exists()
        }
        return VaultProjectItem(
            project = project,
            sceneCount = scenes.size,
            shotCount = shots.size,
            characterCount = characters.size,
            totalDurationSeconds = shots.sumOf { it.durationSeconds },
            coverImagePath = cover
        )
    }

    override fun onCleared() {
        super.onCleared()
        voiceManager.release()
    }
}
