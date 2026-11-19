---
id: B-01
title: "Skeleton: field-core on desktop, Android, iOS and wasm, the sample kit, both gates"
status: open
priority: P0
size: M
stage: stage-0-risks
---

# B-01 — Skeleton: field-core on desktop, Android, iOS and wasm, the sample kit, both gates

Nothing is built. The line's kits share one shape (research D1, D7) and every later item assumes it.

- **The decision and its reason.** One module `field-core` on sborka's conventions (explicit API, warnings as errors, the catalogue's Kotlin, CMP and AGP), targets desktop JVM, Android (`minSdk 24`), `iosArm64`, `iosSimulatorArm64` and `wasmJs`; `foundation` only; `abiValidation` with the dump in `field-core/api/`; a `sample` module that runs as `./gradlew :sample:run`. The engine's package `io.github.youndie.field.engine` imports nothing from Compose, held by a test. Copy the build from mutant-ui, which met every trap of this setup first (shared iOS metadata, `androidResources`, test tasks never cached).
- The code gate joins `.github/workflows/check.yaml` as a `gradle` job on `macos-latest`: `./gradlew check`.
- Rejected: an engine module of its own; the package boundary keeps a split a move. Not covered: publishing ([B-54](B-54-public-repository-and-publishing.md)).

- AC: `./gradlew check` is green on the Mac; `:sample:run` opens a window; the ABI dump is recorded; a Compose import added to `io.github.youndie.field.engine` fails the boundary test; `make check` stays green.
- Anchors: `docs/research/research-architecture.md`
