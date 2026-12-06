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

        val matches = URL_PATTERN.findAll(sharedText).toList()
        val sanitizedUrls = matches.map { match ->
            match.value.trimEnd('.', ',', ')', ']', '}', '!')
                .let { raw -> raw to sanitizeHttpsUrl(raw) }
        }
        val safeUrls = sanitizedUrls.mapNotNull { (_, result) ->
            (result as? UrlSanitization.Safe)?.value
        }
        val hasUrl = matches.isNotEmpty()

        // Sanitize every detected URL before persisting the original share context.
        // A single unsafe URL must not leak through merely because another URL was first.
        val rawText = buildString {
            var cursor = 0
            matches.forEachIndexed { index, match ->
                val rawMatch = match.value
                val rawUrl = sanitizedUrls[index].first
                val punctuation = rawMatch.substring(rawUrl.length)
                append(sharedText.substring(cursor, match.range.first))
                when (val result = sanitizedUrls[index].second) {
                    is UrlSanitization.Safe -> append(result.value)
                    is UrlSanitization.Rejected -> append(OMITTED_LINK)
                }
                append(punctuation)
                cursor = match.range.last + 1
            }
            append(sharedText.substring(cursor))
        }.take(MAX_CAPTURE_LENGTH)

        // The current review model has one actionable destination. Multiple links remain
        // intact as sanitized context, but require manual review rather than choosing one.
        val safeUrl = safeUrls.singleOrNull()?.takeIf { sanitizedUrls.size == 1 && sanitizedUrls.single().second is UrlSanitization.Safe }
        val rejectedAny = sanitizedUrls.any { it.second is UrlSanitization.Rejected }
        val classification = if (safeUrl != null) CaptureClassification.WEB_RESOURCE else CaptureClassification.UNCLASSIFIED
        val reason = when {
            sanitizedUrls.size > 1 -> "Multiple links were shared. Review the preserved context and choose a destination manually."
            rejectedAny -> "A link was detected but was not persisted because it contains an unsupported scheme, credentials, or sensitive parameters. Review the shared text."
            safeUrl != null -> "HTTPS link detected. Confirm the destination before saving it."
            else -> "No supported media destination was detected. Review the text and choose what to do next."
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
        const val OMITTED_LINK = "[link omitted: URL contains unsupported or sensitive data]"
        val URL_PATTERN = Regex("https?://[^\\s<>\\\"']+", RegexOption.IGNORE_CASE)
    }
}
