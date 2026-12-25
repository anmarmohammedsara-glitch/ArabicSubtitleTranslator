package com.example.subtranslator.subtitle

data class SubtitleCue(
    val index: Int,
    val startMs: Long,
    val endMs: Long,
    val sourceText: String,
    val arabicText: String = ""
)

data class GlossaryRule(
    val source: String,
    val arabic: String,
    val genderOrNote: String? = null
)
```[span_14](start_span)[span_14](end_span)

