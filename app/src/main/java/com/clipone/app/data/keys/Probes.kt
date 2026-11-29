package com.clipone.app.data.keys

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

abstract class KeyProbe {
    protected val http = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    abstract suspend fun test(key: String): String?

    protected suspend fun run(req: Request): String? = withContext(Dispatchers.IO) {
        try {
            http.newCall(req).execute().use { r ->
                if (r.isSuccessful) null else "Provider rejected the key (HTTP ${r.code})"
            }
        } catch (e: Exception) {
            "Network error: ${e.message}"
        }
    }
}

object GeminiProbe : KeyProbe() {
    override suspend fun test(key: String): String? {
        val body = """{"contents":[{"parts":[{"text":"ping"}]}]}"""
            .toRequestBody("application/json".toMediaType())
        val req = Request.Builder()
            .url("https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent?key=$key")
            .post(body).build()
        return run(req)
    }
}

object GrokProbe : KeyProbe() {
    override suspend fun test(key: String): String? {
        val body = """{"model":"grok-2-mini","messages":[{"role":"user","content":"ping"}],"max_tokens":5}"""
            .toRequestBody("application/json".toMediaType())
        val req = Request.Builder()
            .url("https://api.x.ai/v1/chat/completions")
            .header("Authorization", "Bearer $key")
            .post(body).build()
        return run(req)
    }
}

object OpenRouterProbe : KeyProbe() {
    override suspend fun test(key: String): String? {
        val body = """{"model":"openrouter/auto","messages":[{"role":"user","content":"ping"}],"max_tokens":5}"""
            .toRequestBody("application/json".toMediaType())
        val req = Request.Builder()
            .url("https://openrouter.ai/api/v1/chat/completions")
            .header("Authorization", "Bearer $key")
            .post(body).build()
        return run(req)
    }
}
