---
id: B-31
title: "Tooltip, plain and rich, desktop"
status: done
priority: P3
size: S
stage: stage-2-components
blocked_by: [B-10]
---

# B-31 — Tooltip, plain and rich, desktop

The design draws it on `R4-Containment` in the section «Подсказка», with the states: plain; with a title and an action. Its sizes, radius, inner spacing, type role and touch target are the `components.json` row `"tooltip"`; they are cited from there, not copied.

- **The decision and its reason.** Built on the field primitives ([B-10](B-10-contour.md)) with its geometry, colours and type from the generated tokens, every number either from the row or named in this item with where it was read. Motion: appears at its anchor; never swallows a press on its neighbour (plakat-ui B-72).
- Rejected: Material's composable restyled; the design keeps Material's inventory, not its rendering (D1).
- Built and proved as `cmp-ui-component` says: every drawn state against its crop of the page in both themes within the floor, motion against the engine's numbers where a prototype animates it, constraints and long content, keyboard and mouse.

- AC: each state above matches its reference in both themes; the touch target is at least `touch.min` unless research names the exception; every interaction works with touch, mouse and keyboard.
- Anchors: `reference/design-system/canvas/R4-Containment.dc.html`, `reference/design-system/components.json`

## Result (2026-11-20)

- Public `FieldTooltipBox(tooltip, modifier, content)`, `FieldPlainTooltip(text, modifier)` and `FieldRichTooltip(title, text, modifier, action, onAction)` in `field-core/src/commonMain/kotlin/io/github/youndie/field/components/FieldTooltip.kt`.
- As the page draws them (components.json `tooltip`, R4-Containment «Подсказка»): the plain tooltip the block, 32 tall, its text in 13 / 18 centred at Chrome's fraction (D19), 12 dp in; the rich one the block, 256 wide, 16 dp in — the title in 14 / 20 · 500 on a line of 24 10 dp down, the text in 13 / 18 muted centred in at least 40 under it, and the action in 14 / 20 · 500 in the accent on a line of 40 2 dp under that, 4 dp to the bottom.
- Chosen here (research D14), queued for the owner in [B-58](B-58-owner-review-round.md): a plain tooltip as wide as its text and at most 256 (the page's 256 is its box, which the fixture passes); it shows 500 ms after a mouse comes over the carrier, at once on the keyboard's focus or a finger held past the long-press timeout, never on a tap; it stands 4 dp above the carrier, centred, or below where there is no room; it goes 150 ms after the mouse leaves the carrier and the tooltip, on Escape until the focus or the mouse leaves, when the focus leaves, or on a tap elsewhere; the rich tooltip's action has a 48 dp target reaching 4 dp over and under its line.
- References: plain and rich, in both themes (4). `FieldTooltipTest`: 0 px in every one. `FieldTooltipBehaviourTest`: a mouse shows it at 500 ms and not at 400, 4 dp above the carrier and centred, 32 tall and as wide as its text and 24; it goes between 100 and 200 ms after the mouse leaves; with no room above it stands 4 dp below, and a long text stops at 256; a tap shows nothing, the keyboard's focus shows it at once, Escape puts it away for that visit, leaving and coming back shows it again; a held finger shows it; the rich tooltip is 256 wide and its action acts on a 48 dp target.
- On the way: the carrier's own press takes its focus, so the first cut showed the tooltip on every tap, and a long press never reached it — the press was the carrier's. Both are now seen in the initial pass, before the carrier: a focus a press brings is the pointer's, and a finger held past the timeout shows it.
- Mutants: a plain tooltip of 36, a rich one of 240, a padding of 16 or 12, the title 8 down, the text box of 36, no gap over the action, a show of 300 or 700 ms, a hide of 50 or 300 ms, a gap of 8, no width limit, no 48 dp target, Escape never forgiven or doing nothing, the focus not showing it or a tap showing it, no long press, always above, at the carrier's start, the pointer's press never forgotten — each fails.
- `./gradlew check` and `make check` green on the Mac.
