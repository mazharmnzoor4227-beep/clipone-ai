package com.clipone.app.logic

object Frames {
    data class Frame(val id: String, val label: String, val ratio: String, val width: Int, val height: Int, val fps: Int, val safeZone: String)
    val ALL = listOf(
        Frame("yt_shorts", "YouTube Shorts", "9:16", 1080, 1920, 30, "Captions above bottom UI; title inside top safe area"),
        Frame("ig_reels", "Instagram Reels", "9:16", 1080, 1920, 30, "Avoid right-side action buttons and bottom caption area"),
        Frame("tiktok", "TikTok", "9:16", 1080, 1920, 30, "Captions center-bottom but above TikTok UI"),
        Frame("facebook", "Facebook", "1:1", 1080, 1080, 30, "Captions lower third, no edge cropping"),
        Frame("yt_video", "YouTube Video", "16:9", 1920, 1080, 30, "Captions bottom center, standard subtitle margin")
    )
    fun byId(id: String) = ALL.first { it.id == id }
}

object Durations { val ALL = listOf(10, 15, 30, 60) }
