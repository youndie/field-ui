---
id: B-94
title: "An ellipsized label stays inside its box"
status: done
priority: P2
size: S
stage: stage-5-owner
---

# B-94 — An ellipsized label stays inside its box

Found in [B-89](B-89-look-and-motion-pass.md), F-tabs-06 and the chip pass: an ellipsized `FieldLabel`'s ink stands up to 2 px past its box in a tab, 3.5 dp in a 140 dp centred chip. Likely cause: the label centres by `getLineRight − getLineLeft`, which does not include the ellipsis.

- **The decision and its reason.** An ellipsized line is not shifted to centre; it starts at its box and ends inside it.
- AC: a long label in a tab and in a centred chip draws no ink past its box (kept test, killed mutant); goldens unchanged.

## Result

- **Cause.** As guessed: `FieldLabel` centred its line by `getLineRight(0) − getLineLeft(0)`, and for an ellipsized
  line that width leaves out the ellipsis (in «Notifications and alerts» at 100 dp: a line of 83.8 against a box of
  100, so the line stood 8.1 dp in). A second cause hid the obvious fix: Skiko answers `isLineEllipsized(0)` **false**
  for that line (while `hasVisualOverflow` is true and the line ends at character 14 of 24), so asking it changed
  nothing.
- **Fix** (`type/FieldLabel.kt`). A line counts as cut when `isLineEllipsized(0)` says so or it ends before the text
  (`getLineEnd(0) < text.length`); a cut line is not centred: it starts at its box (the text's own width fills it, so
  the offset is 0) and its ellipsis ends inside. `hasVisualOverflow` was tried and left: it is also true when the box
  is too short, which would have stopped centring a whole word. A label that fits is centred as before (D19).
- **Numbers** (`/private/tmp/b89-shape/b94-before/`, `/private/tmp/b89-shape/b94-after/`, `labels.txt`; type.label,
  boxes 100–140 dp every 4): before, the ink ended 1–5 px past the box at density 1 and 2–9 px at density 2, and
  started 5–9 px in, jumping between widths; after, it starts at the box (the first column of the «N») and ends 0–7 px
  inside at density 1, 1–15 px at density 2. The 140 dp centred chip: before, «Notifications and…» ended 3.5 dp past
  its box; after, inside. The tab of a 320 dp segmented control: before, 2 px past its box (cell less 8 dp); after,
  inside.
- **Kept test**: `FieldLabelEllipsisTest` — the label in boxes of 100–140 dp every 2 dp at densities 1 and 2 (the ink
  ends inside the box and starts within 2 px of its start), and a 140 dp `FieldChip` and the first tab of a 320 dp
  `FieldSegmented` with «Notifications and alerts» (the ink ends inside the label's box), read from the pixels drawn.
- **Mutants** (after commit `516a309`, the test run, the `<failure>` read in the JUnit XML, `FieldLabel.kt` checked
  out again):

  | Mutant | Killed by |
  |---|---|
  | centred by the line width again | «density 1.0, chip: the ellipsis ends at 131, the box at 127»; «density 1.0, 100 dp: the ellipsis ends at 121, the box at 119» |
  | `isLineEllipsized(0)` alone | the same two failures |
  | the first, with the chip's assertion disabled | «density 1.0, tab: the ellipsis ends at 99, the box at 97» |

- Goldens and references unchanged: no golden draws an ellipsized label (the whole `desktopTest` green).
- **Not verified**: the browser and iOS text stacks (Skia on both, so likely the same `isLineEllipsized` answer, not
  run); a right-to-left label (not run).
