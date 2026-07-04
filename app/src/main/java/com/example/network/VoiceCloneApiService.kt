package com.example.network

import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.RequestBody
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Header
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import java.util.concurrent.TimeUnit

interface VoiceCloneApiService {

    @Multipart
    @POST("v1/voice-generation/clone")
    suspend fun uploadVoiceSample(
        @Header("Authorization") apiKey: String,
        @Part("name") name: RequestBody,
        @Part file: MultipartBody.Part
    ): CloneResponse

    companion object {
        fun create(baseUrl: String): VoiceCloneApiService {
            // Ensure URL ends with a slash
            val formattedUrl = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"
            
            val logging = HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BODY
            }

            val client = OkHttpClient.Builder()
                .addInterceptor(logging)
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .writeTimeout(30, TimeUnit.SECONDS)
                .build()

            return Retrofit.Builder()
                .baseUrl(formattedUrl)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(VoiceCloneApiService::class.java)
        }
    }
}

data class CloneResponse(
    val voice_id: String,
    val status: String
)
