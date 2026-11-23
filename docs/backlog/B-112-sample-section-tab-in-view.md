---
id: B-112
title: "The sample opened at a section whose tab is past the screen's edge"
status: open
priority: P3
size: S
stage: stage-5-owner
---

# B-112 — The sample opened at a section whose tab is past the screen's edge

Found in [B-57](B-57-device-pass.md)'s photographs at a phone's width, in the browser and on the iOS simulator (`logs/b-57/2026-11-23-browser-shots/`, `…-ios-sim-shots/`): the section tabs scroll sideways below 840 wide (B-62), and the sample opened at Navigation, Selection, Text inputs or Screens shows the first three tabs with the selected one off the screen — nothing says which section is open.

- **The decision and its reason.** The sample brings the selected section's tab into view when it opens and when the section changes, as the kit's carousel brings a focused item to the start. The sample's own row, not the kit's tabs: `FieldTabs` with no width is as wide as its labels and leaves scrolling to the app.
- Rejected: shorter tab labels — the sections are named as the design's pages are.

- AC: at 412 wide, each section opened by its parameter shows its tab whole (a sample test per section); on the desktop the row does not move.
- Anchors: `sample/src/commonMain/kotlin/io/github/youndie/field/sample/FieldUiSample.kt`
