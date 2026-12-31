package com.focusly.app.data.repository

import com.focusly.app.core.security.SecurityUtils
import com.focusly.app.data.local.AiChatDao
import com.focusly.app.data.local.AiConversationEntity
import com.focusly.app.data.local.AiMessageEntity
import com.focusly.app.data.local.PreferencesManager
import com.focusly.app.data.remote.BackendAiRequest
import com.focusly.app.data.remote.BackendChatTurn
import com.focusly.app.data.remote.FocuslyBackendApi
import com.focusly.app.data.remote.GeminiContent
import com.focusly.app.data.remote.GeminiDirectApi
import com.focusly.app.data.remote.GeminiInlineData
import com.focusly.app.data.remote.GeminiPart
import com.focusly.app.data.remote.GeminiRequest
import com.focusly.app.domain.model.AiLearningMode
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

sealed interface AiResponseOutcome {
    data class Success(val text: String, val provider: String, val tokensUsed: Int? = null) : AiResponseOutcome
    data class NotConfigured(val reason: String) : AiResponseOutcome
    data class Error(val message: String) : AiResponseOutcome
}

/**
 * Provider-independent AI Repository.
 * Keeps secrets out of the APK by preferring a configured backend proxy, with an optional
 * user-supplied personal Gemini key stored encrypted in Android Keystore.
 * Never fabricates fake AI responses.
 */
class AiRepository(
    private val aiChatDao: AiChatDao,
    private val prefs: PreferencesManager,
    private val okHttpClient: OkHttpClient,
    private val json: Json,
    private val geminiDirectApi: GeminiDirectApi
) {
    val conversations: Flow<List<AiConversationEntity>> = aiChatDao.observeConversations()

    fun messagesFor(conversationId: Long): Flow<List<AiMessageEntity>> =
        aiChatDao.observeMessages(conversationId)

    suspend fun createConversation(title: String, mode: AiLearningMode): Long =
        aiChatDao.insertConversation(
            AiConversationEntity(title = title.take(60), modeId = mode.id)
        )

    suspend fun deleteConversation(conv: AiConversationEntity) =
        aiChatDao.deleteConversation(conv)

    suspend fun clearConversation(convId: Long) = aiChatDao.clearMessages(convId)

    suspend fun saveMessage(convId: Long, role: String, content: String, attachmentName: String? = null) {
        aiChatDao.insertMessage(
            AiMessageEntity(
                conversationId = convId,
                role = role,
                content = content,
                attachmentName = attachmentName
            )
        )
    }

    suspend fun isConfigured(): Boolean {
        val settings = prefs.settingsFlow.first()
        return SecurityUtils.isSafeHttpsUrl(settings.backendBaseUrl) || settings.hasPersonalGeminiKey
    }

    suspend fun generateResponse(
        prompt: String,
        mode: AiLearningMode,
        history: List<AiMessageEntity> = emptyList(),
        imageBase64: String? = null,
        imageMimeType: String? = null
    ): AiResponseOutcome {
        val settings = prefs.settingsFlow.first()
        val backendUrl = settings.backendBaseUrl.trim()
        val personalKey = prefs.getDecryptedGeminiKey()

        if (!SecurityUtils.isSafeHttpsUrl(backendUrl) && personalKey.isBlank()) {
            return AiResponseOutcome.NotConfigured(
                "Focus AI is not connected yet. Open Profile → Settings → AI Configuration to add your FOCUSLY backend URL (recommended) or your personal Gemini API key."
            )
        }

        // Retry transient network hiccups up to 2 times with exponential backoff
        var lastError = "Unable to reach the AI service."
        repeat(2) { attempt ->
            try {
                if (SecurityUtils.isSafeHttpsUrl(backendUrl)) {
                    val base = if (backendUrl.endsWith("/")) backendUrl else "$backendUrl/"
                    val api = Retrofit.Builder()
                        .baseUrl(base)
                        .client(okHttpClient)
                        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
                        .build()
                        .create(FocuslyBackendApi::class.java)

                    val req = BackendAiRequest(
                        mode = mode.id,
                        prompt = prompt,
                        history = history.takeLast(12).map { BackendChatTurn(it.role, it.content) },
                        language = settings.language,
                        imageBase64 = imageBase64,
                        imageMimeType = imageMimeType
                    )
                    val res = api.chatWithAi(req)
                    return AiResponseOutcome.Success(res.text, res.provider, res.usageTokens)
                } else {
                    val contents = buildList {
                        history.takeLast(10).forEach { msg ->
                            add(
                                GeminiContent(
                                    role = if (msg.role == "assistant") "model" else "user",
                                    parts = listOf(GeminiPart(text = msg.content))
                                )
                            )
                        }
                        val userParts = buildList {
                            add(GeminiPart(text = prompt))
                            if (!imageBase64.isNullOrBlank() && !imageMimeType.isNullOrBlank()) {
                                add(
                                    GeminiPart(
                                        inlineData = GeminiInlineData(
                                            mimeType = imageMimeType,
                                            data = imageBase64
                                        )
                                    )
                                )
                            }
                        }
                        add(GeminiContent(role = "user", parts = userParts))
                    }
                    val response = geminiDirectApi.generateContent(
                        apiKey = personalKey,
                        body = GeminiRequest(
                            systemInstruction = GeminiContent(
                                parts = listOf(GeminiPart(text = mode.systemPrompt))
                            ),
                            contents = contents
                        )
                    )
                    val text = response.candidates.firstOrNull()?.content?.parts
                        ?.mapNotNull { it.text }?.joinToString("\n")?.trim().orEmpty()
                    if (text.isBlank()) {
                        return AiResponseOutcome.Error("The AI provider returned an empty response.")
                    }
                    return AiResponseOutcome.Success(
                        text = text,
                        provider = "Gemini Direct",
                        tokensUsed = response.usageMetadata?.totalTokenCount
                    )
                }
            } catch (e: Exception) {
                lastError = e.localizedMessage ?: "Network error while contacting AI provider."
                if (attempt == 0) delay(700L)
            }
        }
        return AiResponseOutcome.Error(lastError)
    }
}
