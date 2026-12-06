import json
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
PERSISTENCE = ROOT / "core/persistence/src/main/java/com/ysfclc/mosaic/core/persistence"


class RoomMigrationContractTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.database = (PERSISTENCE / "MosaicDatabase.kt").read_text(encoding="utf-8")
        cls.entities = (PERSISTENCE / "LibraryEntities.kt").read_text(encoding="utf-8")
        cls.build = (ROOT / "core/persistence/build.gradle.kts").read_text(encoding="utf-8")
        cls.capture_entities = (PERSISTENCE / "CaptureEntities.kt").read_text(encoding="utf-8")
        cls.capture_dao = (PERSISTENCE / "CaptureRecordDao.kt").read_text(encoding="utf-8")

    def test_database_version_and_schema_export_are_explicit(self):
        self.assertIn("version = 2", self.database)
        self.assertIn("Migration(1, 2)", self.database)
        self.assertIn(".addMigrations(MIGRATION_1_2)", self.database)
        self.assertIn("exportSchema = true", self.database)
        self.assertIn('arg("room.schemaLocation", "$projectDir/schemas")', self.build)
        self.assertNotIn("fallbackToDestructiveMigration", self.database)

    def test_capture_queue_is_a_first_class_room_entity(self):
        self.assertIn("CaptureRecordEntity::class", self.database)
        self.assertIn("abstract fun captures(): CaptureRecordDao", self.database)
        self.assertIn('tableName = "capture_records"', self.capture_entities)
        self.assertIn('Index(value = ["status", "createdAtEpochMs"])', self.capture_entities)
        self.assertIn("findNeedsReviewByUrl", self.capture_dao)
        self.assertIn("status = 'NEEDS_REVIEW'", self.capture_dao)

    def test_v1_to_v2_migration_preserves_existing_rows_and_adds_capture_table(self):
        self.assertIn("CREATE TABLE IF NOT EXISTS capture_records", self.database)
        self.assertIn("index_capture_records_status_createdAtEpochMs", self.database)
        self.assertNotIn("DROP TABLE", self.database)
        self.assertNotIn("fallbackToDestructiveMigration", self.database)

    def test_v1_entity_set_is_registered(self):
        expected = {
            "MediaItemEntity", "MediaLocationEntity", "MediaCollectionEntity",
            "MediaCollectionItemEntity", "PlaybackHistoryEntity",
            "PlaybackQueueStateEntity", "PlaybackQueueEntryEntity",
            "PlaybackTimerStateEntity", "MigrationMarkerEntity",
        }
        registered = self.database.split("entities = [", 1)[1].split("]", 1)[0]
        for entity in expected:
            with self.subTest(entity=entity):
                self.assertIn(entity + "::class", registered)

    def test_media_identity_is_unique_per_source(self):
        entity = self.entities.split('tableName = "media_items"', 1)[1].split("data class MediaItemEntity", 1)[0]
        self.assertIn('Index(value = ["sourceId", "sourceItemId"], unique = true)', entity)

    def test_location_and_collection_relationships_cascade_with_parent(self):
        location = self.entities.split('tableName = "media_locations"', 1)[1].split("data class MediaLocationEntity", 1)[0]
        membership = self.entities.split('tableName = "media_collection_items"', 1)[1].split("data class MediaCollectionItemEntity", 1)[0]
        self.assertIn("onDelete = ForeignKey.CASCADE", location)
        self.assertEqual(membership.count("onDelete = ForeignKey.CASCADE"), 2)

    def test_history_and_queue_snapshots_survive_media_item_deletion(self):
        history = self.entities.split('tableName = "playback_history"', 1)[1].split("data class PlaybackHistoryEntity", 1)[0]
        queue = self.entities.split('tableName = "playback_queue_entries"', 1)[1].split("data class PlaybackQueueEntryEntity", 1)[0]
        self.assertIn("onDelete = ForeignKey.SET_NULL", history)
        self.assertIn("onDelete = ForeignKey.SET_NULL", queue)

    def test_generated_room_v1_schema_matches_registered_entities_and_relationships(self):
        schema_path = ROOT / "core/persistence/schemas/com.ysfclc.mosaic.core.persistence.MosaicDatabase/1.json"
        if not schema_path.is_file():
            self.skipTest("The first direct build generates and checks in the Room schema after Gradle compilation.")
        schema = json.loads(schema_path.read_text(encoding="utf-8"))
        database = schema["database"]
        self.assertEqual(schema["formatVersion"], 1)
        self.assertEqual(database["version"], 1)
        self.assertEqual(database["identityHash"], "e699d4c9bfc9c75101010c245f07c951")
        entities = {entity["tableName"]: entity for entity in database["entities"]}
        self.assertEqual(set(entities), {
            "media_items", "media_locations", "media_collections",
            "media_collection_items", "playback_history",
            "playback_queue_state", "playback_queue_entries",
            "playback_timer_state", "migration_markers",
        })
        media_indexes = entities["media_items"]["indices"]
        self.assertTrue(any(
            index["unique"] and index["columnNames"] == ["sourceId", "sourceItemId"]
            for index in media_indexes
        ))
        self.assertEqual(entities["media_locations"]["foreignKeys"][0]["onDelete"], "CASCADE")
        self.assertEqual(
            {fk["onDelete"] for fk in entities["media_collection_items"]["foreignKeys"]},
            {"CASCADE"},
        )
        self.assertEqual(entities["playback_history"]["foreignKeys"][0]["onDelete"], "SET NULL")
        self.assertEqual(entities["playback_queue_entries"]["foreignKeys"][0]["onDelete"], "SET NULL")

    def test_generated_room_v2_schema_contains_durable_capture_records(self):
        schema_path = ROOT / "core/persistence/schemas/com.ysfclc.mosaic.core.persistence.MosaicDatabase/2.json"
        if not schema_path.is_file():
            self.fail("Room v2 schema must be checked in with the Capture migration.")
        schema = json.loads(schema_path.read_text(encoding="utf-8"))
        database = schema["database"]
        self.assertEqual(schema["formatVersion"], 1)
        self.assertEqual(database["version"], 2)
        self.assertEqual(database["identityHash"], "0bc91308f221ea1931cb10056ec56cb7")
        entities = {entity["tableName"]: entity for entity in database["entities"]}
        self.assertEqual(set(entities), {
            "media_items", "media_locations", "media_collections",
            "media_collection_items", "playback_history",
            "playback_queue_state", "playback_queue_entries",
            "playback_timer_state", "migration_markers", "capture_records",
        })
        capture = entities["capture_records"]
        self.assertEqual(
            {field["fieldPath"] for field in capture["fields"]},
            {
                "captureId", "inputKind", "rawText", "candidateUrl", "mimeType",
                "displayName", "status", "classification", "confidence",
                "classificationReason", "sourcePackage", "createdAtEpochMs", "updatedAtEpochMs",
            },
        )
        self.assertEqual(
            {index["name"] for index in capture["indices"]},
            {"index_capture_records_status_createdAtEpochMs", "index_capture_records_inputKind"},
        )

    def test_queue_state_and_timer_are_first_class_persistent_entities(self):
        self.assertIn("PlaybackQueueStateEntity::class", self.database)
        self.assertIn("PlaybackQueueEntryEntity::class", self.database)
        self.assertIn("PlaybackTimerStateEntity::class", self.database)
        self.assertIn("abstract fun playbackQueue(): PlaybackQueueDao", self.database)
        self.assertIn("abstract fun playbackTimer(): PlaybackTimerDao", self.database)


if __name__ == "__main__":
    unittest.main()
