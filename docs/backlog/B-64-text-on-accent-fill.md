---
id: B-64
title: "Text on an accent fill is set in color.text"
status: open
priority: P1
size: S
stage: stage-5-owner
---

# B-64 — Text on an accent fill is set in color.text

- **The decision and its reason.** The owner's answer to the contrast question ([B-48](B-48-accessibility.md), B-58 #28): on a selected or pressed fill all text is `color.text`; `color.muted` is not used there (tokens.json 2026-11-21, `color.rules.onAccentFill`).
- Rejected: a darker `color.muted` on the fill (option b): under the wave's brightness shift it falls to 3.3–3.5:1, and passing would bring it almost to `color.text`.

- AC: every component that sets words on `accentFill` (a selected card, a selected or pressed row, a toggle that is on, a selected chip …) sets them in `color.text`; none reads `color.muted` there
- AC: the contrast test of B-48 holds every text on a lit fill at 4.5:1 or more in both themes and all three accents, the wave's brightness shift included; the 4.35:1 exemption is gone
- AC: a killed mutant: muted back on the selected card's subtitle fails the test by name
- Anchors: `docs/backlog/B-58-owner-review-round.md`
