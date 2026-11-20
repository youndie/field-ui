---
id: B-32
title: "Divider and section header"
status: done
priority: P2
size: XS
stage: stage-2-components
blocked_by: [B-10]
---

# B-32 — Divider and section header

The design draws it on `R4-Containment` in the section «Разделитель и заголовок секции», with the states: static. Its sizes, radius, inner spacing, type role and touch target are the `components.json` row `"divider"`; they are cited from there, not copied.

- **The decision and its reason.** Built on the field primitives ([B-10](B-10-contour.md)) with its geometry, colours and type from the generated tokens, every number either from the row or named in this item with where it was read. Motion: —.
- Rejected: Material's composable restyled; the design keeps Material's inventory, not its rendering (D1).
- Built and proved as `cmp-ui-component` says: every drawn state against its crop of the page in both themes within the floor, motion against the engine's numbers where a prototype animates it, constraints and long content, keyboard and mouse.

- AC: each state above matches its reference in both themes; the touch target is at least `touch.min` unless research names the exception; every interaction works with touch, mouse and keyboard.
- Anchors: `reference/design-system/canvas/R4-Containment.dc.html`, `reference/design-system/components.json`

## Result (2026-11-20)

- Public `FieldDivider(modifier)` and `FieldSectionHeader(text, modifier)` in `field-core/src/commonMain/kotlin/io/github/youndie/field/components/FieldDivider.kt`.
- Read from the page, the row and the engine: the divider 1 dp in `color.divider`; the header's text in 12 / 16 · 700 capitals in `color.muted` with the pages' tracking of 0.06 em (as the text field's label, B-44), and a rule of 2 dp in the line, radius 1, 22 dp below the text's top (`add('l', X, secY + 22, PW, 2, 1)`); the header 24 tall and a heading for a screen reader.
- References: the header «Сеть» and the divider in both themes (4). `FieldDividerTest`: the header 0 px; the divider 600 px, its 300 × 2 pixels, the page setting it on a half pixel where the kit's stands on a whole one — so its own row is also held to the divider's colour exactly. `FieldDividerBehaviourTest`: the header is 24 tall, in capitals, a heading; the divider is 1 dp.
- Mutants: the rule at 20, the tracking 0.08, the text in the text colour, not in capitals, not a heading, the divider not drawn — each fails.
- `./gradlew check` and `make check` green on the Mac.

