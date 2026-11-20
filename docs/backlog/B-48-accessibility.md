---
id: B-48
title: "Accessibility measured on the kit: contrast under light, touch targets, semantics"
status: done
priority: P1
size: S
stage: stage-4-hardening
blocked_by: [B-47]
---

# B-48 — Accessibility measured on the kit: contrast under light, touch targets, semantics

The tokens' contrast holds on a flat ground (research §1.5); on the kit the accent light lies under text at up to `light.ground`.

- **The decision and its reason.** Measure the worst text contrast on the demo screens with the light at its brightest breath and a wave passing; every interactive node has a role, a name and a state; touch targets at least `touch.min` but the date picker's day cell (research D15).
- Rejected: trusting the token table alone.

- AC: a table of the worst pairs per screen and theme; any pair under 4.5:1 is an item or an owner's exemption.
- Anchors: `reference/design-system/tokens.json` (`color`), `reference/design-system/canvas/R2-S1-Settings.dc.html`

## Result (2026-11-20)

**Contrast, lit.** `ContrastAuditTest` (sample) renders each demo screen in both themes inside a `FieldHost`, the light sampled every 500 ms over its breath of 8 s with a wave sent by a press at 2 s, and the same screens unlit; per text, the commonest colour of its box is its ground and the pixel farthest from it in luminance its ink; the pair's WCAG ratio is held at its least. Text of a control not enabled is exempt (WCAG 1.4.3).

| Screen | Dark, worst | Light, worst |
|---|---|---|
| S1 settings | 7.73:1 (muted chip, section headers) | 6.23:1 (muted tab, chip, headers) |
| S2 list | 4.63:1 (muted detail label on the selected card) | **4.35:1** (the same) |
| S3 form | 7.73:1 (section header) | 6.23:1 (section header) |
| D1 settings | 7.73:1 (section headers, muted chip) | 6.23:1 (muted tab, headers) |
| D2 list | 4.63:1 (muted detail labels on the selected card) | **4.35:1** (the same) |
| D3 form | 7.73:1 (section header) | 6.23:1 (section header) |

The light lowered no worst pair: unlit, every screen's worst is the same pair at the same ratio or lower. The one pair under 4.5:1 is the round-2 screens' own: `color.muted` on a selected card's `accentFill` in the light theme, 4.35:1 — queued for the owner in [B-58](B-58-owner-review-round.md) as an exemption or a change to the design; the test holds it there and fails on any other pair under 4.5.

**Roles, names, targets.** `AccessibilityAuditTest` (sample) walks every section and asserts every clickable or editable node has a role (a text field excepted), a name a screen reader can say, and a target of at least 48 × 48 by its own size — bounds in the root are clipped for a node scrolled out of the window —, the date picker's day cell of 42 × 38 excepted (research D15). It found:
- the date and time pickers' bar buttons on targets of 44: the kit's `DialogButton` now takes an overflow, and the pickers' reach 2 dp over and under their bar of 44 to 48, the drawing where it was (`FieldDialog.kt`, `FieldDatePicker.kt`, `FieldTimePicker.kt`; their parity unchanged);
- the sample's switches, checkboxes and radios unnamed, their labels texts of their own beside them: each is now named by its label (`Modifier.semantics { contentDescription = … }`). A kit control has no label of its own; an app names it, as the sample now shows.

Mutants: the pickers' overflow at 0, a switch's name removed — each fails the audit.

`./gradlew check` and `make check` green on the Mac.
