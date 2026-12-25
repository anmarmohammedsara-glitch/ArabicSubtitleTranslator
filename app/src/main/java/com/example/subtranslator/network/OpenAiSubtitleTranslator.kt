package com.example.subtranslator.network

import com.example.subtranslator.subtitle.GlossaryRule
import com.example.subtranslator.subtitle.SubtitleCue
import com.example.subtranslator.subtitle.SubtitlePromptBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class OpenAiSubtitleTranslator(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .build()
) {
    suspend fun translateAll(
        cues: List<SubtitleCue>,
        glossary: List<GlossaryRule>,
        baseUrl: String,
        apiKey: String,
        model: String,
        batchSize: Int = 12,
        contextWindow: Int = 3,
        onProgress: (done: Int, total: Int) -> Unit = { _, _ -> }
    ): List<SubtitleCue> = withContext(Dispatchers.IO) {
        val result = cues.toMutableList()
        var i = 0
        while (i < result.size) {
            val end = (i + batchSize).coerceAtMost(result.size)
            val batch = result.subList(i, end)
            val prevStart = (i - contextWindow).coerceAtLeast(0)
            val prevContext = result.subList(prevStart, i)

            val prompt = SubtitlePromptBuilder.buildBatchPrompt(glossary, prevContext, batch)
            val translations = requestBatchTranslations(prompt, baseUrl, apiKey, model)

            for (idx in batch.indices) {
                val cue = batch[idx]
                val translated = translations[cue.index]
                if (!translated.isNullOrBlank()) {
                    result[i + idx] = cue.copy(arabicText = translated)
                }
            }
            i = end
            onProgress(i, result.size)
        }
        result
    }

    private fun requestBatchTranslations(prompt: String, baseUrl: String, apiKey: String, model: String): Map<Int, String> {
        val payload = JSONObject().apply {
            put("model", model)
            put("temperature", 0.2)
            put("messages", JSONArray().apply {
                put(JSONObject().apply { put("role", "user"); put("content", prompt) })
            })
        }
        val reqBuilder = Request.Builder()
            .url(baseUrl)
            .addHeader("Content-Type", "application/json")
            .post(payload.toString().toRequestBody("application/json".toMediaType()))
        if (apiKey.isNotBlank()) reqBuilder.addHeader("Authorization", "Bearer $apiKey")
        client.newCall(reqBuilder.build()).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code}:${resp.body?.string().orEmpty()}")
            val bodyStr = resp.body?.string().orEmpty()
            val content = JSONObject(bodyStr).getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content")
            val cleaned = content.trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
            val arr = JSONArray(cleaned)
            val map = mutableMapOf<Int, String>()
            for (k in 0 until arr.length()) {
                val obj = arr.getJSONObject(k)
                val idx = obj.optInt("index", -1)
                val ar = obj.optString("arabic", "")
                if (idx != -1 && ar.isNotBlank()) map[idx] = ar
            }
            return map
        }
    }
}
```[span_23](start_span)[span_23](end_span)

