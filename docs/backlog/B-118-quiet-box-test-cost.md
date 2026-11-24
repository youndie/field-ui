---
id: B-118
title: "The quiet-box test stays well inside the browser's time limit"
status: done
priority: P1
size: S
stage: stage-6-later
---

# B-118 — The quiet-box test stays well inside the browser's time limit

Found while gating B-114…B-117 (2026-11-24): `MediumQuietTest` «a quiet box reads exactly zero everywhere» ran past Mocha's 30 s limit in headless Chrome 158 on main's own sources (twice in three runs on one branch, one of two on main with the Mac quiet), and turned `./gradlew check` red for every branch. It checks the medium at every half-dp point of every quiet box at three moments — millions of points — and each `assertEquals` built its message, two doubles formatted into a string, whether it failed or not. On the JVM that is cheap; in the browser it took the run to the limit, and the Mac's load or Chrome's update decided the rest.

- **The decision.** The message is built only for a point that fails: a point whose value is not +0.0 (by its bits) goes to the same `assertEquals(0.0, v, message)`, so -0.0 and NaN fail as before, with the same message. The limit stays 30 s (`field-core/karma.config.d/mocha-timeout.js`).
- Rejected: raising the limit — it is a watchdog for a hung test, and this one was slow by its own cost; checking fewer points — the test's claim is every point.

- AC: the browser suite runs the test inside the limit on repeated runs; a mutant that makes a quiet box read non-zero still fails it by name.
- Anchors: `field-core/src/commonTest/kotlin/io/github/youndie/field/engine/MediumQuietTest.kt`
