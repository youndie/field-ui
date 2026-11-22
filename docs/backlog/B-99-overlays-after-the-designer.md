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

## Result

Five of the six answers are fixed, each with a kept test and a mutant killed after its commit; **47 is not**: the
overhang cannot match the Containment and Navigation pages, which draw the sheets' and the drawer's edge on their
screen's edge, and no parity check was loosened for it (below). Looked at first in frames (a throwaway test, contact
sheets and a log in `/private/tmp/b89-overlays/before/`), then after (`…/after/`).

| Answer | What changed | Commit | Kept test | Mutant → killed by |
|---|---|---|---|---|
| 32 | Tab and Shift+Tab go round the dialog, the bottom sheet, the modal side sheet and the modal drawer: one helper (`ModalFocus.kt`) keeps the trap and, when it cancels a move out, walks back the other way in the group's own Tab order; the holder the focus first lands on leaves the round once the focus has left it (before: Tab stopped at the last control, Shift+Tab landed on the holder, which draws nothing) | `0d10707` | `FieldOverlayKeyboardTest` (four overlays, real key input) | no walk back → «expected [Cancel, Forget, Cancel, Forget] but was [Cancel, Forget, Forget, Forget]», the same for all four; the holder always focusable → «… (nothing drawn) …» in all four |
| 34 | A semantics «Dismiss» while open on the dialog, both sheets, the drawer, the snackbar (new optional `onDismiss` on `FieldSnackbar` and `FieldSnackbarHost`, public API) and the popups sharing `PopupKeys` (a menu, the split button's and the combo field's lists); none while leaving | `0d10707` | `FieldOverlayDismissTest` (the action performed, the callback counted, nothing offered 48 ms into the exit) | the bottom sheet's removed → «could not find any node that satisfies (Dismiss is defined)»; the snackbar's offered while leaving → «expected (1, 0) but was (1, 1)»; the menu's while closing → the same |
| 41 | A bottom sheet taller than the screen stops `sheet.scrimStrip` (56) below its top; a dialog without text has no body, the bar under the accent line, and the bar's top divider is not drawn beside the accent line (designed here, D14: two lines half a pixel apart read as one thick one) | `4996836` | `FieldBottomSheetBehaviourTest` «a full sheet leaves a strip of scrim of 56 above it…» (a tap on the strip dismisses); `FieldDialogLongTextTest` «without text … no empty band» (98 = 48 + 2 + 48) | no strip → «Expected <78.0> … actual <22.0>»; a band kept → «Expected <98.0> … actual <168.0>» |
| 8 | A dialog's title takes up to two lines and ends in an ellipsis after the second; the header grows by the second line's 24, a one-line title standing where it did | `4996836` | `FieldDialogLongTextTest` «a title takes up to two lines…» (layout: 2 lines, ellipsis, overflow; the pane 24 taller; the first line where a one-line title's is) | `maxLines = 1` → «expected <2> but was <1>» |
| 30 | Let go past its threshold, the sheet starts its own exit in the release: down its own height on the cubic Hermite that starts at the finger's speed and arrives at rest, over `field.split` (240 ms) or `3h / v` when the finger is faster, so the curve never turns back; the scrim fades on the same curve; the app's `visible` turning false then waits for it. Kept by the app, it comes back over `field.morph` (D14). Under reduced motion it fades where it stands, as before | `50c8634` | `FieldBottomSheetBehaviourTest` «let go past the threshold, it leaves at once at the finger's speed, within field split» (a flick, a fast flick, a slow drag past a third: steps of 10+ from the frame after the release, none back up, under the edge within 240 ms) | the old exit kept → «[464, 464, 464, 466, 471, …]»; no speed term → «[464, 464, 466, 473, …]»; no time cap → «never turns back: [… 804, 804, 802, 798 …]» |
| 47 | **Not changed** — see below | — | — | — |

Frames (`/private/tmp/b89-overlays/{before,after}/`): the Tab rounds in `*-tab.png`, `*-shift-tab.png` and `log.txt`;
`dialog-long-title.png` (two lines, the ellipsis after the second), `dialog-no-text.png` (no band);
`bottom-sheet-full.png` (Row 1 at 78, the scrim strip above; before 22, the sheet to the top); `bottom-sheet-fling.png`
and `log.txt` `fling` (before `464, 464, 464, 466, 471, 479 …`, after `464, 464, 477, 491, 507 …`: one frame of latency
— the release's own — then the finger's 12–16 px a frame). Goldens and references: none moved; `FieldDialogTest`,
`FieldBottomSheetTest` and every other parity cell as before.

### 47, the overhang: stopped

Built and measured, then taken out of the branch (the patch: `/private/tmp/b89-overlays/b99-47-overhang.patch` with
`b99-47-Overhang.kt`; frames in `…/overhang-47/`, diffs in `…/parity-47/`): the bottom sheet's block 4 dp taller past
the screen's bottom, the modal side sheet's 4 dp past its end, the modal drawer's 4 dp past its start, each clipped at
its screen's edge so the overhang is never drawn inside a smaller screen. The edges and corners went from the frames as
the answer asks — and the parity cells moved by exactly that line: `FieldBottomSheet_{Open,Pressed}_{Dark,Light}`
0 → 778 px, `FieldSideSheet_Modal_Dark` 0 → 462, `_Light` 6 → 468, `FieldDrawer_Narrow_Dark` 43 → 491 (its light cell's number not
read); the `_DIFF`s are one line along the phone's bottom, the window's right and the drawer's left. The pages
(`R4-Containment`, `R4-Navigation`, not re-exported by B-97) draw the edge and the corners on the screen's edge, so no
re-rendered reference can match and the cells would have to be held at those numbers. Which it is is the owner's:
hold them as a D4-kind disagreement (the designer chose the prototype) in the checks' `KNOWN` with the numbers above,
or have the pages redrawn with the overhang and re-render those references.
