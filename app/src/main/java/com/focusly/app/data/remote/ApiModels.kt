package com.focusly.app.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class BackendAiRequest(
    val mode: String,
    val prompt: String,
    val history: List<BackendChatTurn> = emptyList(),
    val language: String = "English",
    val imageBase64: String? = null,
    val imageMimeType: String? = null
)

@Serializable
data class BackendChatTurn(
    val role: String,
    val text: String
)

@Serializable
data class BackendAiResponse(
    val text: String,
    val provider: String = "gemini",
    val usageTokens: Int? = null
)

// Direct Gemini REST API models (used only when user explicitly supplies their own personal key in Settings)
@Serializable
data class GeminiRequest(
    @SerialName("system_instruction") val systemInstruction: GeminiContent? = null,
    val contents: List<GeminiContent>,
    val generationConfig: GeminiGenerationConfig = GeminiGenerationConfig()
)

@Serializable
data class GeminiContent(
    val role: String? = null,
    val parts: List<GeminiPart>
)

@Serializable
data class GeminiPart(
    val text: String? = null,
    @SerialName("inline_data") val inlineData: GeminiInlineData? = null
)

@Serializable
data class GeminiInlineData(
    @SerialName("mime_type") val mimeType: String,
    val data: String
)

@Serializable
data class GeminiGenerationConfig(
    val temperature: Float = 0.6f,
    val maxOutputTokens: Int = 2048
)

@Serializable
data class GeminiResponse(
    val candidates: List<GeminiCandidate> = emptyList(),
    val usageMetadata: GeminiUsageMetadata? = null
)

@Serializable
data class GeminiCandidate(
    val content: GeminiContent? = null
)

@Serializable
data class GeminiUsageMetadata(
    val totalTokenCount: Int? = null
)

// Secure backend yt-dlp & Music Search models
@Serializable
data class MusicSearchResult(
    val id: String,
    val title: String,
    val artist: String,
    val durationSeconds: Int = 0,
    val sourceUrl: String,
    val artworkUrl: String? = null,
    val streamUrl: String? = null
)

@Serializable
data class MusicSearchResponse(
    val results: List<MusicSearchResult> = emptyList()
)

@Serializable
data class DownloadStartRequest(
    val url: String,
    val format: String = "mp3"
)

@Serializable
data class DownloadJobStatus(
    val jobId: String,
    val status: String, // queued, downloading, converting, completed, failed, cancelled
    val progress: Int = 0,
    val title: String? = null,
    val artist: String? = null,
    val durationSeconds: Int = 0,
    val fileUrl: String? = null,
    val error: String? = null
)
