---
id: B-91
title: "An overlay's surfaces take no light from the page beneath it"
status: open
priority: P1
size: M
stage: stage-5-owner
---

# B-91 — An overlay's surfaces take no light from the page beneath it

Found in [B-89](B-89-look-and-motion-pass.md), F-side-sheet-05: a selected control under a modal side sheet lights the sheet's surface as a glowing square (the sample's «Breathing» switch beside the sheet's close button; 7 063 px of the sheet change with the switch on against off). The same holds for every overlay drawn in the host: the dialog, the bottom sheet, the drawer, the snackbar, menus.

- **The decision and its reason (D14).** A shape inside an overlay (a modal's surface and what it holds) takes light only from sources inside the same overlay; the page's light stops at the overlay's surface as at an opaque sheet. The design draws overlays only over a dark scrim and is silent on light under them; a light that shines through a sheet reads as a defect.
- Rejected: dimming the page's light under the scrim only — the sheet's own surface would still glow.
- Not in this item, queued for the owner in B-58: whether a press inside a modal sends its waves through the page under the scrim (F-side-sheet-06, F-dialog-06).

- AC: the side sheet, the dialog and the bottom sheet over a lit page: their surfaces unchanged by a page source turned on (a kept test with a killed mutant); the page's own light unchanged; goldens unchanged.
