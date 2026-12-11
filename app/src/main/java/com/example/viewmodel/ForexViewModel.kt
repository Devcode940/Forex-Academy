package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ChatMessage
import com.example.data.Course
import com.example.data.ForexRepository
import com.example.data.Lesson
import com.example.data.MediaAsset
import com.example.data.QuizQuestion
import com.example.data.SubscriptionPlan
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

private const val TAG = "ForexViewModel"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

sealed interface AiUiState {
    data object Idle : AiUiState
    data object Loading : AiUiState
    data class Streaming(val text: String) : AiUiState
    data class Success(val text: String) : AiUiState
    data class Error(val message: String) : AiUiState
}

class ForexViewModel : ViewModel() {

    // Courses State
    private val _courses = MutableStateFlow<List<Course>>(ForexRepository.sampleCourses)
    val courses: StateFlow<List<Course>> = _courses.asStateFlow()

    // Modules & Lessons State
    private val _modules = MutableStateFlow(ForexRepository.sampleModules)
    val modules = _modules.asStateFlow()

    // Quiz State
    private val _quizQuestions = MutableStateFlow(ForexRepository.sampleQuiz)
    val quizQuestions = _quizQuestions.asStateFlow()

    // Media Assets State (Admin CMS)
    private val _mediaAssets = MutableStateFlow<List<MediaAsset>>(ForexRepository.sampleMediaAssets)
    val mediaAssets: StateFlow<List<MediaAsset>> = _mediaAssets.asStateFlow()

    // Subscriptions State
    private val _subscriptions = MutableStateFlow(ForexRepository.subscriptionPlans)
    val subscriptions = _subscriptions.asStateFlow()
    private val _activeSubscription = MutableStateFlow<SubscriptionPlan?>(null)
    val activeSubscription = _activeSubscription.asStateFlow()

    // Chat / AI Tutor State
    private val _chatMessages = MutableStateFlow<List<ChatMessage>>(
        listOf(
            ChatMessage(
                id = "msg_init",
                sender = "tutor",
                text = "Hello! I am your AI Forex Tutor powered by Forex Academy. Ask me anything about currency pairs, candlesticks, market structure, or risk management!"
            )
        )
    )
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    private val _aiUiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val aiUiState: StateFlow<AiUiState> = _aiUiState.asStateFlow()

    // Generative Model setup with failover
    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryModel by lazy {
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) return false
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    // AI Tutor / Chat messaging
    fun sendChatMessage(prompt: String) {
        if (prompt.isBlank()) return
        val userMsg = ChatMessage(id = "msg_${System.currentTimeMillis()}", sender = "user", text = prompt)
        _chatMessages.value = _chatMessages.value + userMsg

        viewModelScope.launch {
            _aiUiState.value = AiUiState.Loading
            try {
                val systemPrompt = "You are an expert AI Forex Tutor for Forex Academy. Provide accurate educational guidance on trading fundamentals, market structure, candlestick patterns, and strict risk management. Never guarantee profits or act as a financial advisor."
                val fullPrompt = "$systemPrompt\n\nStudent Question: $prompt"

                val replyText = runWithFallback { model ->
                    val accumulated = StringBuilder()
                    model.generateContentStream(fullPrompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            accumulated.append(delta)
                            _aiUiState.value = AiUiState.Streaming(accumulated.toString())
                        }
                    }
                    accumulated.toString()
                }

                if (replyText.isNotBlank()) {
                    val tutorMsg = ChatMessage(
                        id = "msg_${System.currentTimeMillis()}",
                        sender = "tutor",
                        text = replyText,
                        sources = listOf("Forex Academy Curriculum RAG")
                    )
                    _chatMessages.value = _chatMessages.value + tutorMsg
                    _aiUiState.value = AiUiState.Success(replyText)
                } else {
                    _aiUiState.value = AiUiState.Error("AI Tutor returned an empty response.")
                }
            } catch (e: Exception) {
                Log.e(TAG, "AI Chat failed", e)
                _aiUiState.value = AiUiState.Error(e.localizedMessage ?: "AI Tutor communication error.")
            }
        }
    }

    // AI Content Studio / Admin Media Processing simulation & analysis
    fun processUploadedMedia(fileName: String, fileType: String, fileSize: String) {
        viewModelScope.launch {
            val newAsset = MediaAsset(
                id = "ma_${System.currentTimeMillis()}",
                fileName = fileName,
                fileType = fileType,
                fileSize = fileSize,
                uploadDate = "Today",
                processingStatus = "Processing",
                aiSummary = "Analyzing content via Gemini multimodal pipeline..."
            )
            _mediaAssets.value = listOf(newAsset) + _mediaAssets.value

            try {
                val aiPrompt = "Analyze this educational Forex material titled '$fileName' ($fileType). Provide a 2-sentence executive summary and key takeaways for traders."
                val analysis = runWithFallback { model ->
                    val resp = model.generateContent(aiPrompt)
                    resp.text ?: "Successfully analyzed and validated."
                }

                _mediaAssets.value = _mediaAssets.value.map {
                    if (it.id == newAsset.id) {
                        it.copy(processingStatus = "Analysis Completed", aiSummary = analysis)
                    } else it
                }
            } catch (e: Exception) {
                Log.e(TAG, "AI media analysis failed", e)
                _mediaAssets.value = _mediaAssets.value.map {
                    if (it.id == newAsset.id) {
                        it.copy(processingStatus = "Validation Failed", aiSummary = "Error during AI analysis: ${e.localizedMessage}")
                    } else it
                }
            }
        }
    }

    fun approveMediaAsset(assetId: String) {
        _mediaAssets.value = _mediaAssets.value.map {
            if (it.id == assetId) it.copy(processingStatus = "Published") else it
        }
    }

    fun subscribe(plan: SubscriptionPlan) {
        _activeSubscription.value = plan
    }

    fun markLessonCompleted(lessonId: String) {
        _modules.value = _modules.value.map { mod ->
            mod.copy(lessons = mod.lessons.map { les ->
                if (les.id == lessonId) les.copy(isCompleted = true) else les
            })
        }
    }
}
