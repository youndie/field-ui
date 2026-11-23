---
id: B-109
title: "After the MVP: a device opening by split and morph; the time picker's 12-hour format"
status: done
priority: P3
size: M
stage: stage-6-later
---

# B-109 — After the MVP: a device opening by split and morph; the time picker's 12-hour format

The designer's **26**: opening a device on the list screens — the row parts from its panel over `field.split`, then grows into the card over `field.morph`; an instant change is allowed for the MVP. **43**: the time picker's 12-hour format after the MVP.

- AC: when taken up, each with frames and kept tests.

## Result

Looked at in frames first: throwaway tests (deleted) rendered both list screens in a `FieldHost` as the sample hosts
them, dark and light, at density 1, a tap on a row below, above and next to the open device and on the list's first and
last, every 16 ms for 700 ms, with a per-frame pixel diff; and the 12-hour picker's turns by key, drag and wrap. Sheets
looked at: `scratchpad/shots/after/{phone,desk}-{down,up,next}_{Dark,Light}.png`, `…_Dark_reduced.png`,
`scratchpad/shots/twelve/{key,drag,wrap}_{Dark,Light}.png` (the session's scratchpad, not kept).

### 26 — opening a device

**What it does.** A tap on a closed device: the open device's card shrinks into its row over `field.morph` (280 ms,
smoothstep) while the tapped row parts from its panel over `field.split` (240) — the card panel's own `separated`, neck
and all — and turns selected (`select.change`, 160). Then the screen is laid out around the new device, and the new
card grows from the parted row over `field.morph` while the old row joins its panel over `field.merge` (200) and turns
back. 560 ms in all. On the desktop the detail panel is the card: it shrinks into the open row's rectangle (the list's
one-row selected panel) and grows from the tapped one to its place at (580, 184), 652 × 472. Under reduced motion
nothing parts or grows: the new card stands at once and its words fade in over 150 ms (`reducedMotion.morph`, as the
kit's FAB sheet, side sheet and drawer do).

**Decided here (D14):**

- the two run together in two halves of `field.morph` each, not one after the other (1 s): the split ends 40 ms before
  the first half, the merge 80 ms before the second;
- the card's words and the row's cross-fade over the first 30 % of the growth (the panel's rows fade their content over
  30 % of theirs), and the card's content is shown through the card as it grows, never past it (the menu's growth,
  B-89); on the desktop the open row's words (500, the accent mark) and a closed row's (400) cross-fade on the row that
  parts or joins, over its half;
- a tap during a change waits for it to end, and the last tap is the one opened: a change cut halfway would leave a card
  the size of neither;
- a row set apart at the list's very top or bottom leaves its outer gap out (the card it becomes stands at the list's
  edge), by a layout modifier in the sample.

**How it holds without a jump.** The rest states are the screens as they were, byte for byte (rest renders of both
screens, both themes, three open devices: identical PNGs before and after). Between the halves the screen's structure
changes, and each part stands where it stood: a panel with a row apart is the same picture as the panels around a
one-row panel (0 px), and the card shrunk to the row's 56 dp showing the row's words is the selected row within 12 px of
edge anti-aliasing. The frames on either side of the take-over differ by 11–13 px on the phone (24–30 light) and 63–114
px on the desktop (corner and edge pixels of the two rows; the most beside the tapped row's edges when it is the list's
first), against thousands for a frame of motion.

**What it took in the kit.** One fix, no public API: a row separated when its panel is first composed now stands apart
from its first frame (`SwipePanel`), as a row selected then is lit from it; before, it parted again from nothing, so the
row that had just been the card jumped 24 dp. It applies to `FieldList`'s selected row too, which no longer splits on its
first appearance. The desktop lays its list and detail panel out in one `Layout`: read from the row's coordinates, the
panel stood one frame where the row had been (1 732 px at the take-over), as the card was placed before the list's rows
in the same pass. The kit keeps its tokens internal, so the sample names `field.morph`'s 280 and the reduced 150 itself,
held to `tokens.json` by a test.

**Kept tests** (`sample/…/DeviceOpeningTest`): the phone's row parts (56 → 68 dp under its neighbour) before the card
grows, the card only shrinks to 56 and then only grows to 120, the half lasting 240–300 ms from the first moved frame,
no frame changing the card's height by 12 dp; the desktop's detail panel ends the first half on the open row's rectangle
and starts the second on the tapped one's, moving under 30 dp a frame within each half; the take-over changes at most
150 px, phone and desktop, both themes, a row below, at the top and at the bottom; under reduced motion the card is the
new device's in the next frame at its rest size, its words still fading; a tap during a change waits; the durations are
the tokens'. In field-core, `FieldCardBehaviourTest`: a row separated at first composition is apart in the first frame.

### 43 — the 12-hour format

`FieldTimePicker(…, twelveHour = true)`: an hours drum of 12, 1 … 11, the minutes, and a third drum of the half of the
day, `FieldStrings.am` over `pm` («AM», «PM», the drum named «AM or PM», `dayPeriod`). The value stays the 0–23 hour, so
a consumer converts nothing: 12 AM is 0, 12 PM is 12, 11 PM is 23. The 24-hour picker is unchanged, its six parity cells
included.

**Decided here (D14):**

- **a third drum**, not a segmented pair: it reads as the picker's own part, and takes the drag, the wheel, the arrows,
  a tap on the other word and the ring as the drums do; it **does not wrap** — AM has nothing above it, PM nothing below —
  so a drag stops at its ends (the word stays between the lines), a fling rolls at most to the other word, a key or a
  notch past an end does nothing;
- **the layout**: the three drums at the two-drum picker's pitch of 108 (a drum and the colon's 28), the group 296 wide
  centred in 328 — the hours 16 in, the colon 100, the minutes 124, the half of the day 232 — so 16 in on either side,
  the title's own inset; the block keeps 328 × 288;
- **the hours as a clock says them**, 12, 1 … 11 with no leading zero; the minutes keep theirs; the words in the value's
  40 / 48 · 300 as every drum's value («PM» is about 66 of the drum's 80);
- **turning the hours keeps the half of the day** — 11 PM turns to 12 PM, 12 AM up to 11 AM — as on any hours drum;
  turning the half of the day keeps the clock's hour and the minute;
- **typing**: digits name the clock's hour (1, 2 → 12; 0, 9 → 9; a 0 alone waits; 1, 3 → 3, as the 12-hour clock has no
  13), within the drum's half of the day; on the third drum a letter that begins exactly one of the two words sets it
  (A, P in English; the character the key types, else its Latin letter), digits nothing.

**Kept tests** (`FieldTimePickerTwelveHourTest`): the mapping and the drums' states for 0, 12, 23 and 9; the three drums'
places and the colon's; the hours wrap within the half and keep the minute, by key and wheel; the half of the day by
key, letter, wheel, tap and drag, stopping at its ends, a fling resting on its end; a drag past AM holds it still (under
0.5 dp) and a turn to PM rolls with no step over 10 dp a frame; typed hours. The 12-hour picker is in the QA sweeps
(`KitSubjects`, `ComputedValuesTest` with −1:75).

**Goldens.** The kit's first own goldens, for a state the design does not draw: `snapshots/kit/FieldTimePicker_TwelveHour_{Dark,Light}.png`
(9:30 PM), recorded and looked at, compared by `KitGoldens` at the parity's measure (0 px over 16 levels); a missing one
is recorded and the test fails, so none is taken unseen. No reference or parity cell moved.

### Mutants

Fifteen, each killed after committing: the aimed test named among the failures in the JUnit XML, the file restored,
`git status` clean.

| # | Mutant | Aimed test (killed) |
|---|---|---|
| 1 | `timePickerHour24` drops the afternoon | the hours read 12, 1 to 11 … (and four more) |
| 2 | the third drum 4 dp right | three drums stand at the pitch …; the golden |
| 3 | the hours drum always in the morning | the hours wrap within the half of the day … |
| 4 | the third drum's keys and notches past its ends (`reach` dropped) | the half of the day turns … stops at its ends |
| 5 | the drag's clamp at the ends removed | a drag past the end holds the word … |
| 6 | the 12-hour hours typed as 0–11 | digits typed on the 12-hour hours … |
| 7 | the hours with a leading zero | the hours read 12, 1 to 11 …; the golden |
| 8 | the panel's first-frame apart removed | a row separated when the panel is first composed … |
| 9 | the first half skipped (`snapTo(0)`) | the phone's row parts … (and three more) |
| 10 | the desktop's panel grows from the list's top | the desktop's detail panel shrinks … |
| 11 | the outer gap kept at the list's top | the layout … takes over without a jump |
| 12 | the row's words not shown in the shrunk card | the layout … takes over without a jump |
| 13 | reduced motion ignored | under reduced motion the device opens at once … |
| 14 | a tap during a change dropped | a tap during a change waits for it … |
| 15 | `MORPH_MS` 300 | the opening's durations are the design's tokens (and three more) |

### Left

- Under the first half the shrinking card shows its details clipped by its edge, as the menu's growth does; the owner may
  prefer the details faded first (queued, B-58 60).
- Where the design's screens would put a device's opening on a tablet or in another list, the sample's choreography is
  the sample's: the kit has no `FieldCard` that grows from a row's rectangle. Should apps want it, it would be a
  component of its own.
