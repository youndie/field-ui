---
id: B-83
title: "The sample's screens let the host's lit ground show through"
status: done
priority: P1
size: S
stage: stage-5-owner
---

# B-83 — The sample's screens let the host's lit ground show through

The owner (2026-11-21): on the Screens page the light did not work; only the ground under the screens glowed.

- **The cause.** Each of the six screens filled itself with `background(colors.ground)`, over the sample's host, which draws the ground's light under its content. Their own ground hid the light; it showed only around them. B-79's cause, one level up.
- **The decision.** The screens paint no ground: the host's, lit, shows through. Where a test runs a screen without a host — `ScreensTest`'s parity, the contrast audit's unlit pass — `OnGround` gives it the ground; the lit pass gives its host the ground under it, as the sample does.
- **A finding on the way.** B-48's contrast audit had always measured the lit screens with their light hidden under their own ground. Lit for real, its «commonest colour of the box» found a flat selection bar under a tab's label rather than the ground, now a gradient, and reported 2.27:1 for white on dark. The audit now takes the commonest colour of the box's largest family of colours (32 levels a channel). Every text on the lit screens, three accents and both themes, the wave included, is 5.45:1 or more (D1, light, cyan, «NOTIFICATIONS»).

- AC: `ScreenLightTest` finds 63 % (settings) and 39 % (list) of a screen bare ground in the sample's frame, against 81 % and 49 % with the screens' own ground; it holds them under 72 % and 44 %. Mutant: the settings screen's ground back fails it by name.
- AC: `ScreensTest` against the round-2 screens at its pins; the contrast audit green, no exemption.
- Anchors: `sample/src/commonMain/kotlin/io/github/youndie/field/sample/screens/SettingsScreen.kt`, `sample/src/desktopTest/kotlin/io/github/youndie/field/sample/ContrastAuditTest.kt`
