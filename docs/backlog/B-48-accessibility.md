---
id: B-48
title: "Accessibility measured on the kit: contrast under light, touch targets, semantics"
status: open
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
