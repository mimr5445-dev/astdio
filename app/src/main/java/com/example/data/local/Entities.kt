package com.example.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "film_projects")
data class FilmProjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val originalPrompt: String,
    val genre: String,
    val aspectRatio: String,
    val logline: String,
    val synopsis: String,
    val visualDirection: String,
    val colorPaletteSummary: String,
    val musicDirection: String,
    val soundDesignNotes: String,
    val isSamplePreview: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "character_profiles",
    foreignKeys = [
        ForeignKey(
            entity = FilmProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["projectId"])]
)
data class CharacterProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val projectId: Long,
    val name: String,
    val role: String,
    val archetype: String,
    val appearance: String,
    val motivation: String,
    val wardrobeAndProps: String,
    val imagePrompt: String,
    val localImagePath: String? = null
)

@Entity(
    tableName = "world_environments",
    foreignKeys = [
        ForeignKey(
            entity = FilmProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["projectId"])]
)
data class WorldEnvironmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val projectId: Long,
    val name: String,
    val eraAndWeather: String,
    val lightingMood: String,
    val architecturalDetails: String,
    val imagePrompt: String,
    val localImagePath: String? = null
)

@Entity(
    tableName = "script_scenes",
    foreignKeys = [
        ForeignKey(
            entity = FilmProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["projectId"])]
)
data class ScriptSceneEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val projectId: Long,
    val sceneNumber: Int,
    val heading: String,
    val actionDescription: String,
    val dialogueBlock: String,
    val lightingAndAudioCue: String
)

@Entity(
    tableName = "storyboard_shots",
    foreignKeys = [
        ForeignKey(
            entity = FilmProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["projectId"])]
)
data class StoryboardShotEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val projectId: Long,
    val shotNumber: String,
    val sceneRef: String,
    val framingAndLens: String,
    val cameraMovement: String,
    val visualAction: String,
    val audioSfx: String,
    val durationSeconds: Int,
    val imagePrompt: String,
    val localImagePath: String? = null
)

data class FullProductionBible(
    @Embedded val project: FilmProjectEntity,
    @Relation(parentColumn = "id", entityColumn = "projectId")
    val characters: List<CharacterProfileEntity>,
    @Relation(parentColumn = "id", entityColumn = "projectId")
    val environments: List<WorldEnvironmentEntity>,
    @Relation(parentColumn = "id", entityColumn = "projectId")
    val scenes: List<ScriptSceneEntity>,
    @Relation(parentColumn = "id", entityColumn = "projectId")
    val shots: List<StoryboardShotEntity>
)
