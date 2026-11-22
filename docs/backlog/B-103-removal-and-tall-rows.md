---
id: B-103
title: "An item the app removes fades and its place closes; a row grows to three lines; the plate only under a swipe with an action"
status: done
priority: P2
size: M
stage: stage-5-owner
blocked_by: [B-97]
---

# B-103 — An item the app removes fades and its place closes; a row grows to three lines; the plate only under a swipe with an action

The designer's **23**: a list row or an input chip the app removes fades over `overlay.fade` and its place closes over `field.merge`. **42** (and `components.json` `list-item`): a row grows with its content up to three lines of text, then an ellipsis. **46**: the action plate shows only under a swipe with an action; under a drag to reorder (the card panel's) the ground stays bare.

- AC: each with kept tests and killed mutants; the input chip's removal needs a container that knows its items — decide the API (D14) and record it; goldens unchanged except where the plate goes, each looked at.

## Result

Looked at first in frames (throwaway tests, deleted: a `FieldHost` on the ground in a `FieldTheme`, a `FieldList` of
five rows 358 wide, a three-row `FieldCardPanel`, input chips in a `Row` and then in the new `FieldChipRow`, as an app
composes them; and the sample's «Chips» group as it is; 16 ms frames, contact sheets, a per-frame pixel diff and the
registered prims; dark and light at density 1, dark at density 2, reduced motion on), in `/private/tmp/b89-removal/before/`
and `…/after/`. Before: a row the app removed vanished and the rows under it jumped up in one frame
(`before/dark-d1-list-app-remove.png` +16, 22 232 px; F-list-04); a removed input chip the same
(`before/dark-d1-chip-remove.png` +16; F-chip-06); a two-line name in a 56 row had 4 dp above and below it and a longer
one ended after its second line (`before/dark-d1-list-tall.png`; F-list-11, F-card-06); the card panel's dragged row
stood beside a strip of the surface (`before/light-d1-card-drag.png` mv1…up+176; F-card-05, F-list-10).

**23 — an item the app removes.** In `SwipePanel` (`FieldPanel.kt`), shared by the list and the card panel, a key the
app drops while its row stands is kept in its place, drawn from the item last seen: the row fades as one layer — its
block, edges, dividers and words — over `overlay.fade` (150 ms, smoothstep), then its place closes over `field.merge`
(200 ms) from the row's own height and gaps, and it leaves the panel. Meanwhile it takes no click, drag, key or
reader's action and is out of the semantics. A row still growing in closes from the height it has; a row flying off
after a swipe ends with its own exit; a key listed again before its exit ends stands whole again (or grows back from
its closing place); a row the app deletes in `onDelete` leaves as before (its swipe was its exit). Under reduced motion
it is gone at once. **Two decisions (D14):** the fade is the row's layer, not the shape's `alpha` — drawn per path,
the shape's alpha lets its edge show through its fill mid-fade, measured on the row's middle at −2.0 of the way from
the ground to the row in the light theme (darker than both) and 0x252d32 against 0x161d22 in the dark (lighter); so the
light a fading *selected* row casts on its neighbours does not fade with it (the host reads its prim at full) until it
leaves. And the closing place starts at the row's height and the gap it stood apart by, not at the engine's spacer
(row + 2 × `card.gap`, a flown row's), which first pushed the rows under it 24 dp down.

**The input chip: `FieldChipRow` (D14).** A new public container, `FieldChipRow(items, key, modifier, chip)`
(`FieldChipRow.kt`): chips by key in lines that wrap, 8 dp apart along a line (components.json `chip`), each line as
tall as its chips' touch targets (48) and the next straight under it, so no two targets overlap. A chip whose item the
app drops (its `FieldInputChip`'s remove, typically) fades over `overlay.fade`, leaves the composition, then its place
closes over `field.merge`, the gap before it with it (a gap opens only after a chip, so a first chip's closing pulls the
next to the line's start); the chip takes no pointer, no acting key (Enter, Space, Delete, Backspace) and no reader's
action meanwhile; under reduced motion it leaves at once; an item added comes in at once (the design draws no arrival).
**Rejected:** a modifier or an `AnimatedVisibility`-like wrapper on each chip (`visible`, then an `onExited` callback):
the app would keep a removed item in its list until the kit called back, and a wrapper inside one chip cannot close the
8 dp gap beside it. The sample's «Chips» group shows its input chips in a `FieldChipRow` with «Restore chips».
`:field-core:updateKotlinAbi` ran in the same commit (`FieldChipRow` is the only public change).

**42 — a row grows to three lines.** A list row (`PanelStyle.lines` = 3 for `FieldList`) is as tall as its content
with the room a one-line row of `type.body` leaves above and below it — 16 dp at 56, 12 in a dense row of 48
(`(rowHeight − 24) / 2`, at most 16; D14) — at least its height, and its content is cut at three lines of `type.body`
(72 dp): 56, 80 and 104 for one, two and three lines or more; dense 48 and 72. A text laid with
`TextOverflow.Ellipsis` ends in an ellipsis on its third line (Skia draws it; Skiko's `isLineEllipsized` does not report
an ellipsis set by the height, so the test reads the text cut after its third line). The engine still lays rows of one
height, as the prototype's `scene` (D3, `engine/` unchanged): the panel moves each row down by what the rows and the
closing spacers above it have grown, its dividers and necks with them, and is as tall as the sum. The card panel keeps
its rows at their height (F-card-06 stays open there). With no width (a horizontal scroll) the panel is now as wide as
its widest row's content and padding (D14, as a chip's B-59; it composed a panel of infinite width before, which the
measured rows cannot), so `KitSweepTest` stays clean.

**46 — the plate.** The plate under a dragged row is drawn only for a panel whose drag has an action (`style.deletes`,
the list with `onDelete`); the card panel's dragged row tears away over bare ground, as the Containment page draws it.

| What | Commit | Kept test (`FieldRemovalBehaviourTest`) | Mutant → killed by |
|---|---|---|---|
| 23, the row's fade | `26f4ee6` | «a row the app removes fades over overlay fade, then its place closes over field merge» (light theme, the row's middle each frame: from the row to the ground one way over ≥ 6 frames, never past either, gone by 150 ± 48 ms, out of the semantics; then «Charlie» only up, ≤ 12 dp a frame, by 56 over 200 ± 48 ms) | fade skipped → «it fades over frames: 16:1.00/132.0, 32:0.00/132.0, …»; the shape's alpha instead of the layer → «it fades over frames: … 64:-0.15, 80:-1.08, 96:-1.69, 112:-2.00 …»; the dropped key not kept → «the place closes: 16:1.00/76.0, 32:1.00/76.0, …» |
| 23, the closing place | `26f4ee6` | (the same) | the engine's spacer (`closeGaps` 1) → «the place only closes, never opens first: … 192:0.00/132.0, 208:0.00/156.0 …» |
| 23, reduced motion | `26f4ee6` | «under reduced motion a row the app removes is gone at once» | — |
| 23, the input chip | `26f4ee6` | «an input chip the app removes fades, then its place closes and the chips after it move up» (the real click on its remove; the ink of its label's box from its brightest frame down one way over ≥ 5 frames to under 2 % by 150 ± 48 ms; then «Trackpad» only left, ≤ 25 % of its travel a frame, over ≥ 9 frames, to where «Mouse» began; a tap on the fading remove reaches nothing; out of the semantics) | fade skipped → «it fades over frames: 0:51508/99.0, 16:0/99.0 …»; closing skipped → «no jump: … 160:182/99.0, 176:49787/0.0 …»; pointers not blocked → «removed once; a tap on the fading chip reaches nothing» |
| 23, the chip under reduced motion | `26f4ee6` | «under reduced motion an input chip the app removes is gone at once» | — |
| 42 | `26f4ee6` | «a row grows with its content to three lines, then ends in an ellipsis» (densities 1 and 2: heights 56, 80, 104, dense 48, 72; tops 20, 76, 156, 260; three lines, cut after the third; its lines 16 in) | no `lines` for the list → «expected: <[56.0, 80.0, 104.0, 56.0, 48.0, 72.0]> but was: <[56.0, 56.0, 56.0, 56.0, 48.0, 48.0]>»; no room around grown content → «… but was: <[56.0, 56.0, 72.0, 56.0, 48.0, 48.0]>» |
| 46 | `26f4ee6` | «a row dragged without an action tears away over bare ground, a swipe to delete over the plate» (light theme, held 80 dp: beside the row's end the card panel shows the ground, the list the surface) | the plate under any drag → «the card panel's drag stands on the ground: Color(0.984…) … surface Color(0.984…)» |

**Goldens.** Every parity cell of `FieldListTest`, `FieldCardTest`, `FieldPullToRefreshTest` and `FieldMenuTest` (52
renders) was rendered on `958beb4` and on `26f4ee6` and compared byte for byte: 50 identical; the two that moved are
`FieldCard_Dragged_Dark` and `_Light`, a card dragged 24 dp — its plate, a strip of the surface left of the card, is gone
and the ground shows, as the page draws it (`/private/tmp/b89-removal/before/parity/FieldCard_Dragged_Light_ACTUAL.png`
against `…/after/FieldCard_Dragged_Light_ACTUAL.png`, looked at). Their count past 16 levels stays 2 px (the strip was
under the threshold, 11–13 levels off the ground); past 3 levels it falls from 1 838 px to 14. No golden or reference
was re-recorded and no tolerance changed. `FieldListTest` now draws its fixtures with the list's own style (rows that
grow), and its cells are unchanged.

After-frames looked at (`/private/tmp/b89-removal/after/`): `{dark,light}-d1-list-app-remove`, `dark-d2-…` (the row
fades from +48 to +160, the place closes +224…+416, the last row the same; `dark-d1-rm-…` at once); `*-list-tall` (56,
80, 104; an added three-line row grows in, a removed two-line one fades and closes from 80); `*-card-drag` (bare ground
beside the dragged card), `*-list-drag` (the plate and trash as before); `*-chiprow-remove` (fade +16…+176, close
+192…+416, at density 2 the same doubled); `sample-d1-chips` (the sample's «Mouse» fades and closes, «Restore chips»
brings it back at once).

Seen, not changed:

- In a `FieldChipRow` that wraps, a chip that comes to fit on the line above moves up in one frame as a place closes
  (`after/dark-d1-chiprow-remove.png` +320, 10 332 px; the rest of that line shifts with it): the lines reflow by
  whole chips, as any flow layout does.
- When the last row of a list fades out, the row above it takes back its bottom edge, and drops its divider, in the
  frame the fade ends (the engine joins the fading row to it until then).
- A row or chip starts its fade one or two frames after the app drops it (the composition, then the first frame of
  the tween), as every exit of the kit.
- Focus on a row or chip the app removes is lost with it (F-list-06 stays the owner's).

Gate on `b54f2cb`: `LOCAL=1 ./gradlew :field-core:desktopTest :sample:desktopTest :field-core:ktlintCheck
:sample:ktlintCheck :field-core:checkKotlinAbi --continue` — 454 tests in 114 classes in `field-core` and 32 in 7 in
`sample`, none failed (read from the JUnit XML); `:field-core:compileKotlinWasmJs :field-core:compileKotlinIosSimulatorArm64
:field-core:compileAndroidMain` compile.

Not verified: the browser, iOS and Android (common code; compiled for wasm, the iOS simulator and Android only); a
screen reader beyond the semantics tree; a real touchscreen or trackpad; the sample at density 2 (its test runtime
skipped the 2560 × 1800 window; the kit's lab at density 2 was looked at).

