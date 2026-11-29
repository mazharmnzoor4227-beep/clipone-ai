package com.clipone.app.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "clips")
data class ClipEntity(
    @PrimaryKey val id: String,
    val jobId: String,
    val sourceLabel: String,
    val hookTitle: String,
    val filePath: String,
    val thumbnailPath: String?,
    val durationMs: Long,
    val score: Int,
    val platform: String,
    val layoutName: String,
    val captionTemplate: String,
    val createdAt: Long
)

@Entity(tableName = "jobs")
data class JobEntity(
    @PrimaryKey val id: String,
    val sourceLabel: String,
    val status: String,
    val step: String,
    val progress: Int,
    val durationSec: Int,
    val platform: String,
    val layoutName: String,
    val captionTemplate: String,
    val createdAt: Long
)
