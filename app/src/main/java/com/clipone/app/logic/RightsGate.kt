package com.clipone.app.logic

/**
 * Rights rule: the app only processes videos the user owns or has permission
 * to clip. Uploads are the user's own file. Links to third-party platforms
 * require an explicit in-app confirmation and are metadata/allowed-API only:
 * no DRM, paywall, private video, or platform protection is ever bypassed.
 */
object RightsGate {
    private val linkHosts = listOf("youtube.com", "youtu.be", "twitch.tv", "facebook.com", "instagram.com", "tiktok.com")

    fun isUpload(uri: String) = uri.startsWith("content://") || uri.startsWith("file://")

    fun needsConfirmation(source: String): Boolean {
        val s = source.lowercase()
        return linkHosts.any { s.contains(it) }
    }

    const val CONFIRMATION_TITLE = "Do you have permission to clip this?"
    const val CONFIRMATION_BODY = "This looks like someone else's video. ClipOne AI only processes content you own or have permission to clip, and it will only use publicly permitted metadata. It never bypasses DRM, paywalls, private videos or platform protections."
}
