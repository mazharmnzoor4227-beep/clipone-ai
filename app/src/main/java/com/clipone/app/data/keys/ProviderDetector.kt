package com.clipone.app.data.keys

/**
 * Auto-detects the provider from the key format alone. No base URL field,
 * no model picker, no provider dropdown: the plan is strict about this.
 */
object ProviderDetector {
    fun detect(key: String): String = when {
        key.startsWith("AIza") -> "Gemini"
        key.startsWith("xai-") -> "Grok (xAI)"
        key.startsWith("sk-or-") -> "OpenRouter"
        else -> "Unknown"
    }

    /** Tiny live validation request per provider. Returns null when connected, else the error. */
    suspend fun test(key: String): String? = when (detect(key)) {
        "Gemini" -> GeminiProbe.test(key)
        "Grok (xAI)" -> GrokProbe.test(key)
        "OpenRouter" -> OpenRouterProbe.test(key)
        else -> "Unrecognized key format"
    }
}
