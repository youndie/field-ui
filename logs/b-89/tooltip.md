# B-89 — tooltip: `tooltip`

The look-and-motion pass of [B-89](../../docs/backlog/B-89-look-and-motion-pass.md) over `FieldTooltipBox`,
`FieldPlainTooltip` and `FieldRichTooltip` (`FieldTooltip.kt`), components.json `tooltip` («простая: высота 32; с
заголовком: ширина 256», «отступ 12 или 16», «13 / 18», «появляется у носителя»), R4-Containment «Подсказка»,
2026-11-22, desktop JVM on the Mac.

The design draws the two tooltips at rest only (plain, and with a title and an action, «у носителя»); how and when
a tooltip shows and goes is the kit's (research D14, [B-31](../../docs/backlog/B-31-tooltip.md), queued in B-58 #22):
500 ms after a mouse comes over the carrier, at once on the keyboard's focus or a finger held past the long-press
timeout, never on a tap, 4 dp above the carrier, centred, below where there is no room; it goes 150 ms after the mouse
leaves the carrier and the tooltip, on Escape, when the focus leaves, on a tap elsewhere. B-31 also decided that it
«never swallows a press on its neighbour (plakat-ui B-72)».

## How it was looked at

Two throwaway tests (deleted before committing), `runSkikoComposeUiTest` with the clock held before `setContent`,
the window captured through its root node (the popups are drawn into the same scene and come out in it), 16 ms
frames, a per-frame log (pixels changed by more than 6 in a channel from the frame before, with the changed box; the
tooltips' bounds; clicks counted), under `/private/tmp/b89-tooltip/before/`:

- **the sample as it is** (`sample-<pass>/`): `FieldUiSample(SampleSection.Communication)` in 1280 × 900 dp, the
  «Tooltips» group scrolled into view, the crop from the snackbar's button down to the static tooltips. Steps: the
  mouse on «Hover me» for 640 ms (`hover-plain`), across to the icon button (`to-rich`), away (`leave`), the keyboard's
  focus on «Hover me» (`focus`), Tab to the icon button (`tab-to-rich`), Escape (`escape`). Passes `dark-d1`,
  `light-d1`, `dark-d2` (density 2), `rm-d1` (the header's «Reduced motion» on).
- **a lab as an app composes it** (`lab/`): a `FieldHost` in a `FieldTheme` (breathing off), a «Reset» button in a
  `FieldTooltipBox` with a plain tooltip, a button «Above» 16 dp over it (the plate covers its lower 20 dp), an icon
  button with a rich tooltip 32 dp to its right, carriers in the four corners with a long plain tooltip, a rich
  tooltip with a long title, text and action, and a carrier in a 200 dp scrolled viewport (`scroll-*`). Steps: hover
  (`hover-show`), a mouse press on «Above» where the plate covers it (`hover-on-plate`), leaving (`hover-leave`), a
  press and release on the carrier under its hover tooltip (`press-carrier`, `release-carrier`), from one carrier to
  the other (`a-to-b`), the rich tooltip's plate pressed (`press-action`), the keyboard's focus, Escape, Tab away
  (`focus`, `escape`, `focus-leave`), a finger held 640 ms and lifted (`long-press`, `long-release`), a tap elsewhere
  (`tap-elsewhere`), each corner focused (`edge-*`), the long rich tooltip (`long`), the viewport scrolled 0…400 under
  a focused carrier and wheeled under a hovering mouse (`scroll-away.png`, `wheel-away.png`, `scroll-log.txt`).
  Passes `dark-d1`, `light-d1`, `dark-d2`, `rm-d1`.

What holds, looked at in every sheet: a hover shows the plain tooltip at +528 (the 500 ms and the frame after it),
not before, 4 dp above the carrier and centred (`lab/dark-d1-hover-show.png`; `tipA` 252…436 over a carrier
300…388); it goes at +176 after the mouse leaves (`hover-leave`); a press on the carrier under it puts it away
(`press-carrier`), the carrier's press wave playing as usual; from one carrier to the next the first goes at +176
and the second comes at +528 — never two by the mouse (`a-to-b.png`); the keyboard's focus shows it in the next
frame, Escape puts it away for that visit, the focus coming back shows it again; a tap shows nothing. At the window's
edges it is pushed in and, at the top, flips below: in the corners the 256 dp plate stands at x 0 or 768 and at
y 52 under a top carrier, 684 over a bottom one (`lab/dark-d1-edge-tr.png`, the log's `edge` lines). A plain text
longer than 256 ends in an ellipsis on its line of 32 (`edge-*`). Both themes draw the plate as the page does, its
edge and text in each palette (`light-d1-*`, `sample-light-d1/*`); density 2 doubles every size and the 4 dp gap
(`dark-d2-log.txt`: the plate 367 px wide, 64 tall, 8 px above the carrier; `sample-dark-d2/*`). Under reduced motion
every step is the same as without it — there is no motion to reduce (`rm-d1-*`).

## Findings

### F-tooltip-01 — the plate takes every press inside it: the neighbour it covers cannot be pressed (local)

While a plain tooltip shows, a press on what its plate lies over goes to the plate's popup and nowhere else: the
mouse pressed on «Above» where the plate covers it leaves `above=0` in every pass (`lab/*-log.txt` «after press on
covered neighbour»; `dark-d1-hover-on-plate.png`), and the plate stays, as the mouse over it keeps it shown. Under
the keyboard's focus the plate stands for as long as the focus does, and a finger's tap there is eaten the same way.
In the sample the plain plate lies over the «Tooltips» header and the rich one over the snackbar's slot
(`sample-dark-d1/to-rich.png`).

- B-31: «never swallows a press on its neighbour (plakat-ui B-72)»; `cmp-ui-component` §4 «A popup's bounds take
  every press inside them».
- Local: `FieldTooltip.kt` (`FieldTooltipBox`'s popup). The rich tooltip with an action has to take presses — its
  action is one; the plain one and a rich one without an action take none.

### F-tooltip-02 — a finger held to read the tooltip presses the carrier when it lifts (local)

A finger held on «Reset» past the long-press timeout shows the tooltip (`lab/dark-d1-long-press.png` +528) and, on
lifting, clicks the carrier: `carrier clicks +1` in every pass (`*-log.txt` «long press»; `long-release.png` the
release wave). Reading what a button does runs it.

- B-31: a tap is the carrier's, a held finger asks for the tooltip; Material's tooltip consumes the lift after a long
  press for the same reason.
- Local: `FieldTooltip.kt` (the carrier's initial-pass gesture).

### F-tooltip-03 — Tab from one carrier to the next shows two tooltips for 150 ms, the old one over the new (local)

The focus leaving a carrier is treated as the mouse leaving it: its tooltip stays 150 ms more, while the next
carrier's shows at once. In the lab the leaving plain plate lies over the new rich one and hides its action for
+16…+112 (`lab/dark-d1-focus-leave.png`, `light-d1-focus-leave.png`); in the sample, Tab from «Hover me» to the icon
button shows both until +128 (`sample-dark-d1/tab-to-rich.png`, `sample-light-d1/tab-to-rich.png`,
`sample-dark-d2/tab-to-rich.png`), and Shift+Tab back shows both again (`log.txt` «shift-tab back to plain»: two
popups).

- B-31: it goes «when the focus leaves»; the 150 ms are «time to cross to a rich tooltip's action» — a mouse's.
- Local: `FieldTooltip.kt`.

### F-tooltip-04 — a dismissed tooltip comes back for 150 ms when the focus leaves (local)

A press outside a tooltip the keyboard's focus shows puts it away (the popup's dismiss), and then, as the press takes
the focus, it flashes back for 150 ms: the rich tooltip over the focused icon button vanishes at the finger's down,
returns at +32 and goes at +176 (`lab/dark-d1-long-press.png` +16…+176, log `long-press +32 changed=30902`,
`+176 changed=30851`). After a long press, a tap elsewhere leaves the tooltip 150 ms more instead of putting it away
(`tap-elsewhere.png`, gone at +160). The cause: `dismissed` is forgotten whenever one of the effect's keys changes
with neither the mouse nor the focus on the carrier, which shows the tooltip again for the hide delay.

- The failure class of B-71/B-77: a frame of the wrong state.
- Local: `FieldTooltip.kt`.

### F-tooltip-05 — a tooltip outlives its carrier scrolled out of view (local)

The popup follows the carrier's unclipped bounds: with the focus on a carrier in a scrolled viewport, scrolling it
out leaves the tooltip floating outside the viewport, over whatever is there, for as long as the focus stays
(`lab/scroll-away.png`: at scroll 120 and 200 the carrier is gone and the plate stands above the viewport;
`scroll-log.txt`: `carrier=0,0,0,0 tip=152,204…`). A wheel that scrolls the carrier from under a still mouse leaves
its hover tooltip at the top of the window (`wheel-away.png`, `wheel: … tip=152,0,336,32`): no pointer moved, so no
exit came.

- `cmp-ui-component` §9: what a consumer does — the carrier in a scrolled list, which the sample's every page is.
- Local: `FieldTooltip.kt`.

### F-tooltip-06 — the rich tooltip's long title and action are cut at a word, with no ellipsis (local)

`maxLines = 1` with no overflow cuts the title «A title much longer than the tooltip's two hundred and fifty six» to
«A title much longer than the» and the action «Understood, thank you very much indeed» to «Understood, thank you
very much», with nothing to say they go on (`lab/dark-d1-long.png`, `dark-d2-long.png`). The plain tooltip and every
other one-line label of the kit (`FieldLabel`, the chip, the snackbar, the top app bar) end in an ellipsis.

- D14 (the design's lines are one line each: the title's 24, the action's 40).
- Local: `FieldTooltip.kt`.

### F-tooltip-07 — the tooltip appears and goes in one frame (reported: a look the design does not draw)

Every show and hide is a cut: the plate is absent in one frame and whole in the next (`lab/*-hover-show.png` +528,
`hover-leave.png` +176, `a-to-b.png`; `sample-*/hover-plain.png`, `to-rich.png`). The design draws the tooltip at
rest only («появляется у носителя») and names no motion for it; the kit's other overlays fade over `overlay.fade`
(150 ms: the dialog, the menu under reduced motion), and plakat-ui's tooltip grows from its leader. Whether the
tooltip fades in and out over `overlay.fade` changes the kit's look, so it is the owner's (as «a value change being a
one-frame cut where the design draws no tween»).

- Reported: an owner's call for B-58; the fade would be local to `FieldTooltip.kt` once decided.

## Not raised

- A plain text longer than 256 ends in an ellipsis on its one line: the design's plain tooltip is 32 tall.
- At the window's edge the plate is pushed flush to it (x 0, `edge-tl`); its edge line stays drawn. Whether it keeps
  a margin there is the kit's and nothing in the design or the sample needs it.
- The rich tooltip's plate covers what lies over its carrier and takes its presses: it is interactive (its action),
  shows by the mouse only while the mouse is on it or the carrier, and the keyboard's Escape puts it away.
- Hover on the icon button is its own cut (known, kit-wide); the carrier's light and press wave under the tooltip are
  the shape's.
