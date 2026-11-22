---
id: B-89
title: "A look-and-motion pass, one agent per component, on the desktop JVM"
status: done
priority: P1
size: L
stage: stage-5-owner
---

# B-89 — A look-and-motion pass, one agent per component, on the desktop JVM

[B-53](B-53-qa-pass-and-real-window.md)'s pass broke what a consumer does to the kit (widths, NaN, focus, the mouse) and found nine throws. The owner's three rounds after it ([B-58](B-58-owner-review-round.md), B-64…B-85) found what it did not look at: how each component looks and moves as the sample composes it. Every one of those was visible in a frame strip.

- **The decision and its reason.** The owner's (2026-11-22): every component to its own agent, which runs it on the desktop JVM, photographs it frame by frame, checks it, and fixes it until it works. Each agent works in its own worktree, two at a time on this 16 GB Mac, in the test runtime (`runComposeUiTest`, `captureToImage`), not a window on the owner's screen. It first lists its findings with frames, then fixes only what is local to its component; a cause in shared code or a look the design does not draw is reported, and triaged here.
- Rejected: one agent over the whole kit (B-53's shape) — it reads the axes, not the frames, of 37 components. Rejected: an agent that fixes as it finds — it confirms its own fix, and two agents fixing the shape or the host collide.
- `cmp-ui-library` §13 step 4 records the method.

- AC: every row of the inventory below checked, its report in `logs/b-89/<slug>.md`; every local finding fixed with a test, a killed mutant and before/after frames, merged on green; every reported finding an item or a line here.

## The brief every agent gets

You are one of the agents of B-89, on one component group of field-ui, a Compose Multiplatform UI kit. Your group, its worktree and its branch are in your prompt. Work only in that worktree. Never push. Never touch the owner's screen: no `:sample:run`, no real `Window`; everything in the test runtime.

1. **Read first**: the worktree's `CLAUDE.md`, `docs/research/research-architecture.md` (skim §1 and the decisions), this item, `~/.claude/skills/cmp-ui-component/SKILL.md` (§4 interaction, §5 reduced motion, §8 prove it frame by frame, §9 what a consumer does) — and for your components: the source in `field-core/src/commonMain/kotlin/io/github/youndie/field/components/`, their row in `reference/design-system/components.json` by `id`, their section on the `reference/design-system/canvas/R4-*.dc.html` page, and where they move, `canvas/R5-Medium.dc.html`'s engine. The design is the oracle; where it is silent, D14 says the kit decides, and the item records the number.
2. **Look**, before changing anything. Write a throwaway test (deleted before committing) that composes your components **as the sample composes them** — inside `FieldUiSample(SampleSection.X)` or a `FieldHost` in a `FieldTheme` as the sample does — with `mainClock.autoAdvance = false`, and for every state and every transition (appear, press, release, select, open, close, drag, scroll, disable, theme dark/light, reduced motion on/off) writes **contact sheets** of frames 16–48 ms apart and a **per-frame pixel diff** over a second or two, to `/private/tmp/b89-<slug>/`. Look at every sheet (the Read tool shows PNGs). Also at density 2 (`LocalDensity provides Density(2f)`), since tests at 1 hide unit errors (B-84).
3. **The failure classes** the owner has found in this kit, to look for in each component: an animation missing on enter or exit (the menu closed at once, B-82; the chip's icon popped in, B-80); geometry growing from the wrong side or jumping (the slider's line, B-81; the menu grew over its source, B-77); a frame of the wrong state or a flash (the dropdown, B-71/B-77); light not reaching a surface or lighting only the ground (B-79, B-83), lagging its source (B-85); text in the wrong colour on an accent fill (B-64); a crash in an ordinary gesture (swipe-to-delete, B-76); a demo that cannot be stopped (B-78); a value changing on press instead of release (B-66); wrong size on a dense screen (B-84); an overlay not closing as it should (B-70). And anything else that a user would call broken.
4. **Write the report** `logs/b-89/<slug>.md` before fixing: per finding `F-<slug>-NN`, what is wrong, the frames that show it (paths), the design's word or D14, and **local** (in your components' own files) or **reported** (in `host/`, `shape/`, `engine/`, `theme/`, `draw/`, `type/`, another group's component, or a look the design does not draw and that changes the kit). Commit the report.
5. **Fix the local ones**, one commit each where they are independent: the cause, a kept test that reads what is drawn or the real path (`performTouchInput` / `performMouseInput`, semantics, bounds, pixels), a mutant killed after committing (change the line, run the aimed test, read the `<failure>` in the JUnit XML, `git checkout -- <file>`), after-frames looked at. Never edit a golden, a reference or the vendored design to pass; a golden that moves because the look was wrong is re-recorded only with the before/after frames in the report and the reason. Commit messages: English Conventional Commits, subject ≤ 72 characters, footer `Refs: B-89`, no tool signature.
6. **Gate your worktree** before reporting back: `LOCAL=1 ./gradlew :field-core:desktopTest :sample:desktopTest :field-core:ktlintCheck :sample:ktlintCheck --continue`, and `:field-core:updateKotlinAbi` only if your fix changes the public API (then say so). Read failures from the JUnit XML, not the exit code. A wasm or iOS change you could not run, say so.
7. **Run Gradle in the foreground** (a long `timeout`), never in the background: a background job dies at the end of your turn and leaves you waiting on nothing.
8. **Answer** with: the report's path, the findings by number with local/reported, what you fixed (commit ids), the mutants and whether killed, and what you could not verify. Delete scratch tests; `git status` clean.

## Inventory

| # | Group (slug) | components.json ids | Status |
|---|---|---|---|
| 1 | buttons | button, button-group, toggle-button | done |
| 2 | menus | menu, split-button (and the combo field) | done |
| 3 | fab | fab, extended-fab, fab-menu | done |
| 4 | badge | badge | done |
| 5 | progress | progress, loading-indicator | done |
| 6 | pull-to-refresh | pull-to-refresh | done |
| 7 | snackbar | snackbar | done |
| 8 | card | card | done |
| 9 | list | list-item (the list, swipe-to-delete) | done |
| 10 | carousel | carousel | done |
| 11 | bottom-sheet | bottom-sheet | done |
| 12 | side-sheet | side-sheet | done |
| 13 | dialog | dialog | done |
| 14 | tooltip | tooltip | done |
| 15 | divider-scrollbar | divider, scrollbar | done |
| 16 | app-bars | top-app-bar, bottom-app-bar, toolbar | done |
| 17 | nav-bar-rail | navigation-bar, navigation-rail | done |
| 18 | nav-drawer | navigation-drawer | done |
| 19 | tabs | tabs (segmented) | done |
| 20 | checks-switch | checkbox-radio, switch | done |
| 21 | chip | chip | done |
| 22 | slider | slider (and the range slider) | done |
| 23 | date-picker | date-picker | done |
| 24 | time-picker | time-picker | done |
| 25 | text-field | text-field, search | done |
| 26 | screens | the sample's six screens, as composed | done |

## Result (2026-11-22)

All 26 groups looked at frame by frame and merged on green, one integration gate per branch (`./gradlew check` and `make check` on the merged tree; one wasm browser test rerun after a Karma timeout under load). Reports in `logs/b-89/<slug>.md`, each with its findings, commits, mutants and after-frames.

- About 120 local findings fixed in the components' own files, each with a kept test and a killed mutant (four mutants survived and are explained in their reports: equivalent, or a finding withdrawn).
- Public API: `returnFocus` on the bottom sheet and the modal drawer, a `FieldDialog(open = …)` overload; ABI dumps updated with them.
- What the agents reported out of their files became items: [B-90](B-90-light-redraw-on-switch.md), [B-91](B-91-overlay-surfaces-take-no-light-from-beneath.md), [B-92](B-92-invisible-shapes-draw-nothing.md), [B-93](B-93-scroll-does-not-press.md), [B-94](B-94-label-ellipsis-inside-its-box.md), [B-95](B-95-fab-sheet-handle-centred.md), [B-96](B-96-sample-after-b89.md); the looks and decisions the design does not settle went to [B-58](B-58-owner-review-round.md) 29–52.
- Not verified: Android, iOS and the browser (common code only, compiled), real touch and trackpads, screen readers, right to left.
