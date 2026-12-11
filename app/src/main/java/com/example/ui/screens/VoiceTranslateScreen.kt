package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.MediaUtils
import com.example.ui.components.StudioTextOutputCard
import com.example.ui.components.StudioTopBar
import com.example.ui.theme.BrightGold
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.LuminousViolet
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.PurpleContainer
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.RoyalPurple
import com.example.viewmodel.StudioTextState
import com.example.viewmodel.StudiosViewModel
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VoiceTranslateScreen(
    viewModel: StudiosViewModel,
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val state by viewModel.voiceTranslateState.collectAsStateWithLifecycle()

    val languages = listOf("العربية", "الإنجليزية", "الفرنسية", "الإسبانية", "الألمانية", "التركية", "اليابانية")
    var sourceLang by remember { mutableStateOf("العربية") }
    var targetLang by remember { mutableStateOf("الإنجليزية") }
    var inputText by remember { mutableStateOf("") }
    var includeContextNotes by remember { mutableStateOf(true) }
    var isListening by remember { mutableStateOf(false) }

    // TextToSpeech engine
    var ttsReady by remember { mutableStateOf(false) }
    val tts = remember {
        runCatching {
            TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    ttsReady = true
                }
            }
        }.getOrNull()
    }

    val speechRecognizer = remember {
        runCatching {
            if (SpeechRecognizer.isRecognitionAvailable(context)) {
                SpeechRecognizer.createSpeechRecognizer(context)
            } else null
        }.getOrNull()
    }

    DisposableEffect(Unit) {
        onDispose {
            try {
                speechRecognizer?.destroy()
                tts?.stop()
                tts?.shutdown()
            } catch (_: Exception) { }
        }
    }

    fun startVoiceDictation() {
        val sr = speechRecognizer ?: run {
            onShowMessage("التعرف الصوتي المباشر غير متاح على هذا الجهاز")
            return
        }
        sr.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { isListening = true }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { isListening = false }
            override fun onError(error: Int) {
                isListening = false
                onShowMessage("تعذر التقاط الصوت، حاول التحدث بوضوح")
            }
            override fun onResults(results: Bundle?) {
                isListening = false
                val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!spoken.isNullOrBlank()) {
                    inputText = spoken
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        val langTag = if (sourceLang == "العربية") "ar-SA" else "en-US"
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, langTag)
        }
        sr.startListening(intent)
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            if (granted) {
                startVoiceDictation()
            } else {
                onShowMessage("يرجى منح إذن الميكروفون لاستخدام الإملاء الصوتي")
            }
        }
    )

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri ->
            if (uri != null) {
                val bytes = MediaUtils.readBytesWithinLimit(context, uri)
                if (bytes != null) {
                    val mime = context.contentResolver.getType(uri) ?: "audio/mpeg"
                    viewModel.analyzeAudioAndTranslate(bytes, mime, targetLang)
                } else {
                    onShowMessage("حجم الملف الصوتي يتجاوز الحد المسموح (18 ميجابايت)")
                }
            }
        }
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        StudioTopBar(
            title = "الصوت والترجمة الفورية",
            subtitle = "إملاء صوتي • تفريغ ملفات صوتية • ترجمة ذكية",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ObsidianSurface,
                    border = BorderStroke(1.dp, ObsidianBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("من: $sourceLang", style = MaterialTheme.typography.titleMedium, color = BrightGold)
                            IconButton(
                                onClick = {
                                    val tmp = sourceLang
                                    sourceLang = targetLang
                                    targetLang = tmp
                                }
                            ) {
                                Icon(Icons.Rounded.SwapHoriz, contentDescription = "تبديل اللغات", tint = RoyalPurple)
                            }
                            Text("إلى: $targetLang", style = MaterialTheme.typography.titleMedium, color = LuminousViolet)
                        }

                        Text("لغة الهدف:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            languages.forEach { lang ->
                                FilterChip(
                                    selected = targetLang == lang,
                                    onClick = { targetLang = lang },
                                    label = { Text(lang) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = PurpleContainer,
                                        selectedLabelColor = LuminousViolet
                                    )
                                )
                            }
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    label = { Text("النص المراد ترجمته أو تفريغه") },
                    placeholder = { Text("اكتب النص هنا أو استخدم الميكروفون أو ارفع ملفاً صوتياً...") },
                    minLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = RoyalGold,
                        unfocusedBorderColor = ObsidianBorder,
                        focusedContainerColor = ObsidianSurface,
                        unfocusedContainerColor = ObsidianSurface
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("translate_input_field")
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            if (isListening) {
                                speechRecognizer?.stopListening()
                                isListening = false
                            } else {
                                val hasPerm = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasPerm) startVoiceDictation()
                                else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        border = BorderStroke(1.dp, if (isListening) MaterialTheme.colorScheme.error else RoyalGold),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(
                            imageVector = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                            contentDescription = null,
                            tint = if (isListening) MaterialTheme.colorScheme.error else RoyalGold
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isListening) "إيقاف" else "تحدث الآن",
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    OutlinedButton(
                        onClick = { audioPicker.launch(arrayOf("audio/*")) },
                        border = BorderStroke(1.dp, RoyalPurple),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Rounded.AudioFile, contentDescription = null, tint = LuminousViolet)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("تحليل ملف صوتي", color = LuminousViolet)
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "إضافة ملاحظات النبرة والمصطلحات",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Switch(
                        checked = includeContextNotes,
                        onCheckedChange = { includeContextNotes = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = GoldContainer, checkedThumbColor = RoyalGold)
                    )
                }
            }

            item {
                Button(
                    onClick = {
                        viewModel.translateText(inputText, sourceLang, targetLang, includeContextNotes)
                    },
                    enabled = inputText.isNotBlank() && state !is StudioTextState.Loading,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RoyalGold,
                        contentColor = ObsidianBlack
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("translate_submit_button")
                ) {
                    Icon(Icons.Rounded.Translate, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("ترجمة فورية بذكاء Gemini", fontWeight = FontWeight.Bold)
                }
            }

            item {
                StudioTextOutputCard(
                    state = state,
                    idleHint = "اختر اللغة واكتب نصاً أو استخدم الصوت للترجمة الفورية.",
                    loadingLabel = "جارٍ الترجمة وتحليل السياق...",
                    onCopied = { onShowMessage("تم نسخ الترجمة") },
                    onSaveClick = { result ->
                        viewModel.saveCreationToCloud(
                            creationType = "translation",
                            title = "ترجمة إلى $targetLang",
                            prompt = inputText.ifBlank { "تحليل ملف صوتي" },
                            resultSummary = result
                        )
                    }
                )
            }

            if (state is StudioTextState.Success) {
                val resultText = (state as StudioTextState.Success).text
                item {
                    OutlinedButton(
                        onClick = {
                            val activeTts = tts
                            if (ttsReady && activeTts != null) {
                                val locale = when (targetLang) {
                                    "العربية" -> Locale.forLanguageTag("ar")
                                    "الفرنسية" -> Locale.FRENCH
                                    "الألمانية" -> Locale.GERMAN
                                    "اليابانية" -> Locale.JAPANESE
                                    else -> Locale.US
                                }
                                activeTts.language = locale
                                activeTts.speak(resultText.take(600), TextToSpeech.QUEUE_FLUSH, null, "rac_tts")
                            } else {
                                onShowMessage("محرك النطق الصوتي قيد التهيئة")
                            }
                        },
                        border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, tint = RoyalGold)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("استماع للنتيجة صوتياً", color = BrightGold)
                    }
                }
            }
        }
    }
}
