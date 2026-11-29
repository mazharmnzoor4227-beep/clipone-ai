package com.clipone.app.data.api

import com.google.gson.annotations.SerializedName

data class JobRequest(
    @SerializedName("source_url") val sourceUrl: String? = null,
    @SerializedName("duration_sec") val durationSec: Int,
    @SerializedName("frame") val frame: String,
    @SerializedName("layout") val layout: String,
    @SerializedName("caption_template") val captionTemplate: String,
    @SerializedName("hook_title") val hookTitle: Boolean = true,
    @SerializedName("remove_silence") val removeSilence: Boolean = false,
    @SerializedName("live") val live: Boolean = false,
    @SerializedName("ai_key") val aiKey: String? = null
)

data class JobAccepted(@SerializedName("job_id") val jobId: String)

data class JobStatus(
    @SerializedName("job_id") val jobId: String,
    val status: String, // queued | running | done | failed | canceled
    val step: String,
    val progress: Int,
    val error: String? = null
)

data class ClipOut(
    val id: String,
    @SerializedName("hook_title") val hookTitle: String,
    val duration: Double,
    val score: Int,
    @SerializedName("file_url") val fileUrl: String,
    @SerializedName("thumb_url") val thumbUrl: String?
)

data class ClipsResponse(
    @SerializedName("job_id") val jobId: String,
    val clips: List<ClipOut>
)

data class UploadAccepted(@SerializedName("file_id") val fileId: String)
