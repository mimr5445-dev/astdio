package com.example.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.example.data.local.CharacterProfileEntity
import com.example.data.local.FilmProjectEntity
import com.example.data.local.FullProductionBible
import com.example.data.local.ScriptSceneEntity
import com.example.data.local.StoryboardShotEntity
import com.example.data.local.StudioDao
import com.example.data.local.WorldEnvironmentEntity
import com.example.export.ProductionBibleExporter
import java.io.File
import java.util.UUID
import kotlin.math.max
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

enum class VisualAssetType(val keyPrefix: String) {
    CHARACTER("char"),
    ENVIRONMENT("env"),
    SHOT("shot");

    fun assetKey(entityId: Long): String = "${keyPrefix}_$entityId"
}

class ProjectRepository(
    private val dao: StudioDao,
    private val appContext: Context
) {
    private val visualsDir: File
        get() = File(appContext.filesDir, VISUALS_DIR_NAME)

    fun observeAllProjects(): Flow<List<FilmProjectEntity>> = dao.observeAllProjects()

    fun observeAllProductionBibles(): Flow<List<FullProductionBible>> =
        dao.observeAllProductionBibles()

    fun observeProductionBible(projectId: Long): Flow<FullProductionBible?> =
        dao.observeProductionBible(projectId)

    suspend fun saveProductionBible(
        project: FilmProjectEntity,
        characters: List<CharacterProfileEntity>,
        environments: List<WorldEnvironmentEntity>,
        scenes: List<ScriptSceneEntity>,
        shots: List<StoryboardShotEntity>
    ): Long {
        return dao.insertFullProductionBible(project, characters, environments, scenes, shots)
    }

    suspend fun updateScene(scene: ScriptSceneEntity) {
        dao.updateScene(scene)
        dao.touchProject(scene.projectId)
    }

    suspend fun attachCharacterVisual(characterId: Long, projectId: Long, uri: Uri): String? =
        attachVisual(VisualAssetType.CHARACTER, characterId, projectId, uri)

    suspend fun attachEnvironmentVisual(environmentId: Long, projectId: Long, uri: Uri): String? =
        attachVisual(VisualAssetType.ENVIRONMENT, environmentId, projectId, uri)

    suspend fun attachShotVisual(shotId: Long, projectId: Long, uri: Uri): String? =
        attachVisual(VisualAssetType.SHOT, shotId, projectId, uri)

    suspend fun removeCharacterVisual(characterId: Long, projectId: Long) =
        removeVisual(VisualAssetType.CHARACTER, characterId, projectId)

    suspend fun removeEnvironmentVisual(environmentId: Long, projectId: Long) =
        removeVisual(VisualAssetType.ENVIRONMENT, environmentId, projectId)

    suspend fun removeShotVisual(shotId: Long, projectId: Long) =
        removeVisual(VisualAssetType.SHOT, shotId, projectId)

    suspend fun saveVisualPath(
        type: VisualAssetType,
        entityId: Long,
        projectId: Long,
        newPath: String
    ) {
        val previousPath = getCurrentImagePath(type, entityId)
        setCurrentImagePath(type, entityId, newPath)
        dao.touchProject(projectId)
        if (previousPath != null && previousPath != newPath) {
            deleteManagedVisualFiles(listOf(previousPath))
        }
    }

    private suspend fun attachVisual(
        type: VisualAssetType,
        entityId: Long,
        projectId: Long,
        uri: Uri
    ): String? {
        val previousPath = getCurrentImagePath(type, entityId)
        val localPath = copyUriToLocalVisuals(uri, type.assetKey(entityId)) ?: return null
        setCurrentImagePath(type, entityId, localPath)
        dao.touchProject(projectId)
        if (previousPath != null && previousPath != localPath) {
            deleteManagedVisualFiles(listOf(previousPath))
        }
        return localPath
    }

    private suspend fun removeVisual(
        type: VisualAssetType,
        entityId: Long,
        projectId: Long
    ) {
        val previousPath = getCurrentImagePath(type, entityId)
        setCurrentImagePath(type, entityId, null)
        dao.touchProject(projectId)
        if (previousPath != null) {
            deleteManagedVisualFiles(listOf(previousPath))
        }
    }

    private suspend fun getCurrentImagePath(type: VisualAssetType, entityId: Long): String? =
        when (type) {
            VisualAssetType.CHARACTER -> dao.getCharacterImagePath(entityId)
            VisualAssetType.ENVIRONMENT -> dao.getEnvironmentImagePath(entityId)
            VisualAssetType.SHOT -> dao.getShotImagePath(entityId)
        }

    private suspend fun setCurrentImagePath(type: VisualAssetType, entityId: Long, path: String?) {
        when (type) {
            VisualAssetType.CHARACTER -> dao.updateCharacterImage(entityId, path)
            VisualAssetType.ENVIRONMENT -> dao.updateEnvironmentImage(entityId, path)
            VisualAssetType.SHOT -> dao.updateShotImage(entityId, path)
        }
    }

    suspend fun deleteProject(projectId: Long) {
        val snapshot = dao.getProductionBibleOnce(projectId)
        dao.deleteProjectById(projectId)
        if (snapshot != null) {
            val paths = buildList {
                snapshot.characters.mapNotNullTo(this) { it.localImagePath }
                snapshot.environments.mapNotNullTo(this) { it.localImagePath }
                snapshot.shots.mapNotNullTo(this) { it.localImagePath }
            }
            deleteManagedVisualFiles(paths)
        }
    }

    private suspend fun deleteManagedVisualFiles(paths: List<String>) =
        withContext(Dispatchers.IO) {
            if (paths.isEmpty()) return@withContext
            val rootCanonical = runCatching { visualsDir.canonicalPath }.getOrNull() ?: return@withContext
            val prefix = rootCanonical + File.separator
            paths.distinct().forEach { path ->
                runCatching {
                    val file = File(path)
                    if (file.exists() && file.canonicalPath.startsWith(prefix)) {
                        file.delete()
                    }
                }
            }
        }

    private suspend fun copyUriToLocalVisuals(uri: Uri, prefix: String): String? =
        withContext(Dispatchers.IO) {
            val targetDir = visualsDir.apply { mkdirs() }
            val targetFile = File(targetDir, "${prefix}_${UUID.randomUUID()}.jpg")
            val resolver = appContext.contentResolver

            val saved = runCatching {
                // First pass: inspect image bounds to avoid decoding huge bitmaps into memory.
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                resolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, bounds)
                } ?: return@runCatching false

                if (bounds.outWidth > 0 && bounds.outHeight > 0) {
                    var sampleSize = 1
                    while (max(bounds.outWidth / sampleSize, bounds.outHeight / sampleSize) >
                        MAX_VISUAL_DIMENSION_PX * 2
                    ) {
                        sampleSize *= 2
                    }
                    val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                    val decoded = resolver.openInputStream(uri)?.use { stream ->
                        BitmapFactory.decodeStream(stream, null, decodeOpts)
                    }
                    if (decoded != null) {
                        var outputBitmap: Bitmap = decoded
                        try {
                            val largest = max(decoded.width, decoded.height)
                            if (largest > MAX_VISUAL_DIMENSION_PX) {
                                val scale = MAX_VISUAL_DIMENSION_PX.toFloat() / largest.toFloat()
                                val scaledW = (decoded.width * scale).toInt().coerceAtLeast(1)
                                val scaledH = (decoded.height * scale).toInt().coerceAtLeast(1)
                                outputBitmap = Bitmap.createScaledBitmap(decoded, scaledW, scaledH, true)
                            }
                            targetFile.outputStream().use { out ->
                                outputBitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
                            }
                            return@runCatching targetFile.exists() && targetFile.length() > 0L
                        } finally {
                            if (outputBitmap !== decoded) {
                                outputBitmap.recycle()
                            }
                            decoded.recycle()
                        }
                    }
                }

                // Fallback: copy raw stream if BitmapFactory cannot decode the payload (e.g., stub bytes).
                resolver.openInputStream(uri)?.use { input ->
                    targetFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                } ?: return@runCatching false
                targetFile.exists() && targetFile.length() > 0L
            }.getOrDefault(false)

            if (saved) {
                targetFile.absolutePath
            } else {
                runCatching { if (targetFile.exists()) targetFile.delete() }
                null
            }
        }

    fun formatForExport(bible: FullProductionBible): String =
        ProductionBibleExporter.toPlainText(bible)

    companion object {
        const val VISUALS_DIR_NAME = "visual_refs"
        private const val MAX_VISUAL_DIMENSION_PX = 1440
        private const val JPEG_QUALITY = 88
    }
}
