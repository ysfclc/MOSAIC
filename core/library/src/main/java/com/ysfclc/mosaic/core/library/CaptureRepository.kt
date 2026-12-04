package com.ysfclc.mosaic.core.library

import android.content.Context
import androidx.room.withTransaction
import com.ysfclc.mosaic.core.persistence.CaptureRecordEntity
import com.ysfclc.mosaic.core.persistence.MosaicDatabase
import com.ysfclc.mosaic.core.persistence.MosaicDatabaseProvider
import kotlinx.coroutines.flow.Flow
import java.net.URI
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.util.Locale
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
        val sanitized = extracted?.let(::sanitizeHttpsUrl)
        val safeUrl = (sanitized as? UrlSanitization.Safe)?.value
        val hasUrl = extracted != null
        val rawText = when (sanitized) {
            is UrlSanitization.Safe -> sharedText.replace(extracted!!, safeUrl!!)
            is UrlSanitization.Rejected -> sharedText.replace(
                extracted!!,
                "[link omitted: URL contains unsupported or sensitive data]",
            )
            null -> sharedText
        }.take(MAX_CAPTURE_LENGTH)

        val classification = if (safeUrl != null) CaptureClassification.WEB_RESOURCE else CaptureClassification.UNCLASSIFIED
        val reason = when (sanitized) {
            is UrlSanitization.Safe -> "HTTPS link detected. Confirm the destination before saving it."
            is UrlSanitization.Rejected -> "A link was detected but was not persisted because it contains an unsupported scheme, credentials, or sensitive parameters. Review the shared text."
            null -> "No supported media destination was detected. Review the text and choose what to do next."
        }

        return database.withTransaction {
            val existing = safeUrl?.let { database.captures().findNeedsReviewByUrl(it) }
            if (existing != null) return@withTransaction existing

            CaptureRecordEntity(
                captureId = UUID.randomUUID().toString(),
                inputKind = if (hasUrl) CaptureInputKind.SHARE_URL.name else CaptureInputKind.SHARE_TEXT.name,
                rawText = rawText,
                candidateUrl = safeUrl,
                mimeType = null,
                displayName = null,
                status = CaptureStatus.NEEDS_REVIEW.name,
                classification = classification.name,
                confidence = null,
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

    private sealed interface UrlSanitization {
        data class Safe(val value: String) : UrlSanitization
        data object Rejected : UrlSanitization
    }

    private fun sanitizeHttpsUrl(raw: String): UrlSanitization {
        val uri = runCatching { URI(raw) }.getOrNull() ?: return UrlSanitization.Rejected
        if (!uri.scheme.equals("https", ignoreCase = true) ||
            uri.host.isNullOrBlank() ||
            uri.rawUserInfo != null ||
            (uri.port != -1 && uri.port !in 1..65535)
        ) return UrlSanitization.Rejected

        val queryParts = uri.rawQuery?.split('&').orEmpty().filter { it.isNotBlank() }
        if (queryParts.any { isSensitiveParameter(it.substringBefore('=')) }) {
            return UrlSanitization.Rejected
        }
        val retainedQuery = queryParts.filterNot { isTrackingParameter(it.substringBefore('=')) }
        val path = uri.rawPath?.ifBlank { "/" } ?: "/"
        val normalized = buildString {
            append("https://")
            append(uri.rawAuthority)
            append(path)
            if (retainedQuery.isNotEmpty()) {
                append('?')
                append(retainedQuery.joinToString("&"))
            }
        }
        return UrlSanitization.Safe(normalized)
    }

    private fun isSensitiveParameter(rawName: String): Boolean {
        val name = runCatching {
            URLDecoder.decode(rawName, StandardCharsets.UTF_8.name())
        }.getOrDefault(rawName).lowercase(Locale.ROOT)
        return name.startsWith("x-amz-") ||
            name.startsWith("x-goog-") ||
            name.contains("token") ||
            name.contains("secret") ||
            name.contains("signature") ||
            name.contains("credential") ||
            name.contains("password") ||
            name.contains("session") ||
            name.contains("apikey") ||
            name.contains("api_key") ||
            name.contains("api-key") ||
            name.contains("accesskey") ||
            name.contains("access_key") ||
            name.contains("access-key") ||
            name.startsWith("auth") ||
            name == "code" ||
            name == "sig" ||
            name == "key"
    }

    private fun isTrackingParameter(rawName: String): Boolean {
        val name = runCatching {
            URLDecoder.decode(rawName, StandardCharsets.UTF_8.name())
        }.getOrDefault(rawName).lowercase(Locale.ROOT)
        return name.startsWith("utm_") ||
            name in setOf("fbclid", "gclid", "dclid", "msclkid", "mc_cid", "mc_eid", "ref_src")
    }

    private companion object {
        const val MAX_CAPTURE_LENGTH = 16_384
        val URL_PATTERN = Regex("https?://[^\\s<>\\\"']+", RegexOption.IGNORE_CASE)
    }
}
