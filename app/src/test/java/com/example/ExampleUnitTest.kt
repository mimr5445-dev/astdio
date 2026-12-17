package com.example

import com.example.data.local.CharacterProfileEntity
import com.example.data.local.FilmProjectEntity
import com.example.data.local.FullProductionBible
import com.example.data.local.ScriptSceneEntity
import com.example.data.local.StoryboardShotEntity
import com.example.data.local.WorldEnvironmentEntity
import com.example.export.ProductionBibleExporter
import com.example.util.ArabicFormatters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun arabicCountsFollowSingularDualPluralAndAccusative() {
        assertEquals("0 مشاهد", ArabicFormatters.formatSceneCount(0))
        assertEquals("مشهد واحد", ArabicFormatters.formatSceneCount(1))
        assertEquals("مشهدان", ArabicFormatters.formatSceneCount(2))
        assertEquals("3 مشاهد", ArabicFormatters.formatSceneCount(3))
        assertEquals("10 مشاهد", ArabicFormatters.formatSceneCount(10))
        assertEquals("11 مشهداً", ArabicFormatters.formatSceneCount(11))

        assertEquals("لقطة واحدة", ArabicFormatters.formatShotCount(1))
        assertEquals("لقطتان", ArabicFormatters.formatShotCount(2))
        assertEquals("5 لقطات", ArabicFormatters.formatShotCount(5))
        assertEquals("15 لقطة", ArabicFormatters.formatShotCount(15))

        assertEquals("شخصية واحدة", ArabicFormatters.formatCharacterCount(1))
        assertEquals("شخصيتان", ArabicFormatters.formatCharacterCount(2))
        assertEquals("مشروع واحد", ArabicFormatters.formatProjectCount(1))
        assertEquals("مشروعان", ArabicFormatters.formatProjectCount(2))
        assertEquals("حرفان", ArabicFormatters.formatCharCount(2))
    }

    @Test
    fun formatDurationHandlesSecondsMinutesAndHours() {
        assertEquals("0 ث", ArabicFormatters.formatDuration(-5))
        assertEquals("30 ث", ArabicFormatters.formatDuration(30))
        assertEquals("1 د", ArabicFormatters.formatDuration(60))
        assertEquals("1 د 35 ث", ArabicFormatters.formatDuration(95))
        assertEquals("1 س", ArabicFormatters.formatDuration(3600))
        assertEquals("1 س 12 د", ArabicFormatters.formatDuration(4320))
    }

    @Test
    fun formatSceneCodePadsSingleDigitsOnly() {
        assertEquals("SCENE 01", ArabicFormatters.formatSceneCode(1))
        assertEquals("SCENE 09", ArabicFormatters.formatSceneCode(9))
        assertEquals("SCENE 10", ArabicFormatters.formatSceneCode(10))
        assertEquals("SCENE 125", ArabicFormatters.formatSceneCode(125))
    }

    @Test
    fun extractHexColorsDeduplicatesAndParsesArgb() {
        val colors = ArabicFormatters.extractHexColors(
            "كحلي (#0b132b)، ذهب (#E6B85C)، مكرر (#0B132B)، غير صالح (#XYZ123) (#123)"
        )
        assertEquals(2, colors.size)
        assertEquals("#0B132B", colors[0].hex)
        assertEquals(0xFF0B132BL, colors[0].argb)
        assertEquals("#E6B85C", colors[1].hex)
        assertEquals(0xFFE6B85CL, colors[1].argb)
    }

    @Test
    fun extractShotSortKeyOrdersNumerically() {
        val shots = listOf("SH-10", "SH-02", "SH-01", "SH-09", "CUSTOM")
        val sorted = shots.sortedBy { ArabicFormatters.extractShotSortKey(it) }
        assertEquals(listOf("SH-01", "SH-02", "SH-09", "SH-10", "CUSTOM"), sorted)
    }

    @Test
    fun sanitizeFileNameStripsUnsafeCharsAndPreviewBadges() {
        assertEquals(
            "صدى_المدار_مكتبة_أوروبا",
            ArabicFormatters.sanitizeFileName("صدى المدار: مكتبة / أوروبا [معاينة محلية]")
        )
        assertEquals("aether_project", ArabicFormatters.sanitizeFileName("/// [نموذج تجريبي] ***"))
        assertTrue(ArabicFormatters.sanitizeFileName("أ".repeat(120)).length <= 48)
    }

    @Test
    fun splitForTtsSplitsLongTextAtSentenceBoundaries() {
        assertTrue(ArabicFormatters.splitForTts("   ", 100).isEmpty())
        assertEquals(listOf("جملة قصيرة"), ArabicFormatters.splitForTts("جملة قصيرة", 100))

        val text = "المشهد الأول يبدأ في صمت تام. ثم تدخل البطلة إلى القاعة الواسعة؟ أخيراً تضيء المصابيح!"
        val chunks = ArabicFormatters.splitForTts(text, 36)
        assertTrue(chunks.size >= 3)
        assertTrue(chunks.all { it.length <= 36 })
        assertTrue(chunks.first().endsWith("."))

        val continuous = "أ".repeat(50)
        val hardChunks = ArabicFormatters.splitForTts(continuous, 20)
        assertEquals(listOf("أ".repeat(20), "أ".repeat(20), "أ".repeat(10)), hardChunks)
    }

    @Test
    fun exportersProduceValidPlainTextMarkdownAndFountainWithSortedShots() {
        val bible = sampleBible()

        val plain = ProductionBibleExporter.toPlainText(bible)
        assertTrue(plain.contains("أثير ستوديو"))
        assertTrue(plain.contains("SCENE 01"))
        assertTrue(plain.contains("SCENE 10"))
        assertTrue(plain.indexOf("[SH-02]") < plain.indexOf("[SH-10]"))

        val md = ProductionBibleExporter.toMarkdown(bible)
        assertTrue(md.startsWith("# فيلم تجريبي"))
        assertTrue(md.contains("`#0B132B`"))
        assertTrue(md.contains("| اللقطة | المشهد |"))
        assertTrue(md.contains("\\|")) // escaped pipe inside cell
        assertTrue(md.indexOf("`SH-02`") < md.indexOf("`SH-10`"))

        val fountain = ProductionBibleExporter.toFountain(bible)
        assertTrue(fountain.contains("Title: _**فيلم تجريبي**_"))
        assertTrue(fountain.contains(".داخلي / المرصد — ليل #1#"))
        assertTrue(fountain.contains("@طارق"))
        assertTrue(fountain.contains("(بهمس)"))
        assertTrue(fountain.contains("هل تسمعني؟"))
        assertTrue(fountain.contains("[[إرشاد الصوت والإضاءة: إضاءة باردة]]"))
        assertTrue(fountain.endsWith("> النهاية <"))
        assertFalse(fountain.contains("SCENE 010"))
    }

    private fun sampleBible(): FullProductionBible {
        val project = FilmProjectEntity(
            id = 1L,
            title = "فيلم تجريبي",
            originalPrompt = "فكرة عن مرصد قديم",
            genre = "خيال علمي",
            aspectRatio = "2.39:1",
            logline = "جملة مفتاحية مشوقة",
            synopsis = "معالجة كاملة للقصة",
            visualDirection = "توجيه بصري",
            colorPaletteSummary = "كحلي (#0B132B)، ذهب (#E6B85C)",
            musicDirection = "أوركسترا",
            soundDesignNotes = "صمت وصدى",
            isSamplePreview = true,
            updatedAt = 1_700_000_000_000L
        )
        return FullProductionBible(
            project = project,
            characters = listOf(
                CharacterProfileEntity(1, 1, "طارق", "البطل", "باحث", "ملامح", "دافع", "معطف", "prompt")
            ),
            environments = listOf(
                WorldEnvironmentEntity(1, 1, "المرصد", "ليل", "باردة", "أعمدة", "env prompt")
            ),
            scenes = listOf(
                ScriptSceneEntity(2, 1, 10, "خارجي / السطح — فجر", "النهاية.", "ليلى:\nانتهينا.", "موسيقى"),
                ScriptSceneEntity(1, 1, 1, "داخلي / المرصد — ليل", "يدخل طارق.", "طارق (بهمس):\nهل تسمعني؟", "إضاءة باردة")
            ),
            shots = listOf(
                StoryboardShotEntity(2, 1, "SH-10", "مشهد 10", "واسعة | 24mm", "ثابتة", "ختام", "ريح", 10, "p2"),
                StoryboardShotEntity(1, 1, "SH-02", "مشهد 1", "قريبة 85mm", "تتبع", "افتتاح", "صمت", 5, "p1")
            )
        )
    }
}
