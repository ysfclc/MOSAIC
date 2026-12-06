package com.ysfclc.mosaic.core.persistence

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        MediaItemEntity::class,
        MediaLocationEntity::class,
        MediaCollectionEntity::class,
        MediaCollectionItemEntity::class,
        PlaybackHistoryEntity::class,
        PlaybackQueueStateEntity::class,
        PlaybackQueueEntryEntity::class,
        PlaybackTimerStateEntity::class,
        MigrationMarkerEntity::class,
        CaptureRecordEntity::class,
    ],
    version = 2,
    exportSchema = true,
)
abstract class MosaicDatabase : RoomDatabase() {
    abstract fun mediaItems(): MediaItemDao
    abstract fun mediaLocations(): MediaLocationDao
    abstract fun collections(): MediaCollectionDao
    abstract fun playbackHistory(): PlaybackHistoryDao
    abstract fun playbackQueue(): PlaybackQueueDao
    abstract fun playbackTimer(): PlaybackTimerDao
    abstract fun migrationMarkers(): MigrationMarkerDao
    abstract fun captures(): CaptureRecordDao
}

object MosaicDatabaseProvider {
    @Volatile
    private var instance: MosaicDatabase? = null

    fun get(context: Context): MosaicDatabase =
        instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                MosaicDatabase::class.java,
                DATABASE_NAME,
            ).addMigrations(MIGRATION_1_2).build().also { instance = it }
        }

    private const val DATABASE_NAME = "mosaic-library.db"

    private val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL(
                "CREATE TABLE IF NOT EXISTS capture_records (" +
                    "captureId TEXT NOT NULL PRIMARY KEY, " +
                    "inputKind TEXT NOT NULL, rawText TEXT, candidateUrl TEXT, " +
                    "mimeType TEXT, displayName TEXT, status TEXT NOT NULL, " +
                    "classification TEXT NOT NULL, confidence REAL, " +
                    "classificationReason TEXT NOT NULL, sourcePackage TEXT, " +
                    "createdAtEpochMs INTEGER NOT NULL, updatedAtEpochMs INTEGER NOT NULL)",
            )
            database.execSQL("CREATE INDEX IF NOT EXISTS index_capture_records_status_createdAtEpochMs ON capture_records(status, createdAtEpochMs)")
            database.execSQL("CREATE INDEX IF NOT EXISTS index_capture_records_inputKind ON capture_records(inputKind)")
        }
    }
}
