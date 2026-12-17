package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.data.local.CharacterProfileEntity
import com.example.data.local.FilmProjectEntity
import com.example.data.local.FullProductionBible
import com.example.data.local.ScriptSceneEntity
import com.example.data.local.StoryboardShotEntity
import com.example.data.local.StudioDao
import com.example.data.local.WorldEnvironmentEntity
import java.io.File
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class ProjectRepository(
    private val dao: StudioDao,
    private val appContext: Context
) {
    fun observeAllProjects(): Flow<List<FilmProjectEntity>> = dao.observeAllProjects()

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

    suspend fun attachCharacterVisual(characterId: Long, projectId: Long, uri: Uri): String? {
        val localPath = copyUriToLocalVisuals(uri, "char_$characterId") ?: return null
        dao.updateCharacterImage(characterId, localPath)
        dao.touchProject(projectId)
        return localPath
    }

    suspend fun attachEnvironmentVisual(environmentId: Long, projectId: Long, uri: Uri): String? {
        val localPath = copyUriToLocalVisuals(uri, "env_$environmentId") ?: return null
        dao.updateEnvironmentImage(environmentId, localPath)
        dao.touchProject(projectId)
        return localPath
    }

    suspend fun attachShotVisual(shotId: Long, projectId: Long, uri: Uri): String? {
        val localPath = copyUriToLocalVisuals(uri, "shot_$shotId") ?: return null
        dao.updateShotImage(shotId, localPath)
        dao.touchProject(projectId)
        return localPath
    }

    suspend fun deleteProject(projectId: Long) {
        dao.deleteProjectById(projectId)
    }

    private suspend fun copyUriToLocalVisuals(uri: Uri, prefix: String): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val visualsDir = File(appContext.filesDir, "visual_refs").apply { mkdirs() }
                val targetFile = File(visualsDir, "${prefix}_${UUID.randomUUID()}.jpg")
                appContext.contentResolver.openInputStream(uri)?.use { input ->
                    targetFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                } ?: return@withContext null
                targetFile.absolutePath
            }.getOrNull()
        }

    fun formatForExport(bible: FullProductionBible): String {
        val sb = StringBuilder()
        val p = bible.project
        sb.appendLine("════════════════════════════════════")
        sb.appendLine("أثير ستوديو — ملف الإنتاج السينمائي")
        sb.appendLine("════════════════════════════════════")
        sb.appendLine("العنوان: ${p.title}")
        sb.appendLine("النوع: ${p.genre} | نسبة العرض: ${p.aspectRatio}")
        if (p.isSamplePreview) {
            sb.appendLine("[ملاحظة: نموذج إنتاج تجريبي — يتطلب التوليد الحي تفعيل Firebase AI]")
        }
        sb.appendLine()
        sb.appendLine("■ الجملة المفتاحية (Logline):")
        sb.appendLine(p.logline)
        sb.appendLine()
        sb.appendLine("■ المعالجة الدرامية:")
        sb.appendLine(p.synopsis)
        sb.appendLine()
        sb.appendLine("■ الرؤية البصرية ولوحة الألوان:")
        sb.appendLine(p.visualDirection)
        sb.appendLine("لوحة الألوان: ${p.colorPaletteSummary}")
        sb.appendLine()
        sb.appendLine("■ الموسيقى وتصميم الصوت:")
        sb.appendLine(p.musicDirection)
        sb.appendLine(p.soundDesignNotes)
        sb.appendLine()
        sb.appendLine("══════════ الشخصيات ══════════")
        bible.characters.forEach { c ->
            sb.appendLine("• ${c.name} (${c.role} — ${c.archetype})")
            sb.appendLine("  الملامح: ${c.appearance}")
            sb.appendLine("  الدافع: ${c.motivation}")
            sb.appendLine("  الأزياء: ${c.wardrobeAndProps}")
            sb.appendLine()
        }
        sb.appendLine("══════════ البيئات والعوالم ══════════")
        bible.environments.forEach { e ->
            sb.appendLine("• ${e.name} (${e.eraAndWeather})")
            sb.appendLine("  الإضاءة: ${e.lightingMood}")
            sb.appendLine("  التفاصيل: ${e.architecturalDetails}")
            sb.appendLine()
        }
        sb.appendLine("══════════ السيناريو ══════════")
        bible.scenes.sortedBy { it.sceneNumber }.forEach { s ->
            sb.appendLine("مشهد ${s.sceneNumber}: ${s.heading}")
            sb.appendLine(s.actionDescription)
            sb.appendLine("الحوار:\n${s.dialogueBlock}")
            sb.appendLine("إرشاد الصوت والإضاءة: ${s.lightingAndAudioCue}")
            sb.appendLine("------------------------------------")
        }
        sb.appendLine("══════════ قائمة اللقطات (Shot List) ══════════")
        bible.shots.forEach { sh ->
            sb.appendLine("[${sh.shotNumber}] (${sh.sceneRef}) | ${sh.framingAndLens} | ${sh.cameraMovement} | ${sh.durationSeconds}ث")
            sb.appendLine("  الوصف: ${sh.visualAction}")
            sb.appendLine("  الصوت: ${sh.audioSfx}")
            sb.appendLine()
        }
        return sb.toString()
    }
}
