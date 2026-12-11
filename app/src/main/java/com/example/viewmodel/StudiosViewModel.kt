package com.example.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.GeminiAiService
import com.example.core.ImageAspectOption
import com.example.data.FirestoreRepository
import com.example.data.QuizResult
import com.example.data.VideoStoryboard
import com.google.firebase.ai.type.QuotaExceededException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface StudioTextState {
    data object Idle : StudioTextState
    data object Loading : StudioTextState
    data class Streaming(val text: String) : StudioTextState
    data class Success(val text: String) : StudioTextState
    data class Error(val message: String) : StudioTextState
}

sealed interface ImageGenState {
    data object Idle : ImageGenState
    data object Loading : ImageGenState
    data class Success(val bitmap: Bitmap, val prompt: String) : ImageGenState
    data class Error(val message: String) : ImageGenState
}

sealed interface StoryboardState {
    data object Idle : StoryboardState
    data object Loading : StoryboardState
    data class Success(
        val storyboard: VideoStoryboard,
        val sceneKeyframes: Map<Int, Bitmap> = emptyMap(),
        val loadingSceneNumber: Int? = null,
        val keyframeError: String? = null
    ) : StoryboardState
    data class Error(val message: String) : StoryboardState
}

sealed interface QuizGenState {
    data object Idle : QuizGenState
    data object Loading : QuizGenState
    data class Success(val quiz: QuizResult) : QuizGenState
    data class Error(val message: String) : QuizGenState
}

class StudiosViewModel(
    private val repository: FirestoreRepository,
    private val aiService: GeminiAiService,
    private val currentUserId: String
) : ViewModel() {

    private val _imageGenState = MutableStateFlow<ImageGenState>(ImageGenState.Idle)
    val imageGenState: StateFlow<ImageGenState> = _imageGenState.asStateFlow()

    private val _storyboardState = MutableStateFlow<StoryboardState>(StoryboardState.Idle)
    val storyboardState: StateFlow<StoryboardState> = _storyboardState.asStateFlow()

    private val _voiceTranslateState = MutableStateFlow<StudioTextState>(StudioTextState.Idle)
    val voiceTranslateState: StateFlow<StudioTextState> = _voiceTranslateState.asStateFlow()

    private val _writingCodingState = MutableStateFlow<StudioTextState>(StudioTextState.Idle)
    val writingCodingState: StateFlow<StudioTextState> = _writingCodingState.asStateFlow()

    private val _pdfAnalysisState = MutableStateFlow<StudioTextState>(StudioTextState.Idle)
    val pdfAnalysisState: StateFlow<StudioTextState> = _pdfAnalysisState.asStateFlow()

    private val _tutorState = MutableStateFlow<StudioTextState>(StudioTextState.Idle)
    val tutorState: StateFlow<StudioTextState> = _tutorState.asStateFlow()

    private val _quizState = MutableStateFlow<QuizGenState>(QuizGenState.Idle)
    val quizState: StateFlow<QuizGenState> = _quizState.asStateFlow()

    private val _saveBanner = MutableStateFlow<String?>(null)
    val saveBanner: StateFlow<String?> = _saveBanner.asStateFlow()

    fun clearSaveBanner() {
        _saveBanner.value = null
    }

    // --- 1. Image Generation & Editing ---
    fun generateImage(
        prompt: String,
        aspectOption: ImageAspectOption,
        referenceImage: Bitmap? = null
    ) {
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isEmpty()) return
        viewModelScope.launch {
            _imageGenState.value = ImageGenState.Loading
            try {
                val bitmap = aiService.generateOrEditImage(
                    prompt = cleanPrompt,
                    aspectOption = aspectOption,
                    referenceImage = referenceImage
                )
                if (bitmap != null) {
                    _imageGenState.value = ImageGenState.Success(bitmap, cleanPrompt)
                    repository.incrementUsageStats(currentUserId, generationsDelta = 1L)
                } else {
                    _imageGenState.value = ImageGenState.Error("لم يتم إرجاع صورة من النموذج. جرّب وصفاً آخر.")
                }
            } catch (e: TimeoutCancellationException) {
                _imageGenState.value = ImageGenState.Error("انتهت مهلة توليد الصورة (60 ثانية). حاول مرة أخرى.")
            } catch (e: QuotaExceededException) {
                _imageGenState.value = ImageGenState.Error("تم تجاوز الحد المتاح حالياً لتوليد الصور.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Image generation failed", e)
                _imageGenState.value = ImageGenState.Error(
                    e.localizedMessage ?: "تعذر توليد الصورة."
                )
            }
        }
    }

    // --- 2. Video Storyboard & Scene Keyframes ---
    fun generateVideoStoryboard(idea: String, style: String) {
        val cleanIdea = idea.trim()
        if (cleanIdea.isEmpty()) return
        viewModelScope.launch {
            _storyboardState.value = StoryboardState.Loading
            try {
                val storyboard = aiService.generateVideoStoryboard(cleanIdea, style)
                _storyboardState.value = StoryboardState.Success(storyboard)
                repository.incrementUsageStats(currentUserId, generationsDelta = 1L)
            } catch (e: TimeoutCancellationException) {
                _storyboardState.value = StoryboardState.Error("انتهت مهلة تصميم سيناريو الفيديو.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Video storyboard failed", e)
                _storyboardState.value = StoryboardState.Error(
                    e.localizedMessage ?: "تعذر إنشاء خطة الفيديو."
                )
            }
        }
    }

    fun generateKeyframeForScene(sceneNumber: Int, visualPrompt: String) {
        val current = _storyboardState.value as? StoryboardState.Success ?: return
        if (current.loadingSceneNumber != null) return
        viewModelScope.launch {
            _storyboardState.value = current.copy(loadingSceneNumber = sceneNumber, keyframeError = null)
            try {
                val bitmap = aiService.generateOrEditImage(
                    prompt = visualPrompt,
                    aspectOption = ImageAspectOption.LANDSCAPE
                )
                val latest = _storyboardState.value as? StoryboardState.Success ?: return@launch
                if (bitmap != null) {
                    _storyboardState.value = latest.copy(
                        sceneKeyframes = latest.sceneKeyframes + (sceneNumber to bitmap),
                        loadingSceneNumber = null
                    )
                } else {
                    _storyboardState.value = latest.copy(
                        loadingSceneNumber = null,
                        keyframeError = "تعذر توليد إطار المشهد $sceneNumber"
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Scene keyframe failed", e)
                val latest = _storyboardState.value as? StoryboardState.Success ?: return@launch
                _storyboardState.value = latest.copy(
                    loadingSceneNumber = null,
                    keyframeError = e.localizedMessage ?: "فشل توليد الإطار البصري"
                )
            }
        }
    }

    // --- 3. Voice & Translation ---
    fun translateText(
        sourceText: String,
        sourceLang: String,
        targetLang: String,
        includeContextNotes: Boolean
    ) {
        val clean = sourceText.trim()
        if (clean.isEmpty()) return
        val systemPrompt = "أنت مترجم لغوي محترف في RAC AI. ترجم بدقة مع الحفاظ على المعنى والسياق الثقافي."
        val prompt = buildString {
            append("ترجم النص التالي من ($sourceLang) إلى ($targetLang):\n\n")
            append(clean)
            if (includeContextNotes) {
                append("\n\nثم أضف قسماً مختصراً بالعربية يوضح النبرة اللغوية والمصطلحات المهمة.")
            }
        }
        runStreamingTask(_voiceTranslateState, prompt, systemPrompt)
    }

    fun analyzeAudioAndTranslate(
        audioBytes: ByteArray,
        mimeType: String,
        targetLang: String
    ) {
        val systemPrompt = "أنت خبير صوتيات وترجمة في RAC AI. استمع إلى الملف الصوتي بدقة."
        val prompt = "فرّغ محتوى هذا الصوت بدقة، ثم ترجمه إلى اللغة ($targetLang) مع تلخيص أهم النقاط باللغة العربية."
        viewModelScope.launch {
            _voiceTranslateState.value = StudioTextState.Loading
            try {
                val full = aiService.streamDocumentOrAudioAnalysis(
                    fileBytes = audioBytes,
                    mimeType = mimeType,
                    prompt = prompt,
                    systemInstruction = systemPrompt,
                    onChunk = { partial ->
                        _voiceTranslateState.value = StudioTextState.Streaming(partial)
                    }
                )
                if (full.isNotBlank()) {
                    _voiceTranslateState.value = StudioTextState.Success(full)
                    repository.incrementUsageStats(currentUserId, generationsDelta = 1L)
                } else {
                    _voiceTranslateState.value = StudioTextState.Error("لم يتم إرجاع تفريغ صوتي.")
                }
            } catch (e: TimeoutCancellationException) {
                _voiceTranslateState.value = StudioTextState.Error("انتهت مهلة معالجة الصوت.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Audio analysis failed", e)
                _voiceTranslateState.value = StudioTextState.Error(
                    e.localizedMessage ?: "تعذر تحليل الملف الصوتي."
                )
            }
        }
    }

    // --- 4. Writing & Coding Studio ---
    fun runWritingOrCoding(
        isCodingMode: Boolean,
        subType: String,
        promptInput: String,
        codeLanguage: String
    ) {
        val clean = promptInput.trim()
        if (clean.isEmpty()) return
        val systemPrompt = if (isCodingMode) {
            "أنت مهندس برمجيات خبير في RAC AI. اكتب كوداً نظيفاً وآمناً مع شرح واضح بالعربية وأمثلة عملية."
        } else {
            "أنت كاتب ومحرر عربي محترف في RAC AI. أنتج محتوى أنيقاً ومترابطاً ومصاغاً باحترافية عالية."
        }
        val prompt = if (isCodingMode) {
            "المهمة البرمجية: $subType\nلغة البرمجة: $codeLanguage\nالتفاصيل:\n$clean"
        } else {
            "نوع الكتابة المطلوب: $subType\nالموضوع والتفاصيل:\n$clean"
        }
        runStreamingTask(_writingCodingState, prompt, systemPrompt)
    }

    // --- 5. PDF Document Analysis ---
    fun analyzePdf(
        pdfBytes: ByteArray,
        actionLabel: String,
        customQuestion: String
    ) {
        val systemPrompt = "أنت محلل مستندات PDF خبير في RAC AI. قدّم إجابات دقيقة ومنظمة بالعربية مستندة مباشرة إلى محتوى المستند."
        val prompt = buildString {
            append("المهمة المطلوبة على ملف PDF: $actionLabel")
            if (customQuestion.isNotBlank()) {
                append("\nسؤال المستخدم: ${customQuestion.trim()}")
            }
        }
        viewModelScope.launch {
            _pdfAnalysisState.value = StudioTextState.Loading
            try {
                val full = aiService.streamDocumentOrAudioAnalysis(
                    fileBytes = pdfBytes,
                    mimeType = "application/pdf",
                    prompt = prompt,
                    systemInstruction = systemPrompt,
                    onChunk = { partial ->
                        _pdfAnalysisState.value = StudioTextState.Streaming(partial)
                    }
                )
                if (full.isNotBlank()) {
                    _pdfAnalysisState.value = StudioTextState.Success(full)
                    repository.incrementUsageStats(currentUserId, generationsDelta = 1L)
                } else {
                    _pdfAnalysisState.value = StudioTextState.Error("لم يتم إرجاع تحليل للمستند.")
                }
            } catch (e: TimeoutCancellationException) {
                _pdfAnalysisState.value = StudioTextState.Error("انتهت مهلة تحليل PDF. جرّب ملفاً أصغر.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "PDF analysis failed", e)
                _pdfAnalysisState.value = StudioTextState.Error(
                    e.localizedMessage ?: "تعذر تحليل ملف PDF."
                )
            }
        }
    }

    // --- 6. Education & Interactive Quizzes ---
    fun explainTopic(topic: String, level: String) {
        val clean = topic.trim()
        if (clean.isEmpty()) return
        val systemPrompt = "أنت أستاذ ومعلم خصوصي ذكي في RAC AI. اشرح المفاهيم بطريقة مشوقة، متدرجة، ومدعومة بأمثلة واضحة."
        val prompt = "اشرح الموضوع التالي: \"$clean\" بما يناسب المستوى التعليمي: ($level)، مع خلاصة نقاط رئيسية في النهاية."
        runStreamingTask(_tutorState, prompt, systemPrompt)
    }

    fun generateQuiz(topic: String, level: String) {
        val clean = topic.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            _quizState.value = QuizGenState.Loading
            try {
                val result = aiService.generateStructuredQuiz(clean, level)
                _quizState.value = QuizGenState.Success(result)
                repository.incrementUsageStats(currentUserId, generationsDelta = 1L)
            } catch (e: TimeoutCancellationException) {
                _quizState.value = QuizGenState.Error("انتهت مهلة إعداد الاختبار.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Quiz generation failed", e)
                _quizState.value = QuizGenState.Error(
                    e.localizedMessage ?: "تعذر إنشاء الاختبار التفاعلي."
                )
            }
        }
    }

    fun saveCreationToCloud(
        creationType: String,
        title: String,
        prompt: String,
        resultSummary: String
    ) {
        viewModelScope.launch {
            val res = repository.saveCreation(
                userId = currentUserId,
                creationType = creationType,
                title = title,
                prompt = prompt,
                resultSummary = resultSummary
            )
            _saveBanner.value = if (res.isSuccess) {
                "تم الحفظ في سجل إبداعاتك السحابي"
            } else {
                "تعذر الحفظ في السحابة"
            }
        }
    }

    private fun runStreamingTask(
        targetFlow: MutableStateFlow<StudioTextState>,
        prompt: String,
        systemInstruction: String
    ) {
        viewModelScope.launch {
            targetFlow.value = StudioTextState.Loading
            try {
                val full = aiService.streamTextTask(
                    prompt = prompt,
                    systemInstruction = systemInstruction,
                    onChunk = { partial ->
                        targetFlow.value = StudioTextState.Streaming(partial)
                    }
                )
                if (full.isNotBlank()) {
                    targetFlow.value = StudioTextState.Success(full)
                    repository.incrementUsageStats(currentUserId, generationsDelta = 1L)
                } else {
                    targetFlow.value = StudioTextState.Error("لم يرجع النموذج أي نص.")
                }
            } catch (e: TimeoutCancellationException) {
                targetFlow.value = StudioTextState.Error("انتهت مهلة الاستجابة. حاول مجدداً.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Studio task failed", e)
                targetFlow.value = StudioTextState.Error(
                    e.localizedMessage ?: "تعذر إتمام الطلب."
                )
            }
        }
    }

    companion object {
        private const val TAG = "StudiosVM"

        fun provideFactory(
            repository: FirestoreRepository,
            aiService: GeminiAiService,
            currentUserId: String
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                StudiosViewModel(repository, aiService, currentUserId)
            }
        }
    }
}
