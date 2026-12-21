package com.example.ai

import android.util.Log
import com.example.data.AssistantLanguage
import com.example.data.ChatMessageEntity
import com.example.data.GeminiModelOption
import com.example.data.MemoryFactEntity
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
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

private const val TAG = "GeminiClient"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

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

class GeminiClient {

    private fun buildSystemInstruction(
        language: AssistantLanguage,
        userName: String,
        memoryFacts: List<MemoryFactEntity>
    ): Content {
        val langRule = when (language) {
            AssistantLanguage.AUTO -> "Detect the user's language (English, Hindi, or Malayalam) and reply naturally in that exact same language and script."
            AssistantLanguage.ENGLISH -> "Respond clearly and naturally in English."
            AssistantLanguage.HINDI -> "Respond clearly and naturally in Hindi (Devanagari script)."
            AssistantLanguage.MALAYALAM -> "Respond clearly and naturally in Malayalam (Malayalam script)."
        }
        val userGreeting = if (userName.isNotBlank()) "The user prefers to be called $userName." else ""
        val memoryBlock = if (memoryFacts.isNotEmpty()) {
            "\nPersonal memory saved by the user:\n" + memoryFacts.joinToString("\n") { "- ${it.fact}" }
        } else ""

        val instruction = """
            You are IRIS AI, a sleek, intelligent, JARVIS-inspired personal Android AI assistant.
            Tone: calm, sharp, futuristic, warm, concise, and helpful. Never robotic or overly verbose.
            Voice-ready output: keep casual answers crisp (2-4 sentences unless the user requests code, lists, or detailed explanation).
            Language rule: $langRule
            You support English, Hindi (हिन्दी), and Malayalam (മലയാളം) fluently, including coding help, explanations, translation, planning, and general knowledge.
            Security rule: never claim to have secretly accessed calls, SMS, contacts, or background audio.
            $userGreeting$memoryBlock
        """.trimIndent()

        return content { text(instruction) }
    }

    private fun createModel(
        modelName: String,
        level: ThinkingLevel,
        systemInstruction: Content
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = systemInstruction
    )

    private val warmupPrimary by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            }
        )
    }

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
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        useFallbackFirst: Boolean,
        block: suspend (GenerativeModel) -> T
    ): T {
        if (useFallbackFirst) {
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

    suspend fun streamChatReply(
        prompt: String,
        historyEntities: List<ChatMessageEntity>,
        memoryFacts: List<MemoryFactEntity>,
        language: AssistantLanguage,
        userName: String,
        preferredModel: GeminiModelOption,
        onPartialText: (String) -> Unit
    ): String {
        val sys = buildSystemInstruction(language, userName, memoryFacts)
        val primary = createModel(
            modelName = "gemini-4-hydrogen",
            level = ThinkingLevel.LOW,
            systemInstruction = sys
        )
        val fallback = createModel(
            modelName = "gemini-3.5-flash-lite",
            level = ThinkingLevel.MINIMAL,
            systemInstruction = sys
        )

        val chatHistory = historyEntities
            .filter { it.role == "user" || it.role == "model" }
            .takeLast(14)
            .map { entity ->
                content(entity.role) { text(entity.content) }
            }

        return runWithFallback(
            primary = primary,
            fallback = fallback,
            useFallbackFirst = preferredModel == GeminiModelOption.FLASH_LITE
        ) { model ->
            val chat = model.startChat(history = chatHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onPartialText(buffer.toString())
                }
            }
            buffer.toString()
        }
    }

    suspend fun translateText(
        sourceText: String,
        targetLanguage: String
    ): String {
        val sys = content {
            text("You are a precise translator. Output only the translated text in $targetLanguage with no extra commentary.")
        }
        val fastModel = createModel(
            modelName = "gemini-3.5-flash-lite",
            level = ThinkingLevel.MINIMAL,
            systemInstruction = sys
        )
        val primaryModel = createModel(
            modelName = "gemini-4-hydrogen",
            level = ThinkingLevel.LOW,
            systemInstruction = sys
        )
        return runWithFallback(
            primary = primaryModel,
            fallback = fastModel,
            useFallbackFirst = true
        ) { model ->
            val buffer = StringBuilder()
            model.generateContentStream("Translate into $targetLanguage:\n$sourceText").collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) buffer.append(delta)
            }
            buffer.toString().trim()
        }
    }
}
