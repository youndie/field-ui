---
id: B-54
title: "A public repository, publishing on every main, the site on Pages"
status: done
priority: P2
size: M
stage: stage-5-owner
blocked_by: [B-58]
---

# B-54 — A public repository, publishing on every main, the site on Pages

The line publishes `<version>.<run>` to Reposilite on every push to `main` through sborka's `publish-wip.yaml` and the sample to GitHub Pages.

- **The decision and its reason.** In the order of `cmp-ui-library` §11: read the history for private names and paths, publish to Maven Local and check the six coordinates, push without the publish workflow, then add it by pull request.
- Rejected: going public before the owner's review round ([B-58](B-58-owner-review-round.md)); publishing is outward-facing, so it is the owner's step at the end (research D16).

- AC: both gates green in CI on the first `main`; a snapshot resolves from a separate project.
- Anchors: `.github/workflows/check.yaml`

## Findings

Done 2026-12-12, in the order of `cmp-ui-library` §11, after the owner's review round [B-58](B-58-owner-review-round.md).

- **History read before going public**: the tree and every commit (`git log --all -p`) for private
  names, machine paths, secrets and tool signatures. `publishToMavenLocal` gave exactly the six
  coordinates (`field-core`, `-android`, `-desktop`, `-iosarm64`, `-iossimulatorarm64`, `-wasm-js`);
  nothing from `sample` or `bench-android`.
- **The first public `main` was red** (run 48949369933, commit `73b5270`), as the skill warns. There
  were two causes, both because of the host. The engine's numeric goldens came out stale on the
  documentation gate's x64 runner, where V8's `sin` differs in the last bit. And 38 text tests failed
  on `macos-latest`, which is macOS 26.7.2: it antialiases glyph edges otherwise than this Mac's
  macOS 27.0.1. [B-119](B-119-ci-host-allowance.md) is the owner's fix: allowances measured on that
  host, and a 1e-11 tolerance for the engine's numbers. Run 48959076635 on `6574e48` was green.
- **Publishing and the site** came by a separate pull request (youndie/field-ui#3), after both gates
  had been proved without them:
  - `publish.yaml` is sborka's `publish-wip.yaml@v0.5.0.136` on `macos-latest` (check, publish,
    consumer probe);
  - `pages.yaml` builds `:sample:wasmJsBrowserDistribution` and deploys it.
- **The first snapshot is `0.1.0.1`** (run 48981495181 on `48a2857`). All six coordinates resolve
  from `https://reposilite.kotlin.website/snapshots`, and the probe job is green.
- **The README's snippet was compiled by a separate Gradle project**: Kotlin 2.5.0, Compose 1.13.0,
  JVM toolchain 25, only the README's repository block. `io.github.youndie:field-core:0.1.0.1`
  resolved to `field-core-desktop:0.1.0.1`, and the snippet compiled with its imports from
  `io.github.youndie.field.{theme,host,components}`.
- **The sample is live at https://youndie.github.io/field-ui/** (run 48981494809). It draws the kit in
  Chrome: the dark theme, Cyan, the Actions page.
  - The console carries one error-level line from the Kotlin wasm runtime: «Accessing `memory` via
    `wasmExports` is deprecated». It comes from the toolchain, not the kit.
- **Maven Central is not part of this item.** A release `0.1.0` is a separate decision of the owner's.
