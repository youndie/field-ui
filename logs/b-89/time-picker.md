# B-89 — time picker: `time-picker`

The look-and-motion pass of [B-89](../../docs/backlog/B-89-look-and-motion-pass.md) over `FieldTimePicker`, as the
sample composes it (the Selection section's «Date and time» group, the last on the page), 2026-11-22.

## How it was looked at

A throwaway test in `:sample` (deleted before committing) composed `FieldUiSample(SampleSection.Selection, mode)` in
`runSkikoComposeUiTest` with the clock held, scrolled the page to its end so the whole picker stands in the window, and
wrote contact sheets of frames 16 ms apart (the keys 32), each frame over its per-frame pixel diff (pixels changed by
more than 6 in a channel from the frame before, in orange below it), to `/private/tmp/b89-time-picker/before/`, with a
log per pass (`log.txt`: each frame's changed pixels, both drums' values, and the hours labels' places in dp):

- **passes**: dark and light with motion at density 1 (`sample-dark-mo-d1`, `sample-light-mo-d1`), dark with motion
  at density 2 (`sample-dark-mo-d2`), reduced motion switched on from the header's own switch, dark at 1
  (`sample-dark-rm-d1`);
- **per pass**: at rest (`rest-*`); a slow touch drag up the hours, 4 dp a frame for 160 dp (`drag-slow-*`); a fast
  one down, 50 dp a frame for 300 dp (`drag-fast-*`); a flick of eight 20 dp moves inside one frame (`flick-*`);
  three moves of 25 dp in every frame for eight frames, through 23 → 0 (`multi-*`); a drag of 48 dp, released, and a
  new drag 48 ms into the settle (`resettle-*`); a tap on the neighbour below (`tap-next-*`); a mouse drag down the
  minutes (`mouse-drag-*`); the wheel on the minutes, three notches down and one up (`wheel-*`); a trackpad's twelve
  scrolls of 0.1 (`trackpad-*`); the keyboard — focus on the hours, Up, Up, Down, Tab, Down, Down, Page Down, Home, a
  digit (`keys-*`);
- **set by the app** (`byapp-dark`, `byapp-light`): a `FieldHost` in a `FieldTheme` on the ground as the sample
  composes it, the values set from code to 7, 0, −1 and 125 (`set-*`), the hours dragged through 23 → 0 (`wrap-drag-*`),
  an app that takes the change 20 ms late — a frame — (`late-*`), and an app that refuses every change (`refuse-*`);
  enlarged rows in `before/crops/`.

What was right and stays: the block, the drums, the lines, the colon and the bar at every density and in both themes
as the page draws them; a drag turning a value every 60 dp, by touch and by mouse, the turns counted inside a move (a
flick and several moves a frame land on the right value, through the wrap 23 → 0); a wake every 14 dp of a drag; the
settle over `field.merge`, and at once under reduced motion, where no wake is sent; the values wrapping and −1 / 125
shown as 23 / 05; the keyboard's ring on the focused drum only, moving with Tab; the light: the picker has no source
(the lines are accent shapes the page draws without a glow, and none is drawn). The picker reads `LocalFieldHost` only
to send the wake from its drum's centre (`positionOf`, `emit`); nothing wrong was seen there — under reduced motion the
host drops the wake itself.

## Findings

### F-time-picker-01 — a drag during the settle is lost while the settle runs (local)

The settle is launched and never kept: a new drag in its 200 ms writes the drum's offset while the settle overwrites it
every frame with its own tween, so the drum does not follow the finger until the settle ends, and what the finger moved
meanwhile is lost. `resettle` (`sample-dark-mo-d1/log.txt`, `resettle-1.png`): released 30 dp down at +176, pressed
again at +208 and dragged up 6 dp a frame — the drum went on down at the settle's pace (622 → 592 by +368) and only then
moved with the finger; 12 dp of the drag went nowhere. The same class was fixed in other components (a settle not
cancelled by a new drag or wheel). **Decided**: a press on a drum that is still moving catches it where it stands, as a
scrolling list is caught; the drag, the wheel and the keys stop the settle before they move the drum.

### F-time-picker-02 — the value swaps its size and colour in one frame at the half step (local)

The drum draws the value it holds in 40 / 48 `text` and every other in 22 / 28 `muted`; the turn happens at half a step,
so in the frame the drum passes 30 dp the large value becomes small and its neighbour large, 18 sp apart
(`sample-dark-mo-d1/drag-slow-1.png` +416 → +448: «10» large on the upper line, then small, and «11» large on the lower;
the same in every drag, both themes, density 2). The page draws a drum at rest and 14 dp off it, the value still
large; it never draws the half step. **Decided** (D14): a label's size and colour follow its distance from the centre —
the value's look up to 15 dp away (a quarter step, past the page's 14), a neighbour's from 45 dp (three quarters),
smoothstep between, so at the half step both stand halfway. At rest and at the page's 14 dp nothing changes.

### F-time-picker-03 — the wheel and the keys cut the value in one frame (local)

A drag rolls the drum and lets it settle; a wheel notch or an arrow key changes the value in one frame — the new value
stands between the lines at once, nothing moves (`wheel-0.png` +48, +128, +208: a diff of the glyphs only;
`keys-0.png` +146, +228, +570). The wheel is the mouse's way to scroll the drum, and the page's word for scrolling is
motion. **Decided** (D14): a notch or a key turns the drum by one and it rolls the step from where the drum stood, over
`field.merge` with the drag's smoothstep — the settle the drag already has; at once under reduced motion. No new number.

### F-time-picker-04 — the wheel leaves no wake (local)

components.json `time-picker` says «при прокрутке след medium.wake» and the page draws «Прокрутка часов: след
medium.wake»; the drag sends it, the wheel sends nothing (`wheel-0.png`: only the glyphs change, no ring in any frame).
**Decided**: each turn of the wheel sends one wake from the drum, as 60 dp of a drag sends four. The keys send none
(a key is not a scroll; the slider's keys send no wave either).

### F-time-picker-05 — a trackpad spins the drum a value per event (local)

The wheel turned the drum by one for every scroll event, whatever its size: a trackpad's gesture arrives as many small
deltas, and twelve of 0.1 — a little more than one notch — turned the minutes from 30 to 42 (`trackpad-0.png`,
`trackpad-1.png`, log +48 … +400). **Decided**: the scroll is summed, and a turn comes with each whole notch (1.0) of it,
at most one per event; a change of direction starts the sum over. A mouse's notch of 1 turns one value, as before.

### F-time-picker-06 — an app that answers late or refuses makes the drum jump a step (local)

The drum resets its offset by a step as it turns and draws around the value the app passes back, trusting it to arrive
in the same frame. An app that takes the change a frame late (a view model's flow) leaves a frame where the old value
stands a step off: the drum jumps 60 dp back and then forward (`byapp-dark/late-1.png`, enlarged
`before/crops/late-1-row0.png`, the 4th frame: «11» large on the lower line between «11» on the upper and «12» on the
lower). An app that refuses the change (a clamp) turns the drag into a saw: the value climbs 30 dp and jumps back 60, on
every half step (`before/crops/refuse-0-row0.png`). **Decided**: during a drag, a wheel's or a key's roll and its settle,
the drum draws around the value it turned to; when it comes to rest it rolls to the app's value from where it stands if
the app has not taken it (at once under reduced motion).

### F-time-picker-07 — no momentum, and the settle starts from rest (reported: owner's call, B-43)

A flick stops where the finger left it, and the settle starts from standing (smoothstep), whatever speed the finger had:
the drum stands about two frames after a fast release (`drag-fast-1.png` +240, +256; `flick-0.png` +176) and then
eases back to the nearest value, which may be against the motion. B-43 chose «settles on the nearest value over
`field.merge`», queued as B-58 #25; a flick that carries the drum on, or a settle that leaves at the finger's speed, is
a behaviour change for the owner.

### F-time-picker-08 — a tap on a neighbour does nothing (reported: a behaviour the design does not draw)

A tap on «11» below the hours did nothing — no turn, no wave (`tap-next-*.png`, every frame unchanged). Many drums
turn to a tapped neighbour; the design draws no tap on the drum and B-43 chose none. The owner's.

### F-time-picker-09 — 24 hours only; no typing, no Page Up / Down, Home, End (reported: not drawn)

The picker has no 12-hour mode and no AM/PM, and the keyboard turns a drum only by the arrows: Page Down, Home and a
digit did nothing (`keys-1.png`). The design draws neither; B-58 #25 already lists «24 hours only». Recorded, not
changed.

### Seen and already known

- A value set by the app is a one-frame cut (`byapp-*/set-0.png`): the owner's call, as known.
- The accent lines are drawn over the values passing them (`drag-slow-1.png` +384, +416): the page says the lines stay
  while the values move; as built in B-43.
