package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface StudioDao {

    @Query("SELECT * FROM film_projects ORDER BY updatedAt DESC")
    fun observeAllProjects(): Flow<List<FilmProjectEntity>>

    @Transaction
    @Query("SELECT * FROM film_projects ORDER BY updatedAt DESC")
    fun observeAllProductionBibles(): Flow<List<FullProductionBible>>

    @Transaction
    @Query("SELECT * FROM film_projects WHERE id = :projectId")
    fun observeProductionBible(projectId: Long): Flow<FullProductionBible?>

    @Transaction
    @Query("SELECT * FROM film_projects WHERE id = :projectId")
    suspend fun getProductionBibleOnce(projectId: Long): FullProductionBible?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProject(project: FilmProjectEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCharacters(characters: List<CharacterProfileEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEnvironments(environments: List<WorldEnvironmentEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScenes(scenes: List<ScriptSceneEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertShots(shots: List<StoryboardShotEntity>)

    @Transaction
    suspend fun insertFullProductionBible(
        project: FilmProjectEntity,
        characters: List<CharacterProfileEntity>,
        environments: List<WorldEnvironmentEntity>,
        scenes: List<ScriptSceneEntity>,
        shots: List<StoryboardShotEntity>
    ): Long {
        val projectId = insertProject(project)
        insertCharacters(characters.map { it.copy(projectId = projectId) })
        insertEnvironments(environments.map { it.copy(projectId = projectId) })
        insertScenes(scenes.map { it.copy(projectId = projectId) })
        insertShots(shots.map { it.copy(projectId = projectId) })
        return projectId
    }

    @Update
    suspend fun updateScene(scene: ScriptSceneEntity)

    @Query("UPDATE film_projects SET updatedAt = :timestamp WHERE id = :projectId")
    suspend fun touchProject(projectId: Long, timestamp: Long = System.currentTimeMillis())

    @Query("SELECT localImagePath FROM character_profiles WHERE id = :characterId")
    suspend fun getCharacterImagePath(characterId: Long): String?

    @Query("SELECT localImagePath FROM world_environments WHERE id = :environmentId")
    suspend fun getEnvironmentImagePath(environmentId: Long): String?

    @Query("SELECT localImagePath FROM storyboard_shots WHERE id = :shotId")
    suspend fun getShotImagePath(shotId: Long): String?

    @Query("UPDATE character_profiles SET localImagePath = :path WHERE id = :characterId")
    suspend fun updateCharacterImage(characterId: Long, path: String?)

    @Query("UPDATE world_environments SET localImagePath = :path WHERE id = :environmentId")
    suspend fun updateEnvironmentImage(environmentId: Long, path: String?)

    @Query("UPDATE storyboard_shots SET localImagePath = :path WHERE id = :shotId")
    suspend fun updateShotImage(shotId: Long, path: String?)

    @Query("DELETE FROM film_projects WHERE id = :projectId")
    suspend fun deleteProjectById(projectId: Long)
}
