---
id: B-45
title: "Search bar with suggestions"
status: done
priority: P2
size: S
stage: stage-2-components
blocked_by: [B-44, B-12]
---

# B-45 — Search bar with suggestions

The design draws it on `R4-TextInputs` in the section «Поиск», with the states: empty, typing, suggestions open. Its sizes, radius, inner spacing, type role and touch target are the `components.json` row `"search"`; they are cited from there, not copied.

- **The decision and its reason.** Built on the field primitives ([B-10](B-10-contour.md)) with its geometry, colours and type from the generated tokens, every number either from the row or named in this item with where it was read. Motion: suggestions grow as a panel out of the line.
- Rejected: Material's composable restyled; the design keeps Material's inventory, not its rendering (D1).
- Built and proved as `cmp-ui-component` says: every drawn state against its crop of the page in both themes within the floor, motion against the engine's numbers where a prototype animates it, constraints and long content, keyboard and mouse.

- AC: each state above matches its reference in both themes; the touch target is at least `touch.min` unless research names the exception; every interaction works with touch, mouse and keyboard.
- Anchors: `reference/design-system/canvas/R4-TextInputs.dc.html`, `reference/design-system/components.json`

## Result (2026-11-20)

- Public `FieldSearchBar(query, onQueryChange, modifier, placeholder, suggestions, onSuggestionClick, onSearch, enabled, interactionSource)` in `field-core/src/commonMain/kotlin/io/github/youndie/field/components/FieldSearch.kt`. The options list under the combo field, the split button and this bar no longer drags (it was a `FieldList`; it is now the panel with `draggable = false`), and the panel takes a highlighted row (`FieldPanel.kt`).
- As the page draws it (components.json `search`, R4-TextInputs «Поиск»): 48 tall, the value row 28 tall 12 dp down; `search` 2 dp in, muted, the accent while focused, disabled when the bar is; the query in `type.body` 34 dp in, ending 36 before the end, the placeholder muted; the text field's line and ticks with the line's top 46 dp down, turning to the accent over 160 ms; with a query, the clear button — `close` in `color.muted`, named by `FieldStrings.clear` — on a 48 dp target centred 14 dp from the line's end. Open, the suggestions stand in a list panel 6 dp under the line, as wide as the bar, the first highlighted with the list's hover tint (6 % of `--press`).
- Chosen here (research D14), queued for the owner in [B-58](B-58-owner-review-round.md): the suggestions show while the bar is focused, enabled and has them; they grow out of the line over `field.merge` (200 ms, at once under reduced motion); the arrows move the highlight and wrap; Enter picks it or, with none, calls `onSearch` (also the IME's search action); Escape and a pick put them away until the query changes; the focus stays in the bar; the placeholder hides while focused, as the page's focused bar.
- References: empty, hovered, focused, with a query, disabled, open, in both themes (12), reached by a real mouse and Tab. `FieldSearchTest`: disabled 0 px; empty and with a query 6–7 px (the icon's stroke); hovered 93–94 px (the page's cursor); focused 85–89 px and open 88–96 px (the caret, as the text field's — Compose's is 24 dp at the glyph's end, the page's 22 dp, 2 dp past it). The highlight's 6 % is 14 levels, under the parity's 16: `DesignParity` now also counts pixels more than 3 levels apart, and the open state is held under 1 000 of them (186–485 with the highlight, some 13 000 more without). `FieldSearchBehaviourTest`: typing shows the matching suggestions 6 dp under the line, as wide as the bar, grown over 200 ms; a click picks and the bar keeps the focus; the arrows move and wrap the highlight, Enter picks it, a new query highlights the first anew, Escape puts them away and Enter then searches; the clear button stands where the page puts it on a 48 dp target, empties the query and is there only with one; unfocused or disabled, nothing shows; the highlighted row is tinted and the tint follows the arrows.
- Mutants: a bar of 52, the value row 14 down, the icon 4 in, the text 36 in, the clear 18 from the end, the line 48 down, the panel 8 under the line, the suggestions never coming back or their highlight never reset, the down arrow doing nothing or not wrapping, the up arrow resetting, Enter always picking the first, Escape or a pick not putting them away, the placeholder shown while focused, the clear always there or not clearing, the suggestions shown unfocused, the highlight not passed or not drawn, a growth of 5 s or none — each fails.
- `./gradlew check` and `make check` green on the Mac.
