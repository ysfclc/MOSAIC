package com.ysfclc.mosaic

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.ysfclc.mosaic.core.library.CaptureClassification
import com.ysfclc.mosaic.core.library.CaptureRepository
import com.ysfclc.mosaic.core.library.CaptureStatus
import com.ysfclc.mosaic.core.persistence.MosaicDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CaptureRepositoryTest {
    @Test
    fun safeSharedLinkIsPersistedForReviewAndDuplicatePendingLinkIsNotDuplicated() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = Room.inMemoryDatabaseBuilder(context, MosaicDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repository = CaptureRepository(context, database)
            val first = repository.receiveSharedText(
                "A useful article https://example.org/article",
                sourcePackage = "com.example.source",
                nowEpochMs = 10_000L,
            )
            val duplicate = repository.receiveSharedText(
                "Another title for https://example.org/article",
                sourcePackage = "com.example.source",
                nowEpochMs = 11_000L,
            )

            assertEquals(first.captureId, duplicate.captureId)
            assertEquals("https://example.org/article", first.candidateUrl)
            assertEquals("SHARE_URL", first.inputKind)
            assertEquals(CaptureClassification.WEB_RESOURCE.name, first.classification)
            assertEquals(CaptureStatus.NEEDS_REVIEW.name, first.status)
            assertEquals("com.example.source", first.sourcePackage)
            assertEquals(1, repository.observeNeedsReview().first().size)
        } finally {
            database.close()
        }
    }

    @Test
    fun safeMediaQueryIsKeptWhileTrackingParametersAndFragmentAreRemoved() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = Room.inMemoryDatabaseBuilder(context, MosaicDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repository = CaptureRepository(context, database)
            val record = repository.receiveSharedText(
                "Watch https://www.youtube.com/watch?v=abc123&utm_source=share#t=45",
                nowEpochMs = 25_000L,
            )

            assertEquals("https://www.youtube.com/watch?v=abc123", record.candidateUrl)
            assertTrue(record.rawText.orEmpty().contains("https://www.youtube.com/watch?v=abc123"))
            assertFalse(record.rawText.orEmpty().contains("utm_source"))
            assertFalse(record.rawText.orEmpty().contains("#t=45"))
        } finally {
            database.close()
        }
    }

    @Test
    fun ephemeralUrlIsRedactedAndNeverStoredAsCandidateOrRawText() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = Room.inMemoryDatabaseBuilder(context, MosaicDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repository = CaptureRepository(context, database)
            val record = repository.receiveSharedText(
                "Watch this https://example.org/watch?token=secret-value",
                nowEpochMs = 20_000L,
            )

            assertNull(record.candidateUrl)
            assertEquals("SHARE_URL", record.inputKind)
            assertEquals(CaptureClassification.UNCLASSIFIED.name, record.classification)
            assertFalse(record.rawText.orEmpty().contains("secret-value"))
            assertTrue(record.rawText.orEmpty().contains("[link omitted"))
            assertTrue(record.classificationReason.contains("sensitive parameters"))
        } finally {
            database.close()
        }
    }

    @Test
    fun everyUrlIsSanitizedAndMultipleDestinationsRemainManualReviewOnly() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = Room.inMemoryDatabaseBuilder(context, MosaicDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repository = CaptureRepository(context, database)
            val record = repository.receiveSharedText(
                "Read https://example.org/article and then https://private.example/download?X-Amz-Signature=secret-value.",
                nowEpochMs = 27_000L,
            )

            assertNull(record.candidateUrl)
            assertEquals(CaptureClassification.UNCLASSIFIED.name, record.classification)
            assertTrue(record.rawText.orEmpty().contains("https://example.org/article"))
            assertTrue(record.rawText.orEmpty().contains("[link omitted"))
            assertFalse(record.rawText.orEmpty().contains("secret-value"))
            assertTrue(record.classificationReason.contains("Multiple links"))
        } finally {
            database.close()
        }
    }

    @Test
    fun dismissRemovesRecordFromPendingQueueWithoutDeletingItsAuditRow() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = Room.inMemoryDatabaseBuilder(context, MosaicDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repository = CaptureRepository(context, database)
            val record = repository.receiveSharedText("plain text to review", nowEpochMs = 30_000L)

            assertTrue(repository.dismiss(record.captureId, nowEpochMs = 31_000L))
            assertTrue(repository.observeNeedsReview().first().isEmpty())
            assertNotNull(database.captures().findById(record.captureId))
            assertEquals(CaptureStatus.DISMISSED.name, database.captures().findById(record.captureId)?.status)
        } finally {
            database.close()
        }
    }
}
