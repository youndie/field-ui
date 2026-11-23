---
id: B-108
title: "A badge on a navigation item; a settings row pressable as a whole"
status: done
priority: P2
size: M
stage: stage-5-owner
blocked_by: [B-97]
---

# B-108 — A badge on a navigation item; a settings row pressable as a whole

The designer's **43**: a navigation bar's and rail's item can carry a badge; a settings row (a label with a switch, a checkbox or a radio) is pressable as a whole, as the engine's settings panel is. The sample and its screens use the row instead of their own `usesControl`.

- AC: the public API added and dumped; kept tests with killed mutants; the sample's rows and the screens' rows move to it with their parity counts unchanged.

## Result

Done 2026-11-23 on `fix/b-89-navrow`, desktop JVM on the Mac. Frames first: a throwaway test composed the screens, the sample's header and sections, and a bar, rail and drawer with badges in a `FieldHost` in a `FieldTheme`, clock held, at density 1 and 2, dark and light, and wrote contact sheets (a touch press on a label held 160 ms in 16 ms frames, released, 256 ms after; Tab through the settings rows, Space) to `/private/tmp/b89-navrow/before/` and `after/` (not kept). Before: a press on «Bluetooth» or «5 GHz» left the control still and sent no wave — only the release turned it.

**The badge** (D14). `FieldNavItem` takes `badge: String? = null`: `null` draws none; otherwise the item draws `FieldBadge(badge)` — a number, or the dot for a blank text, `FieldBadge`'s own rule. A text rather than a slot or a count: the kit keeps the badge it draws on an icon (the compact one, 16 tall in 11 / 16, R4-Communication «На иконке») and its place (`FieldBadgedBox`: its end 10 dp past the icon's, its top 6 above it, a longer number growing away from the icon), and the app writes the count as it wants it shown («99+»). In the bar and the rail it stands on the icon and takes no room, so nothing else moves; in the drawer, which shares `FieldNavItem` and which no page draws with a badge, the full badge stands at the row's end 16 dp in (the label's start inset), the label's ellipsis 8 dp before it. A reader hears it after the label (the item's description is `[label, count]`).

**The row** (D14 for the API; the geometry is the pages'). Three functions rather than one with a trailing slot, so each says its role and state to a reader: `FieldSwitchRow(label, checked, onCheckedChange, …)`, `FieldCheckboxRow(label, checked, onCheckedChange, …)`, `FieldRadioRow(label, selected, onClick, …)`, each with `modifier`, `enabled`, `interactionSource`. The row is the one press target and holds the control's state, so a press anywhere in it holds the switch's block or the form (`press.fade`), sends the medium its tap from where the finger lands (the engine's `wave(d.x0, d.y0)` from the press point), lights as the control's press lights, and turns the control on the release; a key press sends it from the row's centre. The keyboard stops on the row, its ring round the row (the control draws none); Space and Enter turn it. A reader meets one switch, checkbox or radio named by the label's text, with its state, and its click turns it. Disabled: the label and the control in their disabled colours, no action, no stop. Geometry: the label in `type.body` on one line with an ellipsis; the switch's box of 52 at the end after a gap of 16 (R2-S1 `<label>`: `gap: 16px`, the switch's span 52, R2-D1 `right: 0`); the checkbox's and radio's box of 24 at the start, their 48 dp target centred on it and so 12 dp past the row's start, the option's label 38 in (24 + `gap: 14px`) and the choice's 36 (`padding-left: 36px`); at least 48 tall. `FieldSwitch`, `FieldCheckbox` and `FieldRadio` keep their API; their drawing moved into internal `SwitchTrack`, `CheckboxForm`, `RadioForm`, which the rows reuse.

**The sample and the screens.** The two settings screens' switch rows, the two forms' option and choices, the header's two switches and the side sheet's «Only nearby» are the kit's rows; `usesControl` is deleted. The screens' twelve parity counts are unchanged to the pixel (S1 1672 / 1820, S2 2198 / 2091, S3 3295 / 3040, D1 2768 / 2880, D2 6953 / 6826, D3 5792 / 5571): the rows draw where the screens' own rows drew. What moved in the sample, which no golden holds: the header's labels from `type.label` (14 / 20 · 500) to the row's `type.body`, their switch 8 dp further on (gap 16 and the box of 52); at 390 the halved compact header then cut «Reduced moti…», so «Reduced motion» now takes what «Breathing» leaves (`header-390.png`, before and after); «Only nearby» in the side sheet in `type.body`, its checkbox on the row's start. The Navigation section shows a count and a dot on the bar, the rail and the drawer, and the Selection section a group of rows.

| Commit | What |
|---|---|
| `f215cce` | `feat(field-core)`: the navigation item's badge; ABI dumps updated |
| `5828ee4` | `feat(field-core)`: `FieldSwitchRow`, `FieldCheckboxRow`, `FieldRadioRow`; ABI dumps updated |
| `5d8bd63` | `refactor(sample)`: the screens, the header and the sections on the rows; `usesControl` gone |
| `caa17c7` | `test(sample)`: the header's label checked by its visible line end (M8 below) |

Kept tests: `FieldControlRowBehaviourTest` (a touch press on the label holds the switch's block, the tap at the finger, the release turns it; the same for the checkbox's and the radio's form; the boxes and labels where the pages set them at density 1 and 2; a long label ends before the gap and the box; Tab stops on the row and rings it, none round the switch, Space and Enter turn it; one focusable node per row with its role, state and the label's text, the reader's click turns it; a disabled row neither acts nor waves nor takes the focus), `FieldNavigationBadgeTest` (the bar's and the rail's «3», «999+» and dot by bounds against the icon at density 1 and 2; the reader's `[Search, 3]`; the drawer's badge 16 in from the row's end, centred, the label's ellipsis 8 before it), and in `sample` `ScreensLookTest` and `SampleAppTest` now find a control by its row's text (the switch has no node of its own) and read the switch of a long-labelled row from its pixels and the label's bounds.

Mutants, each run after its commit, the `<failure>` read from the JUnit XML, the file restored with `git checkout`:

| # | Mutant | Killed by |
|---|---|---|
| M1 | the control in the row keeps its own state | «the switch's block is held by a press on the label: expected 1.0 was 0.0», and the form's |
| M2 | the switch draws its own ring in the row | «and none round the switch inside it: expected 0 was 250» |
| M3 | the row says no state | «Bluetooth: expected Off was null» |
| M4 | the option's label 36 in | «density 1.0: the option's label 38 in: expected 54.0, actual 52.0» |
| M5 | no gap before the switch's box | «the label ends at 248.0» |
| M6 | the full badge on a navigation icon | «density 1.0: the compact badge, 16 tall: expected 16.0, actual 20.0» |
| M7 | the drawer's badge with no gap | «the label ends at 244.0, 8 before the badge at 244.0» |
| M8 | the compact header halved again | first survived: Skiko's `isLineEllipsized(0)` says false for «Reduced moti…»; with the visible line end (`caa17c7`) killed: «Reduced motion cut to an ellipsis: [12] of 14» |

Not verified: Android, iOS and the browser (common code only; compiled for wasm, iOS simulator and Android); a real touchscreen, trackpad or mouse (the tests' injection only); a screen reader (the semantics tree only); right to left (the row places by `placeRelative`, no RTL frame captured). The decisions above are queued for the owner as [B-58](B-58-owner-review-round.md) 59.
