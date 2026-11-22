# B-89 — carousel: `carousel`

The look-and-motion pass of [B-89](../../docs/backlog/B-89-look-and-motion-pass.md) over `FieldCarousel`
(`FieldCarousel.kt`), 2026-11-22, desktop JVM on the Mac.

## How it was looked at

Two throwaway tests (deleted before committing), `runSkikoComposeUiTest` with the clock held, wrote contact sheets
of every 16 ms frame (ten frames a page, `<pass>-<step>-p<k>.png`), a per-frame pixel diff (pixels changed by more
than 6 in a channel from the frame before, with the changed box), every frame's registered item prims
(`x/w/p`, sorted by x), the focused item and the items' semantics nodes, and a check that no item's remembered
content moved to another index as items left the composition, to `/private/tmp/b89-carousel/before/` (logs
`lab-log-<pass>.txt`, `sample-log-<pass>.txt`):

- **a lab as an app composes it**: a `FieldHost` of 768 × 168 in a `FieldTheme` on the ground, the sample's
  `FieldCarousel(6, Modifier.width(720.dp), label = { "Item ${it + 1}" })` 24 in, with `onClick` (the sample has
  none, so a tap and the keyboard need it). Passes `dark-d1`, `light-d1`, `dark-d2` (density 2) and `dark-rm-d1`
  (reduced motion): a touch drag of 150 dp on «Item 2» and let go (`touch-drag`), one of 60 dp (`touch-drag-short`),
  the same by mouse (`mouse-drag`), a flick of 320 dp in 128 ms (`fling`) and one back (`fling-back`), a let-go
  grabbed again (`regrab`), a horizontal wheel (`wheel`), two wheel turns 150 ms apart (`wheel-fight`), a mouse
  drag let go and grabbed by a finger three frames later (`grab-settle`), a finger on the row while Tab brings an item
  to the start (`tab-grab`), a tap (`tap`), Tab three times, Shift+Tab twice, Right and Enter (`keys`), Tab five
  times 100 ms apart (`keys-fast`). In `dark-d1` also: the sample's own carousel without `onClick` dragged by finger
  and mouse (`sample-like-*`), 0, 1 and 2 items dragged and tabbed (`count0…2`), 20 items flicked (`count20-fling`),
  three flicks to the end (`end`), a row 260 wide (`narrow`).
- **the sample as it is**: `FieldUiSample(SampleSection.Containment)` in a 1280 × 900 window, the page scrolled to
  the «Carousel» group and the frame cropped to it, dark and light at density 1, dark at density 2: «Item 2» dragged
  160 dp by finger and let go (`touch`), by mouse (`mouse`), horizontal wheel turns of 1, 3, 10 and −10 units and a
  vertical one (`wheel`); in dark-d1 also the header's «Reduced motion» switched on and the drag again (`reduced`),
  and the theme switched to light (`theme`) (`sample-<pass>-<step>-p<k>.png`).

What holds, looked at in the sheets and read from the logs: the row stands at the page's keylines, 200 / 120 / 80 /
56, 8 apart, its labels 12 in on the 200 and the 120 (the page's «Покой»); the item under a finger or a mouse follows
it one to one, the others moving through the keylines, the leaving item shrinking to 56 and leaving the composition
only past the row's edge; the label fades between 120 and 80 and comes back; a tap presses an item with the medium's
ring and clicks it on release; a mouse drag does not click; Tab moves the ring item by item and each comes to the
start over 200 ms with the ring on it; Enter clicks the focused item; the row of 0 items is an empty 120-tall strip,
of 1 does not move; a vertical wheel scrolls the page, not the row; the theme switches in a frame with the geometry
unchanged; at density 2 every prim stands at the same dp as at 1 and the sheets are the d1 ones doubled; no item's
remembered content ever moved to another index (`mixed=[]` in every line of every log). The sample's mouse drag lets
go into the settle in the next frame, smoothly (`sample-dark-d1-mouse-*`).

## Findings

### F-carousel-01 — Shift+Tab cannot reach an item past the start: the focus leaves the row or wraps to its end (local)

Items past either edge of the row are not composed, so the focus search has no previous item once the first ones
have left. In the lab, Tab to «Item 3» (items 1 and 2 gone past the edge) and Shift+Tab: the focus wraps to the last
item, «Item 6», and the row races across every item to bring it to the start (`dark-d1-keys-p4.png` stab1+16,
`dark-d1-keys-p5.png` stab1+32…+176; `lab-log-dark-d1.txt` `keys`: `focus=[Item 6]`); a second Shift+Tab stays on
«Item 6», the only item composed (`dark-d1-keys-p6.png`, stab2: diff 0). On a page with other controls the focus
leaves the row backwards instead. The sample's items have no `onClick` and take no focus, so it shows only through
the API (`onClick`).

- B-27: «keyboard focus brings an item to the start», «every interaction works with … keyboard»; `cmp-ui-component`
  §4: Tab must not move blind.
- Local: `FieldCarousel.kt`.

### F-carousel-02 — a let-go row coasts, stands still for 64–80 ms, then moves again into the settle (local)

A touch let go hands the row to Compose's decay fling and only then, when the fling has ended, settles on the
nearest item. The fling's tail creeps at 1–2 dp a frame, the row stands still for four or five frames (diff 0), and
the settle starts again from rest: move, stop, move. A flick: 620 ms of coasting, five still frames, 176 ms of settle
(`dark-d1-fling-p4.png`/`-p5.png` fl-up+640…+704 still, the settle from +720; `lab-log-dark-d1.txt` `fling`); a slow
drag let go: 112 ms of creep, four still frames, then the settle (`dark-d1-touch-drag-p4.png` td-up+144…+192); in the
sample the same (`sample-log-dark-d1.txt` `touch` up+176…+256, and in light and at density 2). Under reduced motion
the row coasts 640 ms and then jumps 0.4 item (53 dp) to its item in one frame (`dark-rm-d1-fling-p5.png` fl-up+704,
diff 10 303 px; the sample's `reduced` up+256, 16 605 px).

- B-27: «a let-go row settles on the nearest item over `field.merge` (at once under reduced motion)»; a stop inside a
  settle is the jump/stall class of B-81.
- Local: `FieldCarousel.kt`.

### F-carousel-03 — a settle under way is not cancelled by a new scroll: it fights the finger and the wheel (local)

`settle` animates `position` in a coroutine of its own, outside the scrollable's mutex, and only a mouse drag cancels
it. A finger that takes the row during a settle is overruled for four frames: after a mouse drag, the row runs on
25 dp a frame under a finger moving 5 and jumps to the item (`dark-d1-grab-settle-p3.png` td-mv1…mv4); while Tab
brings «Item 2» to the start, a finger dragging right sees the row keep moving left (`dark-d1-tab-grab-p0.png`, `-p1.png`
td-mv1…mv4: x 15 → −6 → −21 → −33 as the finger moves +5 a frame). Two wheel turns 150 ms apart: the second is
fought by the settle of the first, the row reverses in the middle of the turn and, two turns of 0.4 item later, ends
back on «Item 1» (`dark-d1-wheel-fight-p1.png` w2+48…+128; `lab-log-dark-d1.txt` `wheel-fight`).

- `cmp-ui-component` §4 (a drag takes the gesture); B-27's own note that a newer target replaces the one under way.
- Local: `FieldCarousel.kt`.

### F-carousel-04 — a wheel turn under half an item springs back: the wheel cannot step the row (local; decided here)

A wheel has no letting go, so its end is treated as a let-go and rounded to the nearest item: one unit moves the row
7 dp and brings it back, three 20 dp, ten 84 dp — each springs back to «Item 1» after a pause (`sample-dark-d1-wheel-*`,
`sample-log-dark-d1.txt` `wheel`: wh1, wh3, wh10 all end at `Item 1@24/200`; the lab's `wheel` the same). A wheel
turned notch by notch never advances the row; it takes one continuous spin past 104 dp.

- The design is silent on the wheel; B-27 chose «settles on the nearest». The kit decides (D14) that a scroll with no
  letting go — a wheel or a trackpad's swipe — settles on the next item in the direction it moved, so one notch steps
  one item; queued for the owner with the other D14 motion.
- Local: `FieldCarousel.kt`.

### F-carousel-05 — the row scrolls until the last item stands at the start, the rest of the row empty (reported: the owner's)

`position` runs from 0 to `count − 1`, so the end of the row is the last item alone at 200 wide with nothing after it:
in the sample's 720 wide row of six, «Item 6» and 512 dp of ground (`dark-d1-end-p6.png`, `dark-d1-keys-p5.png`
stab1+160). The page draws the row at rest only; whether the row should stop when its last item reaches the end
keyline (filling the row) is a look and a decision of B-27's, not a defect of the code. Reported for the owner.

### F-carousel-06 — the arrow keys do nothing; every item is a Tab stop (reported: the owner's)

Right and Left move nothing (`dark-d1-keys-p8.png` right+16…+128, diff 0); a row of six clickable items is six Tab
stops. `cmp-ui-component` §4 asks for arrows within a group; B-27 chose Tab per item. Changing the keyboard model of
the row (one Tab stop, arrows between items) changes the kit's behaviour: reported for the owner.

### Seen, already known or not a defect, not reported

- A touch drag that starts on an item presses it for about 100 ms (`light-d1-touch-drag-p0.png` td-mv1…mv6): the
  known `fieldClickable` press inside a scroll (shape/).
- A leaving item is cut 4.5 dp past the row's start, where the row's clip leaves room for the focus ring, so its edge
  stands cut flat in the page's padding while it moves (`dark-d1-keys-p1.png` tab2+32, `sample-dark-d1-touch-p0.png`
  mv5…mv8); at rest nothing stands there. B-27's decision (the ring of an item at the edge), small, not reported.
- The keyboard's `pressKey` advances the test clock 50 ms, which reads as a jump between the sheets' frames in
  `keys-fast`; the positions are continuous (`lab-log-dark-d1.txt`).
- A row of 0 items is an empty 120-tall strip: the caller's.

## Fixes

| Finding | Commit | Kept test (`FieldCarouselMotionTest`) | Mutant | Killed |
|---|---|---|---|---|
| F-carousel-02 | `e3c6b0f` | `a let-go row glides to its item without standing still on the way` — a flick, a slow drag past half an item, a short one, one the other way, by a real touch; every frame from the first move after letting go to resting on an item differs from the one before, the row rests within 640 ms | `flingBehavior = snapFling` → `ScrollableDefaults.flingBehavior()` | yes: «drag -40.0 × 8: frames standing still … expected: <[]> but was: <[40, 41, 42, 43, 44]>» |
| F-carousel-02 | `e3c6b0f` | `under reduced motion a let-go row is on its item at once` — the frame the row moves in is on an item, and it stays | the reduced-motion branch of `glide` removed | yes: «on an item in the frame it moves: [(-35.0, 121.0), …]» |
| F-carousel-02 | `e3c6b0f` | `a glide leaves at the let-go's speed and comes to rest on its item` — the pure curve: ends exact, no step of 0.02 item in a millisecond, no overshoot, leaves at the let-go's speed | (held by the two above) | |
| F-carousel-03 | `377316c` | `a finger takes a settling row at once and it follows the finger` — a row settling after a mouse drag and one Tab is bringing to the start, a real touch dragging right; «Item 2» never moves left, and follows | the settle run on a `ScrollScope` of its own (`dispatchRawDelta`), outside the scrollable | yes: «mouse: the row moves against a finger dragging right: [-6.0, -14.0, -15.0, -12.0, -7.0, 3.0, …]» |
| F-carousel-04 | `9abfdb1` | `a wheel's turn ends on the next item the way it turned` — one notch on, another, one back, two turns 150 ms apart, ten back; a finger's short drag still returns; `carouselStepTarget` cases | the wheel's end rounded to the nearest (`projected.roundToInt()`) | yes: «one notch on … expected: <Item 1> but was: <Item 0>» |
| F-carousel-04 | `9abfdb1` | the same, «two turns» | `scroll.base = scroll.heading ?: before` → `before` (a turn under way forgotten) | yes: «two turns ==> expected: <Item 3> but was: <Item 2>» |
| F-carousel-04, after | `3d007cb` | the same, «one notch on, in a settle» (320 ms) | the wheel's step timed as a finger's glide | yes: «one notch on, in a settle … but was: <Item 0@-36.0/118.0, …>» |
| F-carousel-01 | `6fbaba2` | `Tab and Shift+Tab reach the items past either edge of the row`, `Tab pressed faster than the row moves reaches the item past its end` — the focused node's label and the item at the start, by real keys | the focus place removed (`if (!shown) continue`) | yes, both: «Shift+Tab from the item at the start ==> expected: <Item 1> but was: <Item 5>»; «expected: <Item 2> but was: <Item 0>» |
| F-carousel-01, after | `268bb7e` | `an item Shift+Tab brings back from past the edge wears the ring` — pixels of the focus colour above the item at the start, after Tab and after Shift+Tab | the item's own ring removed, the shape's ring back | yes: «Shift+Tab: the ring round the item come back, 0 px» |

How each is fixed, all in `FieldCarousel.kt`:

- F-carousel-02: the scrollable's fling is the carousel's own. It takes the item the decay would carry the row
  nearest to and glides there in one cubic that leaves at the let-go's speed and comes to rest on the item. **Decided**
  (D14; the design draws the row at rest): the glide takes 1.5 times the distance at the let-go's speed
  (`GLIDE_REACH`), within one to three settles (`field.merge`, 200…600 ms, `GLIDE_LONGEST`); from rest it is the
  smoothstep of the settle; the start's slope is held to three times the distance, so it never overshoots. Under
  reduced motion the row is on its item in the frame it is let go. A place within a thousandth of an item of one is that
  item (`onItem`), so a glide ends exactly on it.
- F-carousel-03: `settle` runs as the scrollable's own scroll (`MutatePriority.Default`): a drag or a wheel cancels it,
  and while it runs a finger takes the row at once (no slop: the scrollable starts a drag at once while it scrolls).
- F-carousel-04: a scroll with no finger on it (a wheel, a trackpad; the desktop's wheel ends in the fling) ends on
  the next item the way it moved, at least one on from the item it began from or from the one a glide it interrupted was
  heading to (`carouselStepTarget`), over one settle; a finger's let-go still ends on the nearest. **Decided** (D14):
  one notch, one item. `3d007cb` came from the after-frames: the first version timed the wheel's step as a finger's
  glide from the wheel's small end speed, 600 ms a notch (`sample-log-dark-d1.txt` of that run, wh1 still moving at
  end+320).
- F-carousel-01: with `onClick`, the one item past each edge of the row stays composed as a focus place only — no
  block, content or label, so nothing draws past the row — and comes to the start when focused, as any item does. The
  after-frames of the first version showed Shift+Tab bringing «Item 2» back without its ring (the shape's ring listens
  for focus only from when it is attached, and the item took the focus before it had a shape); `268bb7e` draws the ring
  from the item's own focus node, the same `fieldFocusRing` with the same radius and colour, the shape's ring off.
  `FieldCarouselBehaviourTest` asserted that the item past the start does not exist; two of those assertions now read
  `assertIsNotDisplayed()` (the row without `onClick` keeps no focus place, and its assertion is unchanged).

Goldens: none re-recorded. `FieldCarouselTest`'s eight references read the same pixels (at rest, pressed and focused
0 px; hovered 78 and 93 px, as measured). No public signature changed (the ABI dump was not updated).

After-frames, looked at (the same lab and sample passes, `/private/tmp/b89-carousel/after/`; the wheel steps now pause
300 ms of real time after each turn, see below):

- F-carousel-02: `after/dark-d1-fling-p1.png`…`-p3.png` — the flick glides 400 ms and rests, no still frame between
  (`after/lab-log-dark-d1.txt` `fling`: 24 frames of motion, then diff 0); `after/dark-d1-touch-drag-p3.png`…`-p6.png` —
  the slow let-go goes on at the finger's speed for 460 ms and rests; `after/sample-dark-d1-touch-p2.png`,
  `after/sample-log-*.txt` `touch` (dark, light, density 2): one glide, no still frame; `after/dark-rm-d1-fling-*`,
  `after/sample-dark-d1-reduced-*`: on the item in the frame of the let-go.
- F-carousel-03: `after/dark-d1-tab-grab-*` — the row follows the finger right from the first frame and rests on «Item
  1» where the finger left it; `after/dark-d1-grab-settle-*` — the finger takes the row and it moves with it.
- F-carousel-04: `after/sample-log-dark-d1.txt` `wheel` — 1 unit steps «Item 1» → «Item 2», 3 → «Item 3», 10 →
  «Item 4», −10 → «Item 3», each over 200 ms; `after/dark-d1-wheel-fight-*` — two turns, two items, no reversal.
- F-carousel-01: `after/dark-d1-keys-p4.png`…`-p8.png` — Shift+Tab brings «Item 2» and then «Item 1» back from past
  the start with the ring on it; nothing draws left of the row.
- Everything else as before: the keylines, the labels' fade, the tap, Enter, Tab, both themes, density 2, the theme
  switch; no item's remembered content moved to another index (`mixed=[]` in every log).

Gate, on the branch's head with the scratch tests deleted: `LOCAL=1 ./gradlew :field-core:desktopTest
:sample:desktopTest :field-core:ktlintCheck :sample:ktlintCheck --continue --rerun-tasks` — 306 tests in 102 classes,
none failed (read from the JUnit XML); both ktlint checks clean.

## Not verified

- The browser, iOS and Android: not run; the change is common code with no platform part. The fling's decay is the
  platform's spline (`rememberSplineBasedDecay`), so a flick may carry a different number of items on each.
- A real wheel and a trackpad: the desktop's wheel ends its scroll on a timeout of real time, not on the test's clock,
  so the wheel test and the wheel frames pause 300 ms of real time after a turn; a test unit of the wheel moved the row
  7–10 dp, and what a notch of a real mouse moves was not measured.
- A screen reader over the focus places past the edges (they keep their label): only the semantics tree was read.
- F-carousel-05 and F-carousel-06 are the owner's; nothing was changed for them.
