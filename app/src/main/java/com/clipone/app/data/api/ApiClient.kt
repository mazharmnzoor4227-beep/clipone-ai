package com.clipone.app.data.api

import com.clipone.app.ClipOneApp
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.asRequestBody
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import java.io.File
import java.util.concurrent.TimeUnit

// The render worker base URL is a build constant on purpose:
// Settings is key-only, it never asks for a base URL (see the VIP plan, section 8).
object WorkerConfig { const val BASE_URL = "http://10.0.2.2:8000" }

interface WorkerApi {
    @POST("jobs")
    suspend fun createJob(@Body body: JobRequest): JobAccepted

    @GET("jobs/{id}")
    suspend fun jobStatus(@Path("id") id: String): JobStatus

    @GET("jobs/{id}/clips")
    suspend fun clips(@Path("id") id: String): ClipsResponse

    @Multipart
    @POST("uploads")
    suspend fun uploadVideo(@Part file: MultipartBody.Part): UploadAccepted
}

class ApiClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(300, TimeUnit.SECONDS)
        .build()

    val api: WorkerApi = Retrofit.Builder()
        .baseUrl(WorkerConfig.BASE_URL + "/")
        .client(client)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(WorkerApi::class.java)

    suspend fun uploadVideoFile(file: File): UploadAccepted {
        val part = MultipartBody.Part.createFormData(
            "file", file.name, file.asRequestBody("video/*".toMediaType())
        )
        return api.uploadVideo(part)
    }
}
