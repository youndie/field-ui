---
id: B-47
title: "The six demo screens rebuilt from the components, and the sample kit"
status: done
priority: P1
size: M
stage: stage-3-screens
blocked_by: [B-17, B-25, B-35, B-39, B-44, B-31, B-32, B-38, B-46]
---

# B-47 — The six demo screens rebuilt from the components, and the sample kit

Round 2 draws three screens on a phone (settings, list with details, form with validation) and the same three on a 1280 × 800 desktop.

- **The decision and its reason.** The sample kit shows every component grouped as the component pages group them, a header that switches theme, accent, reduced motion and breathing, and the six screens built only from the public API, in English (research D13); the design's Russian only in the fixtures compared with the references. Motion is visible without clicking: a looping progress, a demo wave. Its words read the content colour wherever a surface can turn accent.
- Rejected: screens drawn with private helpers.

- AC: each screen within the floor of its reference in both themes; the sample runs on desktop and wasm; a smoke test walks every section with the clock held; a test holds that no sample section shows Cyrillic.
- Anchors: `reference/design-system/canvas/R2-S1-Settings.dc.html`, `reference/design-system/canvas/R2-S2-List.dc.html`, `reference/design-system/canvas/R2-S3-Form.dc.html`, `reference/design-system/canvas/R2-D1-Settings.dc.html`

## Findings (2026-11-20)

- The six screens use four components no item before this one builds, so they are blockers too: the section headers of every screen ([B-32](B-32-divider-and-section-header.md)), the notification chips of S1 and D1 ([B-38](B-38-chip.md)), the tooltip over «Сброс» on D1 ([B-31](B-31-tooltip.md)) and the detail panel's scrollbar on D2 ([B-46](B-46-scrollbar.md)). Built with private helpers instead they would break this item's own rule (only the public API). The selected row fused with the detail panel on D2 is the departure recorded by [B-26](B-26-list-item-swipe.md).


## Iteration 1 (2026-11-20)

- Done: the screens' parity in the sample's tests (`ScreenParity`, a window of the reference's size, field-core's references read in place); unlit screen references `ScreenUnlit_*` for all six (research §1.11: a screen with the light on carries up to 11 % from the light's pattern alone); the phone's settings, S1, from the public API with English words and the page's Russian in the fixture (`sample/.../screens/SettingsScreen.kt`): 3 094–3 301 px, every one a disagreement between the screens' sheet and the component pages (research X8), pinned with its cause.
- Next: S2 (list), S3 (form), D1–D3 on the desktop, then the kit — every component grouped, the header's switches, motion without clicks, the smoke test and the test that no section shows Cyrillic.

## Iteration 2 (2026-11-20)

- Done: S2, the list (`ListScreen`: a panel of one, the open device as a selected card, a panel of three — the card panel has one row height, so the open card stands apart as its own block, as the page draws it), 1 548–1 640 px; S3, the form (`FormScreen`: four text fields, an option, a choice, Save only while valid), 4 040–4 227 px. Each pinned with its causes: research X8 (grown by the form's three) and X6. A word set at a row's end now ends at the page's fraction (`EndText`).
- Next: D1–D3 on the desktop (1280 × 800), then the kit and its tests.

## Iteration 3 (2026-11-20)

- Done: D1, the desktop's settings (`DesktopSettingsScreen`: the rail, the display title, two columns of 520, Reset in a `FieldTooltipBox` — the fixture lays the tooltip where the page draws it), 4 190–4 361 px, each pinned with its cause; the rail's spacing joins research X8. The desktop's rows centre their content in the whole 56 with the divider over it, as the page draws them (`SwitchRow(over = true)`).
- Next: D2 and D3, then the kit and its tests.

## Iteration 4 (2026-11-20)

- Done: D2, the desktop's list (`DesktopListScreen`: panels of 420 with the open device a selected one-row panel, the detail panel a selected card scrolled with `FieldVerticalScrollbar`, its dividers across the rows' edges by a layer's half-pixel translation), 5 720–5 887 px, pinned with its causes: research X8, B-26's departure (the kit does not fuse the row with the panel), and the page's thumb over content that fits.
- Next: D3, then the kit and its tests.

## Iteration 5 (2026-11-20)

- Done: D3, the desktop's form (`DesktopFormScreen`), 6 571–6 724 px, the form's causes as S3's and the page's second focus. All six screens are built from the public API and held: S1 3 094–3 301, S2 1 548–1 640, S3 4 040–4 227, D1 4 190–4 361, D2 5 720–5 887, D3 6 571–6 724 px, every one by causes named in `ScreensTest`.
- Next: the kit — every component grouped as the component pages group them, the header's switches (theme, accent, reduced motion, breathing), the screens as a section, motion without clicks, the smoke test walking every section with the clock held, and the test that no section shows Cyrillic; the sample on desktop and wasm.

## Result (2026-11-20)

- The sample kit (`sample/src/commonMain/kotlin/io/github/youndie/field/sample/`): `FieldUiSample` — a header that switches the theme, the accent, reduced motion and the light's breathing; the sections as tabs, as the component pages group the components (Actions, Communication, Containment, Navigation, Selection, Text inputs) and the six screens; every component through the public API only, in English, on one medium (`FieldHost` at the root). Motion shows without a click: a looping determinate progress, an indeterminate one, a loading button whose breath pulses the medium. Overlays — the dialog, the bottom sheet, the modal drawer, the modal side sheet, the FAB menu — open from buttons.
- The six screens (`screens/`): S1–S3 on the phone, D1–D3 on the desktop, each with its words as a parameter, English by default, the design's Russian only in the fixtures. Held against the round-2 screens with the light hidden (`ScreenUnlit_*`, research §1.11) by `ScreensTest` in a window of the reference's size: S1 3 094–3 301, S2 1 548–1 640, S3 4 040–4 227, D1 4 190–4 361, D2 5 720–5 887, D3 6 571–6 724 px, every one by causes named there — the screens' sheet against the component pages (research X8, queued in [B-58](B-58-owner-review-round.md)), the engine's disabled block (X6), B-26's departure, and what only the page draws (a cursor, a thumb over content that fits, a second focus).
- `SampleAppTest`: every section composes in both themes with the clock held (the kit's motion never rests, so waiting for idle with the clock running never ends); the header switches the theme; no section shows Cyrillic in a text, an edited text or a description. Mutants — a Russian label, a Russian description, a section that throws — each fail.
- The sample runs on the desktop (`./gradlew :sample:run`) and in the browser (`:sample:wasmJsBrowserDistribution`, served and opened in Chrome: every section draws; the console shows only Kotlin/Wasm's notice on `wasmExports`). There the screens, wider than the window, first squeezed the third phone to a sliver; they now scroll sideways.
- Rejected, as the item says: screens drawn with private helpers — where the kit has no component for a part (the rail's plate above its items, a row's divider across its edge), the screens draw it with the theme's colours and public modifiers.
- `./gradlew check` and `make check` green on the Mac.
