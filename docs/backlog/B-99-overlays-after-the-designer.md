---
id: B-99
title: "Overlays: Tab wraps, a Dismiss action, the sheets' overhang and scrim strip, the dialog's title and band, a sheet's fling"
status: open
priority: P1
size: M
stage: stage-5-owner
blocked_by: [B-98]
---

# B-99 — Overlays: Tab wraps, a Dismiss action, the sheets' overhang and scrim strip, the dialog's title and band, a sheet's fling

The designer's answers for the dialog, the bottom sheet, the modal side sheet and the modal drawer: **32** Tab wraps inside a modal overlay (today it stops at the last control and Shift+Tab lands on an invisible holder); **34** every overlay has a semantics «Dismiss» (the snackbar and menus too); **47** the bottom sheet's bottom edge and corners go `sheet.overhang` (4 dp) past the screen's edge, and so do the side sheet's and the drawer's at their edge; **41** a full bottom sheet leaves a scrim strip of at least `sheet.scrimStrip` (56) above it, and a dialog with no text has no empty band; **8** a dialog's title takes up to two lines, the ellipsis after the second; **30** a bottom sheet released past its threshold leaves at once from the finger's speed, within `field.split`, without overshoot.

- AC: each of the six with a kept test and a killed mutant; references and goldens re-recorded only where the overhang moves them, each moved one looked at and listed.
