---
id: B-41
title: "Menu and the combo field"
status: done
priority: P2
size: S
stage: stage-2-components
blocked_by: [B-10, B-44]
---

# B-41 — Menu and the combo field

The design draws it on `R4-Selection` in the section «Меню», with the states: open, an item hovered and pressed; the field with ticks and arrow. Its sizes, radius, inner spacing, type role and touch target are the `components.json` row `"menu"`; they are cited from there, not copied.

- **The decision and its reason.** Built on the field primitives ([B-10](B-10-contour.md)) with its geometry, colours and type from the generated tokens, every number either from the row or named in this item with where it was read. Motion: focus returns to the anchor.
- Rejected: Material's composable restyled; the design keeps Material's inventory, not its rendering (D1).
- Built and proved as `cmp-ui-component` says: every drawn state against its crop of the page in both themes within the floor, motion against the engine's numbers where a prototype animates it, constraints and long content, keyboard and mouse.

- AC: each state above matches its reference in both themes; the touch target is at least `touch.min` unless research names the exception; every interaction works with touch, mouse and keyboard.
- Anchors: `reference/design-system/canvas/R4-Selection.dc.html`, `reference/design-system/components.json`

## Result (2026-11-20)

- Public `FieldMenu(expanded, onDismissRequest, modifier, returnFocus, content)`, `FieldMenuItem(text, onClick, modifier, enabled)` and `FieldComboField(options, selected, onSelect, modifier, label, enabled)` in `field-core/src/commonMain/kotlin/io/github/youndie/field/components/FieldMenu.kt`; the text field's line and ticks are now the shared internal `FieldUnderline` (`FieldTextField.kt`), and `hoverOverlay` takes the alpha (`FieldColors.kt`).
- As the page draws them: the menu a block at least 200 wide (components.json `menu`), its items 48 tall with their text in `type.body` 16 dp in; a hovered item tinted by the pages' `--press` at 9 % over its rectangle 2 dp in and down, a pressed one a block 2 dp further in, the keyboard's ring 4 dp inside that, a disabled item in `color.disabled`; the menu's end at its anchor's end and its top 4 dp over the anchor's bottom (1260 under a 48 at 1216). The combo field is the text field's label, value, line and ticks with `expand_more` 4 dp from the right — muted, accent while open, disabled — the ring round the value and the line 4 dp out; open, its line is the accent and its options stand in a list panel 6 dp under the line, as wide as the field, the selected one marked with the accent check 16 dp from the right.
- Chosen here (research D14), queued for the owner in [B-58](B-58-owner-review-round.md): the menu as wide as its widest item past 200; above its anchor where there is no room below; the focus moves into a popup onto a holder that draws nothing, the arrows move along the items, Escape and a press outside let it go, and `returnFocus` takes the focus back; no entrance motion (the page draws none); the combo field closes on a pick, and disabled while open lets its list go and stays closed. The field's role is `DropdownList`; Enter opens it.
- References: the menu hovered, pressed (the last item disabled) and focused, the combo field at rest, hovered, focused, open and disabled, in both themes (16), reached by a real mouse, touch and Tab. `FieldMenuTest`: 0 px everywhere but hovered — 78–131 px, the page's cursor — and open, 8–16 px of round caps and corners anti-aliased within 15 levels. `FieldMenuBehaviourTest`: the menu stands at its anchor's end 4 dp over its bottom, 200 × 144, or above the anchor at the window's foot; an item acts, a disabled one does not; the arrows move along the items, Escape lets it go and the opener takes the focus back though another control held it; the combo field's list stands under its line, picks and closes; the keyboard opens it and Escape closes it with the field keeping the focus; disabled it does not open, and disabling an open one lets its list go.
- Two survivors on the way: on the desktop a popup's closing gives the focus back to the window's last focused control by itself, so the combo field's own request was dropped and the menu's `returnFocus` is tested with the focus elsewhere; and the `enabled` in the list's condition was made redundant by the effect that closes it, so it went.
- Mutants: a hover of 6 %, the menu flush with its anchor or 180 wide, the list 10 dp under the line, Escape doing nothing, the arrows doing nothing, the menu at the anchor's start or always below, no hover tint, no focus return, no holder, the arrow muted while open, the check on the wrong row, a pick not reported or not closing, no close on disabling — each fails.
- `./gradlew check` and `make check` green on the Mac.
