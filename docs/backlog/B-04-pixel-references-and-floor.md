---
id: B-04
title: "Pixel references rendered here from the static sheets, and the parity floor"
status: done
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

## Result (2026-11-19)

- `scripts/design-references.mjs` (`make references`; the gate runs `--manifest` without Chrome): text probes for the seven type roles, the static sheets' block in SVG at a whole and a half-pixel origin in both themes, and the six screens of round 2 in both themes — 23 references, 1.1 MB, each rendered twice identically. `--page <artboard> [--theme light] [--unlit]` renders any artboard into `build/references/` to look at.
- What changed against the item: component crops are not rendered here; each component item adds its own, with the same machinery, so the repository holds what is compared and nothing else.
- `DesignParity` (desktop test) compares a composable with a reference and writes `_ACTUAL` and `_DIFF` into `build/parity/`. `ParityFloorTest` (2): every type role at 0 px but `type.tab` 13/20 (248 px, Blink's rounded metrics); the block at 0 px. A text probe moved by 1 dp fails it (1 336 px).
- The light changes 8.7–10.9 % of a phone screen, 2.7–3.5 % of a desktop one: recorded per screen in the manifest.
- Findings in research §1.11; the text helper moved to [B-08](B-08-theme.md)'s AC.
- `./gradlew check` and `make check` green on the Mac.
