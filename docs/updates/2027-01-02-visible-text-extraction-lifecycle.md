# Visible-text extraction lifecycle and regression follow-up

Date: 2027-01-02  
Repository: `ysfclc/MOSAIC`  
Branch: `feature/dom-visible-source-extraction-20261213`  
Scope: PR #10, P5-006

## Evidence reviewed

- Mainline remains at `fb24a75a6c33c60578cf4b5896674a484865d84c`.
- PR #10 head before this run: `c6a098694305f793ee1330e968a63fa460971d5b`.
- Validation run [#500](https://github.com/ysfclc/MOSAIC/actions/runs/51944093116) failed in `:app:testDebugUnitTest`.
- Six Robolectric class setup failures reported `MavenArtifactFetcher.java:129` with `IOException` during remote artifact resolution.
- The extraction decoder regression was separately reported in the same run. Its test fixture is now generated with `JSONObject.quote(...)` so the encoded callback value is valid and unambiguous.

## Focused changes

- The WebView snapshot property is configurable rather than permanently non-configurable.
- `VisiblePageTextExtraction.clearSnapshotScript` validates the generated property key before producing a delete statement.
- Browser extraction clears the in-page snapshot on invalid snapshot metadata and after complete or partial extraction. This avoids retaining a prior long-page text snapshot in the WebView after the result has been transferred to app memory.
- JVM and Python contract tests assert that snapshot cleanup remains wired.
- The decoder fixture uses `JSONObject.quote` to exercise a valid JSON-encoded object callback.

## Boundaries preserved

Extraction still reads only `document.body.innerText` from the currently loaded WebView document. It does not read clipboard contents, private app data, hidden DOM state, network responses, or provider credentials. Virtualized, collapsed, lazy-loaded and app-hidden content may be absent. The source URL and original snapshot length remain part of the extraction result; navigation invalidation still produces a partial result.

## Validation and release gates

The previous exact-head run #500 is a failure, not a pass. A fresh exact-head validation run is required after these changes. The six Robolectric artifact-resolution failures must be distinguished from source failures by that rerun.

No APK build/publication, signing identity, package ID, Room schema or release workflow changes are included. The exposed development signing identity tracked by [security issue #1](https://github.com/ysfclc/MOSAIC/issues/1) remains a release blocker. Provider-specific long-page tests and Redmi Note 12 Pro 5G acceptance remain outstanding.
