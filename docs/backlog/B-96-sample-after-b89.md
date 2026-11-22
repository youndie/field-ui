---
id: B-96
title: "The sample after B-89: stoppable demos, focus returned, the new overloads"
status: open
priority: P2
size: S
stage: stage-5-owner
---

# B-96 — The sample after B-89: stoppable demos, focus returned, the new overloads

What [B-89](B-89-look-and-motion-pass.md)'s agents reported in the sample's own code (`Sections.kt`, `FieldUiSample.kt`):

| Finding | What |
|---|---|
| F-buttons-08, F-progress | the «Loading» button and the `looping()` progress loop for good, and move under reduced motion: each ends itself or stops on a click, as the refresh demo does (B-78) |
| F-snackbar-05 | the snackbar host stands in a 64 dp box mid-page and rises over the «Tooltips» header: give it the room it rises into |
| F-snackbar-08 | the snackbar demo never times out |
| F-bottom-sheet-11 | the bottom sheet, the dialog, the side sheet and the drawer are given no `returnFocus` |
| F-dialog-07 | the dialog is composed with `if (dialog)`, so it never fades out: the `open` overload |
| F-checks-switch-05 | `SwitchRow` and the header's toggles give the label no weight |
| F-badge-03 | the bell's badge floats 12 dp off the bell: the compact badge on the icon, as the design draws it |
| F-text-field-15 | the «Password» field shows its text in clear |
| F-list-07 | «Restore» pressed while a row is leaving is undone by the late `onDelete` |
| suspected | a first tap on «Bottom sheet» after a scroll by semantics action did not open it in one agent's harness: check by a real path |

- AC: each row fixed or answered here, `SampleAppTest` holding the demos that end themselves and the focus returned.
