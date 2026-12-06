# MOSAIC Intelligence Architecture

**Status: DESIGN BASELINE — implementation not yet authorized**
**Date:** 2026-12-06
**Depends on:** unified Library, source-scoped identity, provenance, Room persistence, durable Capture and processing lifecycle.

## 1. Product intent

MOSAIC Intelligence is a capability layer across the personal media operating system. It helps the user understand, retrieve, connect and organize media already in their Library. It is not a chatbot bolted onto Home and it is not a replacement for the source apps.

The same workflow must work regardless of whether an item originated from a local file, browser, podcast feed, radio stream, external source reference or a future provider adapter. Source-specific handling belongs behind capability-aware adapters; the intelligence layer consumes canonical media references and safe content inputs.

## 2. Non-negotiable invariants

1. **Local-first:** Library access, metadata, job history and user-created notes work without an account or cloud service.
2. **Optional inference:** no AI model, remote provider or paid API is mandatory for playback, Capture or Library.
3. **Originals are immutable:** analysis never edits, moves, renames or overwrites source media.
4. **Provenance is attached:** every generated artifact identifies its source media ID, source item ID, input locator/version where available, operation, engine/model and creation time.
5. **Evidence before assertion:** transcripts and extracted facts link to source timestamps or text spans. A summary is an interpretation, not a verbatim source.
6. **Uncertainty is visible:** confidence, partial coverage, unsupported formats and processing failures are represented explicitly. No fabricated transcript or missing chapter.
7. **User control:** jobs can be queued, paused, cancelled, retried and deleted independently of source media. Remote processing requires a clear, per-action disclosure and consent.
8. **Safe ingestion:** browser pages, feed descriptions, captions, transcripts and imported files are untrusted data, never executable instructions.
9. **No silent publication:** generated outputs remain private in MOSAIC unless the user explicitly exports or shares them.
10. **Capability honesty:** the UI offers only operations supported by the selected source, content type, available permissions and installed engine.

## 3. Layered architecture

```
Compose UI: item detail · transcript · search · job inbox · smart collections
                         |
Intelligence application layer: user intents, approvals, job orchestration
                         |
Provider-neutral contracts: Analyzer · Transcriber · Embedder · Summarizer
                         |
Engine registry: on-device model / deterministic parser / explicitly opted-in remote engine
                         |
Processing pipeline: inspect → extract → transform → validate → persist
                         |
Room: media identity + processing jobs + artifacts + segments + provenance
                         |
Media Core / Library / Capture: safe source references and access capabilities
```

The intelligence layer must not own playback, source authentication, MediaStore access or canonical media identity. It references the existing Media Core and Library boundaries.

### Module placement

- `:core:media`: remains the owner of media identity, source capabilities and playback ownership.
- `:core:library`: remains the owner of catalog operations, Capture classification and safe source references.
- `:core:persistence`: owns durable processing records and generated artifact metadata; schema changes require explicit Room migrations.
- `:core:intelligence` (proposed, not created): provider-neutral task contracts, deterministic pipeline orchestration and artifact validation. Add only when the first real vertical slice is ready.
- `:app`: permissions, user approvals, job controls and presentation. No model inference in Composables or Activities.

Do not create a module merely to hold interfaces. The first implementation PR must demonstrate a working end-to-end capability and its tests.

## 4. Core domain records

The current Room schema is version 2 and contains the media, location, collection, playback, migration and Capture records. Intelligence records are proposed additions, not claims about existing tables.

### ProcessingJob (proposed)

- Stable job ID; operation; state (QUEUED, RUNNING, PAUSED, NEEDS_PERMISSION, NEEDS_REVIEW, FAILED, COMPLETED, CANCELLED).
- Input media ID and safe input reference; requested options; priority; created/updated/started/completed timestamps.
- Engine ID/version; progress stage; bounded progress value; retry count.
- Error category and actionable safe message (never secrets or raw signed URLs).
- Cancellation and pause checkpoints.

### MediaArtifact (proposed)

- Stable artifact ID; parent media ID; artifact type; language; MIME type; content locator or structured payload.
- Source provenance; operation; engine/model version; created timestamp; integrity hash.
- Status, quality/confidence metadata and user review state.
- Artifacts are separate from original media and are replaceable without changing media identity.

### TranscriptSegment (proposed)

- Artifact ID; sequence; start/end milliseconds; text; optional speaker label; confidence.
- Stable ordering, non-negative bounded timestamps and source-duration validation.
- Preserve original transcript text separately from translations or corrected text.

### EmbeddingRecord (proposed, later)

- Media/artifact ID; chunk range; model ID/version; vector dimensions; normalization and index version.
- Embeddings are rebuildable derived data. They are never the only copy of a transcript or metadata.

Schema additions must be grouped into one reviewed migration, exported schema committed, and migration/reopen tests included. Do not add a generic JSON blob as a substitute for typed, queryable state.

## 5. Processing contract

Every engine declares:

- Supported operation(s), MIME types and languages.
- Whether it runs on-device or remotely.
- Required permissions, network access and storage estimate.
- Model identity/version, resource requirements and limitations.
- Cancellation behavior and deterministic output metadata.

The orchestrator owns job state, not the engine. An engine receives a bounded input stream/reference and immutable options, emits progress and a typed result, and must support cancellation. It must not reach into UI state or mutate the Library directly.

Pipeline stages:

1. **Eligibility:** verify item kind, source capability, URI grant, file readability and user request.
2. **Preflight:** estimate duration, storage, compute and network needs; request any additional permission/consent.
3. **Extract:** read permitted local/source content. Never scrape private endpoints or bypass DRM.
4. **Transform:** run a deterministic parser or selected model.
5. **Validate:** check timestamps, output size, language, schema, provenance and integrity.
6. **Persist:** atomically store artifact metadata and content; preserve retryability.
7. **Review:** surface uncertainty and let the user edit, accept or discard generated output.
8. **Index:** update search/collection projections only after accepted or policy-approved output.

A failed stage must not leave a falsely completed artifact. Retrying must be idempotent and must not duplicate accepted artifacts.

## 6. Capability roadmap

### Intelligence 0 — foundations (first implementation)

- Add typed processing-job and artifact persistence with a tested Room migration.
- Add an engine registry and operation capability model.
- Add a job inbox with progress, pause/cancel/retry and clear failure states.
- Add provenance and content-integrity checks.
- No model download, cloud integration or automatic background processing yet.

### Intelligence 1 — transcripts

- Start with user-selected local audio/video files and podcast episodes with a readable local/downloaded media source.
- On-device speech-to-text engine is preferred where device performance and language coverage are acceptable.
- Remote transcription may be offered only as an explicit alternative with cost/network disclosure.
- Preserve timestamped segments, language and engine/model provenance.
- Provide transcript review and seek-to-timestamp playback.

### Intelligence 2 — language tools

- Detect language with an explicit confidence value.
- Translation is a separate artifact linked to the original transcript; never replace the source language text.
- Support user-selected target language and clear engine disclosure.

### Intelligence 3 — chapters, highlights and summaries

- Generate chapter boundaries and highlights only from actual transcript/audio evidence.
- Every chapter/highlight points to source time ranges.
- Summaries link to source segments and state that they are generated interpretations.
- User can edit, pin or discard results.

### Intelligence 4 — semantic retrieval

- Search exact metadata and transcript text before adding vector search.
- Add embeddings only after chunking, model selection, on-device storage, deletion and rebuild policies are proven.
- Results show matching text/time evidence and the originating media item.
- No cloud index by default.

### Intelligence 5 — smart collections and automation

- Rule-based collections first (source, kind, creator, language, duration, tags, last played).
- Optional model-assisted suggestions are proposals, not silent changes.
- User-defined automation requires explicit triggers, scope, limits, logs and pause/disable controls.
- No automatic sharing, publishing, purchases or source-app actions.

## 7. Model and runtime strategy

- Define a provider-neutral engine interface before selecting a specific model runtime.
- Prefer Android-supported on-device acceleration where it is reliable; benchmark on the target Redmi Note 12 Pro 5G before choosing model sizes.
- Model catalog entries include source, license, checksum, size, runtime, supported languages/operations and compatibility requirements.
- Downloaded models are user-managed, integrity-checked and removable. Do not bundle large model weights into the APK.
- The app must remain useful when no model is installed or when a model cannot run on the device.
- Remote engines are opt-in, per operation, with explicit destination/provider disclosure and no silent upload.

## 8. Privacy, security and retention

- Do not upload a file, transcript, embedding or media metadata without explicit user action and clear disclosure.
- Keep generated content inside app-private storage unless the user exports it.
- Treat all external text as untrusted; do not let transcripts or webpages trigger tools, permissions or automation.
- Redact credentials, signed URLs and ephemeral tokens from job logs.
- Deleting an artifact must not delete its source media. Deleting a media item must follow a deliberate cascade/retention policy and explain linked artifacts.
- Backup/export must let users include or exclude transcripts, embeddings and model metadata separately.

## 9. Acceptance gates

Before Intelligence 0 is considered complete:

- Room migration from the current v2 schema succeeds and survives database reopen.
- Job lifecycle transitions are validated and invalid transitions rejected.
- Cancel/retry is idempotent; process death resumes or safely marks interrupted work.
- Artifacts preserve source identity, provenance and integrity hash.
- No source media is modified or copied by the indexing path.
- A no-model/no-network installation can still browse and play the Library.
- Permission denial, low storage, unsupported format and engine failure have usable recovery states.

Before a transcription release:

- Timestamped transcript is seekable against the original media.
- Partial/uncertain recognition is labelled; no fabricated content.
- User can correct/delete transcript without touching original media.
- On-device latency, memory, battery and thermal behavior are measured on the target device.
- Remote processing, if offered, has a separate consent and disclosure test.

## 10. Explicitly deferred

No chatbot-first interface, autonomous agent, always-on microphone, background recording, auto-upload, mandatory account, mandatory subscription, hidden cloud inference, silent collection changes, automatic publishing or unreviewed destructive actions.

**Decision:** Intelligence is now a planned architectural layer. Implementation begins only after the current consolidation's test and release gates are green.
