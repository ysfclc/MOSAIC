package com.ysfclc.mosaic.core.persistence

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CaptureRecordDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(record: CaptureRecordEntity)

    @Query("SELECT * FROM capture_records WHERE status = 'NEEDS_REVIEW' ORDER BY createdAtEpochMs DESC")
    fun observeNeedsReview(): Flow<List<CaptureRecordEntity>>

    @Query("SELECT * FROM capture_records WHERE captureId = :captureId LIMIT 1")
    suspend fun findById(captureId: String): CaptureRecordEntity?

    @Query("SELECT * FROM capture_records WHERE candidateUrl = :url AND status = 'NEEDS_REVIEW' LIMIT 1")
    suspend fun findNeedsReviewByUrl(url: String): CaptureRecordEntity?

    @Query("UPDATE capture_records SET status = :status, updatedAtEpochMs = :updatedAtEpochMs WHERE captureId = :captureId AND status = 'NEEDS_REVIEW'")
    suspend fun updateReviewStatus(captureId: String, status: String, updatedAtEpochMs: Long): Int

    @Query("DELETE FROM capture_records WHERE captureId = :captureId")
    suspend fun delete(captureId: String)
}
