package com.example.subtranslator.subtitle

object SrtCodec {
    private val timeRegex = Regex("""(\d{2}):(\d{2}):(\d{2})[,.](\d{3})""")

    fun parseSrt(content: String): List<SubtitleCue> {
        val blocks = content.replace("\r\n", "\n").trim().split(Regex("\n\s*\n"))
        val cues = mutableListOf<SubtitleCue>()

        for (block in blocks) {
            val lines = block.lines().map { it.trimEnd() }.filter { it.isNotEmpty() }
            if (lines.size < 2) continue

            val index = lines[0].trim().toIntOrNull() ?: (cues.size + 1)
            val timeLineIndex = if (lines[0].trim().toIntOrNull() != null && lines.size >= 3) 1 else 0
            val parts = lines[timeLineIndex].split("-->")
            if (parts.size != 2) continue

            val startMs = parseTimestamp(parts[0].trim()) ?: continue
            val endMs = parseTimestamp(parts[1].trim().substringBefore(" ")) ?: continue
            val text = lines.drop(timeLineIndex + 1).joinToString("\n").trim()

            cues += SubtitleCue(index = index, startMs = startMs, endMs = endMs, sourceText = text)
        }
        return cues
    }

    private fun parseTimestamp(raw: String): Long? {
        val match = timeRegex.find(raw) ?: return null
        val (h, m, s, ms) = match.destructured
        return h.toLong() * 3_600_000L + m.toLong() * 60_000L + s.toLong() * 1_000L + ms.toLong()
    }

    fun formatTimestamp(ms: Long): String {
        val clamped = ms.coerceAtLeast(0L)
        val hours = clamped / 3_600_000
        val minutes = (clamped % 3_600_000) / 60_000
        val seconds = (clamped % 60_000) / 1_000
        val millis = clamped % 1_000
        return "%02d:%02d:%02d,%03d".format(hours, minutes, seconds, millis)
    }

    fun toArabicSrt(cues: List<SubtitleCue>): String = buildString {
        cues.forEachIndexed { idx, cue ->
            val text = cue.arabicText.ifBlank { cue.sourceText }.trim()
            appendLine(idx + 1)
            appendLine("${formatTimestamp(cue.startMs)} --> ${formatTimestamp(cue.endMs)}")
            appendLine(text)
            appendLine()
        }
    }
}
```[span_17](start_span)[span_17](end_span)

