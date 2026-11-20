---
id: B-36
title: "Navigation drawer, standard and modal"
status: done
priority: P2
size: S
stage: stage-2-components
blocked_by: [B-35]
---

# B-36 — Navigation drawer, standard and modal

The design draws it on `R4-Navigation` in the section «Выдвижная панель навигации», with the states: item selected, pressed, focus; modal with scrim. Its sizes, radius, inner spacing, type role and touch target are the `components.json` row `"navigation-drawer"`; they are cited from there, not copied.

- **The decision and its reason.** Built on the field primitives ([B-10](B-10-contour.md)) with its geometry, colours and type from the generated tokens, every number either from the row or named in this item with where it was read. Motion: —.
- Rejected: Material's composable restyled; the design keeps Material's inventory, not its rendering (D1).
- Built and proved as `cmp-ui-component` says: every drawn state against its crop of the page in both themes within the floor, motion against the engine's numbers where a prototype animates it, constraints and long content, keyboard and mouse.

- AC: each state above matches its reference in both themes; the touch target is at least `touch.min` unless research names the exception; every interaction works with touch, mouse and keyboard.
- Anchors: `reference/design-system/canvas/R4-Navigation.dc.html`, `reference/design-system/components.json`

## Result (2026-11-20)

- Public `FieldNavigationDrawer(items, selected, onSelect, modifier, title, enabled)` and `FieldModalNavigationDrawer(open, onDismiss, items, selected, onSelect, modifier, title, enabled)` in `field-core/src/commonMain/kotlin/io/github/youndie/field/components/FieldNavigationDrawer.kt`, taking B-35's `FieldNavItem`.
- Read from the page and the row: a block 300 wide, radius 2; the title a section header ([B-32](B-32-divider-and-section-header.md)) 12 from the top and 16 in; items 48 tall 52 apart from 44, their icon 16 dp in and their label in `type.label` 56 dp in, 16 below the last; the selected one in the text colour at 500 with a 7 × 40 accent bar on the drawer's left edge, centred on the item, a source; the others muted at 400, a disabled one in `color.disabled`; hovered, the page's 6 % over the item inside the drawer's edges; pressed, a block 4 dp in, its content in the text colour; the keyboard's ring 6 dp in at the sides and 4 at top and bottom, corner 2; the modal drawer 260 on its screen of 320 over a scrim of 50 % black.
- Chosen here (research D14), queued for the owner in [B-58](B-58-owner-review-round.md): the bar travels over `field.morph` (instantly under reduced motion), as the rail's; the modal drawer is the screen less 60 within 260–300, at its content's height at the start, sliding in from the edge over `field.morph`; a tap on the scrim and Escape call `onDismiss`, selecting an item does not close it (the app does).
- References: the first item selected, the second hovered, pressed, focused, the last disabled, and the modal, in both themes (12), reached by a real mouse, touch and Tab. `FieldNavigationDrawerTest`: 11–57 px, the icons' anti-aliasing (B-13) and the bar's ends; hovered 115–146 px with the page's cursor; the focused state no further apart than the drawer at rest. `FieldNavigationDrawerBehaviourTest`: a click selects and the bar travels to the item over 280 ms; the items are tabs, the selected one says so, a disabled one is not enabled, Enter selects; the modal is 300 wide on a phone and 260 on a screen of 300, a tap on the scrim and Escape let it go, an item does not.
- Mutants: a step of 56, a bar of 48, items from 40, the label 52 in, no press inset, the ring 4 in, a modal leaving 40, a pressed item's content muted, no hover tint, the bar jumping, Backspace for Escape — each fails (the modal's width after a check on a screen of 330, between the limits).
- `./gradlew check` and `make check` green on the Mac.

