---
id: B-55
title: "A later export of the design: a branch, a diff, every changed reference looked at"
status: done
priority: P2
size: S
stage: stage-6-later
---

# B-55 — A later export of the design: a branch, a diff, every changed reference looked at

Eight token groups are provisional (research §1.1), so the designer may export again. Only when the owner hands over a new export.

- **The decision and its reason.** A new export arrives on a branch of its own: fetch the canvas through the Artifact tool, diff tokens, components, icons and the engine script by script, regenerate tokens, goldens and references, look at every changed reference, and record the version in `reference/README.md`.
- Rejected: unpacking over `reference/` on `main`.

- AC: the branch's commit body lists every changed value; the gates are green on the new snapshot.
- Anchors: `reference/README.md`, `reference/design-system/tokens.json`

## Done (2026-11-21): the owner's export with the answers to B-58

- Canvas `1795282024-0bdd`: the six `R4-*` pages and `canvas.json` changed, every other artboard and `support.js` byte for byte the same. `tokens.json` (2026-11-21) adds `field.overlay.fade` = 150 (provisional; `FieldTokens.Field.OVERLAY_FADE_MS`, held by `FieldTokensTest`) and `color.rules.onAccentFill`; `components.json` carries the owner's answers in fifteen rows' notes (diffed field by field; the commit body lists them).
- 98 references moved (49 stems × 2 themes), each looked at old against new: section labels at 0.08 em; the split and toggle buttons' labels at 500; words on a selected card and on a pressed segment or navigation item in `text`; the extended FAB (150 → its mask) and the badge as wide as their content; the side sheet at 256; the selected list row parted by `card.gap`. The Containment page grew 24 dp below its list, so every crop under it moved 24 dp down, and the selected list's crop is 180 tall.
- Fifteen parity tests failed on the new pages; each is closed on this branch: the badge (168 → 51 px) and the extended FAB (1976–2605 → 200–605 px) now meet a page that draws them as the kit does, the side sheet's fixture takes the kit's 256, and the rest are [B-64](B-64-text-on-accent-fill.md), [B-67](B-67-section-tracking.md), [B-68](B-68-button-label-weight.md) and [B-72](B-72-list-press-in-place.md), each its own commit, merged together because the references and the code must move at once.
- The six screens and the three prototypes were not rebuilt by the owner: their button labels stay at 400, and the screens' muted labels on the selected card are stale under the new rule (B-64).
