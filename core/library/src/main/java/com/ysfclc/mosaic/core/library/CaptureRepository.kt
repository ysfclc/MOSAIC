package com.ysfclc.mosaic.core.library

import android.content.Context
import androidx.room.withTransaction
import com.ysfclc.mosaic.core.persistence.CaptureRecordEntity
import com.ysfclc.mosaic.core.persistence.MosaicDatabase
import com.ysfclc.mosaic.core.persistence.MosaicDatabaseProvider
import com.ysfclc.mosaic.core.persistence.SafeMediaLocatorPolicy
import kotlinx.coroutines.flow.Flow
import java.net.URI
import java.util.UUID

enum class CaptureInputKind { SHARE_TEXT, SHARE_URL }
enum class CaptureStatus { NEEDS_REVIEW, DISMISSED }
enum class CaptureClassification { WEB_RESOURCE, UNCLASSIFIED }

class CaptureRepository(
    context: Context,
    private val database: MosaicDatabase = MosaicDatabaseProvider.get(context.applicationContext),
) {
    fun observeNeedsReview(): Flow<List<CaptureRecordEntity>> =
        database.captures().observeNeedsReview()

    suspend fun receiveSharedText(
        sharedText: String,
        sourcePackage: String? = null,
        nowEpochMs: Long = System.currentTimeMillis(),
    ): CaptureRecordEntity {
        require(sharedText.isNotBlank()) { "Shared text cannot be blank." }
        require(sharedText.length <= MAX_CAPTURE_LENGTH) { "Shared text is too large to capture." }

        val extracted = URL_PATTERN.find(sharedText)?.value?.trimEnd('.', ',', ')', ']', '}', '!')
        val parsed = extracted?.let { runCatching { URI(it) }.getOrNull() }
        val safeUrl = extracted?.takeIf { SafeMediaLocatorPolicy.isSafe(it) && parsed?.scheme.equals("https", ignoreCase = true) }
        val hasUrl = extracted != null
        val rawText = if (hasUrl && safeUrl == null) {
            sharedText.replace(extracted!!, "[link omitted: URL contains unsupported or ephemeral data]")
        } else {
            sharedText
        }.take(MAX_CAPTURE_LENGTH)

        val classification = if (safeUrl != null) CaptureClassification.WEB_RESOURCE else CaptureClassification.UNCLASSIFIED
        val reason = when {
            safeUrl != null -> "HTTPS link detected. Confirm the destination before saving it."
            hasUrl -> "A link was detected but was not persisted because its URL contains unsupported or ephemeral data. Review the shared text."
            else -> "No supported media destination was detected. Review the text and choose what to do next."
        }

        return database.withTransaction {
            val existing = safeUrl?.let { database.captures().findNeedsReviewByUrl(it) }
            if (existing != null) return@withTransaction existing

            CaptureRecordEntity(
                captureId = UUID.randomUUID().toString(),
                inputKind = if (safeUrl != null) CaptureInputKind.SHARE_URL.name else CaptureInputKind.SHARE_TEXT.name,
                rawText = rawText,
                candidateUrl = safeUrl,
                mimeType = null,
                displayName = null,
                status = CaptureStatus.NEEDS_REVIEW.name,
                classification = classification.name,
                confidence = if (safeUrl != null) 0.96f else null,
                classificationReason = reason,
                sourcePackage = sourcePackage?.takeIf { it.isNotBlank() },
                createdAtEpochMs = nowEpochMs,
                updatedAtEpochMs = nowEpochMs,
            ).also { database.captures().insert(it) }
        }
    }

    suspend fun dismiss(captureId: String, nowEpochMs: Long = System.currentTimeMillis()): Boolean =
        database.captures().updateReviewStatus(
            captureId = captureId,
            status = CaptureStatus.DISMISSED.name,
            updatedAtEpochMs = nowEpochMs,
        ) == 1

    private companion object {
        const val MAX_CAPTURE_LENGTH = 16_384
        val URL_PATTERN = Regex("https?://[^\\s<>\\\"']+", RegexOption.IGNORE_CASE)
    }
}
