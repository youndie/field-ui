---
id: B-04
title: "Pixel references rendered here from the static sheets, and the parity floor"
status: open
priority: P0
size: M
stage: stage-0-risks
blocked_by: [B-01, B-02]
---

# B-04 — Pixel references rendered here from the static sheets, and the parity floor

The static sheets render in headless Chrome from the vendored `support.js` (research §1.9), but with Roboto from Google and the light's SVG noise (§1.4 X1–X3).

- **The decision and its reason.** `scripts/design-references.mjs` serves `reference/design-system/canvas/` and the bundled Roboto from a local server, renders each static artboard in both themes and the cyan accent (the others where a component is accent-specific) at scale 1 and its own size, renders again and requires identical PNGs, and writes a manifest of page, theme, size and sha. Per component, crops by the element boxes the page lays out. The floor is measured once: the same reference against itself shifted by the rasteriser's noise, and a probe of known Compose text and boxes against Chrome — and, separately, a lit region against an unlit one, which is the size of X1–X3.
- Rejected: screenshots from the canvas in the browser, which nobody can rerun.
- Not covered: the prototypes (numbers, [B-03](B-03-engine-port.md)).

- AC: `make references` renders twice identically; the gate checks the manifest without Chrome; the floor is a number in research with its cause, light on and off.
- Anchors: `reference/design-system/canvas/support.js`, `reference/design-system/canvas/R4-Actions.dc.html`, `reference/design-system/canvas/R2-S2-List.dc.html`
