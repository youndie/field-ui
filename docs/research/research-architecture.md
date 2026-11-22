---
id: research-architecture
title: field-ui — architecture research
type: research
status: active
date: 2026-11-19
---

# Research: the architecture of field-ui

field-ui is a Compose Multiplatform component kit in which every control is a shape drawn on one
continuous **field**: a dark (or light) ground, quiet blocks with a 1.5 dp edge, and a **medium**
that carries what the hand does. A press squashes the contour 2 dp inward and sends a wave that
moves the contours of the neighbours by up to 2 dp and brightens their fills; a selected or switched-on
block is a **light source** whose accent glow, cut by a slowly breathing cloud mask, falls on the
ground, the fills and above all the edges around it. Containers — cards and list panels, nothing
else — grow together into one panel and tear apart with a narrowing neck. The inventory is Material
3's (36 components in its six roles, and a desktop scrollbar beyond them), redrawn; there is no
Material dependency.

It is the fifth kit of the line after oldge-ui, toon-ui, plakat-ui and mutant-ui and keeps their
contract. This document records **verified facts** (what was actually read or run in the vendored
design), **decisions taken**, and **risks**. Anything unverified is a hypothesis and names the
backlog item that settles it.

This is the entry point of the documentation. Paths into code below point either into the frozen
design, `reference/design-system/`, or into `field-core/`, where an item has built what it names.

---

## 1. Verified facts

### 1.1 What was imported

The owner handed over, on 2026-11-19, a Claude Design canvas and three files exported from it:

| Fact | Where verified |
|---|---|
| The canvas is the claude.ai artifact `PLi7FWwrMF2Q4KWSmYTt5C` (type «Design», version `1795125371-3fed`), titled «field-ui · дизайн-система»: 33 artboards on five pages — «Архив: раунд 1» (`r1`), «Раунд 2» (`r2`, the launch page), «Компоненты» (`r4`), «Прототипы» (`r5`), «Архив: проверки света» (`r3`) | `reference/design-system/canvas/canvas.json` |
| Every artboard was read through the Artifact tool and copied unchanged into `reference/design-system/canvas/`; their sha256 are listed in `reference/README.md` | the import run, 2026-11-19 |
| `tokens.json` (`meta.name` `field-ui`, `meta.stage` «design handoff», generated 2026-11-19), `components.json` (37 rows: role, size, radius, inner spacing, type, touch, notes) and `field-ui-icons.zip` (21 SVG icons) arrived as attachments and are vendored unchanged | `reference/design-system/tokens.json`, `reference/design-system/components.json`, `reference/design-system/icons/` |
| On 2026-11-21, with the answers to the review round (B-58), the owner exported again: canvas version `1795282024-0bdd`, in which only the six component pages `R4-*` and `canvas.json` changed (label weights and tracking, words on an accent fill, the extended FAB's and the badge's widths, the side sheet at 256, the selected row parting from its panel; the Containment page grew 24 dp below its list), `tokens.json` gained `field.overlay.fade` (150 ms, provisional) and `color.rules.onAccentFill`, and `components.json` the answers in its notes. The six screens and the prototypes were not rebuilt | [B-55](../backlog/B-55-re-vendor-the-design.md), `reference/README.md` |
| On 2026-11-22, with the designer's answers to the B-89 questions (B-58), the owner exported again: canvas version `1795362923-f9a8`, in which only `R4-Actions` (the FAB sheet's handle drawn at the sheet's centre) and `R4-Selection` (a stepped slider with ticks 1.5 × 6) changed; `canvas.json`, the runtime and every other artboard byte for byte the same. `tokens.json` gained the groups `motion` (`select.change` 160, `press.fade` 70, `overlay.fade` 150, `value.change` 200 ms, smoothstep without overshoot) and `layers` (`overlay.inset` 8, `sheet.overhang` 4, `sheet.scrimStrip` 56 dp, the light and medium rules for overlays), and `components.json` notes on the bottom sheet, the list item and the slider | [B-97](../backlog/B-97-re-vendor-2026-11-22.md), `reference/README.md` |
| `tokens.json` marks eight groups **provisional**: `light.*`, `select.bar`, `accent.fill`, `card.gap`, `medium.wavelength`, `medium.events.*`, `field.neck.*`, `color.semantic.*`; and, since 2026-11-21 and 2026-11-22, seven names: `overlay.fade`, `select.change`, `press.fade`, `value.change`, `overlay.inset`, `sheet.overhang`, `sheet.scrimStrip` | `reference/design-system/tokens.json` (`meta.provisional`) |
| The pages load `./support.js`, which the canvas itself does not hold: the Design type serves it as its runtime file, dc-runtime.js. That file (React 18 production builds plus the `<x-dc>` runtime, 197 599 bytes) was fetched and vendored as `canvas/support.js`; it names no host but a `cdn.jsdelivr.net` fallback | `reference/design-system/canvas/support.js` (its header and its URLs) |
| Each page loads Roboto from Google Fonts (`family=Roboto:wght@100..900`) | the `<helmet>` of every page, 33 of 33 |

**Consequence 1.** Nothing the code needs is missing: there are no raster textures; icons are SVG
strokes; every number the pages draw with is in `tokens.json`, `components.json` or a page's own
script. The renderer of the references must serve Roboto from the repository rather than from Google,
so that the face is the file the Compose fixtures use ([B-04](../backlog/B-04-pixel-references-and-floor.md)).

### 1.2 What kind of design this is

`cmp-ui-library` splits designs into CSS design systems (pixels only) and executable designs (numbers
and pixels). This one is **both, by part**, like plakat-ui:

| Part | What it is | Where verified |
|---|---|---|
| **Static sheets** — principles, colour and token pages, the three phone and three desktop screens of round 2, six component pages, the icon page (16 artboards on `r2` and `r4`) | absolutely positioned HTML with inline styles over SVG layers. Contours are **pre-traced paths** with vertices on a 0.25 dp lattice (a rounded rectangle's corner is a run of points like `17.5 184.06 17.25 184.15 16.68 184.5`), the light is an SVG luminance mask (white rectangles blurred by `feGaussianBlur stdDeviation 14`, multiplied by `feTurbulence fractalNoise baseFrequency "0.016 0.022" numOctaves 2 seed 4`) filled with the accent at `light.ground`, and a selected block carries `filter: drop-shadow(0 0 5px var(--glow))` | `canvas/R2-S2-List.dc.html`, `canvas/R4-Actions.dc.html` (218 `<path>`, 2 `feTurbulence`) |
| **The event engine** — three interactive prototypes on `r5`: «шесть событий среды», «свайп, отрыв и срастание», «кнопка раскрывается в лист» | one engine, byte-identical in all three pages apart from its canvas id (`diff` of script lines 7–400). It is vector: a contour is a polyline whose every vertex is moved along its normal by the medium; the light is a low-resolution buffer; all of it is drawn with fills, clips and `drawImage` on a 2× canvas | `canvas/R5-Medium.dc.html`, `canvas/R5-Swipe.dc.html`, `canvas/R5-Fab.dc.html` (`pts`, `fillGrid`, `light`, `layer`) |
| **Archives** — round 1's three directions («Бережно», «Срастание», «Смело») and round 3's light checks (14 artboards) | per-pixel signed-distance engines with a smooth minimum of the primitives (`k` 0.5) and halos; superseded. Round 2 continued «Бережно», and the canvas names both pages «Архив» | `canvas/A-Press.dc.html` (`paint`), `canvas/R3-Cards.dc.html`, `canvas.json` (`pages`) |

`tokens.json` says which part is authoritative for motion: «Light shares and all values below match
the static sheets and the three event prototypes on the canvas» (`meta.reference`).

**Consequence 2.** Two parity regimes, as in toon-ui, mutant-ui and plakat-ui (D2): the engine is
held by **numbers** — contour vertices, the medium grid, the light buffer, tweens — against goldens
its own JS emits in Node; components are held by **pixels** against references rendered from the
static sheets in headless Chrome. The archives are read for intent, never as references.

### 1.3 The event engine, as read

All of it is in the shared script of the `r5` pages.

| Part | What it does | Where |
|---|---|---|
| Scene | each frame `scene(t)` returns a list of primitives `{k, x, y, w, h, r, …}` built from the prototype's state: `n` a block with fill and edge, `o`/`x` its ground and disabled variants, `g` a plain fill, `l` a line, `a` an accent shape (a select bar, a switch's knob), `h` an accent shape at 30 %, `v` a divider, `c` a flat colour, `arc` the pull-to-refresh arc, `neck` a container's bridge. Per primitive: `s` selected, `p` pressed, `e` light emission, `o` an outward offset, `al` alpha, `z` a layer | `scene`, `layer` |
| Medium | an impulse is `{x, y, t0, sign, amp, lam, speed, reach, local}`; on a grid of `medium.cell` 8 dp each node sums `ring·f − 0.7·local` over live impulses, where `u = (r − r0 − speed·age)/lam`, `ring = cos(2πu)·exp(−1.6u²)`, `f = (1 − r/reach)^1.2`, the local term `exp(−age/damp)·cos(2π·age/period)·exp(−(r/0.9λ)²)`, with a 50 ms attack; the sum is clamped to ±1. A point reads it bilinearly (`med`) | `wave`, `fillGrid`, `med` |
| Contour | `pts` walks a rounded rectangle — sides in steps of at most 6 dp, corners in steps of at most 3 dp of arc — and moves each vertex by `amp · med(x, y)` along its normal; lines and thin accents move outward only. Press squashes by `field.press · p`; the inner fill contour is the outer inset by `edge.width` | `pts`, `layer` |
| Light | on a grid of 4 dp (`q`), each source's level is `e·(1 − d/R)²` outside its contour and `e` inside, `R = light.radius` (×1.5 for a held slider knob); the maximum over sources is cut by a cloud mask `0.62·noise(x/56 − 0.16·ct, y/56 + 0.05·ct) + 0.38·noise(x/26 + 0.22·ct + 9.2, y/26 − 0.12·ct + 4.7)`, remapped by `(cl − 0.3 − 0.1·sin(0.785·ct))·2.1` and floored at `light.mask.floor` 0.3; a passing wave raises it by `1.2·|med|`. `noise` is value noise on the hash `fract(sin(127.1x + 311.7y)·43758.5453)` | `light`, `noise`, `h2` |
| Paint | ground; the light buffer over it at `light.ground` 0.34; then per layer: edge polygon, fill polygon, the light clipped to the fills at `light.fill` 0.16, to the edge rings (even-odd) at `light.edge` 0.7, to the lines at 0.7, the medium's brightness (`medium.brightness` 0.07, white in the dark theme, black in the light) clipped to every contour, and accent shapes last. A 50 % black scrim sits under layer 1 | `paint`, `layer` |
| Clock | `requestAnimationFrame` while anything moves; when only the light breathes, a 50 ms timer — 20 frames a second | `frame` |
| Tween | every state change is a smoothstep `p²(3 − 2p)` over its duration: `field.morph` 280 ms for the select bar, 160 ms for a switch, 70 ms for a press, 120 ms for a slider grab | `tw`, `held`, `scene` |
| Events | `medium.tap` and `medium.release` are local impulses of sign +1 and −1; `medium.wake` an impulse every 14 dp of drag (amp 0.35, reach 90, not local); `medium.pulse` every 1.2 s while loading (amp 0.45, λ 40); `medium.jolt` two impulses 120 ms apart (λ 20, reach 150); `medium.swell` one (amp 0.9, λ 80, speed 540, reach 320) | the `this.wave(…)` calls in the three `scene`/`on*` handlers |
| Reduced motion | `wave` does nothing, tweens are instant unless marked `keep`, the clouds stop, and the one trace of a press is a brightness shift of `medium.brightness · p` on the pressed source | `wave`, `tw`, `frame`, `layer` |

Constants the engine uses that `tokens.json` does not name: the wave's `period` 0.26 s and inner
radius `r0` 12 dp, the envelope 1.6 and the local share 0.7, the 50 ms attack, the light grid `q`
4 dp, the canvas scale 2, the cloud scales, drift speeds and offsets, the breath depth 0.1, the
smoothstep, the 70/120/160 ms tweens and the 20 fps breathing timer.

### 1.4 Where the parts disagree

| # | Disagreement | Where verified |
|---|---|---|
| X1 | **The cloud mask.** The static sheets cut the light with SVG `feTurbulence` (fBm, base frequency 0.016 × 0.022, seed 4) over a blur of σ 14; the engine with two octaves of value noise on a sine hash at 56 and 26 dp, drifting. Both match `light.mask` («пятна 26–56 dp», floor 0.3) in words; their patterns differ | `canvas/R2-S2-List.dc.html` (`<filter id="lt-b">`), `canvas/R5-Medium.dc.html` (`light`) |
| X2 | **The glow.** The static sheets add `drop-shadow(0 0 5px)` of the accent at 0.34 (dark) / 0.30 (light) around a source; the engine has no shadow, its source's edge simply turns accent | `--glow` in the `<helmet>` of the `r2`/`r4` pages; `layer` |
| X3 | **Joins.** On the static sheets a select bar meets its 2 dp line with a fillet of about 1 dp (the traced path rounds into the line), and a slider's knob and a field's ticks fuse with their lines the same way (§1.13); the engine draws them as overlapping shapes | `canvas/R2-S2-List.dc.html`, the first accent path; `scene` (`add('a', …)` twice) |
| X4 | **Two tokens the engine does not hold.** `medium.neighbor` 0.3 («доля амплитуды у соседей») and `medium.contour.neighbor` 1 dp: the engine moves every vertex by `amp · med` with one `amp` of 2, and a neighbour's smaller swing comes only from the falloff with distance. *Settled by [B-07](../backlog/B-07-token-generator.md):* they describe the engine's result in words (a neighbour 56 dp from a tap swings about 0.6 of the source), not a parameter; the kit follows the engine (D4), and `FieldTokens.Medium` carries both marked as held by no constant | `tokens.json` (`medium`), `pts` |
| X6 | **The disabled block.** The Principles page and the component pages draw it with the edge in `color.disabled` and the fill in the surface; the engine's kind `x` mixes the line 40 % and the surface 50 % over the ground. *Measured by [B-10](../backlog/B-10-contour.md):* 652 px of 8 704 apart in the dark theme, 330 in the light; the kit draws the engine's (D4), held at that size | `canvas/R2-Principles.dc.html` (`fill: var(--dis)`), `layer` (`kind === 'x'`), `FieldShapeTest` |
| X7 | **The bars' plate.** The engine lays the top bar and the navigation bar on a plate of the surface (`add('g', 0, 0, 390, 56, 0)`, `add('g', 0, navY, 390, 64, 0)`), which the medium moves and the light reaches; every static sheet draws the bars straight on the ground, the component page and the screens alike. *Decided by [B-35](../backlog/B-35-navigation-bar-and-rail.md):* the kit draws the engine's plate (D4) under the top app bar, the navigation bar and, by the same rule, the rail, and it is queued for the owner. The surface stands 13–14 levels off the ground in each channel (dark `#0B1014` against `#161D22`, light `#EEF0F2` against `#FBFCFD`), under parity's threshold of 16, so no bar's count moves; the light and the medium reach the plate | `scene` (`add('g', …)`), `canvas/R4-Navigation.dc.html`, `canvas/R2-S1-Settings.dc.html` |
| X8 | **The screens against the component pages.** The six round-2 screens set some parts otherwise than the component pages the kit is held to: the section label's tracking 0.08 em (as `type.section`) where the divider's page draws 0.06; a tonal button's label at 400 where the Actions page draws 500; the navigation bar's label on a line of 20 where the Navigation page's is 16, which puts its icons 2 dp higher. On the desktop, the rail's items stand 80 apart from 120 down where the Navigation page's are 76 apart from its top. On the form, a field's value stands 1 px lower (the screen's `<input>` against the page's `<span>`), its helper 57 dp under the field's top where the text field's page has 56, and an empty radio is filled with the surface. *Found by [B-47](../backlog/B-47-demo-screens-and-sample.md):* the kit keeps the component pages', on which each component was measured, and the screens' parity carries the difference with this cause; queued for the owner | `canvas/R2-S1-Settings.dc.html`, `canvas/R4-Containment.dc.html`, `canvas/R4-Actions.dc.html`, `canvas/R4-Navigation.dc.html`, `sample` `ScreensTest` |
| X9 | **The overlays' edge on the screen's edge.** The prototype draws its bottom sheet 4 dp past the screen (`R5-Fab`: `h = … (c.H + 4 - g.sheetY …)`), so its bottom edge and corners are never seen; the component pages draw the bottom sheet's edge and corners on the phone's bottom edge, the modal side sheet's on the window's right edge and the modal drawer's on the phone's left edge. *Decided by the designer's answer 47 (2026-11-22, `sheet.overhang`), built by [B-99](../backlog/B-99-overlays-after-the-designer.md):* the kit runs all three blocks 4 dp past their screen's edge, clipped there (D4). The pages were not redrawn, so the parity cells hold one line each: `FieldBottomSheet_*` 778 px, `FieldSideSheet_Modal_*` 462 / 468, `FieldDrawer_Narrow_*` 491 / 503 (43 / 57 before) | `canvas/R5-Fab.dc.html`, `canvas/R4-Containment.dc.html`, `canvas/R4-Navigation.dc.html`, `FieldBottomSheetTest`, `FieldSideSheetTest`, `FieldNavigationDrawerTest` |
| X5 | **Rounding.** *Held by `FieldTokensTest`.* The tokens' derived colours are rounded half to even: the dark `divider`, «line 45 % over ground», is 49.7, **56.5**, 61.85 → `#32383E` (56, not 57); every `accentFill` is the accent at 26 % over the ground, rounded the same way | recomputed from `tokens.json`, 2026-11-19 |

**Consequence 3.** Where the engine and a static sheet disagree, the **engine wins** (D4): the
tokens name it as the reference for motion and light, and it breathes where a sheet cannot. Each
disagreement stays listed with the check it moves; X1–X3 make a lit region of a static reference
differ from the kit by design, which [B-04](../backlog/B-04-pixel-references-and-floor.md) measures
and [B-11](../backlog/B-11-light.md) puts to the owner. X4 is settled in
[B-07](../backlog/B-07-token-generator.md). Generated colours are copied from the hex values, never
recomputed (D8).

### 1.5 Tokens and contrast

Recomputed from `tokens.json` on 2026-11-19 (WCAG relative luminance, OKLCH → sRGB with Björn
Ottosson's matrices):

- every hex is its OKLCH source within one unit per channel, 24 of 24;
- contrast to the ground matches the colour page: dark text 16.55, muted 7.73, line 3.47, disabled
  2.26; light text 14.41, muted 6.23, line 4.05, disabled 2.01; accents dark 9.17 / 10.05 / 7.29,
  light 4.66 / 4.56 / 5.23; semantic colours 4.69–11.68;
- text on an accent fill is 9.62–10.73 in all six palettes.

*Settled by [B-07](../backlog/B-07-token-generator.md):* `FieldTokensTest` recomputes the colour page's 22
contrast claims from the generated colours within 0.05, and every accent fill and divider from its rule
with half-to-even rounding; `scripts/tokens.mjs` holds 60 values of the tokens against the engine's
`cfg()` and inline constants, all equal but the breath's period (the engine's `sin(ct · 0.785)` is 8.004 s,
the token 8 s), listed in the script. Comparing the derived colours needs the channels as whole numbers:
Compose's `Color` holds them as floats, and 16/255 · 255 + 0.45 · 90 comes out 56.5000001, which rounds the
other way.

Only `disabled` is under 3:1, which WCAG exempts for inactive controls. Two themes × three accents
make six palettes; the colour page states the rule behind the accents: hue and chroma are chosen,
lightness follows the ground (about 0.76 dark, 0.53 light).

### 1.6 Fonts

One family: Roboto, variable (`typography.family`), at weights 300, 400, 500 and 700 across seven
roles (`type.display` 36/44·300 … `type.section` 12/16·700 caps, tracking 0.08). The pages draw
Russian. A variable face's `wght` axis needs Android API 26, under the portfolio's `minSdk 24`, so the
kit ships static instances (D9). Read from the files in [B-02](../backlog/B-02-fonts.md):

| Fact | Where verified |
|---|---|
| google/fonts holds Roboto in its OFL directory as `Roboto[wdth,wght].ttf` (wght 100–900, default 400; wdth 75–100, default 100) under the OFL 1.1 with **no Reserved Font Name**, so cut instances keep the name | `google/fonts@2fe1e8c6b137fb13041a7cfca6fdcd8a910ea4dc!/ofl/roboto/OFL.txt`, `scripts/fonts.py --report` |
| The four instances carry 927 code points each: the whole Russian and Latin alphabets and every character of the 33 artboards but «→», which only the `r5` prototypes' event log draws | `field-core/src/desktopTest/kotlin/io/github/youndie/field/type/FieldFontCoverageTest.kt` |
| 2048 units per em; cap height 1456 (0.711 em), x-height 1082 (0.528 em), hhea ascent 1900 and descent 500 (a natural line of 1.172 em), the same in every weight | `field-core/src/desktopTest/kotlin/io/github/youndie/field/type/FieldFontMetricsTest.kt` |
| Advances move with weight and not in one direction: «Н» is 708.0 / 713.4 / 709.5 / 706.1 thousandths at 300 / 400 / 500 / 700, «n» 549.8 / 552.2 / 556.6 / 560.5 | the same test |

**Consequence.** No companion face is needed. A layout set in one weight is not a layout set in
another, so a fixture uses the weight its type role names, never a neighbour.

### 1.7 Icons

`icons/` holds 21 SVGs on a 24 dp grid, stroke 1.5 dp, round caps and joins, no fills — the rule the
icon page states (`tokens.json` `icons`). The page shows 16 of them (home … person) and their
states; the zip adds `alert`, `chevron_left`, `chevron_right`, `expand_more` and `menu`, and `menu`
appears on no page. The icons carry Material's names but are redrawn («Это схема, не оригинал
Material»). Verified: `canvas/R6-Icons.dc.html`, `icons/*.svg`.

*Built by [B-13](../backlog/B-13-icons.md):* every file keeps the rule (stroke 1.5, round caps and joins, no
fill, a 24 grid; `scripts/icons.mjs` refuses one that does not), and `FieldIcons` draws each as Chrome draws
its SVG: 13 of 42 renders (24 and 72 px) are 0 px apart, the rest differ by anti-aliased pixels along
diagonal and curved edges only (at most 22 px of 1 024 at 24 px, 94 of 9 216 at 72), held per icon.

### 1.8 What the design marks as undecided

From `components.json`:

- the date picker's day cell is 42 × 38, under `touch.min` 48 («решить в разработке»);
- the carousel's widths 200 / 120 / 80 / 56 are «выбраны мной, не проверены на устройстве»;
- pull-to-refresh has no trigger threshold («подобрать на устройстве»).

The owner accepted the day cell as an exception to `touch.min` (D15); the widths and the threshold
are numbers this repository chooses on a phone and records in their items (D14,
[B-52](../backlog/B-52-design-gaps-to-the-owner.md)).

### 1.9 The pages render here

A probe on 2026-11-19: headless Chrome on the Mac, device scale 1, window 390 × 844,
`--virtual-time-budget=4000`, opened `canvas/R2-S2-List.dc.html` from disk with the vendored
`support.js` and drew the screen — title, tabs, the lit expanded card, the list panel, the navigation
bar — with Roboto from Google Fonts. So the repository can render its own references; making them
reproducible (fonts from the repository, two renders compared) is
[B-04](../backlog/B-04-pixel-references-and-floor.md). The prototypes animate on
`requestAnimationFrame`, so they are held by numbers from Node, not by screenshots.

### 1.10 The engine port (B-03)

`scripts/engine-goldens.mjs` extracts the shared script from `canvas/R5-Medium.dc.html` unchanged,
runs it in a Node `vm` with a clock it holds and canvases that only keep image data, and writes Kotlin
goldens into `field-core/src/commonTest/kotlin/io/github/youndie/field/engine/goldens/`. The port is
in `field-core/src/commonMain/kotlin/io/github/youndie/field/engine/`.

| Fact | Where verified |
|---|---|
| The engine runs headless: `setup` needs only `getContext().createImageData`, and `scene`, `light`, `fillGrid`, `pts` and `tw` read no DOM | `scripts/engine-goldens.mjs` (the stub canvas) |
| The medium grid (30 snapshots: six events × five times; checksums over all 5 508 nodes, every 37th node, `med` at 12 points) matches **exactly** on the JVM, the iOS simulator and wasm in the browser — `Float32` storage absorbs the last-bit differences of `cos`, `exp` and `pow` | `EngineGoldenTest` on each target, 2026-11-19 |
| Every alpha byte of the light and the wave images (four frames of the prototype's own scene, 20 678 cells each) matches exactly on all three; the light's level matches exactly | the same |
| Contour vertices differ in the last bit of `cos`/`sin` (2.8e-14 dp on the JVM and iOS, 0 on wasm); the hash and noise by up to 7.3e-12. The tolerance is 1e-9 | the same |
| `Uint8ClampedArray` rounds half to even and clamps; the port's `clampedByte` does the same with `kotlin.math.round` | `FieldLight.kt` |
| Mutants in the hash multiplier, the noise's smoothstep, the ring envelope, the local share, the light falloff, the tween's smoothstep and the corner step each fail a named test. A corner step of `/ 2.9` instead of `/ 3` survives: it gives the same vertex count for every radius in the goldens (2, 7, 1, 0.5) | mutants against `EngineGoldenTest`, 2026-11-19 |

**Consequence 4.** The engine is ported, not imitated: anything the kit draws from it can be held to
the prototypes' own numbers. What is not ported yet is the draw (`layer`, `paint`) and the scene, which
each component builds for itself.

### 1.11 References and the floor (B-04)

`scripts/design-references.mjs` renders in headless Chrome 157 at device scale 1, the pages' Google Fonts
request answered with the bundled Roboto; theme and accent are the pages' own `data-theme` and
`data-accent` on their `.fu` root. References and their manifest are in
`field-core/src/desktopTest/snapshots/design/`; `ParityFloorTest` compares them with Compose.

| Fact | Where verified |
|---|---|
| A second render of every reference is byte-identical | `make references`, 2026-11-19 |
| Text in each of the seven type roles, the bundled Roboto in Chrome and in Compose (`LineHeightStyle` centred, untrimmed), differs by **0 px** — but `type.tab` 13/20, whose glyphs Chrome places 1 px higher (248 px apart): Blink rounds the face's ascent (12.06) and descent (3.17) before it centres the line; Compose centres the unrounded metrics | `ParityFloorTest`, the ink extents of `Text_Tab_Dark` against `_ACTUAL` |
| The static sheets' block — the outer shape in the line colour, the inner one inset 1.5 dp in the surface colour, radius 2 and 0.5 — differs by **0 px** at a whole and at a half-pixel origin, in both themes | `ParityFloorTest` (`Box_Block*`) |
| A CSS `border: 1.5px` is drawn 1 px wide at device scale 1 (320 px apart in the first probe); the sheets never use one, they draw two SVG shapes | the first render of `Box_BlockWhole_Dark` |
| The light changes 8.7–10.9 % of a phone screen and 2.7–3.5 % of a desktop one (pixels apart by more than 16 with the mask, its shares and every drop-shadow hidden): the most that §1.4 X1–X3 can move | `manifest.json` (`lightPixels` per screen) |

**Consequence 5.** The floor is zero for shapes and for text but the 13/20 case, so a component's parity
number is its own. *Settled by [B-08](../backlog/B-08-theme.md):* Blink rounds the face's ascent and descent,
adds them and gives the text the floor of half the leading above it; the theme's styles put Compose's
baseline at the same pixel with `LineHeightStyle.Alignment(topRatio)` computed from Roboto's hhea metrics
(`field-core/src/commonMain/kotlin/io/github/youndie/field/theme/FieldTypography.kt`), and every role,
`type.tab` included, draws as Chrome does to the pixel. Half the leading unfloored puts `type.tab` back a
pixel off (a mutant of the formula fails the floor test). A screen compared with the light on carries up to 11 % from the
light's pattern alone; a component's parity is read with the light layers hidden or in its unlit state.

### 1.12 The frame's cost on the desktop JVM (B-05)

`FrameBench` (`./gradlew :field-core:frameBench`) draws the prototype's own scene — 33 primitives, five
sources — through a first port of the engine's `paint` and `layer` (`field-core/src/commonMain/kotlin/io/github/youndie/field/draw/FieldPainter.kt`),
headless on one thread with a simulated 60 Hz clock. Thresholds written before the first number: p95 of
compute + record under 2 ms a frame during a wave and under 0.5 ms while breathing. Log:
`logs/b-05/2026-11-20-desktop.log`.

| Fact | Where verified |
|---|---|
| In a real window on this Mac the display link delivered a frame every 310 ms whenever the window was not frontmost, and a 1.000 ms control read as 5.7 ms: a windowed bench measures the window manager | `logs/b-05/2026-11-19-window-run.log` |
| Headless, the same 1.000 ms control reads as 0.88–0.94 ms in every run: the harness sees a known cost | the bench's `control` line, four runs |
| As ported first, a tap cost 2.54 ms (the medium 1.42: every one of 5 508 nodes against up to eight live impulses) and a breathing frame 0.99 ms (the light 0.44: eight `sin` for each lit cell) | the first headless run |
| Three cuts that change no value: the medium visits only the nodes within each impulse's reach plus a wavelength, which the engine itself skips, keeping the engine's order of sums and of factors; the light's noise reads the hash of each lattice corner once a frame (a few hundred instead of ~40 000 `sin`); a still contour keeps its `Path`. The goldens stay exact on the JVM, the iOS simulator and wasm | `EngineGoldenTest` on each target after each cut |
| After them: a wave 1.05–1.90 ms at p95 (tap the worst) — **green**; a breathing frame 0.56–0.73 ms when the whole scene is recorded — **red**; 0.40–0.45 ms when only the light is recorded over a still scene — **green** | the four runs of 2026-11-20 |
| A CPU raster of the frame (780 × 1688 px) costs 8–12 ms: the render thread's work on a machine with no GPU. Not judged here; a phone's render thread is measured in the device pass | the bench's `raster` columns |

**Consequence 6.** The light is drawn as a layer of its own over a still scene (D17), and the outs
the item named — a translated mask tile, a coarser grid, a slower timer — are not taken: each would
change the look, and neither threshold needs them. The margins are thin (0.45 against 0.5, 1.9 against
2), so the device pass measures again ([B-57](../backlog/B-57-device-pass.md)).

### 1.12a The frame's cost in the browser and on the JVM again (B-62)

The wasm sample in headless Chrome at 390 × 844 (DPR 3, touch), frame work read as the sum of the
`requestAnimationFrame` callbacks of a frame, a 1 ms busy-wait inside the same callback as the control; CPU ×2 as the
phone proxy (mutant-ui B-119). Logs: `logs/b-62/`.

| Fact | Where verified |
|---|---|
| The control raises the p50 by 0.7–2.2 ms for 1 ms, most near 1.0: the recorder sees a known cost | every `+ctl1` line |
| As built at B-61, a tap's frame cost 17.4 ms p50, 19.1 p95 at CPU ×2 — over a 60 Hz frame, every other frame dropped at p95 | `2026-11-20-wasm-before.log` |
| Of the medium's tick under taps, 1 069 of 2 294 ms was `rgbaImage`: Skiko's `installPixels` moves a `ByteArray` into its own linear memory one byte per call across the JavaScript boundary (`skia_memSetByte`). `pow` from `kotlin.math`, software `fdlibm` on wasm, took another ~0.45 s (the medium's falloff `^1.2`) | a CPU profile of the development build |
| Copying the bytes into this module's linear memory and then into the bitmap's pixels in Skiko's memory in one block (`skiko.mjs` exports its `loadedWasm`): a tap 12.7 ms p50, 14.6 p95 at CPU ×2, no frame dropped; breathing on Navigation 7.4 → 4.9 ms. Byte-exact (`RgbaImageTest`); two page loads of one build differ by up to one level in ~10 000 px, and the two builds by no more | `2026-11-20-wasm-after.log`, `RgbaImageTest` |
| On the JVM the B-05 bench at B-05's commit and at this branch, interleaved on a loaded Mac (load 7–9): this branch is no slower (a tap's work p95 2.24 / 2.41 against 2.62 / 2.53; breathing as a layer 0.46 / 0.43 against 0.57 / 0.49). B-05's own code reads 2.5 ms today where it read 1.90 then: the thresholds cannot be judged again on this machine while it is loaded | `2026-11-20-jvm-interleaved.log` |

| B-63 kept what each frame computed again with the same result — an impulse's per-node distance, falloff and near term; a still contour where the wave has not reached; the sources' light levels while they stand still: a tap 8.0 / 8.8 ms at CPU ×2 in the browser; on the JVM, interleaved with `main` before it on a quiet Mac, a tap's work p95 1.68–1.70 → 0.87–0.88 ms and the whole-scene breath 0.49–0.52 → 0.41–0.45 ms, so all three B-05 thresholds are green | `logs/b-63/` |

**Consequence 6a.** `pow` is kept: the engine is ported 1:1 (D3) and its goldens are exact on wasm through `fdlibm`;
JavaScript's `Math.pow` differs in the last place. B-63 takes it out of the frame instead, by computing it once per
impulse and node. The phone measures the rest (B-57).

### 1.13 The static contours as numbers (B-06)

`scripts/static-contours.mjs` fits every traced polyline of the 16 static artboards to a rounded
rectangle with one radius (rectangles, capsules, circles and lines alike) and reports the largest
distance of a vertex from the fit.

| Artboard | traced contours | fitted within 0.15 dp | worst fitted residual | other paths (icons, strokes) |
|---|---|---|---|---|
| R2-Colors | 0 | 0 | 0.000 | 0 |
| R2-D1-Settings | 25 | 22 | 0.004 | 4 |
| R2-D2-List | 12 | 8 | 0.004 | 3 |
| R2-D3-Form | 12 | 10 | 0.004 | 6 |
| R2-Principles | 52 | 45 | 0.120 | 4 |
| R2-S1-Settings | 21 | 18 | 0.004 | 5 |
| R2-S2-List | 12 | 10 | 0.004 | 3 |
| R2-S3-Form | 11 | 10 | 0.004 | 3 |
| R2-Tokens | 0 | 0 | 0.000 | 0 |
| R4-Actions | 165 | 165 | 0.027 | 53 |
| R4-Communication | 18 | 18 | 0.021 | 1 |
| R4-Containment | 99 | 96 | 0.008 | 13 |
| R4-Navigation | 66 | 66 | 0.013 | 79 |
| R4-Selection | 127 | 127 | 0.008 | 27 |
| R4-TextInputs | 11 | 11 | 0.008 | 12 |
| R6-Icons | 0 | 0 | 0.000 | 40 |
| **all** | 631 | 606 | 0.120 | 253 |

| Fact | Where verified |
|---|---|
| 606 of 631 traced contours are primitives within 0.12 dp (all but the Principles page within 0.03): radius 2 for blocks (198), 0.5 for their inner fill (186: 2 − `edge.width`), 1 for lines and the 7 dp bars, and capsules and circles at their half-height | the script's table and radius counts |
| The other 25 are unions the sheets trace as one contour: a select bar fused with its 2 dp line by a fillet of about 1 dp (10: the segmented control and tabs on S1, S2, D1, D2, the Principles page; the navigation bar on S1, S2; the rail on D1, D2, D3); a slider's line fused with its 14 dp knob (2: S1, D1); a focused text field's line fused with its end ticks (2: S3, D3); the Principles page's contour under a wave (2); containers growing together — the Principles page's «Отрыв» and «Перетяжка» panels and the component page's tearing card and joined pair (7); on the desktop list, the selected row fused with the detail panel beside it (2: D2) | the script's list, each looked at on its render (`design-references.mjs --page`) |
| The engine draws none of these as unions: a bar and its line are two overlapping accent shapes, a knob sits on its track, a field's ticks are not drawn by the prototypes at all | `canvas/R5-Medium.dc.html` (`scene`) |

*Measured by [B-10](../backlog/B-10-contour.md):* `Modifier.fieldShape` draws a still primitive as two rounded
rectangles; against the Principles page the block, the rectangle, the line and the switch's track are 0 px
in both themes, and arcs differ by single anti-aliased pixels (a circle 9–46 px, a capsule 18–58, a corner
2), the sheets' polyline on a 0.25 dp lattice against a true arc.

**Consequence 7.** The kit draws every primitive exactly as the sheets trace it. The unions are the
sheets' rendering of shapes the engine overlaps (D4: the engine wins), so each owning component's
parity carries its fillet as a known difference, measured there — except the containers' neck and the
desktop row fused with its detail panel, which are the field's merge and are built as such
([B-12](../backlog/B-12-morph-split-merge.md), [B-25](../backlog/B-25-card-and-panel.md),
[B-26](../backlog/B-26-list-item-swipe.md)).

---

## 2. Decisions

### D1. `Field` in every identifier, package `io.github.youndie.field`, one module `field-core`, no Material

Bare `Button` and `Card` collide with foundation and Material in every consumer, so every public name
carries the kit's prefix: `FieldTheme`, `FieldButton`, `FieldCard`. The text field is
`FieldTextField` — awkward, and accepted over a second prefix. The engine port lives in
`io.github.youndie.field.engine` and imports nothing from Compose. Only `foundation`: the design
follows Material's inventory, never its rendering. Rejected: a shorter prefix (`Fu*`), which reads as
nothing.

### D2. Numbers for the engine, pixels for the components

The engine is held to goldens its own JS emits in Node; components to Chrome references of the static
sheets. Rejected: screenshots of the prototypes, which run on a wall clock.

### D3. The event engine is ported 1:1 to common code

Every formula of §1.3 with its constants named, the hash and the value noise included, the order of
the sums kept. The draw (clips, `drawImage` of the light buffer) is rebuilt in Compose, held by the
numbers it consumes and by pixels. Rejected: re-deriving the medium from the token table, which names
six of its fourteen constants.

### D4. Where the engine and a static sheet disagree, the engine wins

§1.4. Each disagreement is listed in the check it moves, with its number.

### D5. One medium per screen

A wave crosses from the pressed control to its neighbours, so the medium and the light buffer belong
to the screen, not to a component: a host at the root collects the primitives each component
registers (in root coordinates) and the impulses each emits, ticks one clock, and hands back contour
offsets and light. A component outside a host draws still, without waves or light. *Settled by
[B-09](../backlog/B-09-field-host-and-medium.md):* `FieldHost` (`field-core/src/commonMain/kotlin/io/github/youndie/field/host/`)
holds the medium and the light over its bounds and a registry of primitives in its coordinates (dp);
an event sent between frames is stamped with the next frame's time, the engine's `performance.now()` at
the moment of the event, a frame later at most. The clock asleep, every frame while an impulse lives or
waits, every 50 ms while only a source breathes; the breathing clock's step is capped at 50 ms and starts
at 16 ms after sleep, as the engine's `dt`. *Refined by [B-98](../backlog/B-98-medium-and-light-layers.md):*
the one medium belongs to a layer — the page, or the scrimmed overlay opened last, which alone reads it and
sends waves into it while it is open; it is emptied when it changes hands (tokens.json `layers.medium`).

### D6. Reduced motion is a property of the theme

`FieldTheme(reducedMotion = …)` defaults to the platform's setting through `expect`, `false` on the
desktop JVM, and is never read inside a component. What each part does under it is the tokens'
`reducedMotion` table and the engine's behaviour (§1.3): a static contour and mask, a 150 ms
cross-fade for a morph, no neck, a brightness shift on the pressed source only.

### D7. Built and verified on the Mac; the repository stays out of mutagen sync

References and goldens are a claim about the rasteriser that recorded them; the code gate runs on
`macos-latest`.

### D8. Tokens are generated from `tokens.json`

A script writes one committed Kotlin file, the gate runs it with `--check`, a test reads the JSON a
second time. Colours are copied from their hex values (§1.4 X5).

### D9. Roboto as static instances

Weights 300, 400, 500 and 700 cut from the variable face, so Android under API 26 draws the weight the
design asks for. Settled with the cmap and the licence in [B-02](../backlog/B-02-fonts.md).

### D10. The frame's cost is measured before the components are built on it

The light breathes «always, while a source is on screen» (`light.breath.rule`), so a screen with a
selected tab redraws for ever: 20 frames a second in the engine, each a 98 × 211 light buffer with two
noise lookups per lit cell, the medium grid, and a clipped `drawImage` per layer. Whether that fits a
phone decides how the light is drawn, so it is measured first, with a control that proves the
harness sees a known cost — on the desktop JVM first ([B-05](../backlog/B-05-frame-cost.md)), on the phone at the end (D16, [B-57](../backlog/B-57-device-pass.md)).

### D17. The light is a layer of its own; the engine's cost is cut only where no value moves

From B-05 (§1.12). The field host draws the still scene — contours, fills, dividers, accents — and the
light — on the ground and clipped to fills, edge rings and lines — in separate layers, so a breathing
frame re-records the light alone. A cut to the engine's cost is taken only if every golden stays exact
on every target; one that changes a value is a departure and goes to the owner
([B-58](../backlog/B-58-owner-review-round.md)). Rejected: the bench's outs that change the look (a
translated mask tile, a coarser light grid, a slower breathing timer), which neither threshold needs.

*Built by [B-11](../backlog/B-11-light.md):* the host draws the light on the ground under its content; each
shape records its body into a `GraphicsLayer` from a `drawWithCache` that reads only the wave frame, and
draws the light's passes over it from `onDrawBehind`, which reads the light frame. A second of breathing
records no body (`FieldLightTest`). The prototype's scene built from components and the engine's own
`paintField` over the same host state are 30 px apart, all at the rounded ends of radius-1 lines and bars,
where the kit draws the sheets' arc and the engine its polyline even at rest.

### D18. Hover changes nothing but the pointer; the focus ring is the keyboard's

From B-14, by D14. The component pages draw every hover state as the resting shape with a pointer drawn over
it (`canvas/R4-Actions.dc.html`, «Наведение»), so on a desktop the kit shows the hand cursor and changes nothing
else. The focus ring is drawn as the pages draw it — a 2 dp stroke 3 dp outside the contour, its corner the
radius plus 4 — for keyboard focus only: a click focuses a Compose clickable as well (a `FocusInteraction` before
the `PressInteraction`), and the ring would follow every click. Rejected: a hover tint the design does not draw.
*Refined by [B-15](../backlog/B-15-button.md):* the shapeless controls — a text button, an icon button — are
drawn hovered with the surface under them on the page, so they show it; every control with a shape keeps it.

### D19. A label is centred where Chrome centres it

From B-17. Chrome lays text out at fractional positions (a LayoutUnit is 1/64 px) and Compose places a child
at a whole pixel, so a label centred by a row stood up to half a pixel off and every glyph's anti-aliasing
differed: 55–70 px of a 132 × 44 button, 370 px of a group of three. `FieldLabel`
(`field-core/src/commonMain/kotlin/io/github/youndie/field/type/FieldLabel.kt`) places the line at the whole
pixel below the exact centre and draws it the remainder further; a component gives its label exactly the width
to centre in. With it the button is 0 px against the page in every enabled state. The same holds for things
the design puts at half a pixel: the segmented control's dividers stand at `x + sw + 0.5` and are drawn there,
not placed. Rejected: reading the label's offset as part of the floor.

### D11. Documentation, code and commits in English

The vendored design is in Russian and stays so; demo strings in fixtures are copied from it verbatim.

### D12. MIT licence

The owner's choice, 2026-11-19, as for toon-ui, plakat-ui and mutant-ui
([B-49](../backlog/B-49-licence.md)). Roboto keeps its own licence.

### D13. The sample speaks English; the design's Russian lives only in fixtures

The owner's choice, 2026-11-19 ([B-50](../backlog/B-50-sample-language.md)), as plakat-ui's B-57: the
sample kit and the demo screens show English, `FieldStrings`' defaults are English, and the design's
Russian words appear only in the fixtures that are compared with the references, which pass them
explicitly. A test holds that no sample section shows Cyrillic. Rejected: the design's Russian in the
sample, as oldge-ui does.

### D14. What the design does not draw is designed here, and stays here

The owner's choice, 2026-11-19 ([B-51](../backlog/B-51-undesigned-behaviour.md)): hover and its
motion, pointer density on desktop, the motion of components no prototype animates, overlays' entry
and exit, the carousel's widths and the pull threshold are designed in this repository. The item that
builds such a part lists every number it chose and where it came from; the owner's review round on the
running kit revises them. Nothing is taken back to the designer: the vendored design is not re-exported
for it. Whether the kit draws the static sheets' glow (§1.4 X2) is part of this, decided by the owner
beside the running kit in [B-11](../backlog/B-11-light.md); the engine's look is the default.

### D15. The date picker's day cell is an exception to the touch target

The owner's choice, 2026-11-19 ([B-52](../backlog/B-52-design-gaps-to-the-owner.md)): the day cell
keeps the design's 42 × 38, under `touch.min` 48, as mutant-ui's D19 accepts its calendar days. It is
the only exception; the accessibility pass ([B-48](../backlog/B-48-accessibility.md)) names it rather
than flags it.

### D16. The owner takes part only at the end; devices are tested after the implementation

The owner's choice, 2026-11-19. The loop runs stages 0–4 without asking: where the design is silent it
decides by D14, records the numbers in the item, and queues what changes the kit's look or behaviour
in the review round ([B-58](../backlog/B-58-owner-review-round.md)); an item is never left at
`question`. Everything is verified on the desktop JVM on the Mac until then. Stage 5 is the owner's:
the device pass on Android, iOS and a phone's browser ([B-57](../backlog/B-57-device-pass.md)), the
review round, and going public with publishing ([B-54](../backlog/B-54-public-repository-and-publishing.md)).
Rejected: `cmp-ui-library`'s advice to put one screen on a phone early. The cost of that choice is
known from plakat-ui — device findings arrive as sweeps over finished components — and is accepted;
the frame's cost, which decides the architecture, is still measured first, on the JVM (D10).

---

## 3. Risks and open questions

| # | Risk or hypothesis | Mitigation, and the item that settles it |
|---|---|---|
| H1 | **The breathing light costs too much on a phone** (D10). On the JVM green with the light in its own layer, thin margins (§1.12). | Measured on a Pixel 6a at the end (D16, [B-57](../backlog/B-57-device-pass.md)); outs: a coarser grid, the mask baked as a tile and only translated, a shader where the platform has one ([B-05](../backlog/B-05-frame-cost.md)). |
| H2 | ~~**The port drifts between targets.**~~ Refuted by [B-03](../backlog/B-03-engine-port.md): exact on three targets but for 1e-11 in vertices and noise (§1.10). | — |
| H3 | **The static references differ from the kit in lit regions** by X1–X3: up to 11 % of a phone screen (§1.11). | Parity read unlit; the glow queued for the owner ([B-11](../backlog/B-11-light.md), [B-58](../backlog/B-58-owner-review-round.md)). |
| H4 | **Provisional tokens change** (§1.1). | Each re-export is an item of its own with a token diff ([B-55](../backlog/B-55-re-vendor-the-design.md)). |
| H5 | ~~**Containers' neck** is a provisional formula of one prototype.~~ Ported and held by [B-12](../backlog/B-12-morph-split-merge.md): the swipe prototype's own `scene` emits the goldens (24 states, six with necks); the tokens' rule `width = PW · (1 − gap / card.gap / breakAt)^power` is the code. | — |
| R2 | **Device-only defects found late** (D16): insets, real widths, the hardware canvas. | One pass over the finished kit on each device, findings fixed before the review round ([B-57](../backlog/B-57-device-pass.md)). |
| R1 | **What the design does not draw**: hover on most components, pointer density on desktop, motion of the components no prototype animates. | Designed here, each number recorded in its item, revised in the owner's review round (D14). |

---

## 4. What happens next

The backlog ([backlog.md](../../backlog.md)) starts with what can invalidate the architecture: the
skeleton, the fonts, the engine port and its oracle, the references with their floor, and the frame's
cost. The materials follow (tokens, theme, the field host and the medium, the contour, the light,
morph and the neck, icons, focus and disabled), then the components in the design's six roles, the
demo screens, a hardening stage (accessibility, the QA pass, a real window), and last the owner's
stage: devices, the review round, publishing (D16).

## Anchors

| What | Where |
|---|---|
| The frozen design and what each file is for | `reference/README.md` |
| The event engine, the oracle of the port | `reference/design-system/canvas/R5-Medium.dc.html` |
| The swipe and the neck | `reference/design-system/canvas/R5-Swipe.dc.html` |
| The FAB growing into a sheet | `reference/design-system/canvas/R5-Fab.dc.html` |
| Tokens of both themes and three accents, shape, light, field, medium, type | `reference/design-system/tokens.json` |
| The component table | `reference/design-system/components.json` |
| The component pages | `reference/design-system/canvas/R4-Actions.dc.html` |
| The icons | `reference/design-system/icons/` |
| The pages' runtime | `reference/design-system/canvas/support.js` |
