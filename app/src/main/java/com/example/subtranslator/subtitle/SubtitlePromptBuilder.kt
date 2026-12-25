package com.example.subtranslator.subtitle

object SubtitlePromptBuilder {
    fun buildBatchPrompt(
        glossary: List<GlossaryRule>,
        previousLines: List<SubtitleCue>,
        batch: List<SubtitleCue>
    ): String {
        val glossaryBlock = if (glossary.isEmpty()) "(none)" else glossary.joinToString("\n") {
            "- ${it.source} => ${it.arabic}" + (it.genderOrNote?.let { n -> " [$n]" } ?: "")
        }
        val prevBlock = if (previousLines.isEmpty()) "(none)" else previousLines.joinToString("\n") {
            "#${it.index}:${it.sourceText}"
        }
        val itemsBlock = batch.joinToString(",\n") {
            val safe = escapeJson(it.sourceText)
            """{"index":${it.index},"start_ms":${it.startMs},"end_ms":${it.endMs},"text":"$safe"}"""
        }
        return """
            Translate these subtitle cues into accurate, natural Arabic. Keep original audio untouched (no dubbing).
            Strict rules:
            1. Preserve proper names and terms exactly according to the Glossary.
            2. Resolve pronoun gender/number accurately using Previous Context and adjacent lines.
            3. Do not alter index, start_ms, or end_ms.
            4. Keep lines concise for on-screen reading.
            5. Return ONLY JSON array: [{"index":1,"arabic":"..."}]

            Glossary:
            $glossaryBlock

            Previous Context (do not repeat):
            $prevBlock

            Cues:
            [$itemsBlock]
        """.trimIndent()
    }

    private fun escapeJson(s: String): String =
        s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n")
}
```[span_20](start_span)[span_20](end_span)

