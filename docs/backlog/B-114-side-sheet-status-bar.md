---
id: B-114
title: "The modal side sheet keeps its header out of the status bar on Android"
status: done
priority: P1
size: S
stage: stage-5-owner
---

# B-114 — The modal side sheet keeps its header out of the status bar on Android

The owner, on the Pixel 6a (2026-11-23): «Side sheet не учитывает statusbar на андроид». The sample runs edge to edge, and `FieldModalSideSheet` fills the screen: its header, title and close button stand under the status bar.

- **The decision.** The sheet's surface still runs under the system bars, as the ground does, and what it holds (header, rule, rows) keeps out of them: the top by the status bar, the bottom by the navigation bar, the end by a side cut-out or bar in landscape. The kit reads the platform's insets itself (`WindowInsets.safeDrawing` from foundation-layout, zero on the desktop JVM), so an app that fills the screen with the sheet, as its documentation tells it to, needs to do nothing. The other overlays that fill the screen (the modal navigation drawer, the full bottom sheet, the dialog's scrim) are checked the same way, and fixed in this item when they have the same fault.
- Rejected: leaving the insets to the app's `modifier` — the sheet's surface would then stop short of the bar and the scrim show through.

- AC: on Android edge to edge the sheet's title and close button stand below the status bar and its last row above the navigation bar, the surface reaching both screen edges; a test with an inset set through `WindowInsets` holds it on the desktop; the desktop goldens unchanged.
- Anchors: `field-core/src/commonMain/kotlin/io/github/youndie/field/components/FieldSideSheet.kt`, `field-core/src/commonMain/kotlin/io/github/youndie/field/components/FieldNavigationDrawer.kt`, `field-core/src/commonMain/kotlin/io/github/youndie/field/components/FieldBottomSheet.kt`, `field-core/src/commonMain/kotlin/io/github/youndie/field/components/FieldDialog.kt`

## Result (2026-11-23)

The cause: no component of the kit read an inset (B-87 left them to the app), and the sample hands its overlays to the window's root, outside its own `safeDrawingPadding`, so they fill the whole screen, the bars included. Every overlay that fills the screen now reads `WindowInsets.safeDrawing` itself through `windowInsetsPadding` / `windowInsetsTopHeight`, which honour what an app consumed around them, so nothing is taken twice; on the desktop JVM and in the browser the insets are zero and no golden moved. This reverses B-87's «the kit lays nothing out against the window» for the overlays only: the bars, the standing side sheet and the drawer beside the content stay the app's to place, as they stand in its layout.

The four overlays, each checked against a phone's status bar, navigation bar and cut-outs at the sides:

- **The modal side sheet — the fault reported.** Its header, rule and rows are padded by the top, the bottom and the end; the surface is as much wider and runs under all three to the screen's edges (its 4 dp overhang still past the end), and it slides by its whole width. The consumer's `modifier` now sets the width of what it holds (256 by default), not of the surface.
- **The modal navigation drawer — same fault.** Its block stood at the screen's top, its title under the status bar, and in landscape its items under a start cut-out. Its items are padded by the top and the start, the block that much taller and wider, sliding by its whole width; the navigation bar bounds how far down it reaches, so items that do not fit scroll above it while a drawer that fits ends where it did (its block does not run on under the bar: it is a short block with its own bottom corners).
- **The bottom sheet — same fault at the bottom.** Its last row stood behind the navigation bar, its rows under a side bar or cut-out in landscape. The rows are padded by the bottom and the sides, the block as much taller (its overhang still past the screen's bottom). Its top had no fault — `sheet.scrimStrip` (56) keeps a sheet as tall as the screen lower than a phone's status bar — but the strip of scrim the user sees and taps is now counted below the status bar, so it stays 56 under a tall one (an iPhone's top inset is 59). D14, the kit's choice.
- **The dialog — the fault in landscape.** A dialog with a long body stood 16 dp from the screen's top, under the status bar of a phone on its side. The block is now centred in what the bars and cut-outs leave, its 16 dp margins counted from them; the scrim still covers the whole screen.

The snackbar host and the menus are not overlays that fill the screen: the host stands where the app lays it, a menu by its anchor.

`FieldOverlayInsetsTest` sets a phone's insets on the desktop through the composition local that `WindowInsets.safeDrawing` reads on skiko (`LocalPlatformWindowInsets`, internal API opted into in the test only): a status bar of 24, a navigation bar of 48, cut-outs of 20 at the start and 32 at the end, density 1. It holds, for each overlay, where its content stands and that its surface (the scrim, for the dialog) reaches the screen's edges, by the host's registered block and by bounds:

| Kept test | Holds |
|---|---|
| «the modal side sheet's header and last row keep out of the bars, its surface reaching the edges» | the block from 512 to 804 and 0 to 400; the close button's top at 28 and its end at 766; the first row at 84; scrolled to the end, the last row's bottom at 352 |
| «the modal side sheet takes no inset the app consumed around it» | inside the app's `safeDrawingPadding`, the close button at 28 and 766, not 52 and 734 |
| «the modal drawer's title and items keep out of the bars, its block reaching the top and the start» | the block from −4 to 320 and 0 to 552; the title below 36; the first label after 76; scrolled to the end, the last item's bottom at 536 |
| «the bottom sheet's rows keep out of the navigation bar and the cut-outs, its block reaching the edges» | the block 390 wide from 0, its bottom at 604; the last row's bottom at 530, from 24 to 354 |
| «a bottom sheet as tall as the screen leaves its strip of scrim below the status bar» | the block's top at 80 |
| «the dialog stands in what the bars leave, its scrim running under them» | a long dialog from 40 to 536, centred at 189, 306 wide; the scrim's pixel under the status bar as beside the dialog |

Each mutant was run after the commits (`75d93f8`, `8397cd9`) against `FieldOverlayInsetsTest`, its failure read from the JUnit XML, and reverted with `git checkout -- <file>`; `git status` clean after each:

| Mutant | Killed by | Failure |
|---|---|---|
| M1 the side sheet's `windowInsetsPadding` removed | «the modal side sheet's header and last row…» | «its 256 before the end's cut-out: expected 512.0, actual 544.0» |
| M2 the side sheet without the end (`Vertical` only) | (same), and «…takes no inset the app consumed…» | «expected 512.0, actual 544.0»; «the cut-out taken once: expected 766.0, actual 798.0» |
| M3 the side sheet's insets as plain `padding(….asPaddingValues())`, blind to what the app consumed | «the modal side sheet takes no inset the app consumed around it» | «the status bar taken once: expected 28.0, actual 52.0» |
| M4 the drawer without the top (`Start` only) | «the modal drawer's title and items…» | «the title 12 below the status bar: Rect.fromLTRB(36.0, 12.0, 101.0, 28.0)» |
| M5 the drawer without the start (`Top` only) | (same) | «its 300 after the cut-out: expected 320.0, actual 300.0» |
| M6 the drawer's bottom bound removed | (same) | «it reaches down to the navigation bar: expected 552.0, actual 600.0» |
| M7 the bottom sheet without the bottom (`Horizontal` only) | «the bottom sheet's rows keep out of…» | «the last row 22 above the navigation bar: expected 530.0, actual 578.0» |
| M8 the bottom sheet without the sides (`Bottom` only) | (same) | «the row 4 after the start's cut-out: expected 24.0, actual 4.0» |
| M9 the strip counted from the screen's top (`h - strip`) | «a bottom sheet as tall as the screen…» | «`sheet.scrimStrip` counted from the status bar: expected 80.0, actual 56.0» |
| M10 the dialog's `windowInsetsPadding` removed | «the dialog stands in what the bars leave…» | «16 below the status bar: expected 40.0, actual 16.0» |

M3 survived the first version of the consumed-inset test, which wrapped the sheet in `safeDrawingPadding()`: on skiko that modifier reads the insets through a node of its own from the scene's root, not from the composition local the test sets, so it padded by nothing. The test now pads by `windowInsetsPadding(WindowInsets.safeDrawing)` (`8397cd9`) and kills it. Not verified here, for that reason: whether on iOS an app's `safeDrawingPadding()` around one of these overlays and the kit's own padding share what is consumed. The sample does not nest them (its overlays stand beside its padded column).

The gates at `8397cd9`, read from the JUnit XML: `field-core` desktop 511 cases (the six new ones included), `sample` desktop 40, iOS simulator 14, none failed or skipped, so no golden moved and none was re-recorded; `:field-core:compileAndroidMain` and `:sample:compileAndroidMain` compile; ktlint clean; `checkKotlinAbi` matches with no change to the dump (the public signatures are unchanged; `layoutWidth` went from private to internal). `make check` green. One case is red in `./gradlew check` and is not this item's: the wasm browser test `MediumQuietTest` «a quiet box reads exactly zero everywhere» exceeds mocha's 30 s in ChromeHeadless 158 (it passed in 157 on `main` on 2026-11-23). It fails the same with `main`'s sources (`git checkout d7bac73 -- field-core/src`, run at a load average of 31), and on the B-115 and B-117 branches; it reads only the engine, which this item does not touch.

What the phone should show (not checked here; the attached phone was not this item's): in the sample on the Pixel 6a, Containment › «Side sheet», the title «Filters» and the close button below the status bar's clock and the sheet's surface still dark under it; Navigation › «Modal drawer», the title below the status bar; Containment › «Bottom sheet», «Forget» above the gesture bar with the sheet's surface under the bar; turned to landscape, the side sheet's rows clear of the cut-out or the three-button bar at its end, the drawer's clear of the one at its start.
