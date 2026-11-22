---
id: B-96
title: "The sample after B-89: stoppable demos, focus returned, the new overloads"
status: done
priority: P2
size: S
stage: stage-5-owner
---

# B-96 — The sample after B-89: stoppable demos, focus returned, the new overloads

What [B-89](B-89-look-and-motion-pass.md)'s agents reported in the sample's own code (`Sections.kt`, `FieldUiSample.kt`):

| Finding | What |
|---|---|
| F-buttons-08, F-progress | the «Loading» button and the `looping()` progress loop for good, and move under reduced motion: each ends itself or stops on a click, as the refresh demo does (B-78) |
| F-snackbar-05 | the snackbar host stands in a 64 dp box mid-page and rises over the «Tooltips» header: give it the room it rises into |
| F-snackbar-08 | the snackbar demo never times out |
| F-bottom-sheet-11 | the bottom sheet, the dialog, the side sheet and the drawer are given no `returnFocus` |
| F-dialog-07 | the dialog is composed with `if (dialog)`, so it never fades out: the `open` overload |
| F-checks-switch-05 | `SwitchRow` and the header's toggles give the label no weight |
| F-badge-03 | the bell's badge floats 12 dp off the bell: the compact badge on the icon, as the design draws it |
| F-text-field-15 | the «Password» field shows its text in clear |
| F-list-07 | «Restore» pressed while a row is leaving is undone by the late `onDelete` |
| suspected | a first tap on «Bottom sheet» after a scroll by semantics action did not open it in one agent's harness: check by a real path |

- AC: each row fixed or answered here, `SampleAppTest` holding the demos that end themselves and the focus returned.

## Result

Every row fixed, the suspected one answered by a real path; all in `sample/` (`Sections.kt`, `FieldUiSample.kt`), each
held by a test in `SampleAppTest`. Frames before and after, looked at: `/private/tmp/b89-sample/before/`,
`/private/tmp/b89-sample/after/` (contact sheets and per-frame diffs, density 1).

| Finding | Commit | What now | Kept test (`SampleAppTest`) |
|---|---|---|---|
| F-buttons-08, F-progress | `271b987` | The «Loading» button is «Load»: it loads for 3 s as the page opens, its bar filling, and ends with the swell; a click loads it again. The determinate bar and ring fill to the page's 60 % over 3 s and stop; «Replay» runs them again. Under reduced motion they stand at their end at once, and turning it on mid-run puts them there (after-frames under reduced motion: 0 px changed a frame but the click and the load's end) | `the loading button ends its load by itself and loads again on a click`; `the progress demo fills to 60 percent and stops, at once under reduced motion` |
| F-snackbar-05 | `05b85f3` | The host is in the page's overlays, which fill the window: the snackbar rises at the window's bottom edge, 16 dp up, centred | `the snackbar rises at the window's bottom edge and goes by itself` |
| F-snackbar-08 | `05b85f3` | The demo's message goes after 4 s (designed here, D14: a short message's time; the kit leaves it to the app, B-23) | the same |
| F-bottom-sheet-11 | `325a3b8` | The dialog, the bottom sheet, the modal side sheet and the modal drawer get their opener's `FocusRequester`; the drawer the one of its two openers (the bar's menu, «Modal drawer») that opened it | `every overlay gives the focus back to its opener` (mouse open, Escape, the opener focused) |
| F-dialog-07 | `325a3b8` | `FieldDialog(open = dialog, …)`, composed always: it fades out over `overlay.fade` | `the dialog fades out as it fades in` (the scrim's pixel in steps under a third of the way, the ground at the end) |
| F-checks-switch-05 | `93d9d95` | The header's `Toggle` gives its label `weight(1f, fill = false)`, one line, an ellipsis; on a phone each toggle takes half the line at most. `SwitchRow` was fixed by the screens' pass | `a long label leaves the header's switch its width` |
| F-checks-switch-04 (class) | `93d9d95` | The header's labels and the modal side sheet's «Only nearby» use their control through the screens' `Modifier.usesControl` (internal to the sample, imported, not moved) | `a tap on a label turns its control` (mouse and touch) |
| F-badge-03 | `f4c46bd` | `FieldBadgedBox({ FieldBadge("3", compact = true) }) { FieldIcon(Notifications) }`: the compact badge on the 24 dp bell, its end 10 past the bell's and its top 6 above, as the page draws it on an icon and the kit's parity fixture composes it. The bell is an icon, as on the page, no longer a button | `the bell carries the compact badge on its corner` |
| F-text-field-15 | `b3e6018` | `FieldTextField` takes a `VisualTransformation`: «Password» passes `PasswordVisualTransformation()` and the password keyboard | `the password field shows no typed letter` (the laid-out text is 8 bullets) |
| F-list-07 | `8fcee8b`, `7ef858a` | «Restore» re-adds only the missing devices under their own keys and, for 600 ms (the kit's exit, `field.split` + `field.merge` = 440 ms, with a margin), does not obey a late `onDelete`: the leaving row is still listed, so the kit grows it back in its place. The first attempt (`8fcee8b`, new keys on every restore) was replaced: its after-frames showed the whole list leaving and growing back, the page under it jumping up by its height for a frame | `restore during a row's exit keeps that row` (a swipe deletes; Restore 160 ms into an exit keeps all four with nothing under the list pulled up more than one row; a swipe after the window deletes again) |
| suspected | `0d69a83` | **A harness artefact.** Probed with the clock held: the `ScrollBy` semantics action animates the scroll, so a tap sent at once or 16–100 ms later landed where «Bottom sheet» was not yet (y 1521, 1521, 901 in a 900 window); 1 s later the first tap opened it, as it does at once after a finger's drag and 100 ms after the mouse wheel's last tick | `after a real scroll the first tap on «Bottom sheet» opens it` (the wheel and a finger, touch tap) |

`b29b6ed` puts the two design quotes of the new comments in English (D11).

**Mutants** (each after its commit: the aimed test run, the `<failure>` read in the JUnit XML, the file checked out
again). All killed:

| Mutant | Killed by |
|---|---|
| the loading button's `loading = false` after the run dropped | «the load ended by itself» |
| `LaunchedEffect(reduced) { snapTo(to) }` dropped | «reduced, at its end: [0.1312, 0.1312]» |
| the snackbar's timeout `message = null` dropped | «gone by itself after 4 s» |
| the host back in a 480 × 64 box mid-page | «its bottom at 640.0» |
| the bottom sheet without `returnFocus` | «Bottom sheet: back» |
| «Modal drawer» not naming itself the drawer's opener | «Modal drawer: back» |
| `if (dialog) FieldDialog(true, …)` | «no cut: [0.090, 0.184, …]» |
| the header label without its weight | «the switch at Rect(0, 0, 0, 0) in Rect(0, 0, 300, 48)» |
| the header label without `usesControl` | «a click on «Breathing» expected Off but was On» |
| the full badge (`compact` dropped) | «the compact badge: … actual 20.0» |
| the badge on a `FieldIconButton` again | «the bell itself: … actual 48.0» |
| `PasswordVisualTransformation` dropped | «drawn in clear: hunter22» |
| (`8fcee8b`) `generation++` dropped | «Keyboard restored expected 1 but was 0» |
| `if (!restoring)` dropped | «Keyboard restored expected 1 but was 0» |
| the window's `restoring = false` dropped | «a row swiped after the restore is deleted expected 0 but was 1» |
| keys changed on every restore (`"$it$restored"`) | «the page jumped from 712.0: [623.0, 767.0, …]» |
| «Bottom sheet» opening nothing (a control of the probe test) | `Failed to perform isDisplayed check` |

**Gate**, on `7ef858a` with the scratch tests deleted: `LOCAL=1 ./gradlew :field-core:desktopTest :sample:desktopTest
:field-core:ktlintCheck :sample:ktlintCheck :sample:compileKotlinWasmJs --continue` — 396 tests in 106 classes in
`field-core` and 32 in 7 in `sample`, none failed (read from the JUnit XML); both ktlint checks clean; the wasm sample
compiles. The screens' parity counts and every golden unchanged (no screen file touched, their tests green).

**Not verified**: the browser, Android and iOS (the sample compiles for wasm; common code only); a screen reader on
the label rows (`usesControl` adds no semantics, by design); right to left; real touch and trackpads. The 600 ms window
copies the kit's internal exit length: a slower exit in the kit would need it raised (it is named in the constant's
KDoc).
