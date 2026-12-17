package com.example.data.ai

import com.example.data.local.CharacterProfileEntity
import com.example.data.local.FilmProjectEntity
import com.example.data.local.ScriptSceneEntity
import com.example.data.local.StoryboardShotEntity
import com.example.data.local.WorldEnvironmentEntity

data class GeneratedProductionDraft(
    val project: FilmProjectEntity,
    val characters: List<CharacterProfileEntity>,
    val environments: List<WorldEnvironmentEntity>,
    val scenes: List<ScriptSceneEntity>,
    val shots: List<StoryboardShotEntity>
)

sealed interface VisualGenerationOutcome {
    data class Ready(val localFilePath: String) : VisualGenerationOutcome
    data class RequiresFirebase(val message: String) : VisualGenerationOutcome
    data class Error(val message: String) : VisualGenerationOutcome
}

interface CinemaAiRepository {
    val isPlaceholderMode: Boolean

    suspend fun synthesizeProductionBible(
        prompt: String,
        genre: String,
        aspectRatio: String,
        onStageProgress: (String) -> Unit
    ): GeneratedProductionDraft

    suspend fun expandScene(
        scene: ScriptSceneEntity,
        projectTitle: String,
        directorInstruction: String
    ): ScriptSceneEntity

    suspend fun requestConceptVisual(
        imagePrompt: String,
        aspectRatio: String
    ): VisualGenerationOutcome
}
