# B-89 — badge: `badge`

The look-and-motion pass of [B-89](../../docs/backlog/B-89-look-and-motion-pass.md) over `FieldBadge` (a number, a
dot, the compact badge an icon carries) and `FieldBadgedBox`, 2026-11-22, desktop JVM on the Mac.

## How it was looked at

A throwaway test (deleted before committing) in `sample`'s desktop tests, `runSkikoComposeUiTest` with the clock held,
wrote contact sheets and a per-frame pixel diff (pixels changed by more than 6 in a channel from the frame before,
with the changed box) to `/private/tmp/b89-badge/` (not kept; the diff log is `log.txt`):

- **the sample as it is**: `FieldUiSample(SampleSection.Communication)` in a 1024 × 768 dp window, cropped round the
  «Badges» line (the «12», the dot and the bell with its «3»), dark and light at density 1, dark at density 2: two
  seconds at rest every 32 ms (`sample-<mode>-d<n>-rest.png`, enlarged `…-restz.png`), a touch press on the bell held
  160 ms and released (`…-press.png`), a mouse entering and leaving the bell (`…-hover.png`);
- **a badge that comes, goes and counts**, which the sample's never does: a `FieldHost` in a `FieldTheme` as the
  sample composes them, with one badge state shared by four places — a full badge on a `FieldIconButton` in a
  `FieldBadgedBox` (as the sample), a compact badge on a 24 dp `FieldIcon` (as the page), a badge standing alone, a
  compact badge over the navigation bar's second item (the bar has no badge slot, so it is laid over the icon by
  hand), and a badge at the end of a `FieldList` row. The state stepped none → 1 → 9 → 10 → 99 → 999+ → "" → none →
  dot → none, every step captured for 192 ms in 16 ms frames (`lab-<pass>-to-<state>.png`, the settled frames side
  by side in `lab-<pass>-keys.png`); then the theme switched with the «3» shown (`lab-<pass>-theme.png`) and a touch
  press on the «Archive» row beside the badged «Inbox» row (`lab-<pass>-press-row.png`). Passes: dark and light at
  density 1, dark at density 2, light at density 2 under reduced motion (`lab-dark-d1`, `lab-light-d1`,
  `lab-dark-d2`, `lab-light-d2-rm`).

What holds, looked at in every sheet: every change of the badge — appearing, a count growing a digit, the dot, going
— lands in one frame and stays: the diff of every step is one frame of change and zeros after (`log.txt`, «to-…
diffs»), with no frame of the old width, the old text or a capsule without its number; the capsule grows with its
number (20 for one figure, 6 + figures + 6 after) and the text stays centred in it, at density 2 as at 1; the light
theme draws the ground's colour on the accent as the dark one does; a press's wave and a press on the bell pass by the
badge without moving its number, the capsule's rim swelling with the medium as every shape's does (research D4);
the theme switch is one frame; under reduced motion nothing of the badge moves. The badge is no light source, as the
page draws it (the page's light mask has no badge).

## Findings

### F-badge-01 — a long number on an icon covers the icon it counts for (local)

`FieldBadgedBox` pins the badge's right edge 10 dp past its content's and lets a longer number grow to the left, over
the content. The compact «999+» on the 24 dp bell is wider than the bell and stands over all of it but the clapper;
on the navigation item likewise; «99» already covers two thirds of the bell (`lab-dark-d1-keys.png` and
`lab-light-d2-rm-to-999p.png`, the first two columns and the navigation item, from +16).

- The design: the page sets one badge on an icon, the «3», 20 wide, its right edge 10 past the bell's and its top 6
  above it («На иконке»); it is silent on a wider number (D14). The kit decides: a number grows away from the icon,
  its start where the 20 dp badge's start is (10 dp inside the icon's end), so the icon shows whatever the count.
  The page's «3» and the dot stand where they stood: no golden moves.
- Local: `FieldBadge.kt` (`FieldBadgedBox`).

### F-badge-02 — an empty number draws a blank capsule twice the dot (local)

`FieldBadge("")` is not the dot: it is a 20 dp accent disc with no number in it, and it says an empty
`contentDescription` (`lab-dark-d1-keys.png`, «empty»: the blank discs beside the bells, on the navigation item and in
the row, against the dot two frames on). An app that writes a count as text (`if (n > 0) "$n" else ""`) gets it.

- The design: «число … ; точка Ø 10» — a badge is a number or a dot; nothing draws a capsule with no number. The
  KDoc already says «without one, a dot». A blank text is no number: it is the dot.
- Local: `FieldBadge.kt`.

### F-badge-03 — the sample's bell badge floats off the bell (reported: `sample/`, and the kit's question)

The sample composes `FieldBadgedBox({ FieldBadge("3") }) { FieldIconButton(…) }`: the full badge, 20 tall in 12 / 16,
where the page draws the compact one (16 tall, 11 / 16) on an icon; and on an icon button, whose bounds are its 48 dp
target, not the 24 dp icon, so the badge's right edge stands 10 past the target's — 22 past the bell's — and its top
6 above the target, 18 above the bell: the «3» floats by itself 12 dp off the bell's corner
(`sample-dark-d1-rest.png`, `sample-dark-d2-rest.png`; bounds in `log.txt`: the button 92..140 × 184..232, the bell
104..128 × 196..220, the badge's right edge at 150 where the page's would be at 138). Pressed, the badge sits on the
corner of the button's block (`sample-dark-d1-press.png`, dn+80…up+32).

- The design: «На иконке», on the icon. The sample is not this group's file; and how `FieldBadgedBox` finds the icon
  inside an icon button (an inset, a parameter, or a badge slot on `FieldIconButton`) changes the kit's API: reported.

### F-badge-04 — a navigation item cannot carry a badge (reported: `nav-bar-rail`)

`FieldNavItem` is a label and an icon; neither the bar nor the rail takes a badge, so the lab laid one over the
bar's second icon at offsets read from the bar's internals (183, 14). It draws as the page's badge on an icon would
(`lab-dark-d1-keys.png`, the navigation item), but no app can do it without those numbers. The design draws no badge
on a navigation item; a slot is the navigation group's API and a look the design does not draw: reported.

### F-badge-05 — a badge appears, goes and recounts in one frame (reported: a look the design does not draw)

Appearing, disappearing and a count growing a digit are a cut, with no frame between (`log.txt`: one changed frame
per step, then zeros). The page calls the badge «статичный» and draws no entrance, so the cut is the design's; an
entrance or a count that rolls would be a look the design does not draw, for the owner to decide.

## Fixes

| Finding | Commit | Kept test (`FieldBadgeBehaviourTest`) | Mutant | Killed |
|---|---|---|---|---|
| F-badge-01 | `f6d25e4` | `a longer number on an icon grows away from the icon, not over it`: the compact «3», «99» and «999+» on a 24 dp `FieldIcon`, by bounds — the «3»'s end 10 past the icon's, every top 6 above it, a wider number's start 10 inside the icon's end | `OVER_RIGHT − minOf(p.width, HEIGHT)` → `OVER_RIGHT − p.width` (grown from the end, as before) | yes: «99: its start 10 inside the icon's end, as the «3»'s: expected 110.0.dp, was 105.0.dp» |
| F-badge-02 | `3070428` | `a blank number is the dot`: `FieldBadge("")` and `FieldBadge(" ")` are 10 × 10 | `text.isNullOrBlank()` → `text == null` | yes: «Actual width is 20.0.dp, expected 10.0.dp» |

No golden moved: a badge up to 20 dp (the page's «3», the dot) stands where it stood, and `FieldBadgeTest`'s six
parity cells read the same pixels as before. No public signature changed (the ABI dump was not updated).

After-frames, looked at (the same lab passes, `/private/tmp/b89-badge/after/`; the frames above are under `before/`):

- F-badge-01: `after/lab-light-d2-rm-keys.png`, `after/lab-dark-d1-keys.png` — «99» and «999+» on the bell and on the
  navigation item start where the «3» starts and grow to the right; the bell shows whole beside them. The «1», «9» and
  the dot stand as before.
- F-badge-02: the same sheets, «empty» — the dot, the same as the «dot» frames.
- Every step still lands in one frame (`after/log.txt`). The full badge on the icon button stands where it stood
  (F-badge-03, reported).

Gate, on the branch's head with the scratch test deleted: `LOCAL=1 ./gradlew :field-core:desktopTest
:sample:desktopTest :field-core:ktlintCheck :sample:ktlintCheck --continue` — 275 tests in 100 classes, none failed
(read from the JUnit XML), both ktlint checks clean.

## Not verified

- Right-to-left: `FieldBadgedBox` now places by `placeRelative`, which mirrors the start into the icon's left
  side; no RTL frame was captured.
- wasm, iOS and Android: not run; the change is common layout code with no platform part.
- A screen reader's reading of a badge (the dot says nothing, a number says only its figure) was not part of this
  pass.
