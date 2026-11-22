---
id: B-95
title: "The FAB sheet's handle at the sheet's centre, whatever its width"
status: done
blocked_by: [B-97]
priority: P3
size: S
stage: stage-5-owner
---

# B-95 — The FAB sheet's handle at the sheet's centre, whatever its width

Found in [B-89](B-89-look-and-motion-pass.md), F-fab-05: `fabMorph` puts the sheet's handle at x = 179, the 390-wide prototype's constant, so a 600-wide sheet has it at 179–211.

- **The decision and its reason.** The handle stands at the sheet's centre less half its width; at 390 that is the engine's 179, so the engine's goldens hold (D3: the constant kept, derived for other widths).
- AC: the handle centred at 600 and at 390 (kept test, killed mutant); the engine's goldens unchanged.

## Stopped: the decided fix moves a design reference

Not done; left `open` for a decision. The fix was built and run, then taken back out of the branch, because it moves
a parity check against the design's own page, and a reference is not moved to pass (CLAUDE.md).

- **Seen.** `fabMorph` (`engine/FieldContainers.kt`) puts the handle at x 179 in both branches. A `FieldFabSheet`
  open in a host 600 wide: the handle at 179–211, centre 195, the sheet's 300 (`/private/tmp/b89-shape/b95-before/`
  `sheet-600.png`, `handle.txt`); at 390, 179–211, centred.
- **The fix as decided** (`/private/tmp/b89-shape/b95-centred-handle.patch`): `fabHandleX(width) = width / 2 −
  FAB_HANDLE_WIDTH / 2`, `FAB_HANDLE_WIDTH = 32`. At 390 it is 179, and the engine's goldens hold
  (`ContainerGoldenTest`, 6 of 6, the 34 FAB frames unchanged); at 600 the handle stands at 284–316, centred
  (`/private/tmp/b89-shape/b95-after/sheet-600.png`). A kept engine test (the handle's centre at 320, 390 and 600,
  at m 0.8 and 1, with and without reduced motion; 179 at 390) and a kept component test (a `FieldFabSheet` 390 and
  600 wide) passed with it.
- **What it moves.** `FieldFabTest` «the FAB and its morph match the Actions page»: `FieldFab_Morph100_Dark` and
  `FieldFab_Morph100_Light` go from 0 px (their recorded number in `KNOWN`, default 0) to **64 px** each (0.325 %;
  Morph33 and Morph66 unchanged, 582/854/587/633 px, since the handle is not drawn before 60 % of the morph). The
  Actions page (`R4-Actions.dc.html`) draws the morph's last frame in a box 160 × 96 with the prototype's scene, whose
  handle at x 179 falls outside that box: the page shows the full sheet with **no handle**
  (`/private/tmp/b89-shape/b95-parity/FieldFab_Morph100_Dark.png`); centred, the handle appears at 64–96
  (`…_ACTUAL.png`, `…_DIFF.png`).
- **Why stop rather than choose.** Any rule that centres the handle in every width draws it in the page's 160-wide
  sheet, where the design draws none. Rules that keep the page — `max(179, width / 2 − 16)`, or no handle below
  179 + 32 — leave it off-centre on every sheet between 211 and 390 wide (a 360 phone: 179 against 164), which is
  what the item rejects. Taking the gap into `KNOWN` would be loosening a check to get green. The choice is the
  lead's or the owner's:
  1. accept the departure — the Actions page's missing handle is the prototype's constant falling outside a
     thumbnail, not a design — record 64 px for both `Morph100` stems in `KNOWN` with this cause, and apply the patch;
  2. centre only from the prototype's width up (`max(179, …)`), the page and the goldens untouched, narrow sheets
     still off-centre;
  3. leave 179.

## The designer's answer (2026-11-22)

Option (a): centre the handle; the designer fixed the Actions page to draw it centred. Done with the re-vendor in [B-97](B-97-re-vendor-2026-11-22.md).

## Result (2026-11-22)

Option (a), with [B-97](B-97-re-vendor-2026-11-22.md)'s export: `fabHandleX(width) = width / 2 − FAB_HANDLE_WIDTH / 2` (`engine/FieldContainers.kt`), 179 at 390, so `ContainerGoldenTest`'s goldens hold (the 34 FAB frames unchanged); at 600 the handle stands at 284–316. The Actions page now draws the handle centred in its 160-wide cell (x 1156 of 1092–1252), and `FieldFab_Morph100_Dark`/`_Light` meet it at 0 px — the departure option (1) would have pinned is gone. Kept: «the sheet's handle stands at the sheet's centre whatever its width» (engine: 320, 390, 600 wide, m 0.8 and 1, with and without reduced motion) and «the open sheet's handle stands at its centre, whatever its width» (`FieldFabSheet` 390 and 600 wide). Mutant (the handle back at 179), killed after committing: both kept tests (centre 195 for 300) and `Morph100` at 64 px.
