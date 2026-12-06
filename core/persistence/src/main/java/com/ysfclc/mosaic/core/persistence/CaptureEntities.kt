package com.ysfclc.mosaic.core.persistence

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "capture_records",
    indices = [
        Index(value = ["status", "createdAtEpochMs"]),
        Index(value = ["inputKind"]),
    ],
)
data class CaptureRecordEntity(
    @PrimaryKey val captureId: String,
    val inputKind: String,
    val rawText: String?,
    val candidateUrl: String?,
    val mimeType: String?,
    val displayName: String?,
    val status: String,
    val classification: String,
    val confidence: Float?,
    val classificationReason: String,
    val sourcePackage: String?,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
)
