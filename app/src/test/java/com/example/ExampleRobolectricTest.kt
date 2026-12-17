package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.ai.PlaceholderCinemaAiRepository
import com.example.data.ai.VisualGenerationOutcome
import com.example.data.local.StudioDatabase
import com.example.data.repository.ProjectRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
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
}
