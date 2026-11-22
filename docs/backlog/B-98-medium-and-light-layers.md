---
id: B-98
title: "A wave stays in its layer; the page under a scrim reads no medium"
status: open
priority: P1
size: M
stage: stage-5-owner
blocked_by: [B-97]
---

# B-98 — A wave stays in its layer; the page under a scrim reads no medium

The designer's 37 and `tokens.json` `layers`: «a wave stays in its layer; the page under a scrim does not read the medium; overlays without a scrim send waves to the page». Today a press in a dialog, a sheet or the drawer sends its wave through the page under the scrim (F-side-sheet-06, F-dialog-06). Also `layers.light`: «an overlay lights the ground below it; source strength is multiplied by the opacity of its shape» — B-91 kept overlay sources in the page's light; check it, and check the emission scales by the shape's opacity.

- **The decision and its reason.** `FieldOverlay` (B-91) gains whether it has a scrim. A modal overlay's waves stay in its layer: its shapes read them, the page's do not, and while a scrimmed overlay is open the page reads no medium at all (its own presses included, which the scrim takes anyway). The snackbar and the menus, which have no scrim, send waves to the page as now.
- AC: a press in the dialog, the bottom sheet, the modal side sheet and the drawer moves 0 px of the page under the scrim; a press on the snackbar's action still moves the page; an overlay's source lights the ground below it; a source at half opacity lights half (kept tests, killed mutants); goldens unchanged.
