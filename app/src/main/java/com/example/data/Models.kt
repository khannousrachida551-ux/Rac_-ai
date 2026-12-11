package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String? = null,
    val photoUrl: String? = null,
    val preferredTone: String = "professional",
    val preferredModel: String = "gemini-4-hydrogen",
    val totalMessages: Long = 0L,
    val totalGenerations: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val toolCategory: String = "chat",
    val lastMessagePreview: String = "",
    val messageCount: Long = 0L,
    val pinned: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val sessionId: String = "",
    val role: String = "user",
    val content: String = "",
    val toolTag: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SavedCreation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val creationType: String = "writing",
    val title: String = "",
    val prompt: String = "",
    val resultSummary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

enum class ToolCategory(val key: String, val arabicLabel: String) {
    CHAT("chat", "محادثة Gemini"),
    MEDIA("media", "الصور والفيديو"),
    TRANSLATION("translation", "الصوت والترجمة"),
    WRITING("writing", "الكتابة الإبداعية"),
    CODING("coding", "استوديو البرمجة"),
    PDF("pdf", "تحليل PDF"),
    EDUCATION("education", "التعليم والاختبارات");

    companion object {
        fun fromKey(key: String): ToolCategory =
            entries.firstOrNull { it.key == key } ?: CHAT
    }
}

enum class AiTone(val key: String, val arabicLabel: String, val instructionHint: String) {
    PROFESSIONAL("professional", "احترافي", "استخدم لغة عربية فصحى واضحة ومهنية ومنظمة."),
    CREATIVE("creative", "إبداعي", "استخدم أسلوباً عربياً إبداعياً غنياً وجذاباً."),
    CONCISE("concise", "مختصر", "قدّم إجابات عربية مركزة ومباشرة ومختصرة دون إطالة."),
    ACADEMIC("academic", "أكاديمي", "استخدم أسلوباً علمياً دقيقاً مدعوماً بالتفاصيل والأمثلة.");

    companion object {
        fun fromKey(key: String): AiTone =
            entries.firstOrNull { it.key == key } ?: PROFESSIONAL
    }
}

data class QuizQuestion(
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

data class QuizResult(
    val topic: String,
    val level: String,
    val questions: List<QuizQuestion>
)

data class VideoScene(
    val sceneNumber: Int,
    val durationSeconds: Int,
    val cameraAngle: String,
    val visualPrompt: String,
    val narrationArabic: String
)

data class VideoStoryboard(
    val title: String,
    val style: String,
    val totalDurationSeconds: Int,
    val scenes: List<VideoScene>
)
