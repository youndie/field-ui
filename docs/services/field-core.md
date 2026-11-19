---
id: field-core
title: field-core
type: service
module: field-core
tech_stack: [Kotlin Multiplatform, Compose Multiplatform]
owner: unassigned
depends_on:
  - sborka (build conventions and the `wip` catalog)
publishes: []
---

# field-core

## 1. Responsibility

The library module: the engine port, the tokens, the theme, the field host, the contour, the
light and the components — everything a consumer of field-ui depends on (research D1). It owns no data and has no
API beyond its Kotlin surface. It deliberately does **not** hold the sample, the design references,
or any Material artefact; and its engine package does not depend on Compose.

## 2a. Code anchors

| File | What is there |
|---|---|
| `field-core/build.gradle.kts` | targets, dependencies, ABI validation, the test inputs, the iOS metadata exception |
| `field-core/src/commonMain/kotlin/io/github/youndie/field/` | the library's root package |
| `field-core/src/commonMain/kotlin/io/github/youndie/field/engine/` | the engine port, Compose-free ([B-03](../backlog/B-03-engine-port.md)): medium, contour, light, tween, noise |
| `field-core/src/commonTest/kotlin/io/github/youndie/field/engine/goldens/` | goldens written by `scripts/engine-goldens.mjs`, never by hand |
| `field-core/src/desktopTest/snapshots/design/` | Chrome references and their manifest, written by `scripts/design-references.mjs` ([B-04](../backlog/B-04-pixel-references-and-floor.md)) |
| `field-core/src/commonMain/kotlin/io/github/youndie/field/host/` | `FieldHost`: one medium, light and clock per screen, the primitive registry, the six events ([B-09](../backlog/B-09-field-host-and-medium.md)) |
| `field-core/src/commonMain/kotlin/io/github/youndie/field/shape/FieldShape.kt` | `Modifier.fieldShape`: a primitive on the field, still or moving ([B-10](../backlog/B-10-contour.md)) |
| `field-core/src/commonMain/kotlin/io/github/youndie/field/theme/` | `FieldTheme` and its colours, type roles, strings and `platformReducedMotion` per platform ([B-08](../backlog/B-08-theme.md)) |
| `field-core/src/commonMain/kotlin/io/github/youndie/field/tokens/FieldTokens.kt` | the tokens, written by `scripts/tokens.mjs`, never by hand ([B-07](../backlog/B-07-token-generator.md)) |
| `field-core/src/commonMain/kotlin/io/github/youndie/field/draw/` | the engine's `paint`/`layer` ported (`FieldPainter.kt`), the light's images per platform (`RgbaImage.kt` and its actuals) |
| `field-core/src/desktopTest/kotlin/io/github/youndie/field/bench/FrameBench.kt` | the frame's cost, `./gradlew :field-core:frameBench`, logs in `logs/b-05/` |
| `field-core/src/desktopTest/kotlin/io/github/youndie/field/DesignParity.kt` | a composable against a reference; `_ACTUAL` and `_DIFF` into `build/parity/` |
| `field-core/api/` | the committed public API dump |
| `field-core/src/commonMain/composeResources/font/` | Roboto at 300, 400, 500, 700, cut by `scripts/fonts.py` ([B-02](../backlog/B-02-fonts.md)) |
| `field-core/src/commonMain/kotlin/io/github/youndie/field/type/FieldFonts.kt` | the family through compose resources |
| `field-core/src/desktopTest/kotlin/io/github/youndie/field/EngineBoundaryTest.kt` | holds the engine package free of Compose imports |
| `field-core/karma.config.d/mocha-timeout.js` | the browser tests' limits |
| `sample/` | the sample kit: `./gradlew :sample:run`, `:sample:wasmJsBrowserDistribution` |

## 3. How it is built

- sborka 0.5.0.135 conventions (`io.github.youndie.sborka.kmp`, `.lint`): explicit API, warnings as
  errors, the `wip` catalogue's Kotlin, Compose Multiplatform and AGP; JVM floor 25.
- Targets: `desktop` (JVM), `android` (`minSdk 24`, `compileSdk 37`, resources enabled), `iosArm64`,
  `iosSimulatorArm64`, `wasmJs` (browser, with an executable binary).
- `./gradlew check` is the code gate: tests on every target, ktlint, the ABI dump. A change to the
  public API is recorded with `./gradlew updateKotlinAbi` in the same commit.
- Built on the Mac (research D7); CI's `gradle` job runs the same `check` on `macos-latest`.
- `local.properties` with `sdk.dir` is needed in every checkout (git-ignored); without it Gradle
  stops at `compileAndroidMain` with "SDK location not found".

## 5. Quirks

- The shared iOS metadata compilation runs without warnings-as-errors: CMP 1.12 puts two lifecycle
  klibs with one `unique_name` on it. The per-target iOS compilations keep `-Werror`.
- A test that reads files (the engine sources, later the vendored design) declares them as test
  inputs in `field-core/build.gradle.kts`, or Gradle reports the previous run's verdict.
- The browser tests run under Mocha and Karma limits raised to 30 s and 60 s
  (`field-core/karma.config.d/mocha-timeout.js`): Mocha's 2 s turned plakat-ui's `main` red on a
  hosted runner.
- Test tasks are never taken from the build cache (`field-core/build.gradle.kts`): a cached failing run
  replays as a pass on a fresh checkout (mutant-ui B-71).
