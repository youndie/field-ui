---
id: B-78
title: "The sample's pull to refresh ends its refresh by itself"
status: done
priority: P2
size: S
stage: stage-5-owner
---

# B-78 — The sample's pull to refresh ends its refresh by itself

The owner (2026-11-21): the demo's refresh could not be stopped. The demo said «pull again to stop» and toggled on each refresh, but the kit takes no pull while it refreshes (B-24, by design: the app ends a refresh), so the second pull never came.

- **The decision.** The demo is an app whose load takes 2 s: a pull starts the refresh and it ends by itself. The kit is unchanged.
- Rejected: letting a pull during a refresh stop it in the kit — no design or platform does that.

- AC: `SampleAppTest` pulls the demo, sees «Refreshing… done in 2 s», and 2.5 s later «Pull down to refresh» again. Mutant: the refresh not ended fails it by name.
- Anchors: `sample/src/commonMain/kotlin/io/github/youndie/field/sample/Sections.kt`
