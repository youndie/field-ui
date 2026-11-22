---
id: B-99
title: "Overlays: Tab wraps, a Dismiss action, the sheets' overhang and scrim strip, the dialog's title and band, a sheet's fling"
status: done
priority: P1
size: M
stage: stage-5-owner
blocked_by: [B-98]
---

# B-99 — Overlays: Tab wraps, a Dismiss action, the sheets' overhang and scrim strip, the dialog's title and band, a sheet's fling

The designer's answers for the dialog, the bottom sheet, the modal side sheet and the modal drawer: **32** Tab wraps inside a modal overlay (today it stops at the last control and Shift+Tab lands on an invisible holder); **34** every overlay has a semantics «Dismiss» (the snackbar and menus too); **47** the bottom sheet's bottom edge and corners go `sheet.overhang` (4 dp) past the screen's edge, and so do the side sheet's and the drawer's at their edge; **41** a full bottom sheet leaves a scrim strip of at least `sheet.scrimStrip` (56) above it, and a dialog with no text has no empty band; **8** a dialog's title takes up to two lines, the ellipsis after the second; **30** a bottom sheet released past its threshold leaves at once from the finger's speed, within `field.split`, without overshoot.

- AC: each of the six with a kept test and a killed mutant; references and goldens re-recorded only where the overhang moves them, each moved one looked at and listed.

## Result

All six answers are fixed, each with a kept test and a mutant killed after its commit. The overhang (47) moves parity
cells the Containment and Navigation pages cannot match — they draw the sheets' and the drawer's edge on the screen's
edge and were not redrawn — so those cells are pinned at their measured numbers as a recorded departure (research D4,
X9), not a loosened check. Looked at first in frames (a throwaway test, contact sheets and a log in
`/private/tmp/b89-overlays/before/`), then after (`…/after/`, `…/overhang-47/`).

| Answer | What changed | Commit | Kept test | Mutant → killed by |
|---|---|---|---|---|
| 32 | Tab and Shift+Tab go round the dialog, the bottom sheet, the modal side sheet and the modal drawer: one helper (`ModalFocus.kt`) keeps the trap and, when it cancels a move out, walks back the other way in the group's own Tab order; the holder the focus first lands on leaves the round once the focus has left it (before: Tab stopped at the last control, Shift+Tab landed on the holder, which draws nothing) | `0d10707` | `FieldOverlayKeyboardTest` (four overlays, real key input) | no walk back → «expected [Cancel, Forget, Cancel, Forget] but was [Cancel, Forget, Forget, Forget]», the same for all four; the holder always focusable → «… (nothing drawn) …» in all four |
| 34 | A semantics «Dismiss» while open on the dialog, both sheets, the drawer, the snackbar (new optional `onDismiss` on `FieldSnackbar` and `FieldSnackbarHost`, public API) and the popups sharing `PopupKeys` (a menu, the split button's and the combo field's lists); none while leaving | `0d10707` | `FieldOverlayDismissTest` (the action performed, the callback counted, nothing offered 48 ms into the exit) | the bottom sheet's removed → «could not find any node that satisfies (Dismiss is defined)»; the snackbar's offered while leaving → «expected (1, 0) but was (1, 1)»; the menu's while closing → the same |
| 41 | A bottom sheet taller than the screen stops `sheet.scrimStrip` (56) below its top; a dialog without text has no body, the bar under the accent line, and the bar's top divider is not drawn beside the accent line (designed here, D14: two lines half a pixel apart read as one thick one) | `4996836` | `FieldBottomSheetBehaviourTest` «a full sheet leaves a strip of scrim of 56 above it…» (a tap on the strip dismisses); `FieldDialogLongTextTest` «without text … no empty band» (98 = 48 + 2 + 48) | no strip → «Expected <78.0> … actual <22.0>»; a band kept → «Expected <98.0> … actual <168.0>» |
| 8 | A dialog's title takes up to two lines and ends in an ellipsis after the second; the header grows by the second line's 24, a one-line title standing where it did | `4996836` | `FieldDialogLongTextTest` «a title takes up to two lines…» (layout: 2 lines, ellipsis, overflow; the pane 24 taller; the first line where a one-line title's is) | `maxLines = 1` → «expected <2> but was <1>» |
| 30 | Let go past its threshold, the sheet starts its own exit in the release: down its own height on the cubic Hermite that starts at the finger's speed and arrives at rest, over `field.split` (240 ms) or `3h / v` when the finger is faster, so the curve never turns back; the scrim fades on the same curve; the app's `visible` turning false then waits for it. Kept by the app, it comes back over `field.morph` (D14). Under reduced motion it fades where it stands, as before | `50c8634` | `FieldBottomSheetBehaviourTest` «let go past the threshold, it leaves at once at the finger's speed, within field split» (a flick, a fast flick, a slow drag past a third: steps of 10+ from the frame after the release, none back up, under the edge within 240 ms) | the old exit kept → «[464, 464, 464, 466, 471, …]»; no speed term → «[464, 464, 466, 473, …]»; no time cap → «never turns back: [… 804, 804, 802, 798 …]» |
| 47 | The bottom sheet's block runs `sheet.overhang` (4) past the screen's bottom, the modal side sheet's past its end, the modal drawer's past its start (`Overhang.kt`: the block laid out 4 larger towards its edge in a node of its own behind what it holds, and the overlay's screen clipped on that side, so in a screen smaller than the window nothing of it is drawn). The first build laid the content inside the wider node, which a press reads as a scroll (`insideScroll`, B-93): `FieldPressInScrollTest` caught a drawer item's press held, and `6f328d8` gave the block its own node | `3377b8e`, `6f328d8` | `FieldOverlayOverhangTest` (the blocks' bounds from the host; the pixel past the screen's bottom and end the window's, not the sheet's) | `Overhang.kt`'s overhang 0 → side sheet «Expected <394.0> … actual <390.0>», drawer «Expected <-4.0> … actual <0.0>»; the sheet's block ending at the screen → «Expected <604.0> … actual <600.0>»; its placement not moved to the start → drawer «Expected <-4.0> … actual <0.0>»; the sheet's `clipPast` removed → «nothing drawn past the screen's bottom ==> expected: <magenta> but was: <the surface>» |

Frames (`/private/tmp/b89-overlays/{before,after}/`): the Tab rounds in `*-tab.png`, `*-shift-tab.png` and `log.txt`;
`dialog-long-title.png` (two lines, the ellipsis after the second), `dialog-no-text.png` (no band);
`bottom-sheet-full.png` (Row 1 at 78, the scrim strip above; before 22, the sheet to the top); `bottom-sheet-fling.png`
and `log.txt` `fling` (before `464, 464, 464, 466, 471, 479 …`, after `464, 464, 477, 491, 507 …`: one frame of latency
— the release's own — then the finger's 12–16 px a frame). No golden was re-recorded and no reference re-rendered; 32, 34,
41, 8 and 30 move no parity cell (`FieldDialogTest` at 0 px), 47 moves the cells below.

### 47, the overhang: a recorded departure

The pages (`R4-Containment`, `R4-Navigation`, not re-exported by B-97) draw the edge and the corners on the screen's
edge; the designer's answer 47 (2026-11-22) chose the prototype's 4 dp past it. No reference was re-rendered, as no
page draws it; the moved cells are pinned in their checks' `KNOWN` with the cause, and listed as X9 in research §1.4:

| Cell | Before | Now |
|---|---|---|
| `FieldBottomSheet_{Open,Pressed}_{Dark,Light}` | 0 | 778 each |
| `FieldSideSheet_Modal_Dark` | 0 | 462 |
| `FieldSideSheet_Modal_Light` | 6 | 468 |
| `FieldDrawer_Narrow_Dark` | 43 | 491 |
| `FieldDrawer_Narrow_Light` | 57 | 503 |

Each `_DIFF` is one line: along the phone's bottom, the window's right, the drawer's left
(`/private/tmp/b89-overlays/parity-47/`). Every other cell — the standing side sheet's and drawer's included — is as
before. `OverlayLightTest` reads a block that starts past the screen from the screen's edge. Two behaviour tests follow the block's new bounds: the sheet's height 140 → 144
(`FieldBottomSheetBehaviourTest`), the modal drawer's block 304 wide from −4 (`FieldNavigationDrawerBehaviourTest`'s
reduced-motion test). The corners at 8× (`…/overhang-47/*-corners.png`): the sheet's bottom corners, the side sheet's
right edge and the drawer's left edge gone; the side sheet's top edge still runs along the screen's top, as the answer
names only the edge the sheet stands on.
