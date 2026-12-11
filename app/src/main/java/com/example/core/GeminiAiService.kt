package com.example.core

import android.graphics.Bitmap
import android.util.Log
import com.example.data.ChatMessage
import com.example.data.QuizQuestion
import com.example.data.QuizResult
import com.example.data.VideoScene
import com.example.data.VideoStoryboard
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "GeminiAiService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val IMAGE_MODEL = "gemini-nano-banana-2.1"

private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val IMAGE_TIMEOUT_MS = 60_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

enum class ImageAspectOption(val labelArabic: String, val ratio: AspectRatio) {
    SQUARE("مربع 1:1", AspectRatio.SQUARE_1x1),
    LANDSCAPE("عريض 16:9", AspectRatio.LANDSCAPE_16x9),
    PORTRAIT("طولي 9:16", AspectRatio.PORTRAIT_9x16),
    CLASSIC("كلاسيكي 4:3", AspectRatio.LANDSCAPE_4x3)
}

class GeminiAiService {

    private fun createGeneralModel(
        modelName: String,
        level: ThinkingLevel,
        systemPrompt: String
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = content { text(systemPrompt) }
    )

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        preferredModel: String = PRIMARY_MODEL,
        block: suspend (GenerativeModel) -> T
    ): T {
        if (preferredModel == FALLBACK_MODEL) {
            return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
        }
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    // --- 1. Multi-turn Streaming Chat (supports optional Bitmap attachment) ---
    suspend fun streamChatTurn(
        historyMessages: List<ChatMessage>,
        userPrompt: String,
        attachedImage: Bitmap?,
        systemInstruction: String,
        preferredModel: String,
        onChunk: (String) -> Unit
    ): String {
        val primary = createGeneralModel(PRIMARY_MODEL, ThinkingLevel.LOW, systemInstruction)
        val fallback = createGeneralModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, systemInstruction)

        val historyContent = historyMessages.takeLast(14).map { msg ->
            content(if (msg.role == "model") "model" else "user") {
                text(msg.content)
            }
        }
        val userTurnContent = content("user") {
            if (attachedImage != null) {
                image(attachedImage)
            }
            text(userPrompt)
        }

        return runWithFallback(primary, fallback, preferredModel) { model ->
            val chat = model.startChat(history = historyContent)
            val accumulated = StringBuilder()
            chat.sendMessageStream(userTurnContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onChunk(accumulated.toString())
                }
            }
            accumulated.toString()
        }
    }

    // --- 2. General Streaming Generation (Writing, Coding, Translation, Tutor) ---
    suspend fun streamTextTask(
        prompt: String,
        systemInstruction: String,
        preferredModel: String = PRIMARY_MODEL,
        onChunk: (String) -> Unit
    ): String {
        val primary = createGeneralModel(PRIMARY_MODEL, ThinkingLevel.LOW, systemInstruction)
        val fallback = createGeneralModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, systemInstruction)

        return runWithFallback(primary, fallback, preferredModel) { model ->
            val accumulated = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onChunk(accumulated.toString())
                }
            }
            accumulated.toString()
        }
    }

    // --- 3. Multimodal PDF or Audio Analysis ---
    suspend fun streamDocumentOrAudioAnalysis(
        fileBytes: ByteArray,
        mimeType: String,
        prompt: String,
        systemInstruction: String,
        preferredModel: String = PRIMARY_MODEL,
        onChunk: (String) -> Unit
    ): String {
        val primary = createGeneralModel(PRIMARY_MODEL, ThinkingLevel.LOW, systemInstruction)
        val fallback = createGeneralModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, systemInstruction)

        val inputContent: Content = content {
            inlineData(fileBytes, mimeType)
            text(prompt)
        }

        return runWithFallback(primary, fallback, preferredModel) { model ->
            val accumulated = StringBuilder()
            model.generateContentStream(inputContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onChunk(accumulated.toString())
                }
            }
            accumulated.toString()
        }
    }

    // --- 4. Image Generation & Editing (Nano Banana 2.1) ---
    suspend fun generateOrEditImage(
        prompt: String,
        aspectOption: ImageAspectOption,
        referenceImage: Bitmap? = null
    ): Bitmap? {
        val config = generationConfig {
            responseModalities = listOf(ResponseModality.IMAGE)
            imageConfig = ImageConfig.builder()
                .setAspectRatio(aspectOption.ratio)
                .build()
        }
        val imageModel = Firebase.ai.generativeModel(
            modelName = IMAGE_MODEL,
            generationConfig = config
        )

        return withTimeout(IMAGE_TIMEOUT_MS) {
            val response = if (referenceImage != null) {
                imageModel.generateContent(
                    content {
                        image(referenceImage)
                        text(prompt)
                    }
                )
            } else {
                imageModel.generateContent(prompt)
            }
            response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()?.image
        }
    }

    // --- 5. Structured JSON: Interactive Education Quiz ---
    private val quizSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "topic" to Schema.string("Quiz topic title in Arabic"),
                "level" to Schema.string("Academic difficulty level in Arabic"),
                "questions" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "question" to Schema.string("Question text in Arabic"),
                            "options" to Schema.array(
                                items = Schema.string("Answer option"),
                                description = "Exactly 4 concise answer choices"
                            ),
                            "correctIndex" to Schema.integer("Zero-based index 0..3 of the correct option"),
                            "explanation" to Schema.string("Clear explanation in Arabic why this answer is right")
                        )
                    ),
                    description = "List of 5 multiple-choice questions"
                )
            )
        )
    }

    private fun createQuizModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = quizSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content {
                text("أنت معلم خبير في RAC AI. أنشئ اختباراً تعليمياً دقيقاً باللغة العربية من 5 أسئلة اختيار من متعدد مع 4 خيارات لكل سؤال.")
            }
        )

    private val primaryQuizModel by lazy { createQuizModel(PRIMARY_MODEL, ThinkingLevel.LOW) }
    private val fallbackQuizModel by lazy { createQuizModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL) }

    suspend fun generateStructuredQuiz(topic: String, level: String): QuizResult {
        val prompt = "أنشئ اختباراً تعليمياً تفاعلياً حول: \"$topic\" للمستوى: \"$level\". اجعل الخيارات 4 لكل سؤال والأسئلة 5."
        val jsonStr = runWithFallback(primaryQuizModel, fallbackQuizModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        val root = JSONObject(jsonStr)
        val parsedTopic = root.optString("topic", topic)
        val parsedLevel = root.optString("level", level)
        val questionsArray = root.getJSONArray("questions")
        val questions = (0 until questionsArray.length()).map { i ->
            val qObj = questionsArray.getJSONObject(i)
            val optsArr = qObj.getJSONArray("options")
            val opts = (0 until optsArr.length()).map { j -> optsArr.getString(j) }
            QuizQuestion(
                question = qObj.getString("question"),
                options = opts,
                correctIndex = qObj.optInt("correctIndex", 0).coerceIn(0, (opts.size - 1).coerceAtLeast(0)),
                explanation = qObj.optString("explanation", "")
            )
        }
        return QuizResult(topic = parsedTopic, level = parsedLevel, questions = questions)
    }

    // --- 6. Structured JSON: Video Storyboard & Production Director ---
    private val storyboardSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "title" to Schema.string("Cinematic title in Arabic"),
                "style" to Schema.string("Visual production style in Arabic"),
                "totalDurationSeconds" to Schema.integer("Total video length in seconds"),
                "scenes" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "sceneNumber" to Schema.integer("Sequential scene index starting at 1"),
                            "durationSeconds" to Schema.integer("Scene duration in seconds"),
                            "cameraAngle" to Schema.string("Camera shot and movement in Arabic"),
                            "visualPrompt" to Schema.string("Detailed visual prompt in English suitable for image/video generation"),
                            "narrationArabic" to Schema.string("Voiceover script in Arabic for this scene")
                        )
                    ),
                    description = "4 to 5 sequential video scenes"
                )
            )
        )
    }

    private fun createStoryboardModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = storyboardSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content {
                text("أنت مخرج فيديو ومصمم مشاهد سينمائية في RAC AI. صمم سيناريو فيديو متكامل من 4 مشاهد مع وصف بصري دقيق بالإنجليزية لتوليد الإطارات وتعليق صوتي احترافي بالعربية.")
            }
        )

    private val primaryStoryboardModel by lazy { createStoryboardModel(PRIMARY_MODEL, ThinkingLevel.LOW) }
    private val fallbackStoryboardModel by lazy { createStoryboardModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL) }

    suspend fun generateVideoStoryboard(idea: String, style: String): VideoStoryboard {
        val prompt = "أنشئ خطة فيديو سينمائية متكاملة لفكرة: \"$idea\" بأسلوب بصري: \"$style\"."
        val jsonStr = runWithFallback(primaryStoryboardModel, fallbackStoryboardModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        val root = JSONObject(jsonStr)
        val scenesArr = root.getJSONArray("scenes")
        val scenes = (0 until scenesArr.length()).map { i ->
            val sObj = scenesArr.getJSONObject(i)
            VideoScene(
                sceneNumber = sObj.optInt("sceneNumber", i + 1),
                durationSeconds = sObj.optInt("durationSeconds", 5),
                cameraAngle = sObj.optString("cameraAngle", "لقطة سينمائية واسعة"),
                visualPrompt = sObj.optString("visualPrompt", ""),
                narrationArabic = sObj.optString("narrationArabic", "")
            )
        }
        return VideoStoryboard(
            title = root.optString("title", idea),
            style = root.optString("style", style),
            totalDurationSeconds = root.optInt("totalDurationSeconds", scenes.sumOf { it.durationSeconds }),
            scenes = scenes
        )
    }
}
