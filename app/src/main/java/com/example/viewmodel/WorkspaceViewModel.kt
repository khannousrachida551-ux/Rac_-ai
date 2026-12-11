package com.example.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.GeminiAiService
import com.example.data.AiTone
import com.example.data.ChatMessage
import com.example.data.ChatSession
import com.example.data.FirestoreRepository
import com.example.data.SavedCreation
import com.example.data.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface DataState<out T> {
    data object Loading : DataState<Nothing>
    data class Success<T>(val data: T) : DataState<T>
    data class Error(val message: String) : DataState<Nothing>
}

data class ChatRunState(
    val isSending: Boolean = false,
    val streamingReply: String = "",
    val errorMessage: String? = null
)

class WorkspaceViewModel(
    private val repository: FirestoreRepository,
    private val aiService: GeminiAiService,
    val currentUserId: String
) : ViewModel() {

    init {
        Firebase.auth.currentUser?.let { user ->
            if (user.uid == currentUserId) {
                viewModelScope.launch {
                    repository.ensureUserProfile(user)
                }
            }
        }
    }

    val userProfileState: StateFlow<DataState<UserProfile?>> =
        repository.observeUserProfile(currentUserId)
            .map<UserProfile?, DataState<UserProfile?>> { DataState.Success(it) }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                val root = fsErr ?: error
                Log.w(TAG, "Error observing profile", root)
                emit(DataState.Error(root.localizedMessage ?: "تعذر تحميل ملف المستخدم"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = DataState.Loading
            )

    val sessionsState: StateFlow<DataState<List<ChatSession>>> =
        repository.observeSessions(currentUserId)
            .map<List<ChatSession>, DataState<List<ChatSession>>> { list ->
                val sorted = list.sortedWith(
                    compareByDescending<ChatSession> { it.pinned }
                        .thenByDescending { it.updatedAt?.seconds ?: 0L }
                )
                DataState.Success(sorted)
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                val root = fsErr ?: error
                Log.w(TAG, "Error observing sessions", root)
                emit(DataState.Error(root.localizedMessage ?: "تعذر تحميل سجل المحادثات"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = DataState.Loading
            )

    val creationsState: StateFlow<DataState<List<SavedCreation>>> =
        repository.observeCreations(currentUserId)
            .map<List<SavedCreation>, DataState<List<SavedCreation>>> { DataState.Success(it) }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                val root = fsErr ?: error
                Log.w(TAG, "Error observing creations", root)
                emit(DataState.Error(root.localizedMessage ?: "تعذر تحميل الإبداعات المحفوظة"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = DataState.Loading
            )

    private val _activeSessionId = MutableStateFlow<String?>(null)
    val activeSessionId: StateFlow<String?> = _activeSessionId.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val activeMessagesState: StateFlow<DataState<List<ChatMessage>>> =
        _activeSessionId
            .flatMapLatest { sessionId ->
                if (sessionId.isNullOrBlank()) {
                    flowOf(DataState.Success(emptyList()))
                } else {
                    repository.observeMessages(currentUserId, sessionId)
                        .map<List<ChatMessage>, DataState<List<ChatMessage>>> { DataState.Success(it) }
                        .catch { error ->
                            val fsErr = generateSequence(error) { it.cause }
                                .filterIsInstance<FirebaseFirestoreException>()
                                .firstOrNull()
                            if (fsErr == null && error is CancellationException) throw error
                            val root = fsErr ?: error
                            Log.w(TAG, "Error observing messages", root)
                            emit(DataState.Error(root.localizedMessage ?: "تعذر تحميل الرسائل"))
                        }
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = DataState.Success(emptyList())
            )

    private val _chatRunState = MutableStateFlow(ChatRunState())
    val chatRunState: StateFlow<ChatRunState> = _chatRunState.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    fun clearActionMessage() {
        _actionMessage.value = null
    }

    fun selectSession(sessionId: String?) {
        _activeSessionId.value = sessionId
        _chatRunState.value = ChatRunState()
    }

    fun startNewSession() {
        _activeSessionId.value = null
        _chatRunState.value = ChatRunState()
    }

    fun clearChatError() {
        _chatRunState.value = _chatRunState.value.copy(errorMessage = null)
    }

    fun sendChatMessage(
        userPrompt: String,
        attachedImage: Bitmap? = null,
        toolCategory: String = "chat"
    ) {
        val trimmed = userPrompt.trim()
        if (trimmed.isEmpty() && attachedImage == null) return
        if (_chatRunState.value.isSending) return

        val effectivePrompt = if (trimmed.isEmpty()) "حلّل هذه الصورة بالتفصيل باللغة العربية." else trimmed

        viewModelScope.launch {
            _chatRunState.value = ChatRunState(isSending = true, streamingReply = "", errorMessage = null)
            try {
                var sessionId = _activeSessionId.value
                val existingMessages = (activeMessagesState.value as? DataState.Success)?.data.orEmpty()
                val isFirstTurn = sessionId.isNullOrBlank() || existingMessages.isEmpty()

                if (sessionId.isNullOrBlank()) {
                    val created = repository.createSession(
                        userId = currentUserId,
                        title = effectivePrompt.take(45),
                        toolCategory = toolCategory,
                        firstPreview = effectivePrompt
                    )
                    sessionId = created.getOrElse { err ->
                        _chatRunState.value = ChatRunState(
                            isSending = false,
                            errorMessage = err.localizedMessage ?: "تعذر إنشاء جلسة محادثة سحابية"
                        )
                        return@launch
                    }
                    _activeSessionId.value = sessionId
                }

                repository.addMessageAndUpdateSession(
                    userId = currentUserId,
                    sessionId = sessionId,
                    role = "user",
                    content = effectivePrompt,
                    toolTag = toolCategory,
                    sessionTitleIfFirst = if (isFirstTurn) effectivePrompt.take(45) else null
                )

                val profile = (userProfileState.value as? DataState.Success)?.data
                val tone = AiTone.fromKey(profile?.preferredTone ?: "professional")
                val preferredModel = profile?.preferredModel ?: "gemini-4-hydrogen"
                val systemPrompt = buildString {
                    append("أنت RAC AI، مساعد ذكاء اصطناعي عربي متطور وفائق الذكاء. ")
                    append(tone.instructionHint)
                    append(" نسّق إجابتك بشكل واضح ومريح للقراءة.")
                }

                val fullReply = aiService.streamChatTurn(
                    historyMessages = existingMessages,
                    userPrompt = effectivePrompt,
                    attachedImage = attachedImage,
                    systemInstruction = systemPrompt,
                    preferredModel = preferredModel,
                    onChunk = { partial ->
                        _chatRunState.value = _chatRunState.value.copy(streamingReply = partial)
                    }
                )

                if (fullReply.isNotBlank()) {
                    repository.addMessageAndUpdateSession(
                        userId = currentUserId,
                        sessionId = sessionId,
                        role = "model",
                        content = fullReply,
                        toolTag = toolCategory
                    )
                    repository.incrementUsageStats(currentUserId, messagesDelta = 1L)
                    _chatRunState.value = ChatRunState(isSending = false, streamingReply = "")
                } else {
                    _chatRunState.value = ChatRunState(
                        isSending = false,
                        errorMessage = "لم يرجع النموذج أي نص. حاول مرة أخرى."
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Chat timed out", e)
                _chatRunState.value = ChatRunState(
                    isSending = false,
                    errorMessage = "انتهت مهلة الاتصال بـ Gemini. يرجى المحاولة مجدداً."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat failed", e)
                _chatRunState.value = ChatRunState(
                    isSending = false,
                    errorMessage = e.localizedMessage ?: "حدث خطأ أثناء الاتصال بـ Gemini."
                )
            }
        }
    }

    fun togglePinSession(session: ChatSession) {
        viewModelScope.launch {
            repository.togglePinSession(currentUserId, session.id, !session.pinned)
        }
    }

    fun deleteSession(sessionId: String) {
        viewModelScope.launch {
            if (_activeSessionId.value == sessionId) {
                _activeSessionId.value = null
            }
            val result = repository.deleteSession(currentUserId, sessionId)
            _actionMessage.value = if (result.isSuccess) "تم حذف المحادثة" else "تعذر حذف المحادثة"
        }
    }

    fun deleteCreation(creationId: String) {
        viewModelScope.launch {
            val result = repository.deleteCreation(currentUserId, creationId)
            _actionMessage.value = if (result.isSuccess) "تم حذف العنصر المحفوظ" else "تعذر الحذف"
        }
    }

    fun updatePreferences(tone: String, model: String) {
        viewModelScope.launch {
            val result = repository.updateUserPreferences(currentUserId, tone, model)
            _actionMessage.value = if (result.isSuccess) {
                "تم حفظ تفضيلات الذكاء الاصطناعي"
            } else {
                "تعذر حفظ التفضيلات"
            }
        }
    }

    companion object {
        private const val TAG = "WorkspaceVM"
        private const val STOP_TIMEOUT_MILLIS = 5000L

        fun provideFactory(
            repository: FirestoreRepository,
            aiService: GeminiAiService,
            currentUserId: String
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                WorkspaceViewModel(repository, aiService, currentUserId)
            }
        }
    }
}
