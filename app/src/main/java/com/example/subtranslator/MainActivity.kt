package com.example.subtranslator

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.subtranslator.network.OpenAiSubtitleTranslator
import com.example.subtranslator.subtitle.GlossaryRule
import com.example.subtranslator.subtitle.SrtCodec
import com.example.subtranslator.subtitle.SubtitleCue
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { SubtitleTranslatorApp() } }
    }
}

@Composable
fun SubtitleTranslatorApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val translator = remember { OpenAiSubtitleTranslator() }

    var baseUrl by remember { mutableStateOf("[https://api.openai.com/v1/chat/completions](https://api.openai.com/v1/chat/completions)") }
    var apiKey by remember { mutableStateOf("") }
    var model by remember { mutableStateOf("gpt-4o-mini") }
    var glossaryText by remember { mutableStateOf("Anmar => أنمار [مذكر]\nSara => سارة [مؤنث]") }
    var cues by remember { mutableStateOf<List<SubtitleCue>>(emptyList()) }
    var status by remember { mutableStateOf("اختر ملف SRT للبدء (بدون دبلجة)") }
    var isTranslating by remember { mutableStateOf(false) }

    val pickSrtLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
            cues = SrtCodec.parseSrt(text)
            status = "تم تحميل ${cues.size} سطر"
        }
    }
    val saveSrtLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/x-subrip")) { uri: Uri? ->
        if (uri != null) {
            val srt = SrtCodec.toArabicSrt(cues)
            context.contentResolver.openOutputStream(uri)?.use { it.write(srt.toByteArray(Charsets.UTF_8)) }
            status = "تم حفظ ملف الترجمة العربية"
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("مترجم نصوص الفيديو (بدون دبلجة)", style = MaterialTheme.typography.titleLarge)
        Text(status)
        OutlinedTextField(value = baseUrl, onValueChange = { baseUrl = it }, label = { Text("Endpoint URL") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = model, onValueChange = { model = it }, label = { Text("Model") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = apiKey, onValueChange = { apiKey = it }, label = { Text("API Key") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = glossaryText, onValueChange = { glossaryText = it }, label = { Text("Glossary") }, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { pickSrtLauncher.launch("*/*") }) { Text("تحميل SRT") }
            Button(enabled = cues.isNotEmpty() && !isTranslating, onClick = {
                val rules = glossaryText.lines().mapNotNull {
                    val parts = it.split("=>")
                    if (parts.size != 2) return@mapNotNull null
                    val src = parts[0].trim()
                    val right = parts[1].trim()
                    val note = Regex("\[(.*?)\]").find(right)?.groupValues?.get(1)
                    val ar = right.replace(Regex("\[.*?\]"), "").trim()
                    if (src.isNotEmpty() && ar.isNotEmpty()) GlossaryRule(src, ar, note) else null
                }
                isTranslating = true
                scope.launch {
                    try {
                        cues = translator.translateAll(cues, rules, baseUrl, apiKey, model) { d, t -> status = "$d / $t" }
                        status = "اكتملت الترجمة"
                    } catch (e: Exception) { status = "خطأ: ${e.message}" } finally { isTranslating = false }
                }
            }) { Text("ترجمة") }
            Button(enabled = cues.isNotEmpty(), onClick = { saveSrtLauncher.launch("arabic_subtitles.srt") }) { Text("حفظ SRT") }
        }
        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(cues) { idx, cue ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("#${cue.index} (${cue.startMs}ms)")
                        Text(cue.sourceText)
                        OutlinedTextField(value = cue.arabicText, onValueChange = { u -> cues = cues.toMutableList().also { it[idx] = cue.copy(arabicText = u) } }, label = { Text("العربية") }, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        }
    }
}
```[span_26](start_span)[span_26](end_span)

