package com.focusly.app.data.remote

import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface FocuslyBackendApi {
    @POST("api/ai/chat")
    suspend fun chatWithAi(@Body request: BackendAiRequest): BackendAiResponse

    @GET("api/music/search")
    suspend fun searchMusic(@Query("q") query: String): MusicSearchResponse

    @POST("api/music/downloads")
    suspend fun startDownload(@Body request: DownloadStartRequest): DownloadJobStatus

    @GET("api/music/downloads/{jobId}")
    suspend fun getDownloadStatus(@Path("jobId") jobId: String): DownloadJobStatus

    @DELETE("api/music/downloads/{jobId}")
    suspend fun cancelDownload(@Path("jobId") jobId: String): DownloadJobStatus
}

interface GeminiDirectApi {
    @POST("v1beta/models/gemini-2.0-flash:generateContent")
    suspend fun generateContent(
        @Query("key") apiKey: String,
        @Body body: GeminiRequest
    ): GeminiResponse
}
