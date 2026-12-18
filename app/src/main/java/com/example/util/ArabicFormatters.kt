package com.example.util

import java.util.Locale

private val HEX_COLOR_REGEX = Regex("#([0-9A-Fa-f]{6})\\b")
private val FIRST_NUMBER_REGEX = Regex("\\d+")
private val UNSAFE_FILE_CHARS_REGEX = Regex("[\\\\/:*?\"<>|\\r\\n]+")
private val WHITESPACE_REGEX = Regex("\\s+")
private val MULTIPLE_UNDERSCORES_REGEX = Regex("_+")

private val TTS_SENTENCE_BREAKS = setOf('.', '،', '؛', '؟', '!', '…', '\n')

object ArabicFormatters {

    fun formatCount(
        count: Int,
        zero: String,
        singular: String,
        dual: String,
        plural: String,
        accusative: String
    ): String {
        val safe = count.coerceAtLeast(0)
        val mod100 = safe % 100
        return when {
            safe == 0 -> zero
            safe == 1 -> singular
            safe == 2 -> dual
            mod100 in 3..10 -> "$safe $plural"
            else -> "$safe $accusative"
        }
    }

    fun formatSceneCount(count: Int): String = formatCount(
        count = count,
        zero = "0 مشاهد",
        singular = "مشهد واحد",
        dual = "مشهدان",
        plural = "مشاهد",
        accusative = "مشهداً"
    )

    fun formatShotCount(count: Int): String = formatCount(
        count = count,
        zero = "0 لقطات",
        singular = "لقطة واحدة",
        dual = "لقطتان",
        plural = "لقطات",
        accusative = "لقطة"
    )

    fun formatCharacterCount(count: Int): String = formatCount(
        count = count,
        zero = "0 شخصيات",
        singular = "شخصية واحدة",
        dual = "شخصيتان",
        plural = "شخصيات",
        accusative = "شخصية"
    )

    fun formatProjectCount(count: Int): String = formatCount(
        count = count,
        zero = "0 مشاريع",
        singular = "مشروع واحد",
        dual = "مشروعان",
        plural = "مشاريع",
        accusative = "مشروعاً"
    )

    fun formatCharCount(count: Int): String = formatCount(
        count = count,
        zero = "0 حرف",
        singular = "حرف واحد",
        dual = "حرفان",
        plural = "أحرف",
        accusative = "حرفاً"
    )

    fun formatDuration(totalSeconds: Int): String {
        val safe = totalSeconds.coerceAtLeast(0)
        val hours = safe / 3600
        val minutes = (safe % 3600) / 60
        val seconds = safe % 60
        return when {
            hours > 0 && minutes > 0 -> "$hours س $minutes د"
            hours > 0 -> "$hours س"
            minutes > 0 && seconds > 0 -> "$minutes د $seconds ث"
            minutes > 0 -> "$minutes د"
            else -> "$seconds ث"
        }
    }

    fun formatSceneCode(sceneNumber: Int): String =
        String.format(Locale.US, "SCENE %02d", sceneNumber.coerceAtLeast(1))

    data class ExtractedColor(
        val hex: String,
        val argb: Long
    )

    fun extractHexColors(text: String): List<ExtractedColor> {
        val seen = LinkedHashSet<String>()
        val results = mutableListOf<ExtractedColor>()
        for (match in HEX_COLOR_REGEX.findAll(text)) {
            val digits = match.groupValues[1].uppercase(Locale.US)
            val normalized = "#$digits"
            if (seen.add(normalized)) {
                val rgb = digits.toLongOrNull(16) ?: continue
                results.add(ExtractedColor(hex = normalized, argb = 0xFF000000L or rgb))
            }
        }
        return results
    }

    fun extractShotSortKey(shotNumber: String): Int {
        return FIRST_NUMBER_REGEX.find(shotNumber)?.value?.toIntOrNull() ?: Int.MAX_VALUE
    }

    fun sanitizeFileName(rawTitle: String, fallback: String = "aether_project"): String {
        val cleaned = rawTitle
            .replace("[نموذج تجريبي]", "")
            .replace("[معاينة محلية]", "")
            .replace(UNSAFE_FILE_CHARS_REGEX, " ")
            .replace(Regex("[\\[\\]()]"), " ")
            .trim()
            .replace(WHITESPACE_REGEX, "_")
            .replace(MULTIPLE_UNDERSCORES_REGEX, "_")
            .trim('_', '.')
            .take(48)
            .trim('_', '.')
        return cleaned.ifBlank { fallback }
    }

    fun splitForTts(text: String, maxLength: Int): List<String> {
        val normalized = text.trim()
        if (normalized.isEmpty()) return emptyList()
        val limit = maxLength.coerceAtLeast(1)
        if (normalized.length <= limit) return listOf(normalized)

        val chunks = mutableListOf<String>()
        var start = 0
        val total = normalized.length

        while (start < total) {
            while (start < total && normalized[start].isWhitespace()) {
                start++
            }
            if (start >= total) break

            val remaining = total - start
            if (remaining <= limit) {
                val tail = normalized.substring(start).trim()
                if (tail.isNotEmpty()) chunks.add(tail)
                break
            }

            val hardEnd = start + limit
            var splitEnd = -1

            // Prefer breaking right after sentence punctuation in the latter half of the window.
            val minPreferred = start + (limit / 3)
            for (i in hardEnd - 1 downTo minPreferred) {
                if (normalized[i] in TTS_SENTENCE_BREAKS) {
                    splitEnd = i + 1
                    break
                }
            }

            // Fallback to the nearest whitespace boundary before hardEnd.
            if (splitEnd <= start) {
                for (i in hardEnd downTo start + 1) {
                    if (i < total && normalized[i].isWhitespace()) {
                        splitEnd = i
                        break
                    }
                }
            }

            // Final fallback: hard cut at limit so progress is always guaranteed.
            if (splitEnd <= start) {
                splitEnd = hardEnd
            }

            val piece = normalized.substring(start, splitEnd).trim()
            if (piece.isNotEmpty()) {
                chunks.add(piece)
            }
            start = splitEnd
        }

        return chunks
    }

    fun formatBytes(bytes: Long): String {
        val safe = bytes.coerceAtLeast(0L)
        return when {
            safe >= 1_048_576L -> String.format(Locale.US, "%.1f MB", safe / 1_048_576.0)
            safe >= 1_024L -> String.format(Locale.US, "%.0f KB", safe / 1_024.0)
            else -> "$safe B"
        }
    }

    fun formatSavingsPercent(patchBytes: Long, fullBytes: Long): Int {
        if (fullBytes <= 0L || patchBytes >= fullBytes) return 0
        return (((fullBytes - patchBytes) * 100.0) / fullBytes).toInt().coerceIn(0, 99)
    }
}
