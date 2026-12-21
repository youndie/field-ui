---
id: B-120
title: "What the tests miss: survivors of the first kaputt run"
status: open
priority: P2
size: M
stage: stage-4-hardening
---

# B-120 — What the tests miss: survivors of the first kaputt run

Mutation testing is wired to `field-core` through sborka's convention (youndie/kaputt#5, the pilot for
the Compose kits). The Compose compiler and kaputt's plugin build together; the run below is the first.

## The run

`./gradlew :field-core:mutationTest -Pmutation.since=aeb115b~1` on the desktop target, M1, macOS 27.0.1:
the lines changed since the fixes of 23–24 November (`aeb115b`, `15f2d5d`, `a21e9f5`, `75d93f8`,
`e11a331`). 510 mutants: 315 killed, 89 timed out, 106 survived, 14 of them never executed. 2 h 3 min.

- **The baseline takes 20 min against 3.5 min for `desktopTest`**: kaputt records per-test coverage
  (youndie/kaputt#17). Every mutant then runs only the test classes that cover it, 65 on average.
- **The size guard skipped 312 mutations** in five functions, to keep their compiled methods under the
  JVM's limit: `FieldPainter.layer` 131, `FieldLight.mask` 108, `FieldLight.levels` 38,
  `FieldContainers.swipeList` 20, `fabMorph` 15. Those functions are not covered by this run.
- **Four golden tests were excluded** (`-Pmutation.excludeTests`): on this host they fail without any
  mutant, the measured counts being off by more than their 3 px — `FieldNavigation_BarRest_Dark` 25 px
  against 29, `FieldDrawer_Rest_Dark` 21 against 27, `FieldFabMenu_Open_Dark` 175 against 189,
  `FieldList_Open_Dark` 6 px off its golden. The same four fail in a plain `desktopTest`.
- **Most timeouts are the frame loop**: a mutant in `FieldHostState` that keeps the host from settling
  makes a test wait for its stall limit. They count as detected.

On the five fixes' own lines (`git blame`): `a21e9f5` 36 mutants, 18 killed, 14 timed out, 4 survived;
`aeb115b` 79, 21 killed, 51 timed out, 7 survived; `e11a331` 2, both survived. `15f2d5d` and `75d93f8`
have no lines left that later commits did not rewrite.

## Holes

1. **A source entirely off screen.** `FieldHostState.kt:625`, from `aeb115b`: a source with no part on
   screen is copied with `e = 0.0`; `1.0` and `-1.0` both survive. The fix's tests cover a source
   partly on screen, not one wholly outside it.
2. **The breath's flags.** `FieldHostState.kt:691,702` (`breathOff`, from `a21e9f5`): `filling = true`
   can be dropped or set to `false`, and `shown = false` can be dropped. Nothing observes either flag
   while a refill runs.
3. **The layers' double buffer.** `FieldHostState.kt:165–180`: removing `fillBack`, `swap` or `dropBack`
   survives where it was reached.
4. **The list row's reveal.** `FieldPanel.kt:164–178` (`towardsStart`, `revealWidth`, `actionShown`)
   and `:1082–1137` (`follow`): 42 survivors, mostly constants of the drag's geometry.
5. **When the accent counts as changed.** `FieldAccent.kt:22`: any `&&` of `equals` can become `||`,
   and `FieldTheme` keys `remember(mode, accent)` on it — two accents sharing one colour would then be
   one, and the theme would keep the first's colours. No test switches between such accents.
6. **Colour maths.** `Oklch.kt:39–69` (`gamma`, `mix`, `lin`, `luminance`) and `FieldAccent.kt:56–72`
   (`of`, `fitted`): 29 survivors; no test pins a computed colour to a value.

## Equivalent

- `FieldPainter.kt:42`: the default of `groundLight`; `FieldPaints`' only construction passes it for both themes.
- `FieldAccent.kt:28`: the constants of `hashCode`, and `0`; it stays consistent with `equals`.
- The 5 string literals: messages.

## Acceptance

- Items 1–3 and 5 each have a test that kills the named mutants;
- items 4 and 6: decided which constants a test should pin, and those tests exist;
- the five size-guarded functions: decided whether to split them or raise `mutation.maxMutationsPerFunction`.
