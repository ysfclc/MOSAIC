## 2027-01-02 — Correct extraction callback fixture and release DOM snapshots

- Exact-head run [#500](https://github.com/ysfclc/MOSAIC/actions/runs/51944093116) failed one decoder regression assertion. Replaced the manually escaped callback fixture with `JSONObject.quote(...)`, ensuring the test exercises the JSON-encoded string shape returned by WebView without accidental extra escaping.
- The same run had six separate Robolectric class setup failures at `MavenArtifactFetcher.java:129` with `IOException` from remote artifact resolution. These are recorded separately and require rerun evidence; they are not treated as passing or as extraction regressions.
- Made each in-page snapshot property configurable and explicitly delete it when extraction finishes or returns partial/invalid data. This prevents repeated long-page captures from retaining old DOM text for the lifetime of the WebView.
- Added JVM and Python contract checks for snapshot cleanup. No schema, signing, release workflow, package identity or APK changes. Provider and Redmi acceptance remain pending.

## 2026-12-19 — Harden DOM extraction callback decoding

- Exact-head validation run [#493](https://github.com/ysfclc/MOSAIC/actions/runs/49106209000) compiled the extraction implementation but found a failing callback-decoding assertion. The decoder now accepts both the normal JSON-encoded string returned by WebView and a direct JSON object, and rejects null/primitive payloads.
- Added regression coverage for both supported object shapes and null/primitive rejection.
- The same run also reported six existing Robolectric test-class setup failures at `MavenArtifactFetcher.java:129`, caused by dependency-fetch I/O. These are separate from the extraction assertion and require an exact-head rerun with successful dependency resolution.
- No APK build or publication. Provider and Redmi device acceptance remain pending.

## 2026-12-13 — Add DOM-visible long-form source extraction

- Added a Browser action that snapshots the current WebView document's exposed `document.body.innerText`, preserving the source URL/title and reading the snapshot in ordered 8,000-code-unit chunks rather than relying on clipboard handoff.
- Chunk responses are tied to the original document URL; navigation or a changed document stops the read and labels the result partial. Chunk boundaries avoid splitting UTF-16 surrogate pairs.
- Users can save the captured text through Android's document picker. The UI distinguishes complete transport of the captured DOM snapshot from source completeness and warns about virtualized, collapsed, lazy-loaded or app-hidden content.
- Added JVM tests for snapshot/chunk contracts, navigation invalidation, surrogate boundaries and JavaScript payload decoding, plus a Python source-contract regression.
- This is not a clipboard feature and does not access hidden app APIs or private source data. Provider-specific validation, very long real pages and physical-device behavior remain pending. No schema, signing or release workflow changes; no APK built or published.

## 2026-12-04 — Kotlin build-toolchain security remediation verified

- Identified CVE-2026-53914 / GHSA-r937-wjx7-w2jp affecting Kotlin Gradle tooling versions below 2.4.20-Beta1; the repository was pinned to 2.2.10.
- Upgraded the Kotlin Compose plugin to 2.4.21 and KSP to 2.3.14; AGP 9.1.1, Gradle 9.3.1, Java 17 and the Room v1 schema remain unchanged.
- Validation-only GitHub Actions run [#47306744115](https://github.com/ysfclc/MOSAIC/actions/runs/47306744115) passed: 37 Python contract tests, 67 Android unit tests (0 failures/errors/skips), Kotlin/KSP processing, lint and read-only Room schema verification (9 tables).
- Lint remains at 35 warnings and 1 hint, matching the main baseline. Report artifact [15825679823](https://github.com/ysfclc/MOSAIC/actions/runs/47306744115/artifacts/15825679823), SHA-256 `a601083cc0088f20393688088d434f0a8b81e8f48b9b8017d948bf310d5e8b71`.
- No APK was assembled or published. SEC-004 remains IN PROGRESS pending a full resolved transitive dependency/SBOM audit.

## 2026-11-29 — Persist user-selected external-session focus

- Added a local per-app preference so a user can Follow one currently exposed Android MediaSession in MOSAIC Player; Unpin returns to automatic focus selection.
- Selection changes only which source-owned session MOSAIC surfaces in Player/mini-player. It does not launch, play, pause, skip, seek or transfer media; the source app retains playback ownership and its own background policy.
- Added deterministic selection-policy tests for preferred paused sessions, stale preferences, automatic playing-session fallback, paused-session fallback, blank preferences and empty session lists. A shared focus rule also prevents a paused, unpinned external session from masking a paused MOSAIC-native item; regression tests cover paused/pinned/playing combinations and missing focus.
- Recorded long-form source-content extraction as a separate TODO: the origin is source-side truncation before copy handoff, not clipboard/display truncation; no extraction implementation is claimed.
- Validation-only GitHub Actions run [#405](https://github.com/ysfclc/MOSAIC/actions/runs/46258875535) passed on commit `b1f9b9f2`: source verifier, 37 Python contract tests, Android unit-test tasks, `:app:lintDebug`, and read-only Room v1 schema verification (9 tables). `BUILD SUCCESSFUL` in 1m 33s.
- Reports artifact: [MOSAIC-Direct-Build-Reports](https://github.com/ysfclc/MOSAIC/actions/runs/46258875535/artifacts/15309307697), SHA-256 `33e5e680fb73e2e1640580f2891e3f373c580048c3e57d09bda4c416addd0720`, expires 2026-12-06.
- APK assembly/signing/publication remained intentionally skipped. The public development keystore migration issue #1 remains open; no APK was issued.
- The documentation follow-up at current PR head `b80bf865` also passed validation-only GitHub Actions run [#406](https://github.com/ysfclc/MOSAIC/actions/runs/46259159839): source verifier, 37 Python tests, Android unit-test tasks, lint and unchanged Room v1 schema (9 tables). `BUILD SUCCESSFUL` in 56s.
- Current-head reports artifact for documentation commit: [MOSAIC-Direct-Build-Reports](https://github.com/ysfclc/MOSAIC/actions/runs/46259159839/artifacts/15309512502), SHA-256 `7d67bd69b4d8c5391b4fb67fda431c9f97d179241c74094a977a83eb1d32f6a4`, expires 2026-12-06.
- The paused-session/native-player regression fix at commit `5243c30e` passed validation-only run [#408](https://github.com/ysfclc/MOSAIC/actions/runs/46259485058): source verifier, 37 Python tests, Android unit-test tasks, lint and unchanged Room v1 schema (9 tables). `BUILD SUCCESSFUL` in 1m 39s.
- Current code/test reports artifact: [MOSAIC-Direct-Build-Reports](https://github.com/ysfclc/MOSAIC/actions/runs/46259485058/artifacts/15309093198), SHA-256 `c126d080124fdf186bbf69b65bd34ff98d9bfc5e676687abb1b9c9dad517b758`, expires 2026-12-06.

## 2026-11-26 — Main validation-only CI #369

- Main head tree validated by GitHub Actions run [#369](https://github.com/ysfclc/MOSAIC/actions/runs/45859434855); source verification, Python contract tests, 67 Android unit tests across 16 suites (0 failures, 0 errors, 0 skipped), lint and read-only Room v1 schema verification (9 tables) passed.
- The Room database close/reopen regression passed under Robolectric; no Android instrumentation or physical-device process-death acceptance is claimed.
- Lint remains at 34 warnings and 1 hint across 10 issue IDs; this is not a lint-clean gate.
- Reports artifact [MOSAIC-Direct-Build-Reports](https://github.com/ysfclc/MOSAIC/actions/runs/45859434855/artifacts/15137537092), SHA-256 `9641146de44f7b74e81a90b61ec096fbbb2402399656774d530bf797cc1db3b2`, expires 2026-12-03.
- No APK was assembled, signed, uploaded or published. The development signer remains compromised and release stays locked.

## 2026-11-26 — Consolidate development into main; WebView hardening

- Merged [PR #2](https://github.com/ysfclc/MOSAIC/pull/2) into `main`; merge commit `6a0e830b3fbb14ef18a1d8dde486ace8fc7a9887`.
- Promoted the current Room/database development line, including Room v1 persistence, safe legacy preference mirroring, source-neutral Library persistence, MediaStore change observation and database reopen acceptance coverage. Older media-library, MediaStore delta-indexing, Room schema check-in and Room v1 contract branches are ancestors of the merged line.
- The independent continuity branch held only two older documentation commits in `docs/STATE.md` and `docs/TASKS.md`; those were superseded by the current ledger/task board and were not allowed to roll back current status.
- Added WebView navigation hardening: allow only HTTP(S) URLs with hosts, block mixed content, enable Safe Browsing, disable automatic JS pop-ups/multiple windows and file/content/universal file access, and cancel TLS certificate errors. Added scheme regression tests and source contract coverage.
- Validation-only CI [#364](https://github.com/ysfclc/MOSAIC/actions/runs/45857568692) passed source verification, Python contract tests, 67 Android unit tests across 16 suites (0 failures, 0 errors, 0 skipped), lint and read-only Room v1 schema verification (9 tables). The Room close/reopen test passed under Robolectric; no physical Android process-death test is claimed.
- Lint still reports 34 warnings and 1 hint across 10 issue IDs, including JavaScript-enabled WebView, exported Media3 service, backup extraction rules, target SDK/toolchain/dependency freshness, obsolete SDK guards and KTX style suggestions. This is not a lint-clean release gate.
- Reports artifact: [MOSAIC-Direct-Build-Reports](https://github.com/ysfclc/MOSAIC/actions/runs/45857568692/artifacts/15136469137), ZIP SHA-256 `1a9ba8dd70ee4fe85558f2b95f0911b1ff89f2e3fc777ebfcf50e4f7d7b39d97`, expires 2026-12-03.
- No APK was assembled or published. The publicly tracked development signer remains compromised; the signer migration and in-place Redmi Android 14 update test are still blockers.
- The Vercel Preview deployment attached to PR #2 was rate-limited by the account's free daily deployment quota; it did not build an APK and does not change the successful GitHub Actions validation result.

## 2026-11-26 — Validation-only CI #356 and security gate evidence

- Commit: `b17999744d4933ed8cbdaa59e01a6679e84b994d`.
- GitHub Actions run [#356](https://github.com/ysfclc/MOSAIC/actions/runs/45853647475) completed successfully. Source verification, Python contract tests, Android unit tests, lint and read-only Room v1 schema verification all passed.
- Preserved test reports contain 66 Android tests across 16 test suites: 0 failures, 0 errors and 0 skipped. `MosaicDatabaseReopenTest.libraryAndPlaybackStateSurviveClosingAndReopeningDatabase` passed; this remains a Robolectric JVM test, not Android instrumentation or physical-device process-death evidence.
- The checked-in Room v1 schema remains unchanged at 9 tables.
- Lint report contains 34 warnings and 1 hint across 10 issue IDs. The warnings include WebView JavaScript, exported Media3 service, backup extraction rules, target SDK/toolchain/dependency freshness, obsolete SDK guards and KTX style suggestions. These are not all equivalent severity; security/privacy issues must be resolved or explicitly accepted before release. No lint-clean gate is claimed.
- CI artifact [MOSAIC-Direct-Build-Reports](https://github.com/ysfclc/MOSAIC/actions/runs/45853647475/artifacts/15135605304), SHA-256 `1cec506f3c8e8d6df059fd0cebd88758ef9e42554b04cc6f361668b6fdab3a76`, expires 2026-12-03.
- No APK was assembled, signed, uploaded or published. The exposed development signer remains blocked; signing migration and device acceptance remain release blockers.

# Changelog

## 2026-11-26 — Record signing migration design and reverify validation-only CI

- Validation-only GitHub Actions run [#355](https://github.com/ysfclc/MOSAIC/actions/runs/45837449371), commit `92ff71dbcb1c51569811d3c79a505a1b2a9e458b`, completed successfully.
- The direct-source job passed source/Python checks (34 contract tests), Android unit tests, `:app:lintDebug`, and the unchanged tracked Room v1 schema check (9 tables). Gradle reported `BUILD SUCCESSFUL`.
- The APK-producing/import job was skipped by design. No APK, signing, artifact delivery or release was performed.
- Known lint warning debt remains (run #352 reported 34 warnings and 1 hint); this is not a zero-warning lint pass.
- Documented the proposed development-signer migration in `docs/SECURITY.md`: fresh private key in Actions Secrets, APK Signature Scheme v3/v3.1 lineage, fingerprint/lineage verification and an in-place update test on the Android 14 target. Android 12/API 31 and earlier compatibility requires an explicit decision before implementation.
- The public development keystore remains in the repository pending a coordinated migration. Release publication stays locked.

## 2026-11-25 — Verify lossless MediaStore events and disk-backed Room reopen

- Validation-only GitHub Actions run [#352](https://github.com/ysfclc/MOSAIC/actions/runs/45687926178), commit `922ef245b44e8ace68b28073136edb1a6dfa9c48`, passed the direct-source validation job.
- Android unit-test reports: 66 tests, 0 failures, 0 errors, 0 skipped. This includes `MosaicDatabaseReopenTest` (1 test), which writes media metadata, location, playback history, queue and timer state, closes the on-disk Room database, reopens it and verifies each record.
- Python contract suite: 34 tests passed. The tracked Room v1 schema was unchanged and validated with 9 tables.
- `:app:lintDebug` completed with 0 errors, 34 warnings and 1 hint. Warning debt remains; the run is not a zero-warning lint pass.
- The corrected MediaStore invalidation regression verifies the initial snapshot plus both provider notifications (exactly three syncs).
- The workflow is explicitly validation-only: no APK assembly, signing, artifact publication or release occurred. The APK safety lock remains in force.
- Room reopen evidence is a Robolectric JVM test. Android's current Room testing guidance recommends device testing and does not recommend Robolectric local unit tests for Room; Android process-death and Redmi acceptance remain open.

## 2026-11-25 — Preserve repeated MediaStore invalidations

- Run [#346](https://github.com/ysfclc/MOSAIC/actions/runs/45640565937) identified a genuine regression: global `distinctUntilChanged()` dropped repeated `Invalidate` events, preventing legitimate provider notifications from refreshing the library.
- Narrowed deduplication to adjacent identical `ItemChanged` events only. Invalidation events remain lossless; the observer/repository still use unlimited buffering.
- Strengthened `adapterChangeSignalTriggersAnotherSnapshotSync` to require exactly three syncs: initial snapshot plus both provider notifications. Updated the source contract and P2-003 task status.
- Verification pending the next direct CI run. No APK release is authorized by this change.

## 2026-11-25 — Restore the lossless MediaStore event contract

- Session audit identified that the MediaStore observer and LibraryRepository already use `Channel.UNLIMITED` buffering with adjacent `distinctUntilChanged()` suppression so distinct item IDs in a burst are not discarded.
- Run [#344](https://github.com/ysfclc/MOSAIC/actions/runs/45068709113) failed in the Python contract suite because an older assertion still required `.conflate()`; the failure occurred before Gradle tests, lint or APK assembly.
- Updated the source contract to require the lossless buffering semantics and explicitly reject conflation, renamed the contract test to describe the preserved behavior, and corrected stale LibraryRepository KDoc. No runtime behavior or dependency was changed.
- Verification status: pending the direct GitHub Actions run for this commit. The existing disk-backed Room close/reopen test remains unverified until that run completes.

## 2026-11-12 — Continuity ledger and capability reconciliation

- Added `docs/STATE.md` as the concise canonical session ledger and `docs/SPEC.md` as the requirement-ID traceability registry; `docs/PRODUCT_SPEC.md` remains the narrative product specification.
- Reconciled `docs/TASKS.md` and `docs/PROVIDER_CAPABILITY_MATRIX.md` with the source snapshot: validated HTTPS/HLS streams, bounded RSS/Atom feed loading and queueing, direct HTTPS HTML5 Browser-to-Media3 handoff, the Media3 video surface, and delegated Android media sessions are represented as partial source capabilities, not device-accepted features.
- Recorded the known mismatch between the locked source-aware filtering requirement (ADR-014/015, PRODUCT_SPEC.md §11) and current Browser policy/tests, which still preserve YouTube/Spotify and Google-ad-infrastructure exclusions. P3-015 remains open; no filtering behavior was changed in this documentation increment.
- Baseline evidence: main commit `15e53c718db3c0e409324f36a0d5c00d16fddc3a`, GitHub Actions run [#177](https://github.com/ysfclc/MOSAIC/actions/runs/42261946226) passed the source verifier, 16 Python contract tests, Android unit tests, lint, APK assembly, signing/checksum checks and private prerelease publication.
- Branch CI runs #178–#182 failed in preflight before any runner was assigned (`runner_id: 0`; no job steps executed); retry attempt 2 of #182 failed the same way. The Android build/test jobs were skipped. Therefore this documentation increment is **not CI-verified**; this is an Actions runner/preflight blocker, not an observed source/test failure.

## 2026-10-30 — Phase 1 source baseline

- Established MOSAIC Android multi-module architecture and source adapter/capability contract.
- Added Media3 background playback service and controller connection.
- Added read-only MediaStore audio indexing and Storage Access Framework open-file route.
- Added Home, Library and Player Compose screens with a dark futuristic motion system.
- Added project state, product spec, phased roadmap, task board, architecture/decision notes, source verifier and ZIP-import build workflow.
- Android Gradle compilation and Redmi device validation remain pending GitHub Actions and physical-device verification.

## 2026-11-04 — Phase 1 Kotlin and CI SDK repair

- Fixed the revision scope error by forwarding the existing playback revision into PlayerArtwork.
- Updated the GitHub Actions Android API 37 SDK package to the published platforms;android-37.2 package and aligned README setup instructions.
- Added Python regression tests for both fixes.
- Verified source checks, 8 Python tests, Android unit-test tasks, Android Lint, and debug APK assembly in a Vercel sandbox using Java 17, Gradle 9.3.1 and Android SDK 37.2.
- Debug APK SHA-256: a79b047f766b754b3eb097ec1c31d9fd4bcd0dd3c3ae603a3d4b487174d48078.
- GitHub import workflow, wrapper bootstrap and physical-device acceptance remain pending.

## 2026-11-04 — Browser and ad-control foundation preview

- Added a native Browser destination with address/search, navigation, refresh and YouTube/Spotify shortcuts.
- Added a conservative request-level ad/tracker host filter with a user toggle and blocked-request counter.
- Exempted YouTube/Spotify pages and assets and avoided Google ad infrastructure used by provider players.
- Added five ad policy unit tests; all pass.
- Added INTERNET permission and bumped preview version to 0.2.0-browser-preview.
- Clarified cross-source product requirements, ad-control boundaries, two-way handoff and provider-owned playback in PRODUCT_SPEC, PHASES, SOURCE_ADAPTER_CONTRACT and ADR-010 through ADR-012.
- This is not a universal/system-wide ad blocker. Provider integrations and physical device validation remain outstanding.

## 2026-11-04 — External media bridge preview

- Added optional Android NotificationListenerService access for discovering active external MediaSessions.
- Added external session metadata and supported play/pause/next controls in the Browser destination.
- Added Android share-link action for the current browser page.
- The bridge does not inspect notification text, access external audio bytes or override provider-owned background rules.
- Build, lint and 5 browser policy unit tests pass; device-level session-control verification remains pending.
- Added an Android text/plain share target; shared URLs/text open directly in MOSAIC Browser.
## CI-verified Phase 1 import — run 41957296181

- ZIP validation and source integration passed.
- Source verifier and Python tests passed.
- Gradle wrapper generated and checksum-pinned.
- Android unit tests, lint and debug APK assembly passed.
- Physical Redmi Note 12 Pro 5G acceptance remains pending.
- Workflow: https://github.com/ysfclc/MOSAIC/actions/runs/41957296181


## 2026-11-05 — Product vision lock and direct-edit CI

- Locked MOSAIC's two primary pillars: cross-source background playback/control and broad ad/tracker blocking across apps and websites (ADR-014/ADR-015).
- Corrected the architecture, provider capability matrix, adapter contract, phase plan, README and session handoff. Fully withdrew ADR-013's incorrect copy/paste founding-purpose claim.
- Removed provider-wide ad-filter exemptions as a required architectural/test invariant; current app code still contains legacy exemptions pending source-aware replacement and compatibility tests.
- Added a direct repository build path for app/core/tools/docs/build changes while retaining the separate validated ZIP importer.
- Verified direct CI in [run 42033924158](https://github.com/ysfclc/MOSAIC/actions/runs/42033924158): source verifier, Python contract tests, Android unit tests, lint and debug APK assembly passed.
- Debug APK SHA-256: `69cb441baf1a502c6dcbac5bbeba9fda06eb9604c5b319c514608159c7f62881`.
- No playback or ad-blocking application feature was marked complete by this documentation/CI work. Physical Redmi device acceptance remains pending.
- Next: move external MediaSession controls from Browser into the primary Player (P3-007), then build the cross-app VPN/DNS Ad Shield (P3-008).


## 2026-11-05 — External media controls moved into Player

- Moved external Android MediaSession discovery out of Browser and into app-level state.
- Added a primary Player section for media playing in other apps, with source app label, title, artist and live playing/paused state.
- Added previous/next and seek controls only when the source session advertises those actions; play/pause remains capability-gated.
- Kept source ownership explicit: these commands control the original app and do not transfer audio into MOSAIC or override its background-playback restrictions.
- Removed the external playback panel from Browser.
- CI passed: [run 42034925797](https://github.com/ysfclc/MOSAIC/actions/runs/42034925797), including Android unit tests, lint and debug APK assembly. Real-app/Redmi acceptance remains pending.
- Debug APK SHA-256: `74a55e78f58e9cded6f43c261676756b9014bd7e91c970be65e9d4b7703be152`.


## 2026-11-05 — Ad Shield DNS-only VPN architecture locked

- Added ADR-016 for a user-consented Android VpnService that routes only DNS traffic through a local virtual resolver; ordinary app traffic must not enter a full VPN tunnel.
- Allowed DNS queries are forwarded through a socket protected from the VPN; blocked domains receive a local DNS failure response.
- Required explicit VPN consent, one-VPN conflict warning, persistent foreground notification with Stop action, Private DNS/DoH coverage warnings, blocked-domain diagnostics and safe stop/revoke recovery.
- DNS packet codec and coverage tests are tracked separately before the TUN service is wired.
- No device-wide filter implementation is claimed yet.


## 2026-11-12 — Vercel APK build path

- Created the Vercel Hobby project `mosaic-apk`, linked to the private `ysfclc/MOSAIC` repository; project creation did not trigger a deployment or change production.
- Added `vercel.json` and `scripts/vercel-build-apk.sh` to bootstrap Java 17 and Android SDK, run source/Python/Android tests and lint, assemble the debug APK, verify the persistent development signing certificate and publish APK/checksum/build metadata as Vercel static output.
- Added `docs/VERCEL_APK_BUILD.md` with the preview-to-production delivery flow and artifact contract.
- First Vercel Preview build is pending. No APK from this pipeline is claimed until build logs, signature, checksum and deployed download are verified.


## 2026-11-12 — Vercel APK pipeline status

- Updated Android SDK license acceptance to feed a finite set of affirmative responses, avoiding a possible yes/SIGPIPE failure with pipefail enabled.
- Saved Vercel project build settings for mosaic-apk (build command, install command, dist output and Node 22).
- Vercel deployment dpl_AswuWhBgWLhh1NT4nid8Pb5Eh23X for commit c946457f184d4a2777416f872014106d5a109e2d remains queued with no build events and is not live. Its metadata reports a production target for a continuity-branch commit; this must be resolved before release.
- The Vercel API deployment limit (api-deployments-free-per-day, 100/day, retry after 24 hours) blocked a direct deployment request. No APK has been built or verified by this pipeline.


## 2026-11-12 — Vercel deployment safety gate

- Canceled the initial queued Vercel deployment before build because its metadata unexpectedly reported a production target for the continuity branch. It never went live and produced no APK.
- The Hobby team's deployment API limit (100/day; retry after 24 hours) prevented creating a replacement preview deployment in this session. The next build must target Preview from the latest branch commit; production remains on main.


## 2026-11-12 — Browser source-aware filtering increment

- Removed the whole-page YouTube/Spotify filter exemption. Known third-party ad/tracker hosts are now filtered on provider pages too.
- Added Google ad-infrastructure domains to the blocklist. A narrow compatibility exception remains only on YouTube top-level pages because the existing implementation documented a player-delivery dependency; the same hosts are blocked on ordinary and Spotify pages.
- Replaced exemption tests with source-context regression cases for provider-page third-party filtering, YouTube compatibility, Google ad infrastructure, provider content/media hosts, unknown hosts and malformed URLs.
- Updated Browser status text so provider pages are no longer labelled filter-exempt and the temporary YouTube compatibility exception is disclosed.
- Kotlin/Gradle tests have not yet executed; Vercel deployment quota and GitHub Actions runner provisioning remain blockers. Physical Redmi compatibility testing is still required.


## 2026-11-12 — Source-aware filter CI status

- Latest branch workflow run #189 for commit `4961715e547ae7be2d38191e7eaf4ef2988816d8` failed in the preflight job before any steps ran; Android test/build jobs were skipped. The new Kotlin policy tests remain unexecuted.
- Hoisted the YouTube page-domain compatibility set to a single immutable value rather than allocating it on each intercepted request.


## 2026-11-12 — CI preflight retry

- Latest branch workflow run #190 for commit `8cd744da9c8636f4478244868aec3415986b5d94` again failed in the preflight job with no steps; Android build/test jobs were skipped. The source-aware Kotlin tests remain unexecuted.


## 2026-11-12 — Embedded YouTube compatibility context

- Scoped the temporary Google player compatibility allowlist to either a YouTube top-level page or a request whose Referer is a YouTube page, so embedded YouTube players are not treated as ordinary third-party ad traffic.
- Browser now passes the request Referer URL into the pure policy function; regression tests cover top-level, embedded-frame, Spotify and ordinary-page cases.
- The Android test suite remains unexecuted because GitHub Actions preflight fails before runner assignment and Vercel's deployment API quota blocks a build.

- Latest workflow run #191 for commit `7ff0710c1730a1f49baa4199b1990bdb27eaa590` again failed before runner assignment; Android tests and APK build did not run.

- Latest workflow run #192 for commit `8fce7d8bb800eed12e9e0b133ff06c8ae56ad22b` failed in preflight before runner assignment; no Kotlin/Gradle checks ran.


## 2026-11-12 — Browser filter hardening and deployment diagnostics

- `AdBlockPolicy` now explicitly ignores non-HTTP(S) request URLs before host matching.
- Added regression cases for uppercase/trailing-dot normalization, strict domain suffix boundaries, lookalike YouTube Referer hosts and non-HTTP(S) schemes.
- Added a Python source-contract test proving Browser passes both top-level host and Referer context into the source-aware policy.
- Confirmed `mosaic-apk` is linked to the private MOSAIC repository. Deployment history still contains only the canceled production-target deployment; no Preview build exists and no APK is available.
- GitHub Actions run #192 failed before any job steps/logs were created; Android tests/build were skipped. No test/build success is claimed.
- The repository has no standalone `docs/RISKS.md`; `docs/SECURITY.md` and the State Ledger are the current security/risk references.


## 2026-11-12 — Ad Shield DNS reliability increment

- Hardened the IPv4 DNS packet parser against caller-supplied lengths larger than the backing buffer.
- The VPN packet loop now exits on tunnel EOF instead of repeatedly spinning on a negative read result.
- Android `DnsResolver.rawQuery` responses are checked against the original transaction ID, response flag, opcode, question count and question bytes before being forwarded to the TUN interface. Mismatched responses fail closed with SERVFAIL.
- Added Kotlin tests for out-of-range packet lengths, truncated buffers, fragmented IPv4 packets and inconsistent UDP lengths.
- Added Python source-contract checks for the tunnel EOF and upstream response guards.
- Tests are committed but not executed: GitHub Actions preflight still fails before job steps; Vercel's deployment API quota and Hobby Sandbox snapshot-storage limit block a Vercel build in this session.

- Ad Shield startup now clears stale persisted `running` state before VPN permission, Private DNS and tunnel-establishment checks, preventing a failed restart from leaving the UI stuck on a false active state.
- Browser policy documentation now accurately describes the YouTube top-level/Referer compatibility scope rather than implying a top-level-only exception.

- Vercel Sandbox diagnostics: the only existing `mosaic-apk-builder` snapshot is 829,834,562 bytes; the sandbox cannot clone the private repository without credentials and has no Java/Gradle toolchain. A new V4 Sandbox was rejected with 402 because Hobby snapshot storage is over limit. No snapshot was deleted and no paid upgrade was made.


## 2026-11-15 — Native queue persistence and paused restore

- Added a bounded local-only queue snapshot codec/store in `core/media`. It preserves native queue item IDs, titles, creators, MIME types, current index and resume position, with a 100-item bound.
- Queue persistence excludes non-HTTPS network schemes, signed/query-bearing URLs, fragments and credential-bearing locators; it retains eligible `content://`, `file://` and stable HTTPS references. Invalid rows are ignored. If the selected item is omitted, the next safe item is selected and its position resets to zero.
- The single Media3 `PlaybackService` now snapshots its MOSAIC-owned queue on player events, every 10 seconds and before service destruction. It restores the queue and position paused when the service is recreated, so app startup does not unexpectedly restart audio. External app MediaSessions remain outside this queue.
- Added `PlaybackQueueCodecTest` coverage for metadata/position round-trip, unsafe URL exclusion, selected-item fallback, malformed rows and the 100-item bound.
- Code commits: `865ce00` (queue store/codec), `56b0218` (queue codec tests), `3aa94cc` (Media3 service restore), `c881961` (source cleanup), `a4c7abf` (malformed-row test correction), `5f9b194` (restore metadata cleanup), `e4c750b` (safe current-item fallback), `f238f73` (fallback regression test), `b177801` (reset resume position when selected item is omitted), `16c8c20` (position regression test).
- Added a Player queue panel showing the current item and nearby previous/next items, with tap-to-jump selection; the list is intentionally bounded to eight nearby entries while preserving the full queue count.\n- Verification: queue codec tests passed in run [#226](https://github.com/ysfclc/MOSAIC/actions/runs/43685164432). The Player queue UI source contract and complete source/Python/Android unit-test/lint/APK/signing/checksum pipeline passed in run [#229](https://github.com/ysfclc/MOSAIC/actions/runs/43685730854) on code commit `77a0447f2bdc6a55cab0b4426816ab197d3e253f`. Release: [mosaic-dev-build-229](https://github.com/ysfclc/MOSAIC/releases/tag/mosaic-dev-build-229); APK size 23,023,642 bytes; APK SHA-256 `46f88e2d0e9f538f6dde6d7161efdd709b18072e7e4926f59d98699a81e60c48`; artifact ID `14150082868` (expires 2026-11-29). Physical Redmi process-death/device acceptance remains open.


## 2026-11-15 — Playback speed and persistent sleep timer

- Added native Player speed presets: 0.75×, 1×, 1.25×, 1.5× and 2×. The active speed is reflected in Player and updates through Media3 playback-parameter events.
- Added 15/30/45/60/90-minute sleep timer choices and a cancel control. The timer stores a local wall-clock deadline in app-private preferences; the Media3 PlaybackService checks expiry and pauses only MOSAIC-owned playback, preserving the queue and resume position. The deadline remains available across service/process recreation.
- Added `PlaybackSleepTimerPolicyTest` for deadline calculation, invalid/bounded durations, remaining-time clamping and expiry, plus a Python project-contract test for Player/service wiring.
- Verification: GitHub Actions run [#234](https://github.com/ysfclc/MOSAIC/actions/runs/43686229960) passed source verification, Python tests, Android unit tests, lint, APK assembly, persistent signer verification and checksum. Code commit `b78dd47997864018e46b31f694cf72f3764a981b`. Release: [mosaic-dev-build-234](https://github.com/ysfclc/MOSAIC/releases/tag/mosaic-dev-build-234); APK size 23,040,022 bytes; APK SHA-256 `de2ff98f4d32e66e667616ed55a716b7c8abfc9b423df58be3234ce4c91d701a`; artifact ID `14150063606` (expires 2026-11-29). Physical Redmi timer/screen-off acceptance remains open.


## 2026-11-15 — Source-scoped media identity and Room model design

- Added `MediaIdentity`, a versioned, provider-neutral identity format that namespaces source-local item IDs and safely encodes Unicode/delimiter characters. Identical local IDs from different sources no longer collide.
- Wired stable IDs into `MediaItemFactory`, `LocalMediaSourceAdapter.resolve`, and `PlaybackConnection.playUri`; resuming a history entry now preserves its existing media ID.
- Added `MediaIdentityTest` for source collision isolation, Unicode round-trip, incomplete-ID rejection and malformed identifiers, plus a Python source-contract test for playback/resolution wiring. Both passed in GitHub Actions run [#245](https://github.com/ysfclc/MOSAIC/actions/runs/43686929954), along with all Android unit tests, lint, APK assembly, signer and checksum verification. Release: [mosaic-dev-build-245](https://github.com/ysfclc/MOSAIC/releases/tag/mosaic-dev-build-245); APK size 23,056,410 bytes; APK SHA-256 `41f17035ef67d8f246941d5bd9c9640c983985835ccadcfd7af7f0db6699d054`; artifact ID `14150499059` (expires 2026-11-29).
- Designed the Room-backed Library schema, source/location separation, collections/membership, playback history/queue, safe-locator policy and idempotent SharedPreferences import in `docs/LIBRARY_DATA_MODEL.md`. Locked the shared persistence module boundary and non-destructive migration rules in ADR-017. No Room database or migration has been implemented yet.

## 2026-11-15 — Room persistence foundation and CI recovery

- Added the ADR-017 `:core:persistence` Room v1 foundation: provider-neutral media, locations, collections, history, queue and migration-marker entities; DAOs; database provider; and a shared policy that rejects ephemeral/signed locators.
- Enabled Room KSP schema generation for the v1 database. The generated schema and reports are retained in CI artifacts; committing the generated JSON under `core/persistence/schemas` remains a follow-up.
- Fixed the AGP 9 built-in Kotlin/KSP source-set configuration failure with the documented `android.disallowKotlinSourceSets=false` compatibility setting in `gradle.properties`.
- Replaced destructive Room `REPLACE` writes with `@Upsert` for media and collection parent rows, avoiding accidental deletion/cascade of dependent locations and collection memberships. Added a Python source-contract regression.
- CI run [#261](https://github.com/ysfclc/MOSAIC/actions/runs/43727730138) passed Room KSP processing, unit tests, lint, signed APK assembly and checksum verification after the KSP compatibility fix.
- CI run [#263](https://github.com/ysfclc/MOSAIC/actions/runs/43727831351) passed the relation-preserving upsert contract and complete Android build. It ran 55 tests with zero failures/errors and published [mosaic-dev-build-263](https://github.com/ysfclc/MOSAIC/releases/tag/mosaic-dev-build-263).
- APK SHA-256: `7cfbc70737bfa9bbea643ee670c8c0f94a5b0ff47a4146f7984dbae8416efd44`.
- No Room-backed production reads/writes, legacy preference import, schema migration or physical-device acceptance is claimed yet.

## 2026-11-15 — Room compatibility mirror and runtime verification

- Added `playback_timer_state` to Room v1 so the sleep timer is represented by a durable wall-clock deadline.
- Added a retry-safe startup compatibility mirror for the existing playback history, native queue and sleep-timer preferences. Preferences remain the source of truth until a deliberate Room cutover; each launch mirrors the current snapshot in one transaction, verifies read-back, and never clears the old preferences.
- Added transaction-safe clearing for Room history/queue/timer snapshots so user-cleared legacy state is mirrored rather than resurrected.
- Made the importer accept an injected database for deterministic tests.
- Added Robolectric tests for initial import, repeated launch sync, history/queue/timer clearing, legacy preference retention, and Room foreign-key relation preservation when parent media/collection rows are updated with `@Upsert`.
- CI run [#282](https://github.com/ysfclc/MOSAIC/actions/runs/43730060625) passed 57 tests with zero failures/errors, lint, APK assembly, signing and checksum verification.
- Published [mosaic-dev-build-282](https://github.com/ysfclc/MOSAIC/releases/tag/mosaic-dev-build-282).
- APK SHA-256: `de58314ca0faa49305f441318a4908f1d1a4daae9c13650f5d1ce656f47cb955`.
- The generated Room v1 schema is preserved in the CI report artifact but is not yet committed under `core/persistence/schemas`. Room-backed production reads/writes and physical-device/process-death acceptance remain open.

## 2026-11-15 — Source-neutral Room LibraryRepository

- Added a provider-neutral `LibraryRepository` that accepts any `MediaSourceAdapter`, assigns stable source-scoped identities, persists media metadata and safe locations, and exposes visible records through a Room item/location relation.
- Signed, credential-bearing, query-string and otherwise unsafe locators are not persisted. Items with no safe location remain metadata-only and are not exposed as playable records.
- Source sync preserves user-owned bookmark, resume-position and last-played state when provider metadata changes.
- Batched source lookups and writes in groups of 400 to stay below conservative SQLite bind-variable limits for large libraries.
- Added Robolectric runtime coverage for generic adapter sync, stable IDs across source namespaces, safe-locator rejection, and preservation of user state. The existing Room migration and parent-relation tests remain active.
- CI run [#290](https://github.com/ysfclc/MOSAIC/actions/runs/43731295535) passed 58 tests with zero failures/errors, lint, APK assembly, signing and checksum verification.
- Published [mosaic-dev-build-290](https://github.com/ysfclc/MOSAIC/releases/tag/mosaic-dev-build-290).
- APK SHA-256: `9ac612ff2cd19afdd73533b96bc0ede283a4f18be6cea75539c36644922a63f7`.
- The repository is not yet wired into the Library UI; stale-item reconciliation and Room production cutover remain open.

## 2026-11-15 — Room-backed Library UI cutover

- Home and Library now observe the source-neutral Room-backed `LibraryRepository` rather than relying on a transient MediaStore scan list.
- The app refreshes the Room index through `LocalMediaSourceAdapter`; the generic repository owns stable identity, safe locator filtering, batched writes and preservation of bookmark/resume/last-played state.
- Added a source contract ensuring the UI reads the Room flow and invokes the adapter-based sync path.
- CI run [#292](https://github.com/ysfclc/MOSAIC/actions/runs/43731948979) passed 58 tests with zero failures/errors, lint, APK assembly, signing and checksum verification.
- Published [mosaic-dev-build-292](https://github.com/ysfclc/MOSAIC/releases/tag/mosaic-dev-build-292).
- APK SHA-256: `6e18bb25e61285a80379b28449d3fb33a253a1982743ad0848b699e0e1358795`.
- The Room v1 schema is still generated in CI but not committed. Permission-safe full-snapshot reconciliation, stale-item handling, playback history/queue/timer cutover and physical device acceptance remain open.


## 2026-11-25 — Release workflow safety lock

- After CI run #347 passed its 66-test suite, inspection found that an ordinary push also ran APK assembly and public prerelease publication.
- The accidental public prerelease `mosaic-dev-build-347` is not approved for installation or distribution. The development signing identity is treated as exposed pending replacement.
- Both APK-producing jobs were disabled in commit `b13520ca8d8675de154ba69200e1d9bc693ed867`; workflow repository permission was reduced to read-only. ZIP-import implementation remains in place but paused.
- Lint reported 34 warnings and 1 hint. Security, dependency, signing and physical-device gates remain open.


## 2026-11-25 — Initial Android security review

- Reviewed exported services: VPN, Accessibility and Notification Listener services use their respective Android bind permissions. The exported Media3 playback service is intentionally discoverable for platform controllers; default Media3 behavior gives untrusted controllers read-only access, while trusted controllers receive player/session commands. A deliberate controller policy remains to be tested.
- Reviewed the browser WebView: JavaScript is a product requirement for interactive provider pages and direct-media detection; file/content access are disabled and there is no JavaScript bridge. Navigation-scheme/origin and mixed-content hardening remain open.
- Found backup policy gap: `allowBackup=true` and `fullBackupContent=true` with no `dataExtractionRules`. Decide what app-private playback/library metadata may leave the device and add explicit rules.
- The persistent development signing identity is blocked for further use after the unauthorized public prerelease #347.


## 2026-11-25 — Validation-only CI path

- Reworked the direct-source CI path to run source checks, Python tests, Android unit tests, lint and read-only Room schema verification only.
- Removed development keystore setup, APK assembly, APK artifact upload and prerelease creation from the active direct-source job.
- The ZIP-import job remains safety-locked. This workflow change must pass its own CI run before being accepted.


## 2026-11-25 — Validation-only CI contract correction

- First run [#351](https://github.com/ysfclc/MOSAIC/actions/runs/45687680793) failed one stale Python contract assertion: it expected the ZIP importer to remain executable, despite the new safety lock. The source verifier itself passed. Android unit tests and lint did not run in that attempt.
- Updated the contract tests and source verifier to assert the actual release-safe design: direct CI is validation-only, ZIP import remains paused, and the GitHub token is read-only. Removed the obsolete requirement that CI expose the development signing identity.


## 2026-11-26 — Approved signing-key rotation candidate

- User explicitly approved rotating the exposed development signer using APK Signature Scheme v3 lineage.
- Generated a fresh RSA-4096 signing identity outside Git. Its public certificate SHA-256 is `58205766cd01f75e51a13f8d7aeae08b7619de58749dc2fd4a46cb32b39cb647`; private key/password material is not committed.
- Added a manual, migration-branch-only workflow that verifies the old and new certificate fingerprints, builds an unsigned release variant, creates a v3 signing lineage, signs a candidate, verifies API 28/API 34 signatures and uploads a 14-day candidate artifact only. It cannot publish a GitHub release.
- Added source and Python contract checks for the signing safeguards; CI validation and the migration candidate run are still required.
- Repository Actions secrets must be configured before candidate dispatch. The candidate must then be installed over the existing Android 14 MOSAIC app, without uninstalling, to prove package upgrade and local-data preservation.
- No APK has been built or issued in this migration increment. Public prerelease #347 remains unapproved and must not be installed.


## 2026-11-26 — Signing migration branch validation passed

- Migration branch head `e133ac79af81e09186b72193ba48d04cd76cfbbe` passed GitHub Actions validation-only run [#382](https://github.com/ysfclc/MOSAIC/actions/runs/45890938598): source verifier, Python contract tests, 67 Android unit tests across 16 suites (0 failures, 0 errors, 0 skipped), lint and read-only Room v1 schema check (9 tables).
- Lint passed with 35 warnings and 1 hint across 10 issue IDs; the report includes security review items for WebView JavaScript, exported service permission policy and Android backup/device-transfer rules. Zero-warning lint has not been achieved.
- Report artifact [MOSAIC-Direct-Build-Reports](https://github.com/ysfclc/MOSAIC/actions/runs/45890938598/artifacts/15152115702), SHA-256 `dd391bae914c1f8602262b32f42d3267e22c34d2c7044f1c6436df112ea6f659`. This was validation-only; no APK was assembled, signed, uploaded or published.
- Manual signing-candidate workflow remains gated on the four repository Actions secrets and subsequent Android 14 install-over-existing-app/data-preservation acceptance.


## 2026-11-26 — Signing migration workflow merged to main

- Merged PR [#3](https://github.com/ysfclc/MOSAIC/pull/3) as commit `a5b7907f37446eb5efaed87d7163e858afbf95a9` using squash merge.
- Main post-merge validation-only run [#387](https://github.com/ysfclc/MOSAIC/actions/runs/45891776407) passed source verification, Python contract tests, 67 Android unit tests across 16 suites (0 failures, 0 errors, 0 skipped), lint and read-only Room v1 schema check (9 tables).
- Main report artifact [MOSAIC-Direct-Build-Reports](https://github.com/ysfclc/MOSAIC/actions/runs/45891776407/artifacts/15151523380), SHA-256 `84051a514803c9fec82a30997e98fcfd76f954acc49a0d4c634928d205ecddb2`. Lint remains at 35 warnings and 1 hint across 10 issue IDs. The validation-only workflow produced no APK.
- Manual migration candidate workflow is now present on main and still restricted to `security/signing-lineage-migration`. It awaits four repository Actions secrets; no candidate has been built or published.


## 2026-11-26 — Signing-secret guard fixed; candidate awaits repository secrets

- Merged PR [#4](https://github.com/ysfclc/MOSAIC/pull/4) as `b0e0a938c530219419667426f4fc2bb24b0b53d5`. The migration workflow now explicitly checks each of the four required Actions secrets and fails with the missing name before attempting replacement-keystore decoding.
- The first manual candidate dispatch [#1](https://github.com/ysfclc/MOSAIC/actions/runs/45892632736) found all four secret environment variables empty and stopped before the replacement keystore was decoded or any APK was assembled. No secret values were logged and no candidate artifact was produced.
- Corrected migration branch head `0a3bf4db84754c0b537610ccd71b22def99b48d5` passed validation-only run [#398](https://github.com/ysfclc/MOSAIC/actions/runs/45893221023); main post-merge validation [#396](https://github.com/ysfclc/MOSAIC/actions/runs/45893185083) also passed.
- Main report artifact [MOSAIC-Direct-Build-Reports](https://github.com/ysfclc/MOSAIC/actions/runs/45893185083/artifacts/15151579956), SHA-256 `97c60dd86dea35715338a1e73cd799aad3336c4f96a12b8010be0981654d1dc6`. Lint remains at 35 warnings and 1 hint; these are validation-only runs and do not produce APKs.
- Next gate: configure `MOSAIC_RELEASE_KEYSTORE_BASE64`, `MOSAIC_RELEASE_KEYSTORE_PASSWORD`, `MOSAIC_RELEASE_KEY_ALIAS`, and `MOSAIC_RELEASE_KEY_PASSWORD`; then rerun the manual candidate workflow on `security/signing-lineage-migration` with version code 348.


## 2026-12-26 — Visible-text extraction callback regression

- Inspected failed PR #10 validation run [#497](https://github.com/ysfclc/MOSAIC/actions/runs/50486248115) and its Android job logs. Source checks passed; Android unit tests reported 64 tests with one failure at `VisiblePageTextExtractionTest.kt:43`.
- Reproduced the failing boundary in the encoded WebView callback fixture. Updated `VisiblePageTextExtraction.decodeJavascriptObject` to unwrap bounded nested JSON string layers while accepting only JSONObject results; primitive/null/malformed values remain rejected.
- Validation rerun is required. No APK assembly/publication, signing, schema or package identity changes.
