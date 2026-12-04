# MOSAIC Product Experience & Capture Contract

Status: **Proposed implementation contract — review required before schema/UI implementation**
Base: `main` at `7d244c82122b90766acacbe7cc09938fa412a813`
Scope: product information architecture, semantic capture model, design tokens, component states, acceptance criteria.

This document is intentionally a product contract, not a claim that the listed UI or schema is implemented. It preserves the locked north star in [MOSAIC_PRODUCT_VISION.md](MOSAIC_PRODUCT_VISION.md).

## 1. Product goals and jobs

MOSAIC is a personal media operating system. Playback continuity is the centre; source discovery, library, browser and protection support that experience.

| User goal | Job to be done | Primary flow |
|---|---|---|
| Continue | Resume or control what is playing, regardless of the owner | Home → Now playing → Player controls |
| Discover | Open a source and understand what MOSAIC can genuinely do with it | Explore → Source → Open / play / delegate |
| Keep | Save a link, media item or supported file without losing its origin | Android Share / Open → Capture review → Library |
| Find | Retrieve an item and understand its source and availability | Library → Search / filter → Item |
| Protect | Understand and control browser/device filtering | Shield → Status / diagnostics / allowlist |
| Configure | Resolve permissions and privacy choices | Settings → Permission / source controls |

### Product constraints

- MOSAIC is not a clipboard manager, CRM, generic dashboard or generic local music player.
- A source tile or metadata preview is not evidence of playback support.
- MOSAIC-native, browser-owned and external-app playback are separate ownership modes.
- Only a media item with a valid playable locator and supported route may enter the native Media3 queue.
- Capture is a supporting path into the media experience, not the product's primary identity.

## 2. Semantic entity model

### 2.1 Entities and discriminators

The following is the proposed canonical model for new capture writes. Existing Room v1 tables are not silently reinterpreted.

| Entity | Discriminator | Required fields | Optional fields |
|---|---|---|---|
| `MediaItem` | `AUDIO`, `VIDEO`, `PODCAST_EPISODE`, `RADIO_STREAM`, `AUDIOBOOK` | `mediaId`, `sourceId`, `sourceItemId`, `kind`, `title`, `addedAt`, `updatedAt` | creator, collection, durationMs, mimeType, artworkUri, locations, availability |
| `WebResource` | `ARTICLE`, `WEB_PAGE` | `webResourceId`, canonical safe URL, `kind`, `capturedAt` | title, siteName, description, author, publishedAt, previewImageUri |
| `FileReference` | MIME-derived `AUDIO`, `VIDEO`, `IMAGE`, `DOCUMENT`, `OTHER` | `fileReferenceId`, SAF URI, MIME type, display name, `capturedAt`, grant state | sizeBytes, modifiedAt, availability |
| `CaptureRecord` | `SHARE_TEXT`, `SHARE_URL`, `SHARE_FILE`, `OPEN_FILE`, `BROWSER_SAVE` | `captureId`, inputKind, receivedAt, originSurface, safePayload, status | mimeType, classifierVersion, classificationKind, confidence, reviewReason, resolvedEntityType, resolvedEntityId, validationSummary |
| `UnclassifiedCapture` | `UNCLASSIFIED` classification result, not a media kind | captureId, safePayload, receivedAt, reason, review status | candidateTypes, confidence, classifierVersion |

`UnclassifiedCapture` is a review state of a CaptureRecord, not a destination media table and never a silent default.

### 2.2 Capture state machine

`RECEIVED → CLASSIFYING → NEEDS_REVIEW | VALIDATING → READY_TO_SAVE → SAVED`

Recoverable terminal/side states:

- `UNSUPPORTED`: preserve a reviewable record and explain why no supported entity can be created.
- `INVALID`: preserve safe input and field-level validation errors; provide a correction path.
- `DUPLICATE`: offer link-to-existing, keep-separate where identity permits, or cancel. Never overwrite silently.
- `FAILED`: retain safe input and retry capability; do not report success.

A capture can resolve to exactly one canonical entity. If a single share contains multiple independently identifiable items, it must be split into multiple CaptureRecords with a shared `batchId`; it must not be packed into one generic row.

### 2.3 Field types and validation

| Field | Type | Validation |
|---|---|---|
| IDs | Stable opaque string | Nonblank; generated once; immutable |
| `sourceId` / `sourceItemId` | String | Both required for provider-backed media; identity is source-scoped |
| `kind` | Closed enum | Must be explicitly recognised; unknown persisted values become review/migration errors, never AUDIO |
| URL | URI string | HTTPS unless a documented local SAF/content route applies; reject embedded credentials; strip fragments and ephemeral query tokens before durable storage |
| MIME type | Parsed MIME string | Normalise case/parameters; reject malformed values; use only as evidence, not sole proof of playable media |
| Duration | Long milliseconds | Null when unknown; if present, must be > 0 |
| Timestamp | Epoch milliseconds UTC | Nonnegative; source timestamps must be parsed with explicit timezone |
| Confidence | Decimal 0.0–1.0 | Null if classifier supplies no calibrated score; low confidence routes to review |
| SAF grant | Boolean + availability enum | Verify persisted read grant before declaring file available |
| Entity reference | Type + ID pair | Both present or both null; referenced row must exist and match declared type |

Do not persist signed URLs, credentials, authorization headers or ephemeral session tokens. When sanitization changes an input, record that sanitization occurred and explain the limitation where it affects future resolution. Keep user-owned original files untouched.

### 2.4 Relationships and provenance

- `CaptureRecord` has zero or one resolved entity until saved; after `SAVED`, it has exactly one typed reference.
- `MediaItem` has one source-scoped identity and one or more `MediaLocation` records, matching the existing library separation of identity and locator.
- `WebResource` has one canonical safe URL; repeated captures may link to the same resource while preserving separate capture events.
- `FileReference` points to a user-owned SAF/content URI and records whether its read grant remains valid.
- `CaptureRecord` stores origin surface, received time, classifier version, classification result, confidence/reason and user correction history.
- A user correction records old type, new type, actor=user, timestamp and reason; it does not rewrite the original capture event.
- A source-owned external playback session is a playback state, not automatically a MediaItem or CaptureRecord.

### 2.5 Room v1 compatibility and migration rule

The current Room v1 schema has nine tables. `media_items.kind` is a string and the current mapper silently maps unknown values to `MediaKind.AUDIO`. That behavior is not acceptable for new writes.

Before implementation:
1. Add a migration from v1 to the next schema version; no destructive migration fallback.
2. Add capture-event persistence and the minimal typed entity storage required by the agreed scope.
3. Replace silent enum coercion with an explicit parse result (`Known(kind)` / `Unknown(rawValue)`) and a recoverable review/diagnostic route.
4. Preserve unknown raw values and source provenance during migration. Do not relabel them AUDIO.
5. Read back migrated rows and verify identity, type, metadata and user state before switching readers.
6. Keep the existing nine-table v1 schema and migration tests as regression constraints.

Do not implement this migration until the actual existing schema JSON and all readers/writers have been inspected together.

## 3. Design system contract

### 3.1 Semantic color tokens

All components consume semantic tokens. No raw hex values in screen/component implementations.

| Token | Dark theme | Light theme | Use |
|---|---|---|---|
| `canvas` | `#0B0D12` | `#F6F5F2` | App background |
| `surface` | `#131720` | `#FFFFFF` | Main surfaces |
| `surfaceRaised` | `#1B2230` | `#FFFFFF` | Cards/sheets |
| `border` | `#2A3342` | `#E1E3E8` | Dividers/outlines |
| `textPrimary` | `#F4F2ED` | `#171A21` | Primary text |
| `textSecondary` | `#A7AFBC` | `#5E6673` | Supporting text |
| `textDisabled` | `#697383` | `#9299A4` | Disabled text |
| `accent` | `#B5A0FF` | `#6546C7` | Primary action/selection |
| `success` | `#72CDA0` | `#16794B` | Confirmed success |
| `warning` | `#E9BC70` | `#8A5700` | Caution/action needed |
| `danger` | `#ED8585` | `#B4232F` | Destructive/error |
| `info` | `#82B8E8` | `#245E91` | Neutral information |

These are initial design values. Contrast must be measured for every foreground/background pairing and adjusted before implementation acceptance; the table alone does not certify WCAG AA.

### 3.2 Typography, spacing and shape

- Typography roles: `display` 32/38, `title` 24/30, `body` 16/24, `label` 14/20, `caption` 12/16 sp. Use a restrained regular/medium/semibold weight set. Respect system font scaling.
- Spacing tokens: 4, 8, 12, 16, 24, 32, 48, 64 dp. Prefer 8 dp rhythm; use 4 dp only for tight internal alignment.
- Radius tokens: 8, 12, 18, 24, full.
- Elevation: flat, raised, floating. Prefer tonal surface separation over large shadows.
- Motion: 140 ms micro-feedback, 220 ms component transitions, 320 ms screen transitions; ease-out enter/ease-in exit; disable nonessential movement when reduced motion is requested.
- Z-order: base content, sticky controls, mini-player, navigation, modal sheet/dialog, system UI. No arbitrary per-screen z-index values.
- Layout breakpoints: compact <600 dp, medium 600–839 dp, expanded ≥840 dp. Reflow navigation and content; do not stretch phone layouts across tablets.
- Content width: reading surfaces target 68–72 characters; wide library surfaces use responsive columns and gutters.
- Density: comfortable by default; compact mode only for dense lists and only if row targets remain accessible.

## 4. Information architecture and screen states

| Destination | Goal and primary content | Empty | Loading | Error/recovery | Success/active |
|---|---|---|---|---|---|
| Home | Continue playback; show current owner and next useful action | Explain how to start a source | Stable skeletons for now-playing/recent content | Keep last-known state; retry affected source | Clear active playback/continue state |
| Explore | Find sources and see honest capability | Helpful source discovery, not fake metrics | Source skeletons | Per-source retry/open fallback | Source selected/opened with ownership label |
| Player | Control one active playback owner | No active item with route to Explore/Library | Artwork/metadata skeleton, buffering distinct from loading | Preserve context; explain unavailable controls | Playing/paused/ended with queue and owner |
| Library | Search, filter, organise and resume | Explain how to add media | Stable item skeletons | Keep query/filter; retry index/source | Item detail, bookmark, collection, resume |
| Capture review | Confirm uncertain shared content | No pending captures; concise confirmation | Classifying state with cancel/retry | Preserve safe input and explain fix | Saved entity with destination and provenance |
| Browser | Open pages and supported media | New page/search entry | Page progress without layout jump | Reload/back; preserve address | Page loaded; media handoff only when verified |
| Shield | Understand filtering status and diagnostics | Explain protection setup | Status skeleton | Explain VPN/permission conflict and recovery | Accurate enabled/disabled/protection state |
| Settings | Manage sources, permissions, privacy | N/A | Load current settings | Preserve selections; retry | Explicit saved confirmation |

Navigation: compact devices use one predictable bottom navigation model for Home, Explore, Library, Player and Shield. Browser is entered from Explore or source actions and uses normal back behavior. Medium/expanded windows may use a navigation rail/sidebar. No duplicate primary navigation models on the same window size.

## 5. Component inventory and interaction states

| Component | States and behavior |
|---|---|
| Primary/secondary/icon button | Default, pressed, focused, disabled, loading; consequence clear before destructive commit |
| Text/search field | Empty, focused, populated, invalid, disabled; label persists; errors associated to field |
| Tabs/navigation item | Selected, unselected, focused, disabled; consistent back behavior |
| Filter chip | Selected/unselected/focused/disabled; selected filters visible and removable |
| Media card/row | Default, playing, unavailable, selected; source and playback owner visible where relevant |
| Source card | Available, limited, permission required, offline, unavailable; capability is evidence-backed |
| Capture review card | Classifying, needs review, validating, duplicate, unsupported, failed, saved |
| Sheet/dialog | Open, submitting, success, error, dismissed; modal only for blocking decisions |
| Skeleton/empty/error panel | Stable geometry, useful copy, recovery action where possible |
| Toast/banner | Toast for transient success; banner for persistent state or required action |
| Mini-player | Native/browser/external ownership; loading, playing, paused, disconnected |
| List/search results | Loading, populated, filtered-empty, empty, error; preserve query and filter through recovery |

All interactive targets are at least 44×44 dp (prefer 48 dp where feasible). Keyboard/focus navigation, screen-reader labels/announcements, text scaling and RTL-safe layout are acceptance requirements.

## 6. Capture flow and copy

Entry points: Android share intent, Android open-file intent, Browser Save. All converge on one capture coordinator; the UI differs by input type, not by arbitrary guesses.

1. Receive and normalize the input without discarding the original in-memory payload.
2. Identify input kind from Android intent action, URI scheme and declared MIME type.
3. Classify using structured evidence: source adapter metadata, MIME, URL host/path and accessible page metadata. Never classify solely from a title keyword.
4. If one type is unambiguous and validated, show a compact confirmation with the detected type and destination.
5. If ambiguous, show a review step: “What did you share?” with only evidence-supported candidates and an explicit “Not sure” state.
6. Validate fields and safe locator before persistence.
7. Detect duplicates and explain the proposed action.
8. Persist transactionally; read back; only then show “Saved to Library”.
9. On failure, preserve safe input and offer retry or correction.

Copy principles:
- “This link looks like an article.” not “Offer detected”.
- “We couldn’t tell what this is yet. Choose a type to save it.” for ambiguity.
- “This file is no longer available. Re-select it to restore access.” for revoked SAF grants.
- Never say “Saved” before the database transaction and read-back succeed.

## 7. Acceptance tests

### Semantic integrity
- Every capture entry point produces a CaptureRecord with a known inputKind.
- Every saved capture resolves to exactly one entity with a matching discriminator and existing foreign reference.
- Unknown media kind round-trips as unknown/review; it never becomes AUDIO.
- Ambiguous classification cannot auto-save without explicit user choice.
- Duplicate detection never silently overwrites title, locator, bookmark, collection or playback state.
- Safe URL normalization removes credentials/ephemeral tokens; the user is told when a link cannot be reliably reopened.
- SAF permission loss remains visible and recoverable; original files are never moved/copied by indexing.
- Capture event, classification evidence, confidence, classifier version and user correction survive process restart and export/restore where supported.

### Visual and interaction quality
- Token values are centralized; components contain no raw hex, arbitrary dp, or ad hoc typography.
- Light/dark themes have measured WCAG 2.2 AA contrast for normal and large text, focus indicators and non-text controls.
- Primary flows work at 320, 600/768, 840/1024, 1440 and 1920 dp without core horizontal scrolling.
- Touch targets meet 44×44 dp minimum; TalkBack labels and keyboard focus order are verified.
- Empty/loading/error/success states are implemented for every destination.
- Reduced-motion and system text scaling are verified.
- No fake analytics, decorative status counters, placeholder copy or unowned feature panels.
- Cold-start first meaningful content target <2 s on target mid-tier device; measure rather than assume.

### Device acceptance
Use the Redmi Note 12 Pro 5G / Android 14 for share/open flows, file-grant recovery, navigation, playback ownership, screen-off behavior, accessibility and performance. CI is necessary but does not replace physical-device evidence.

## 8. Implementation sequence and release gates

1. **Schema audit and ADR:** inspect all v1 schema JSON, readers, writers, Room migrations and current source adapters. Decide whether WebResource/FileReference need separate tables or typed payload tables.
2. **Capture domain + migration:** typed parse result, capture state machine, DAO, migration, transactional repository, round-trip and migration tests.
3. **Design tokens:** centralized semantic light/dark tokens, typography, spacing, shape, elevation, motion and adaptive breakpoints.
4. **Primitives/components:** build and test stateful components against tokens.
5. **Vertical flow:** implement Android Share → Capture review → Library with all states before redesigning every destination.
6. **Core visual hierarchy:** Home, Explore, Player and Library; then Browser, Shield and Settings.
7. **Audit:** automated checks, accessibility, responsive layouts, visual review and physical-device acceptance.

No APK or release is permitted while either gate is red. A successful compile is not proof of semantic correctness or product usability.

## 9. Known source gaps at contract creation

- Room v1 currently has nine tables and `MediaItemEntity.kind` is a string.
- `MediaKind` currently includes `WEB_CAPTURE`; new writes must not use it as a generic catch-all for arbitrary web pages.
- `MediaItemRecord.kind` currently defaults to `AUDIO`; this default must be removed or made impossible at untrusted ingestion boundaries before capture writes are connected.
- The library mapper currently converts unknown persisted values to `AUDIO`; this must be replaced with explicit unknown handling.
- `observeVisibleWithLocations()` only returns available rows, and `observeVisible()` then uses `mapNotNull`; an unknown row or row without a location can disappear from the normal Library projection. The triage query must read raw persisted rows independently so unresolved data remains discoverable.
- `MediaItemRecord.kind` defaults to `AUDIO`; production constructors found in the current source explicitly set the kind, while one identity test relies on the default. Removing the default is therefore a narrow, testable API correction, but all constructors must be rechecked in CI.
- Android `ACTION_SEND` currently routes extracted shared text to Browser; a durable capture repository/review flow is not established by that entry point.
- Existing design implementation is concentrated in a large `MosaicApp.kt`; screen extraction should follow a token/component foundation, not precede it.

## 10. Decision log

| Decision | Status | Rationale |
|---|---|---|
| MOSAIC remains playback-first personal media OS | Locked | Existing product vision |
| Capture is a supporting import/save journey | Locked | Prevent clipboard/CRM drift |
| Unknown classification is explicit and reviewable | Required | Prevent semantic coercion |
| Web resources and files are distinct from playable media | Proposed | Different lifecycle, fields and actions |
| Dark and light semantic themes | Required | Accessibility and user preference |
| Compact bottom navigation on phones; adaptive rail/sidebar on larger windows | Proposed | Predictable hierarchy and responsive behavior |
| Exact palette values in this document | Proposed, contrast validation pending | Starting point for token implementation |
