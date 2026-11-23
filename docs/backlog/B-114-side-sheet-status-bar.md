---
id: B-114
title: "The modal side sheet keeps its header out of the status bar on Android"
status: open
priority: P1
size: S
stage: stage-5-owner
---

# B-114 — The modal side sheet keeps its header out of the status bar on Android

The owner, on the Pixel 6a (2026-11-23): «Side sheet не учитывает statusbar на андроид». The sample runs edge to edge, and `FieldModalSideSheet` fills the screen: its header, title and close button stand under the status bar.

- **The decision.** The sheet's surface still runs under the system bars, as the ground does, and what it holds (header, rule, rows) keeps out of them: the top by the status bar, the bottom by the navigation bar, the end by a side cut-out or bar in landscape. The kit reads the platform's insets itself (`WindowInsets.safeDrawing` from foundation-layout, zero on the desktop JVM), so an app that fills the screen with the sheet, as its documentation tells it to, needs to do nothing. The other overlays that fill the screen (the modal navigation drawer, the full bottom sheet, the dialog's scrim) are checked the same way, and fixed in this item when they have the same fault.
- Rejected: leaving the insets to the app's `modifier` — the sheet's surface would then stop short of the bar and the scrim show through.

- AC: on Android edge to edge the sheet's title and close button stand below the status bar and its last row above the navigation bar, the surface reaching both screen edges; a test with an inset set through `WindowInsets` holds it on the desktop; the desktop goldens unchanged.
- Anchors: `field-core/src/commonMain/kotlin/io/github/youndie/field/components/FieldSideSheet.kt`
