package com.clipone.app.logic

import android.content.Context
import android.net.Uri
import android.util.Log
import com.clipone.app.ClipOneApp
import com.clipone.app.data.api.ClipOut
import com.clipone.app.data.api.JobRequest
import com.clipone.app.data.db.ClipEntity
import com.clipone.app.data.db.JobEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.URL

/**
 * Runs one clip job end to end and keeps Room in sync so Library and
 * Processing screens both read the same state.
 */
class JobRunner(private val context: Context) {

    data class Progress(val step: String, val percent: Int, val done: Boolean, val error: String?)

    suspend fun start(
        sourceUri: String?,
        sourceUrl: String?,
        durationSec: Int,
        frameId: String,
        layoutId: String,
        captionId: String,
        hookTitle: Boolean,
        aiKey: String?
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val api = ClipOneApp.instance.api.api
            var sourceUrlArg: String? = sourceUrl
            val label = sourceUrl ?: "Uploaded video"

            // Upload path: user's own file goes to the worker first.
            if (sourceUri != null) {
                val local = copyToCache(Uri.parse(sourceUri))
                val up = ClipOneApp.instance.api.uploadVideoFile(local)
                sourceUrlArg = "uploaded://${up.fileId}"
                local.delete()
            }

            val accepted = api.createJob(
                JobRequest(
                    sourceUrl = sourceUrlArg,
                    durationSec = durationSec,
                    frame = frameId,
                    layout = layoutId,
                    captionTemplate = captionId,
                    hookTitle = hookTitle,
                    aiKey = aiKey
                )
            )

            ClipOneApp.instance.db.jobDao().upsert(
                JobEntity(accepted.jobId, label, "queued", "Reading link", 0, durationSec,
                    Frames.byId(frameId).label, layoutId, captionId, System.currentTimeMillis())
            )
            accepted.jobId
        }.onFailure { Log.e("JobRunner", "start failed", it) }
    }

    suspend fun poll(jobId: String): Progress = withContext(Dispatchers.IO) {
        val s = ClipOneApp.instance.api.api.jobStatus(jobId)
        ClipOneApp.instance.db.jobDao().upsert(
            ClipOneApp.instance.db.jobDao().byId(jobId)?.copy(
                status = s.status, step = s.step, progress = s.progress
            ) ?: return@withContext Progress("?", 0, false, "job missing")
        )
        Progress(s.step, s.progress, s.status == "done", s.error)
    }

    suspend fun fetchClips(jobId: String): List<ClipOut> = withContext(Dispatchers.IO) {
        val resp = ClipOneApp.instance.api.api.clips(jobId)
        val job = ClipOneApp.instance.db.jobDao().byId(jobId)
        val dir = File(context.filesDir, "clips").apply { mkdirs() }
        val out = mutableListOf<ClipOut>()
        for (c in resp.clips) {
            val file = downloadTo(URL(c.fileUrl), File(dir, "${c.id}.mp4"))
            val thumb = c.thumbUrl?.let { runCatching { downloadTo(URL(it), File(dir, "${c.id}.jpg")) }.getOrNull() }
            ClipOneApp.instance.db.clipDao().upsert(
                ClipEntity(
                    id = c.id, jobId = jobId,
                    sourceLabel = job?.sourceLabel ?: "",
                    hookTitle = c.hookTitle, filePath = file.absolutePath,
                    thumbnailPath = thumb?.absolutePath,
                    durationMs = (c.duration * 1000).toLong(), score = c.score,
                    platform = job?.platform ?: "", layoutName = job?.layoutName ?: "",
                    captionTemplate = job?.captionTemplate ?: "",
                    createdAt = System.currentTimeMillis()
                )
            )
            out.add(c)
        }
        out
    }

    suspend fun cancel(jobId: String) = withContext(Dispatchers.IO) {
        ClipOneApp.instance.db.jobDao().delete(jobId)
    }

    private fun copyToCache(uri: Uri): File {
        val dst = File(context.cacheDir, "upload_${System.currentTimeMillis()}.mp4")
        context.contentResolver.openInputStream(uri)?.use { ins ->
            dst.outputStream().use { ins.copyTo(it) }
        } ?: throw IllegalStateException("Could not read the selected video")
        return dst
    }

    private fun downloadTo(url: URL, dst: File): File {
        url.openConnection().getInputStream().use { ins -> dst.outputStream().use { ins.copyTo(it) } }
        return dst
    }
}
