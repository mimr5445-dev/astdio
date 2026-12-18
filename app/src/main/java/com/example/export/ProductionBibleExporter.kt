package com.example.export

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.local.FullProductionBible
import com.example.data.local.StoryboardShotEntity
import com.example.util.ArabicFormatters
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class ExportFormat(
    val extension: String,
    val mimeType: String,
    val badge: String
) {
    PDF(extension = "pdf", mimeType = "application/pdf", badge = "PDF"),
    MARKDOWN(extension = "md", mimeType = "text/markdown", badge = "MD"),
    FOUNTAIN(extension = "fountain", mimeType = "text/plain", badge = "FOUNTAIN"),
    PLAIN_TEXT(extension = "txt", mimeType = "text/plain", badge = "TXT")
}

data class ExportedFile(
    val file: File,
    val uri: Uri,
    val format: ExportFormat,
    val displayTitle: String
)

object ProductionBibleExporter {

    private const val EXPORTS_DIR = "exports"
    private const val MAX_CACHE_AGE_MS = 24L * 60L * 60L * 1000L

    // A4 page dimensions in PostScript points (72 dpi)
    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_H = 42f
    private const val MARGIN_TOP = 42f
    private const val MARGIN_BOTTOM = 48f
    private const val CONTENT_WIDTH = PAGE_WIDTH - (MARGIN_H * 2f)

    // Print-friendly luxury editorial palette
    private val COLOR_PAGE_BG = 0xFFFCFBF8.toInt()
    private val COLOR_HEADER_BG = 0xFF12121A.toInt()
    private val COLOR_CARD_BG = 0xFFF4F0E8.toInt()
    private val COLOR_CARD_BORDER = 0xFFD9C79E.toInt()
    private val COLOR_GOLD = 0xFFB88628.toInt()
    private val COLOR_GOLD_BRIGHT = 0xFFE6B85C.toInt()
    private val COLOR_INK_DARK = 0xFF16161E.toInt()
    private val COLOR_INK_BODY = 0xFF2D2C36.toInt()
    private val COLOR_INK_MUTED = 0xFF666270.toInt()
    private val COLOR_IVORY = 0xFFF7F3EA.toInt()
    private val COLOR_DIVIDER = 0xFFE3DDD0.toInt()

    private val BLANK_LINE_SPLIT = Regex("\\r?\\n\\s*\\r?\\n")
    private val PARENTHETICAL_REGEX = Regex("^(.*?)\\s*\\(([^)]+)\\)\\s*$")

    private fun sortedShots(shots: List<StoryboardShotEntity>): List<StoryboardShotEntity> =
        shots.sortedWith(
            compareBy<StoryboardShotEntity> { ArabicFormatters.extractShotSortKey(it.shotNumber) }
                .thenBy { it.id }
        )

    fun toPlainText(bible: FullProductionBible): String {
        val sb = StringBuilder()
        val p = bible.project
        val scenes = bible.scenes.sortedBy { it.sceneNumber }
        val shots = sortedShots(bible.shots)
        val totalDuration = shots.sumOf { it.durationSeconds }

        sb.appendLine("════════════════════════════════════")
        sb.appendLine("أثير ستوديو — ملف الإنتاج السينمائي")
        sb.appendLine("════════════════════════════════════")
        sb.appendLine("العنوان: ${p.title}")
        sb.appendLine("النوع: ${p.genre} | نسبة العرض: ${p.aspectRatio}")
        sb.appendLine(
            "الملخص الرقمي: ${ArabicFormatters.formatSceneCount(scenes.size)} | " +
                "${ArabicFormatters.formatCharacterCount(bible.characters.size)} | " +
                "${ArabicFormatters.formatShotCount(shots.size)} | " +
                "المدة التقديرية: ${ArabicFormatters.formatDuration(totalDuration)}"
        )
        if (p.isSamplePreview) {
            sb.appendLine("[ملاحظة: مسودة إنتاج محلية — أُنشئت دون اتصال بالشبكة]")
        }
        sb.appendLine()
        sb.appendLine("■ البذرة الأصلية:")
        sb.appendLine(p.originalPrompt)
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
            sb.appendLine("  الأزياء والأدوات: ${c.wardrobeAndProps}")
            sb.appendLine("  الموجه البصري: ${c.imagePrompt}")
            sb.appendLine()
        }

        sb.appendLine("══════════ البيئات والعوالم ══════════")
        bible.environments.forEach { e ->
            sb.appendLine("• ${e.name} (${e.eraAndWeather})")
            sb.appendLine("  الإضاءة: ${e.lightingMood}")
            sb.appendLine("  التفاصيل: ${e.architecturalDetails}")
            sb.appendLine("  الموجه البصري: ${e.imagePrompt}")
            sb.appendLine()
        }

        sb.appendLine("══════════ السيناريو ══════════")
        scenes.forEach { s ->
            sb.appendLine("${ArabicFormatters.formatSceneCode(s.sceneNumber)} — ${s.heading}")
            sb.appendLine(s.actionDescription)
            sb.appendLine("الحوار:")
            sb.appendLine(s.dialogueBlock)
            sb.appendLine("إرشاد الصوت والإضاءة: ${s.lightingAndAudioCue}")
            sb.appendLine("------------------------------------")
        }

        sb.appendLine("══════════ قائمة اللقطات (Shot List) ══════════")
        shots.forEach { sh ->
            sb.appendLine(
                "[${sh.shotNumber}] (${sh.sceneRef}) | ${sh.framingAndLens} | " +
                    "${sh.cameraMovement} | ${sh.durationSeconds}ث"
            )
            sb.appendLine("  الوصف: ${sh.visualAction}")
            sb.appendLine("  الصوت: ${sh.audioSfx}")
            sb.appendLine("  الموجه البصري: ${sh.imagePrompt}")
            sb.appendLine()
        }
        return sb.toString().trimEnd()
    }

    fun toMarkdown(bible: FullProductionBible): String {
        val sb = StringBuilder()
        val p = bible.project
        val scenes = bible.scenes.sortedBy { it.sceneNumber }
        val shots = sortedShots(bible.shots)
        val totalDuration = shots.sumOf { it.durationSeconds }
        val colors = ArabicFormatters.extractHexColors(p.colorPaletteSummary)

        sb.appendLine("# ${p.title}")
        sb.appendLine()
        sb.appendLine(
            "> **أثير ستوديو — ملف الإنتاج السينمائي**  \n" +
                "> **النوع:** ${p.genre} · **نسبة العرض:** `${p.aspectRatio}` · " +
                "**المدة التقديرية:** ${ArabicFormatters.formatDuration(totalDuration)} · " +
                "${ArabicFormatters.formatSceneCount(scenes.size)} · " +
                "${ArabicFormatters.formatCharacterCount(bible.characters.size)} · " +
                ArabicFormatters.formatShotCount(shots.size)
        )
        if (p.isSamplePreview) {
            sb.appendLine()
            sb.appendLine("_ملاحظة: مسودة إنتاج محلية — أُنشئت دون اتصال بالشبكة._")
        }
        sb.appendLine()

        sb.appendLine("## البذرة الأصلية")
        sb.appendLine("> ${p.originalPrompt.replace("\n", "\n> ")}")
        sb.appendLine()

        sb.appendLine("## الجملة المفتاحية (Logline)")
        sb.appendLine("> ${p.logline.replace("\n", "\n> ")}")
        sb.appendLine()

        sb.appendLine("## المعالجة الدرامية")
        sb.appendLine(p.synopsis)
        sb.appendLine()

        sb.appendLine("## الرؤية البصرية والموسيقى")
        sb.appendLine("- **التوجيه البصري:** ${p.visualDirection}")
        sb.appendLine("- **لوحة الألوان:** ${p.colorPaletteSummary}")
        if (colors.isNotEmpty()) {
            sb.appendLine("- **رموز الألوان:** ${colors.joinToString(" ") { "`${it.hex}`" }}")
        }
        sb.appendLine("- **الموسيقى التصويرية:** ${p.musicDirection}")
        sb.appendLine("- **تصميم الصوت:** ${p.soundDesignNotes}")
        sb.appendLine()

        sb.appendLine("## الشخصيات")
        bible.characters.forEach { c ->
            sb.appendLine("### ${c.name} — ${c.role}")
            sb.appendLine("- **النمط:** ${c.archetype}")
            sb.appendLine("- **الملامح:** ${c.appearance}")
            sb.appendLine("- **الدافع:** ${c.motivation}")
            sb.appendLine("- **الأزياء والأدوات:** ${c.wardrobeAndProps}")
            sb.appendLine()
            sb.appendLine("```text")
            sb.appendLine(c.imagePrompt)
            sb.appendLine("```")
            sb.appendLine()
        }

        sb.appendLine("## البيئات والعوالم")
        bible.environments.forEach { e ->
            sb.appendLine("### ${e.name}")
            sb.appendLine("- **الزمن والطقس:** ${e.eraAndWeather}")
            sb.appendLine("- **الإضاءة:** ${e.lightingMood}")
            sb.appendLine("- **التفاصيل المعمارية:** ${e.architecturalDetails}")
            sb.appendLine()
            sb.appendLine("```text")
            sb.appendLine(e.imagePrompt)
            sb.appendLine("```")
            sb.appendLine()
        }

        sb.appendLine("## السيناريو")
        scenes.forEach { s ->
            sb.appendLine("### ${ArabicFormatters.formatSceneCode(s.sceneNumber)} — ${s.heading}")
            sb.appendLine()
            sb.appendLine(s.actionDescription)
            sb.appendLine()
            sb.appendLine("**الحوار:**")
            sb.appendLine()
            s.dialogueBlock.lines().forEach { line ->
                sb.appendLine(if (line.isBlank()) ">" else "> $line")
            }
            sb.appendLine()
            sb.appendLine("*إرشاد الصوت والإضاءة:* ${s.lightingAndAudioCue}")
            sb.appendLine()
            sb.appendLine("---")
            sb.appendLine()
        }

        sb.appendLine("## قائمة اللقطات (Shot List)")
        sb.appendLine()
        sb.appendLine("| اللقطة | المشهد | الكادر والعدسة | حركة الكاميرا | الوصف | الصوت | المدة |")
        sb.appendLine("| --- | --- | --- | --- | --- | --- | --- |")
        shots.forEach { sh ->
            sb.appendLine(
                "| `${escapeMdCell(sh.shotNumber)}` " +
                    "| ${escapeMdCell(sh.sceneRef)} " +
                    "| ${escapeMdCell(sh.framingAndLens)} " +
                    "| ${escapeMdCell(sh.cameraMovement)} " +
                    "| ${escapeMdCell(sh.visualAction)} " +
                    "| ${escapeMdCell(sh.audioSfx)} " +
                    "| ${sh.durationSeconds}ث |"
            )
        }
        sb.appendLine()
        return sb.toString().trimEnd()
    }

    /**
     * Generates a standards-compliant Fountain screenplay.
     * Uses forced scene headings (`.`) and forced character cues (`@`)
     * so Arabic headings and names parse cleanly in all Fountain editors.
     */
    fun toFountain(bible: FullProductionBible): String {
        val sb = StringBuilder()
        val p = bible.project
        val scenes = bible.scenes.sortedBy { it.sceneNumber }
        val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(p.updatedAt))

        sb.appendLine("Title: _**${p.title}**_")
        sb.appendLine("Credit: أُعدّ بواسطة")
        sb.appendLine("Author: أثير ستوديو")
        sb.appendLine("Source: ${p.originalPrompt.replace(Regex("\\s+"), " ").trim()}")
        sb.appendLine("Draft date: $dateStr")
        sb.appendLine("Notes:")
        sb.appendLine("   النوع: ${p.genre}")
        sb.appendLine("   نسبة العرض: ${p.aspectRatio}")
        if (p.isSamplePreview) {
            sb.appendLine("   الحالة: مسودة إنتاج محلية")
        }
        sb.appendLine()
        sb.appendLine("[[الجملة المفتاحية: ${p.logline.replace("[[", "(").replace("]]", ")")}]]")
        sb.appendLine()
        sb.appendLine("===")
        sb.appendLine()

        scenes.forEach { scene ->
            val heading = scene.heading.trim()
            val formattedHeading = if (heading.startsWith(".")) heading else ".$heading"
            sb.appendLine("$formattedHeading #${scene.sceneNumber}#")
            sb.appendLine()
            sb.appendLine(scene.actionDescription.trim())
            sb.appendLine()

            val dialogueBlocks = scene.dialogueBlock
                .trim()
                .split(BLANK_LINE_SPLIT)
                .map { it.trim() }
                .filter { it.isNotEmpty() }

            dialogueBlocks.forEach { block ->
                val lines = block.lines().map { it.trim() }.filter { it.isNotEmpty() }
                if (lines.isEmpty()) return@forEach
                val first = lines.first()
                val colonIndex = first.indexOfAny(charArrayOf(':', '：'))
                if (colonIndex in 1..48) {
                    val rawSpeaker = first.substring(0, colonIndex).trim()
                    val inlineText = first.substring(colonIndex + 1).trim()
                    val parenMatch = PARENTHETICAL_REGEX.matchEntire(rawSpeaker)
                    val speakerName = (parenMatch?.groupValues?.get(1) ?: rawSpeaker).trim()
                    val parenthetical = parenMatch?.groupValues?.get(2)?.trim()

                    if (speakerName.isNotEmpty()) {
                        val cue = if (speakerName.startsWith("@")) speakerName else "@$speakerName"
                        sb.appendLine(cue)
                        if (!parenthetical.isNullOrEmpty()) {
                            sb.appendLine("($parenthetical)")
                        }
                        if (inlineText.isNotEmpty()) {
                            sb.appendLine(inlineText)
                        }
                        lines.drop(1).forEach { sb.appendLine(it) }
                    } else {
                        lines.forEach { sb.appendLine(it) }
                    }
                } else {
                    lines.forEach { sb.appendLine(it) }
                }
                sb.appendLine()
            }

            if (scene.lightingAndAudioCue.isNotBlank()) {
                val safeCue = scene.lightingAndAudioCue.replace("[[", "(").replace("]]", ")")
                sb.appendLine("[[إرشاد الصوت والإضاءة: $safeCue]]")
                sb.appendLine()
            }
        }

        sb.appendLine("> النهاية <")
        return sb.toString().trimEnd()
    }

    fun cleanupExpiredExports(context: Context, nowMillis: Long = System.currentTimeMillis()) {
        val dir = File(context.cacheDir, EXPORTS_DIR)
        if (!dir.exists() || !dir.isDirectory) return
        dir.listFiles()?.forEach { file ->
            if (file.isFile && (nowMillis - file.lastModified()) > MAX_CACHE_AGE_MS) {
                runCatching { file.delete() }
            }
        }
    }

    fun exportToFile(
        context: Context,
        bible: FullProductionBible,
        format: ExportFormat
    ): ExportedFile {
        cleanupExpiredExports(context)
        val exportsDir = File(context.cacheDir, EXPORTS_DIR).apply { mkdirs() }
        val safeName = ArabicFormatters.sanitizeFileName(bible.project.title)
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val outFile = File(exportsDir, "${safeName}_${stamp}.${format.extension}")

        try {
            when (format) {
                ExportFormat.PLAIN_TEXT -> outFile.writeText(toPlainText(bible), Charsets.UTF_8)
                ExportFormat.MARKDOWN -> outFile.writeText(toMarkdown(bible), Charsets.UTF_8)
                ExportFormat.FOUNTAIN -> outFile.writeText(toFountain(bible), Charsets.UTF_8)
                ExportFormat.PDF -> writePdf(context, bible, outFile)
            }
        } catch (t: Throwable) {
            runCatching { if (outFile.exists()) outFile.delete() }
            throw t
        }

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            outFile
        )
        return ExportedFile(
            file = outFile,
            uri = uri,
            format = format,
            displayTitle = bible.project.title
        )
    }

    private fun writePdf(context: Context, bible: FullProductionBible, outFile: File) {
        val cairo = runCatching { ResourcesCompat.getFont(context, R.font.cairo) }.getOrNull()
            ?: Typeface.DEFAULT
        val amiri = runCatching { ResourcesCompat.getFont(context, R.font.amiri) }.getOrNull()
            ?: cairo
        val mono = runCatching { ResourcesCompat.getFont(context, R.font.jetbrains_mono) }.getOrNull()
            ?: Typeface.MONOSPACE

        val cairoBold = Typeface.create(cairo, Typeface.BOLD)
        val amiriBold = Typeface.create(amiri, Typeface.BOLD)

        val p = bible.project
        val scenes = bible.scenes.sortedBy { it.sceneNumber }
        val shots = sortedShots(bible.shots)
        val totalDuration = shots.sumOf { it.durationSeconds }
        val colors = ArabicFormatters.extractHexColors(p.colorPaletteSummary)

        val document = PdfDocument()
        var pageWriter: PdfPageWriter? = null
        try {
            val writer = PdfPageWriter(
                document = document,
                projectTitle = p.title,
                footerPaint = makeTextPaint(cairo, 8.5f, COLOR_INK_MUTED)
            )
            pageWriter = writer

            val heroBadgePaint = makeTextPaint(cairoBold, 9f, COLOR_GOLD_BRIGHT)
            val heroTitlePaint = makeTextPaint(amiriBold, 22f, COLOR_IVORY)
            val heroMetaPaint = makeTextPaint(cairo, 10f, COLOR_IVORY)
            val sectionPaint = makeTextPaint(cairoBold, 14f, COLOR_INK_DARK)
            val subTitlePaint = makeTextPaint(cairoBold, 11.5f, COLOR_INK_DARK)
            val accentLabelPaint = makeTextPaint(cairoBold, 9.5f, COLOR_GOLD)
            val bodyPaint = makeTextPaint(cairo, 10f, COLOR_INK_BODY)
            val mutedPaint = makeTextPaint(cairo, 9f, COLOR_INK_MUTED)
            val quotePaint = makeTextPaint(amiriBold, 12.5f, COLOR_INK_DARK)
            val monoPaint = makeTextPaint(mono, 8f, COLOR_INK_MUTED)
            val codePaint = makeTextPaint(mono, 8.5f, COLOR_GOLD)

            // Cover header banner
            val badgeLayout = writer.layout("أثير ستوديو — ملف الإنتاج السينمائي", heroBadgePaint, CONTENT_WIDTH - 36f)
            val titleLayout = writer.layout(p.title, heroTitlePaint, CONTENT_WIDTH - 36f)
            val metaText = buildString {
                append("${p.genre}  •  ${p.aspectRatio}  •  ")
                append("${ArabicFormatters.formatSceneCount(scenes.size)}  •  ")
                append("${ArabicFormatters.formatCharacterCount(bible.characters.size)}  •  ")
                append("${ArabicFormatters.formatShotCount(shots.size)}  •  ")
                append("المدة: ${ArabicFormatters.formatDuration(totalDuration)}")
            }
            val metaLayout = writer.layout(metaText, heroMetaPaint, CONTENT_WIDTH - 36f)
            val bannerHeight = 20f + badgeLayout.height + 6f + titleLayout.height + 10f + metaLayout.height + 18f

            writer.drawFilledRect(
                RectF(MARGIN_H, writer.y, PAGE_WIDTH - MARGIN_H, writer.y + bannerHeight),
                COLOR_HEADER_BG,
                radius = 12f
            )
            // Gold accent stripe on the right (RTL start)
            writer.drawFilledRect(
                RectF(PAGE_WIDTH - MARGIN_H - 6f, writer.y, PAGE_WIDTH - MARGIN_H, writer.y + bannerHeight),
                COLOR_GOLD_BRIGHT,
                radius = 3f
            )
            var innerY = writer.y + 18f
            writer.drawLayout(badgeLayout, MARGIN_H + 16f, innerY)
            innerY += badgeLayout.height + 6f
            writer.drawLayout(titleLayout, MARGIN_H + 16f, innerY)
            innerY += titleLayout.height + 10f
            writer.drawLayout(metaLayout, MARGIN_H + 16f, innerY)
            writer.y += bannerHeight + 16f

            if (p.isSamplePreview) {
                writer.drawParagraph("ملاحظة: مسودة إنتاج محلية أُنشئت دون اتصال بالشبكة.", mutedPaint, spaceAfter = 10f)
            }

            // Logline callout
            writer.drawSectionHeader("الرؤية والملخص", sectionPaint)
            writer.drawCard(
                label = "الجملة المفتاحية (Logline)",
                labelPaint = accentLabelPaint,
                body = p.logline,
                bodyPaint = quotePaint
            )
            writer.drawParagraph("البذرة الأصلية: ${p.originalPrompt}", mutedPaint, spaceAfter = 10f)
            writer.drawParagraph("المعالجة الدرامية", subTitlePaint, spaceAfter = 4f)
            writer.drawParagraph(p.synopsis, bodyPaint, spaceAfter = 12f)

            // Visual direction & palette
            writer.drawSectionHeader("الرؤية البصرية والموسيقى", sectionPaint)
            writer.drawParagraph(p.visualDirection, bodyPaint, spaceAfter = 6f)
            writer.drawParagraph("لوحة الألوان: ${p.colorPaletteSummary}", mutedPaint, spaceAfter = 8f)

            if (colors.isNotEmpty()) {
                val swatchRowHeight = 40f
                writer.ensureSpace(swatchRowHeight + 8f)
                val swatchW = 72f
                val swatchH = 22f
                val gap = 10f
                var cursorRight = PAGE_WIDTH - MARGIN_H
                colors.take(6).forEach { swatch ->
                    val left = cursorRight - swatchW
                    writer.drawFilledRect(
                        RectF(left, writer.y, cursorRight, writer.y + swatchH),
                        swatch.argb.toInt(),
                        radius = 5f
                    )
                    writer.drawStrokedRect(
                        RectF(left, writer.y, cursorRight, writer.y + swatchH),
                        COLOR_DIVIDER,
                        radius = 5f
                    )
                    val hexLayout = writer.layoutLtr(swatch.hex, monoPaint, swatchW)
                    writer.drawLayout(hexLayout, left + (swatchW - hexLayout.getLineWidth(0)) / 2f, writer.y + swatchH + 4f)
                    cursorRight = left - gap
                }
                writer.y += swatchRowHeight + 8f
            }

            writer.drawParagraph("الموسيقى التصويرية: ${p.musicDirection}", bodyPaint, spaceAfter = 4f)
            writer.drawParagraph("تصميم الصوت: ${p.soundDesignNotes}", mutedPaint, spaceAfter = 14f)

            // Characters
            if (bible.characters.isNotEmpty()) {
                writer.drawSectionHeader("الشخصيات الرئيسية", sectionPaint)
                bible.characters.forEach { c ->
                    writer.drawParagraph("${c.name}  —  ${c.role} (${c.archetype})", subTitlePaint, spaceAfter = 3f)
                    writer.drawParagraph(c.appearance, bodyPaint, spaceAfter = 2f)
                    writer.drawParagraph("الدافع: ${c.motivation}", mutedPaint, spaceAfter = 2f)
                    writer.drawParagraph("الأزياء والأدوات: ${c.wardrobeAndProps}", mutedPaint, spaceAfter = 4f)
                    writer.drawOptionalImage(c.localImagePath, maxHeight = 130f)
                    writer.drawDivider()
                }
            }

            // Environments
            if (bible.environments.isNotEmpty()) {
                writer.drawSectionHeader("البيئات والعوالم", sectionPaint)
                bible.environments.forEach { env ->
                    writer.drawParagraph(env.name, subTitlePaint, spaceAfter = 2f)
                    writer.drawParagraph(env.eraAndWeather, accentLabelPaint, spaceAfter = 3f)
                    writer.drawParagraph(env.architecturalDetails, bodyPaint, spaceAfter = 2f)
                    writer.drawParagraph("الإضاءة: ${env.lightingMood}", mutedPaint, spaceAfter = 4f)
                    writer.drawOptionalImage(env.localImagePath, maxHeight = 130f)
                    writer.drawDivider()
                }
            }

            // Script Scenes
            if (scenes.isNotEmpty()) {
                writer.drawSectionHeader("السيناريو", sectionPaint)
                scenes.forEach { scene ->
                    writer.ensureSpace(72f)
                    writer.drawParagraph(
                        "${ArabicFormatters.formatSceneCode(scene.sceneNumber)}  •  ${scene.heading}",
                        subTitlePaint,
                        spaceAfter = 4f
                    )
                    writer.drawParagraph(scene.actionDescription, bodyPaint, spaceAfter = 6f)
                    writer.drawCard(
                        label = "الحوار",
                        labelPaint = accentLabelPaint,
                        body = scene.dialogueBlock,
                        bodyPaint = bodyPaint
                    )
                    writer.drawParagraph("إرشاد الصوت والإضاءة: ${scene.lightingAndAudioCue}", mutedPaint, spaceAfter = 8f)
                    writer.drawDivider()
                }
            }

            // Shot List
            if (shots.isNotEmpty()) {
                writer.drawSectionHeader("قائمة اللقطات (Shot List)", sectionPaint)
                shots.forEach { shot ->
                    writer.ensureSpace(64f)
                    writer.drawParagraph(
                        "${shot.shotNumber}  •  ${shot.sceneRef}  •  ${shot.durationSeconds}ث",
                        codePaint,
                        spaceAfter = 2f
                    )
                    writer.drawParagraph("${shot.framingAndLens}  —  ${shot.cameraMovement}", subTitlePaint, spaceAfter = 3f)
                    writer.drawParagraph(shot.visualAction, bodyPaint, spaceAfter = 2f)
                    writer.drawParagraph("الصوت: ${shot.audioSfx}", mutedPaint, spaceAfter = 4f)
                    writer.drawOptionalImage(shot.localImagePath, maxHeight = 115f)
                    writer.drawDivider()
                }
            }

            writer.finish()

            outFile.outputStream().use { stream ->
                document.writeTo(stream)
            }
        } finally {
            runCatching { pageWriter?.finish() }
            runCatching { document.close() }
        }
    }

    private fun makeTextPaint(typeface: Typeface, sizePt: Float, color: Int): TextPaint {
        return TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            this.textSize = sizePt
            this.color = color
        }
    }

    private fun escapeMdCell(value: String): String {
        return value
            .replace("\r\n", " ")
            .replace("\n", " ")
            .replace("|", "\\|")
            .trim()
    }

    private fun decodeScaledBitmap(path: String, maxWidth: Int, maxHeight: Int): Bitmap? {
        val file = File(path)
        if (!file.exists() || !file.isFile) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sampleSize = 1
        while ((bounds.outWidth / sampleSize) > maxWidth * 2 ||
            (bounds.outHeight / sampleSize) > maxHeight * 2
        ) {
            sampleSize *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        return runCatching { BitmapFactory.decodeFile(path, opts) }.getOrNull()
    }

    private class PdfPageWriter(
        private val document: PdfDocument,
        private val projectTitle: String,
        private val footerPaint: TextPaint
    ) {
        private var pageNumber = 0
        private var currentPage: PdfDocument.Page? = null
        private lateinit var canvas: Canvas
        var y: Float = MARGIN_TOP

        private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
        }

        private val bottomLimit: Float = PAGE_HEIGHT - MARGIN_BOTTOM

        init {
            startNewPage()
        }

        private fun startNewPage() {
            currentPage?.let {
                drawFooter()
                document.finishPage(it)
            }
            pageNumber++
            val info = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
            val page = document.startPage(info)
            currentPage = page
            canvas = page.canvas
            fillPaint.color = COLOR_PAGE_BG
            canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), PAGE_HEIGHT.toFloat(), fillPaint)
            y = MARGIN_TOP
        }

        private fun drawFooter() {
            val footerY = PAGE_HEIGHT - 28f
            strokePaint.color = COLOR_DIVIDER
            canvas.drawLine(MARGIN_H, footerY - 6f, PAGE_WIDTH - MARGIN_H, footerY - 6f, strokePaint)
            val footerText = "صفحة $pageNumber  •  ${projectTitle.take(40)}  •  أثير ستوديو"
            val footerLayout = layout(footerText, footerPaint, CONTENT_WIDTH)
            drawLayout(footerLayout, MARGIN_H, footerY)
        }

        fun ensureSpace(neededHeight: Float) {
            if (y + neededHeight > bottomLimit && y > MARGIN_TOP + 1f) {
                startNewPage()
            }
        }

        fun layout(text: String, paint: TextPaint, width: Float): StaticLayout {
            return StaticLayout.Builder.obtain(text, 0, text.length, paint, width.toInt().coerceAtLeast(1))
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setTextDirection(TextDirectionHeuristics.RTL)
                .setLineSpacing(2.5f, 1.15f)
                .setIncludePad(false)
                .build()
        }

        fun layoutLtr(text: String, paint: TextPaint, width: Float): StaticLayout {
            return StaticLayout.Builder.obtain(text, 0, text.length, paint, width.toInt().coerceAtLeast(1))
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setTextDirection(TextDirectionHeuristics.LTR)
                .setIncludePad(false)
                .build()
        }

        fun drawLayout(staticLayout: StaticLayout, left: Float, top: Float) {
            canvas.save()
            canvas.translate(left, top)
            staticLayout.draw(canvas)
            canvas.restore()
        }

        fun drawFilledRect(rect: RectF, color: Int, radius: Float = 0f) {
            fillPaint.color = color
            if (radius > 0f) {
                canvas.drawRoundRect(rect, radius, radius, fillPaint)
            } else {
                canvas.drawRect(rect, fillPaint)
            }
        }

        fun drawStrokedRect(rect: RectF, color: Int, radius: Float = 0f) {
            strokePaint.color = color
            if (radius > 0f) {
                canvas.drawRoundRect(rect, radius, radius, strokePaint)
            } else {
                canvas.drawRect(rect, strokePaint)
            }
        }

        fun drawSectionHeader(title: String, paint: TextPaint) {
            val titleLayout = layout(title, paint, CONTENT_WIDTH - 14f)
            ensureSpace(titleLayout.height + 36f)
            y += 4f
            drawFilledRect(
                RectF(PAGE_WIDTH - MARGIN_H - 4f, y + 2f, PAGE_WIDTH - MARGIN_H, y + titleLayout.height),
                COLOR_GOLD,
                radius = 2f
            )
            drawLayout(titleLayout, MARGIN_H, y)
            y += titleLayout.height + 5f
            strokePaint.color = COLOR_CARD_BORDER
            canvas.drawLine(MARGIN_H, y, PAGE_WIDTH - MARGIN_H, y, strokePaint)
            y += 10f
        }

        fun drawParagraph(text: String, paint: TextPaint, spaceAfter: Float = 6f) {
            if (text.isBlank()) return
            val full = layout(text, paint, CONTENT_WIDTH)
            val maxPageContent = bottomLimit - MARGIN_TOP
            if (full.height <= maxPageContent) {
                ensureSpace(full.height.toFloat())
                drawLayout(full, MARGIN_H, y)
                y += full.height + spaceAfter
                return
            }

            // Paginate very long blocks line-by-line so nothing overflows the page edge.
            for (lineIndex in 0 until full.lineCount) {
                val lineHeight = (full.getLineBottom(lineIndex) - full.getLineTop(lineIndex)).toFloat()
                ensureSpace(lineHeight)
                val lineStart = full.getLineStart(lineIndex)
                val lineEnd = full.getLineEnd(lineIndex)
                val lineText = text.substring(lineStart, lineEnd).trimEnd('\n', '\r')
                if (lineText.isNotEmpty()) {
                    val single = layout(lineText, paint, CONTENT_WIDTH)
                    drawLayout(single, MARGIN_H, y)
                }
                y += lineHeight
            }
            y += spaceAfter
        }

        fun drawCard(label: String, labelPaint: TextPaint, body: String, bodyPaint: TextPaint) {
            val pad = 12f
            val innerWidth = CONTENT_WIDTH - (pad * 2f) - 4f
            val labelLayout = layout(label, labelPaint, innerWidth)
            val bodyLayout = layout(body, bodyPaint, innerWidth)
            val cardHeight = pad + labelLayout.height + 4f + bodyLayout.height + pad

            if (cardHeight > (bottomLimit - MARGIN_TOP) * 0.85f) {
                drawParagraph(label, labelPaint, spaceAfter = 3f)
                drawParagraph(body, bodyPaint, spaceAfter = 8f)
                return
            }

            ensureSpace(cardHeight + 6f)
            val rect = RectF(MARGIN_H, y, PAGE_WIDTH - MARGIN_H, y + cardHeight)
            drawFilledRect(rect, COLOR_CARD_BG, radius = 8f)
            drawStrokedRect(rect, COLOR_CARD_BORDER, radius = 8f)
            drawFilledRect(
                RectF(PAGE_WIDTH - MARGIN_H - 3.5f, y, PAGE_WIDTH - MARGIN_H, y + cardHeight),
                COLOR_GOLD,
                radius = 2f
            )
            drawLayout(labelLayout, MARGIN_H + pad, y + pad)
            drawLayout(bodyLayout, MARGIN_H + pad, y + pad + labelLayout.height + 4f)
            y += cardHeight + 8f
        }

        fun drawOptionalImage(localPath: String?, maxHeight: Float) {
            if (localPath.isNullOrBlank()) return
            val bitmap = decodeScaledBitmap(localPath, 420, (maxHeight * 1.5f).toInt()) ?: return
            try {
                val targetWidth = 220f.coerceAtMost(CONTENT_WIDTH)
                val targetHeight = maxHeight
                ensureSpace(targetHeight + 10f)
                val left = PAGE_WIDTH - MARGIN_H - targetWidth
                val dst = RectF(left, y + 2f, left + targetWidth, y + 2f + targetHeight)

                // Center-crop source rect
                val srcAspect = bitmap.width.toFloat() / bitmap.height.toFloat()
                val dstAspect = targetWidth / targetHeight
                val src = if (srcAspect > dstAspect) {
                    val cropW = (bitmap.height * dstAspect).toInt()
                    val xOff = (bitmap.width - cropW) / 2
                    Rect(xOff, 0, xOff + cropW, bitmap.height)
                } else {
                    val cropH = (bitmap.width / dstAspect).toInt()
                    val yOff = (bitmap.height - cropH) / 2
                    Rect(0, yOff, bitmap.width, yOff + cropH)
                }
                canvas.drawBitmap(bitmap, src, dst, null)
                drawStrokedRect(dst, COLOR_CARD_BORDER)
                y += targetHeight + 10f
            } finally {
                bitmap.recycle()
            }
        }

        fun drawDivider() {
            y += 4f
            if (y < bottomLimit - 8f) {
                strokePaint.color = COLOR_DIVIDER
                canvas.drawLine(MARGIN_H, y, PAGE_WIDTH - MARGIN_H, y, strokePaint)
                y += 10f
            }
        }

        fun finish() {
            currentPage?.let {
                drawFooter()
                document.finishPage(it)
            }
            currentPage = null
        }
    }
}
