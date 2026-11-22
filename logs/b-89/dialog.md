# B-89 — dialog: `dialog`

The look-and-motion pass of [B-89](../../docs/backlog/B-89-look-and-motion-pass.md) over `FieldDialog` and its
`DialogButton` (`FieldDialog.kt`), 2026-11-22, desktop JVM on the Mac.

## How it was looked at

One throwaway test (deleted before committing), `runSkikoComposeUiTest` with the clock held, wrote contact sheets of
every 16 ms frame, a per-frame pixel diff (pixels changed by more than 6 in a channel from the frame before, with the
changed box), the pane's bounds, the focused node and the scrim's colour at one point in every frame, to
`/private/tmp/b89-dialog/before/` (each pass's `log.txt`):

- **the sample as it is**: `FieldUiSample(SampleSection.Containment)` in a 1280 × 900 px window, the page wheeled down
  to «Overlays», the dialog opened by «Dialog» into the window's overlay slot. Passes: dark by the mouse at density 1
  (`sample-dark-d1-mouse/`) and 2 (`sample-dark-d2-mouse/`, a 640 × 450 dp window), light by touch
  (`sample-light-d1-touch/`), the header's «Reduced motion» on (`sample-rm-dark-d1-mouse/`). Steps: opened
  (`open`, `open-rest.png`), four Tabs and a Shift+Tab (`tabbed`), closed by Escape, «Cancel», «Forget» and the scrim
  (`escape`, `cancel`, `forget`, `scrim`), each from a fresh opening (`open-2…4`).
- **a lab as an app composes it**: a `FieldHost` of 390 × 600 on the ground in a `FieldTheme` (breathing off), an
  «Open» button whose `FocusRequester` is passed as `returnFocus` and a «Behind» button, the dialog composed under
  `if (open)` as the sample does. Passes `dark-d1`, `light-d1` (`long-light-d1` for the light theme's long text),
  `dark-d2`, `rm-dark-d1` (reduced motion); long title, body and actions (`long-dark-d1`, `long-dark-d2`,
  `long-light-d1`); a small window of 300 × 240 with the sample's words and with the long ones (`small-dark-d1`,
  `small-long-dark-d1`); no text and no dismiss button (`bare-dark-d1`). Steps: opened (`open`, `open-rest.png`), four
  Tabs (`tabbed`), closed by Escape, the confirm button, the dismiss button and the scrim, the theme switched while
  open (`theme-switch`), the opener clicked again (`double-open`).

What holds, looked at in every sheet and read from the logs: it fades in with its scrim over `overlay.fade`
(150 ms, smoothstep) as one layer, from the third frame after the state changes, with no scale or travel (the pane's
bounds the same in every frame, `(35,216 320x168)` in the lab, `(480,366 320x168)` in the sample, `(70,432 640x336)`
px at density 2: exactly twice). Both themes draw the same geometry in their colours; the page's accent fills dim
under the scrim (the scrim's point 11/16/20 → 5/8/10 dark, 238/240/242 → 119/120/121 light). The focus moves into it
a frame after it composes (onto the holder, no ring), Tab goes to «Cancel», then «Forget», each with its ring 6 dp in
(`lab-dark-d1/tabbed.png`), and never to the page behind; Escape, «Cancel», «Forget» and the scrim each call their
callback once; the opener has the focus back when it is passed (`lab-*/log.txt` `focus after …: [opener]`). Under
reduced motion it fades the same, as designed (B-69). At 300 dp it is 280 wide, the design's minimum, 10 from each
side; the sample's words wrap to two lines in it and fit (`small-dark-d1/open-rest.png`).

## Findings

### F-dialog-01 — it opens by a fade, and goes in one frame by every way it is let go (local)

Escape, «Cancel», «Forget» and the scrim each take the dialog and its scrim off the screen in a single frame: the
whole window changes at once (`sample-dark-d1-mouse/log.txt` `escape`/`cancel`/`forget`/`scrim`: 1 144 217 px at
+66 or +76 and nothing before; `lab-dark-d1/log.txt`: 234 000 px of 234 000; the light, touch, density-2 and
reduced-motion passes the same). The sheets show the frame before with the dialog at full scrim and the next with the
page at full brightness (`lab-dark-d1/escape.png`, `confirm.png`, `sample-dark-d1-mouse/cancel.png`,
`sample-dark-d2-mouse/forget.png`). It does not close the way it opened.

- B-82's class, an animation missing on exit (the menu closed at once). components.json `dialog` draws the
  appearance only («появление: проявление вместе со скримом за overlay.fade»); B-69 left the exit to the app, and the
  API cannot do otherwise: the dialog has no `open`, so it is gone the moment the caller stops composing it.
- Designed here (D14), the reverse of the entrance: when `open` turns false it fades out with its scrim over
  `overlay.fade`, 150 ms smoothstep, and then leaves the composition; under reduced motion the same, a fade being
  motion's reduced form. The bottom sheet and the side sheet leave by their own motion the same way.
- Local: `FieldDialog.kt`; a new overload taking `open` (public API).

### F-dialog-02 — once it has an exit, its actions, scrim and Escape must stop answering, and the focus go back as it starts (local)

The other half of F-01: a dialog that stays on the screen for 150 ms after it was let go must not take a second
«Forget», a tap on the scrim, an Escape or Enter on a focused button meanwhile, nor be read by a screen reader; and the
opener should have the focus back as it starts to go, not after (the bottom sheet's F-bottom-sheet-03, F-02).

- `cmp-ui-component` §4, Overlays: its actions stop answering as the exit starts.
- Local: `FieldDialog.kt`, with F-01.

### F-dialog-03 — a long body pushes the title and the buttons off the screen, and runs over the button bar (local)

With a body of fourteen sentences the dialog is taller than the screen: in the lab its pane is the host's whole height,
its top edge on the screen's top, the body's text drawn on through the bar's divider and the split, and the buttons
below the screen, so neither «Forget this device everywhere» nor «Keep it for now…» can be reached by the pointer
(`long-dark-d1/open-rest.png`, `long-light-d1/open-rest.png`, `long-dark-d2/open-rest.png`; `long-light-d1/log.txt`:
`pane=(35,0 320x600)`, the confirm click lands on the scrim, `acted=0`). At 300 × 240 the same with less text
(`small-long-dark-d1/open-rest.png`).

- `cmp-ui-component` §9: a dialog's body scrolls between a title and actions that stay on screen (plakat-ui B-62);
  a target out of reach is a defect.
- Designed here (D14): the dialog stands at most the screen's height less 16 above and below (the 16 it keeps from
  the sides), and the body takes what the title, the line and the bar leave, scrolled where the text is taller.
- Local: `FieldDialog.kt`.

### F-dialog-04 — a long title is cut at a word, with no ellipsis (local)

«Forget the keyboard Keychron K3 Pro and every device paired with it?» is drawn «Forget the keyboard Keychron K3»
(«…Keychron» at 300 dp): one line cut at a space, which reads as a finished title (`long-dark-d1/open-rest.png`,
`small-long-dark-d1/open-rest.png`). The buttons' labels already end in an ellipsis (`FieldLabel`).

- `cmp-ui-component` §9: a word ends in an ellipsis, as a cut at a space under `maxLines = 1` looks finished
  (plakat-ui B-65). The design's title is one line of 48.
- Local: `FieldDialog.kt`.

### F-dialog-05 — Tab stops on the last button instead of going round (reported: the kit's three modal overlays)

After «Cancel» and «Forget», further Tabs leave the focus on «Forget» (`lab-dark-d1/log.txt`, `sample-*/log.txt`:
`after Tab 3: [node222]`, `after Tab 4: [node222]`); only Shift+Tab goes back. The trap is
`focusProperties { onExit = { cancelFocusChange() } }`, the same in `FieldModalSideSheet` and `FieldBottomSheet`
(whose kept test reads five Tabs on its rows, so the same stop). A keyboard user meets a dead end rather than a
loop; the focus does stay inside, which is what B-30 asked.

- The design draws no keyboard order for an overlay. Whether a modal's Tab wraps (as a platform dialog's does) or
  stops is a decision for all three overlays at once, not for the dialog alone: reported, not changed.

### F-dialog-06 — a press on a dialog button sends its wave through the page under it, which runs on after the dialog has gone (reported: host/, the medium)

Pressing «Cancel» or «Forget» starts a wave in the screen's one medium; the page's blocks under the dialog (the
sample's side sheet «Filters») carry it. When the dialog goes in one frame, the wave is left on the page: bright on the
first frame after the cut, rings on «Filters» for some 200 ms (`sample-dark-d1-mouse/cancel.png` +76…+252,
`sample-dark-d2-mouse/forget.png` +76…+204; `log.txt` `cancel`: 7 917 px at +92 in (474,468)-(650,586), then
1 000–2 000 px a frame; the lab's `dark-d1/confirm.png` +76, the glow where «Forget» stood).

- One medium per screen (D5) knows no layers: a press in an overlay reaches the page under the scrim. Whether an
  overlay's press should wave on the page below at all is the host's and the owner's call. After F-01 the dialog fades
  over the start of it (see the after-frames), but the wave is the host's drawing, outside the dialog's layer.

### F-dialog-07 — the sample composes the dialog under `if (dialog)`, so it shows no exit (reported: the sample)

`ContainmentSection` composes `if (dialog) FieldDialog(…)`; after F-01 the exit fade needs the overload taking `open`
(`FieldDialog(dialog, "Forget the device?", …)`), as the sample already does for its bottom sheet and side sheet.

### F-dialog-08 — without a body, an empty band of 70 dp stands between the title and the buttons (reported: a look the design does not draw)

`text = null` (a title-only confirmation, «Saved» / «OK») keeps the body's box of 8 + 48 + 14 with nothing in it
(`bare-dark-d1/open-rest.png`). components.json and R4-Containment draw a dialog with text only; whether a dialog
without one closes the band up to the bar is a look, the owner's.

### Seen, already known or not a defect, not reported

- The fade begins on the third frame after the state changes (the effect's first frame records the start): latency,
  no frame of a wrong state. In the sample the mouse's click adds its own frames (+76 before the pane appears).
- The theme switched while it is open changes in one frame (`lab-dark-d1/theme-switch.png`): a value change where the
  design draws no tween (known).
- The accent line's light, drawn by the host, does not fade with the layer (B-69's note); in the frames it is a line of
  2 dp a little brighter than the block in the first two frames of the fade.
- The sample passes no `returnFocus`, so after a close the focus is nowhere (`sample-*/log.txt` `focus after escape:
  -`): known.

## Fixes

(filled in below as each is committed)

## Not verified
