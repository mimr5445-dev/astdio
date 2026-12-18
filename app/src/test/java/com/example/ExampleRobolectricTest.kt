package com.example

import android.content.Context
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.ai.PlaceholderCinemaAiRepository
import com.example.data.ai.VisualGenerationOutcome
import com.example.data.local.StudioDatabase
import com.example.data.repository.ProjectRepository
import com.example.export.ExportFormat
import com.example.export.ProductionBibleExporter
import com.example.util.ArabicFormatters
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app_name matches localized studio title`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("أثير ستوديو", appName)
    }

    @Test
    fun `placeholder ai repository builds labeled production bible and persists to room`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, StudioDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        try {
            val aiRepo = PlaceholderCinemaAiRepository()
            val projectRepo = ProjectRepository(db.studioDao(), context)

            val draft = aiRepo.synthesizeProductionBible(
                prompt = "ساعاتي أعمى يعيد إحياء ذكريات أصحاب الساعات",
                genre = "خيال علمي",
                aspectRatio = "2.39:1",
                onStageProgress = {}
            )

            assertTrue(draft.project.isSamplePreview)
            assertEquals(3, draft.characters.size)
            assertEquals(2, draft.environments.size)
            assertEquals(3, draft.scenes.size)
            assertEquals(5, draft.shots.size)

            val savedId = projectRepo.saveProductionBible(
                project = draft.project,
                characters = draft.characters,
                environments = draft.environments,
                scenes = draft.scenes,
                shots = draft.shots
            )
            assertTrue(savedId > 0)

            val loaded = projectRepo.observeProductionBible(savedId).first()
            assertNotNull(loaded)
            assertEquals(3, loaded!!.scenes.size)
            assertEquals(5, loaded.shots.size)

            val exported = projectRepo.formatForExport(loaded)
            assertTrue(exported.contains("أثير ستوديو"))
            assertTrue(exported.contains("SH-01"))

            val visualOutcome = aiRepo.requestConceptVisual("test prompt", "16:9")
            assertTrue(visualOutcome is VisualGenerationOutcome.RequiresFirebase)
        } finally {
            db.close()
        }
    }

    @Test
    fun `placeholder ai adapts characters and palettes across genres and expands scenes`() = runTest {
        val aiRepo = PlaceholderCinemaAiRepository()
        val sciFi = aiRepo.synthesizeProductionBible("مكتبة تحت جليد أوروبا", "خيال علمي", "16:9") {}
        val noir = aiRepo.synthesizeProductionBible("مكالمات غامضة تحت المطر", "غموض نوار", "2.39:1") {}

        assertNotEquals(sciFi.characters.first().name, noir.characters.first().name)
        assertNotEquals(sciFi.project.colorPaletteSummary, noir.project.colorPaletteSummary)
        assertTrue(ArabicFormatters.extractHexColors(sciFi.project.colorPaletteSummary).size >= 3)
        assertTrue(ArabicFormatters.extractHexColors(noir.project.colorPaletteSummary).size >= 3)

        val expanded = aiRepo.expandScene(sciFi.scenes.first(), sciFi.project.title, "زد التوتر والخطر")
        assertTrue(expanded.actionDescription.length > sciFi.scenes.first().actionDescription.length)
        assertTrue(expanded.lightingAndAudioCue.length > sciFi.scenes.first().lightingAndAudioCue.length)
    }

    @Test
    fun `replacing removing and deleting project cleans up managed visual files`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, StudioDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        val sourceOne = File(context.cacheDir, "src_one.jpg").apply { writeBytes(byteArrayOf(1, 2, 3, 4)) }
        val sourceTwo = File(context.cacheDir, "src_two.jpg").apply { writeBytes(byteArrayOf(5, 6, 7, 8)) }

        try {
            val aiRepo = PlaceholderCinemaAiRepository()
            val projectRepo = ProjectRepository(db.studioDao(), context)
            val draft = aiRepo.synthesizeProductionBible("فكرة اختبار الملفات", "فانتازيا", "16:9") {}
            val projectId = projectRepo.saveProductionBible(
                draft.project,
                draft.characters,
                draft.environments,
                draft.scenes,
                draft.shots
            )
            val loaded = projectRepo.observeProductionBible(projectId).first()!!
            val charId = loaded.characters.first().id
            val envId = loaded.environments.first().id

            // Attach then replace -> first managed file must be deleted
            val firstPath = projectRepo.attachCharacterVisual(charId, projectId, Uri.fromFile(sourceOne))
            assertNotNull(firstPath)
            assertTrue(File(firstPath!!).exists())

            val secondPath = projectRepo.attachCharacterVisual(charId, projectId, Uri.fromFile(sourceTwo))
            assertNotNull(secondPath)
            assertTrue(File(secondPath!!).exists())
            assertFalse(File(firstPath).exists())

            // Remove visual -> file deleted and column cleared
            projectRepo.removeCharacterVisual(charId, projectId)
            assertFalse(File(secondPath).exists())
            val afterRemove = projectRepo.observeProductionBible(projectId).first()!!
            assertNull(afterRemove.characters.first { it.id == charId }.localImagePath)

            // Attach environment visual, then delete project -> file deleted
            val envPath = projectRepo.attachEnvironmentVisual(envId, projectId, Uri.fromFile(sourceOne))
            assertNotNull(envPath)
            assertTrue(File(envPath!!).exists())

            projectRepo.deleteProject(projectId)
            assertFalse(File(envPath).exists())
            assertNull(projectRepo.observeProductionBible(projectId).first())
        } finally {
            sourceOne.delete()
            sourceTwo.delete()
            db.close()
        }
    }

    @Test
    fun `exporter creates shareable files for text markdown and fountain formats and cleans cache`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, StudioDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        try {
            val aiRepo = PlaceholderCinemaAiRepository()
            val projectRepo = ProjectRepository(db.studioDao(), context)
            val draft = aiRepo.synthesizeProductionBible("منارة تستدعي السفن", "فانتازيا", "2.39:1") {}
            val projectId = projectRepo.saveProductionBible(
                draft.project,
                draft.characters,
                draft.environments,
                draft.scenes,
                draft.shots
            )
            val bible = projectRepo.observeProductionBible(projectId).first()!!

            // Note: android.graphics.pdf.PdfDocument requires native Android Skia rendering,
            // which is not backed in Robolectric JVM unit tests; verify the 3 text formats and
            // FileProvider URI generation here, plus PDF format metadata.
            assertEquals("pdf", ExportFormat.PDF.extension)
            assertEquals("application/pdf", ExportFormat.PDF.mimeType)

            listOf(ExportFormat.PLAIN_TEXT, ExportFormat.MARKDOWN, ExportFormat.FOUNTAIN).forEach { format ->
                val exported = ProductionBibleExporter.exportToFile(context, bible, format)
                assertTrue("Expected file to exist for $format", exported.file.exists())
                assertTrue("Expected extension ${format.extension}", exported.file.name.endsWith(".${format.extension}"))
                assertEquals("content", exported.uri.scheme)
                assertTrue(exported.file.readText(Charsets.UTF_8).isNotBlank())
                exported.file.delete()
            }

            // Expired export files older than 24h are cleaned up; fresh ones remain.
            val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val staleFile = File(exportsDir, "stale.txt").apply {
                writeText("old")
                setLastModified(1_000L)
            }
            val freshFile = File(exportsDir, "fresh.txt").apply {
                writeText("new")
                setLastModified(System.currentTimeMillis())
            }
            ProductionBibleExporter.cleanupExpiredExports(context)
            assertFalse(staleFile.exists())
            assertTrue(freshFile.exists())
            freshFile.delete()
        } finally {
            db.close()
        }
    }
}
