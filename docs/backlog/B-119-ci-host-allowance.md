---
id: B-119
title: "The first public main red on GitHub's runners: the engine's hash on x64, text on macOS 26"
status: done
priority: P1
size: S
stage: stage-5-owner
---

# B-119 — The first public main red on GitHub's runners: the engine's hash on x64, text on macOS 26

Found by the first `main` pushed to the public repository ([B-54](B-54-public-repository-and-publishing.md), run 48949369933 on `73b5270`), where both gates had been green on this Mac (macOS 27.0.1, arm64):

- **The documentation gate** (`ubuntu-latest`, x64): `scripts/engine-goldens.mjs --check` read `TweenNoiseGoldens.kt` as stale. The hash is `fract(sin(x) · 43758.5453)`; V8's `sin` differs in the last bit between the hosts, and the multiplier carries it into the hash and the noise — the 1.6e-12 `EngineGoldenTest.HASH_TOLERANCE` already records between the JVM and V8.
- **The code gate** (`macos-latest`: macOS 26.7.2, image `macos-26-arm64` 20261130.0538.1): 38 parity and golden checks failed, every one with text. GitHub has no macOS 27 runner. Comparing the CI's renders (the `test-reports` artifact) with this Mac's from the same commit: 194 of 475 states are identical, 281 differ by 2 to 1316 pixels, all at glyph edges — the system rasteriser antialiases them otherwise, with no row or glyph moved (unlike mutant-ui's B-74, where a row did). The icons render alike.

## Decision

The owner chose, on 2026-12-12, **as in mutant-ui's B-74: exact on this Mac, a measured allowance on the CI.** The alternative put beside it, a self-hosted runner on this Mac, was rejected: the CI and every publish would depend on this machine being on.

- **The engine's goldens.** `--check` holds the files' text exactly and their numbers to the host's within 1e-11, a hundred times under the 1e-9 the Kotlin port is held to; a change to the engine or the script still reads as stale (checked: a 1e-10 change to a golden fails, a 1e-14 one passes, a renamed value fails as text).
- **The renders.** `HostAllowance` names the host it is for (`hostTable`: macOS 26 alone) and reads `field-core/src/desktopTest/snapshots/host/macos-26.tsv`: for each state, the pixels that differ at all between the CI's render and this Mac's (`scripts/HostAllowance.java`). A count on macOS 26 can be that far from the count here and no further, since no other pixel changed. Every parity and golden check adds it to its own tolerance; a state that renders alike, and every other host, gets 0, so this Mac's checks are as exact as before.
- Rejected: re-recording references or goldens on macOS 26 (it moves the target, not the ink); a flat allowance for every state (the dialog's 360 px would pass a button's real regression).
- **When it has to be redone.** A new state, or a change that moves a state's text, has no line or a stale one, and fails on the CI only: regenerate the table from that run's `test-reports` and this Mac's `build/parity` of the same commit. When GitHub's `macos-latest` becomes macOS 27, the table is deleted.

- AC: `./gradlew check` green on this Mac with every allowance 0 (`HostAllowanceTest`); both gates green on the CI's `main`.
- Anchors: `scripts/engine-goldens.mjs`, `scripts/HostAllowance.java`, `field-core/src/desktopTest/kotlin/io/github/youndie/field/HostAllowance.kt`, `field-core/src/desktopTest/kotlin/io/github/youndie/field/HostAllowanceTest.kt`, `field-core/src/desktopTest/snapshots/host/macos-26.tsv`, `sample/src/desktopTest/kotlin/io/github/youndie/field/sample/HostAllowance.kt`
