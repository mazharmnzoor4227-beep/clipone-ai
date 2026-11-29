package com.clipone.app.data.templates

import android.content.Context
import android.util.Log
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File

/**
 * Templates are data-driven from a GitHub-hosted templates.json so new
 * templates ship without an app update. Fetched on launch, cached to disk,
 * bundled defaults used when offline.
 */
class TemplateRepository(private val context: Context) {
    private val gson = Gson()
    private val http = OkHttpClient()
    private val cacheFile = File(context.filesDir, "templates_cache.json")

    companion object {
        // TODO: point at the template pack repo before release.
        const val REMOTE_URL = "https://raw.githubusercontent.com/clipone-ai/templates/main/templates.json"
    }

    private var current: TemplatePack? = null

    fun load(): TemplatePack {
        current?.let { return it }
        return cacheFile.takeIf { it.exists() }
            ?.let { runCatching { gson.fromJson(it.readText(), TemplatePack::class.java) }.getOrNull() }
            ?: bundled()
    }

    fun bundled(): TemplatePack =
        gson.fromJson(
            context.assets.open("templates_default.json").bufferedReader().readText(),
            TemplatePack::class.java
        )

    fun captions() = load().templates.filter { it.type == "caption" }
    fun layouts() = load().templates.filter { it.type == "layout" }
    fun byId(id: String) = load().templates.firstOrNull { it.id == id }

    suspend fun refresh() = withContext(Dispatchers.IO) {
        try {
            http.newCall(Request.Builder().url(REMOTE_URL).build()).execute().use { r ->
                if (r.isSuccessful) {
                    val body = r.body?.string() ?: return@use
                    gson.fromJson(body, TemplatePack::class.java)?.let { pack ->
                        cacheFile.writeText(body)
                        current = pack
                    }
                }
            }
        } catch (e: Exception) {
            Log.w("Templates", "refresh failed, staying cached: ${e.message}")
        }
    }
}
