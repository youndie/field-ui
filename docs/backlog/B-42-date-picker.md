---
id: B-42
title: "Date picker"
status: done
priority: P3
size: M
stage: stage-2-components
blocked_by: [B-15, B-52]
---

# B-42 — Date picker

The design draws it on `R4-Selection` in the section «Выбор даты», with the states: month view, a day selected, today. Its sizes, radius, inner spacing, type role and touch target are the `components.json` row `"date-picker"`; they are cited from there, not copied.

- **The decision and its reason.** Built on the field primitives ([B-10](B-10-contour.md)) with its geometry, colours and type from the generated tokens, every number either from the row or named in this item with where it was read. Motion: the day cell keeps 42 × 38, the owner's one exception to `touch.min` (research D15).
- Rejected: Material's composable restyled; the design keeps Material's inventory, not its rendering (D1).
- Built and proved as `cmp-ui-component` says: every drawn state against its crop of the page in both themes within the floor, motion against the engine's numbers where a prototype animates it, constraints and long content, keyboard and mouse.

- AC: each state above matches its reference in both themes; the touch target is at least `touch.min` unless research names the exception; every interaction works with touch, mouse and keyboard.
- Anchors: `reference/design-system/canvas/R4-Selection.dc.html`, `reference/design-system/components.json`

## Result (2026-11-20)

- Public `FieldDatePicker(selected, onSelect, today, onConfirm, onDismiss, modifier, enabled, initialMonth)`, `FieldDateRangePicker(start, end, onRangeChange, today, onConfirm, onDismiss, modifier, enabled, initialMonth)` in `field-core/src/commonMain/kotlin/io/github/youndie/field/components/FieldDatePicker.kt`; the kit's own `FieldDate` (`theme/FieldDate.kt`, Hinnant's civil-day algorithms), and `FieldStrings.selectDate`, `cancel`, `ok`, `previousMonth`, `nextMonth` and `dates: FieldDateNames` (months, weekdays, the headline formats). `DialogButton` is now internal, shared with the dialog.
- As the page draws it (components.json `date-picker`, R4-Selection «Выбор даты»): the block 328 × 436; the title 14 down and the headline in 28 / 36 · 300 36 down, 16 in; the accent line at 80; the month in 14 / 20 · 500 at 90, its arrows centred 252 and 296 dp in; the weekdays in 12 / 16 muted at 134; six weeks of cells 42 × 38 from 162, 17 dp in, each day a 32 dp block centred — the selected day the selected block at 500, today framed (the block on the surface), an unavailable day in `color.disabled`; a mouse tints a day with `--press` at 8 %, the keyboard's ring stands on its edge; a range's days on a band of the accent's fill, from its start's block to its end's; the bar of 44 at 392 with Cancel at 400 and OK at 500, split by the dialog's 1 dp dividers. The day cell is the one touch target under 48, research D15.
- Chosen here (research D14), queued for the owner in [B-58](B-58-owner-review-round.md): the kit's own date type; English names, Monday first, by default; always six weeks; the arrow keys move the focus by a day or a week, turning the month; a range by two clicks, the earlier its start, a third restarting it; today not framed inside a band; the month buttons' 48 dp targets overlap by 4 dp; the picker is the block, its dialog the app's.
- References: a day (selected 24, today 19, hover 26, focus 11, unavailable 5 and 6) and a range (17–24), in both themes (4), the hover by a real mouse. `FieldDatePickerTest`: a day 95–97 px, the page's cursor; a range 6 px. `FieldDatePickerBehaviourTest`: the calendar's weekdays, leap years and day arithmetic; 328 × 436, the 1st under its weekday, cells of 42 × 38 from 162, 17 in; a click picks, an unavailable day does not, the bar acts; the month buttons turn across the year; the arrows move the focus by a day and a week into the next month; a range starts, ends, orders and restarts.
- On the way: the bar first stood under the sixth week at 390; the page leaves 2 dp. Today drawn as the framed block inside a range hid the band; the page shows the band.
- Mutants: every geometric constant, the hover's 8 %, the dividers' inset, today framed in a band, the band's ends, no band through, a range never restarted or not ordered, a key moving the wrong way or by 6, the month off by one, today unframed, no hover, the selected day at 400, the weekday off by one, every fourth century a leap year — each fails.
- `./gradlew check` and `make check` green on the Mac.
