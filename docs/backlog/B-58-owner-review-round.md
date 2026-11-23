---
id: B-58
title: "The owner's review round over the running kit, with the decisions queued for it"
status: done
priority: P1
size: M
stage: stage-5-owner
blocked_by: [B-57]
---

# B-58 — The owner's review round over the running kit, with the decisions queued for it

The owner takes part only at the end (research D16). Every choice the loop made where the design is silent (D14) is recorded in its item; the ones that change how the kit looks or behaves are also queued here, so the owner reviews them in one sitting beside the running kit.

- **The decision and its reason.** The round of `cmp-ui-library` §14: the kit launched on the desktop, in the browser and on the devices of [B-57](B-57-device-pass.md); the owner lists what is wrong; one item per remark, each seen in frames before it is fixed and shown before it is claimed.
- Rejected: asking during the loop.

## Queued for the owner

1. The static sheets' glow (research §1.4 X2): the kit draws the engine's look; the sheets add a 5 dp drop-shadow around a source ([B-11](B-11-light.md)).
2. The card panel ([B-25](B-25-card-and-panel.md)): a row the app sets apart parts over `field.split` with its neck where the panel was last touched; a selected row lights with a resting reach, a dragged one with 1.4; a card on its own does not drag.
3. The list ([B-26](B-26-list-item-swipe.md)): `onDelete` is called once the row has flown off and its place closed, and a kept item grows back; Delete, Backspace and a screen reader's action delete a focused row; a selected or pressed row stands over its slot as a block of its own, in the card panel too.
4. A departure ([B-26](B-26-list-item-swipe.md)): on the desktop list the page fuses the selected row with the detail panel beside it; the kit draws them as two containers.
5. The top app bar ([B-33](B-33-top-app-bar.md)): the accent line fades in over `field.morph` when content scrolls under the bar; after a navigation button the title stands 64 dp in.
6. The bars' plate (research X7, [B-35](B-35-navigation-bar-and-rail.md)): the engine lays the top bar and the navigation bar on a plate of the surface that no sheet draws; the kit follows the engine, the rail included. The navigation bar's items are tinted under a mouse as the rail's are.
7. The slider ([B-40](B-40-slider.md)): the press moves the knob at once but the drag waits for the horizontal slop (a slider in a scrolling column keeps the scroll); keys move 1 % or a step, Page keys 10 %; the range's knobs stop at each other.
8. The text field ([B-44](B-44-text-field.md)): focus turns the line to the accent over 160 ms; the label keeps the page's tracking of 0.06 em rather than `type.section`'s 0.08; Compose's caret is the line's height at the glyph's end, not the page's 22 dp two past it.
9. The extended FAB and the FAB menu ([B-20](B-20-extended-fab-and-fab-menu.md)): the capsule as wide as its label (the page's 92 dp label box gives 156 for «Создать», the kit 118); collapsing over `field.morph` with the label fading over the first half; the actions fading in, as wide as the widest, closing on an action or Escape, with no scrim.
10. The badge ([B-21](B-21-badge.md)): as wide as its measured number («12» 26 here, 28 on the page, which gives about 8 dp a figure).
11. The snackbar ([B-23](B-23-snackbar.md)): it leaves the way it came; how long it stays is the app's; under reduced motion no swell.
12. Pull to refresh ([B-24](B-24-pull-to-refresh.md)): a threshold of 56 dp of pull at half the travel (to try on a phone in B-57); refreshing, the arc at 0.8 turning once a pulse period.
13. The carousel ([B-27](B-27-carousel.md)): items move through the keylines as the row scrolls, shrinking to 56 as they leave; the row settles on the nearest item; the label fades between 120 and 80 wide; keyboard focus brings an item to the start.
14. The bottom sheet ([B-28](B-28-bottom-sheet.md)): grown from a source rectangle with the FAB's morph or up from the edge; let go by the scrim, Escape or a drag past a third; rows shapeless at rest.
15. The dialog ([B-30](B-30-dialog.md)): the focus moves in with no ring until a key moves it, stays in, and returns to the opener; no entrance motion.
16. The navigation drawer ([B-36](B-36-navigation-drawer.md)): its bar travels over `field.morph`; the modal one slides in from the edge, the screen less 60 within 260–300, and stays open when an item is selected.
17. The chips ([B-38](B-38-chip.md)): as wide as their label (the page's 104 / 140 are fixed boxes); the input chip's remove with a 48 dp target past the chip's end.
18. The menu and the combo field ([B-41](B-41-menu-and-combo.md)): the menu at least 200 wide, as wide as its widest item, opening above its anchor where there is no room below; the keyboard's focus moves in with no ring until an arrow moves it, Escape and a press outside let it go; no entrance motion for either; the combo field's list as wide as the field, closing on a pick, and a field disabled while open lets its list go.
19. The split button ([B-18](B-18-split-button.md)): the action is the tonal button with its label at 400, at least 116 wide and as wide as its label; its menu a list panel of the options at the button's start, 6 dp under it, as wide as the button and at least 200; the arrow is the selected block while it is open; a pick closes it, and the focused block stands over its neighbour so its ring lies over the gap.
20. The search bar ([B-45](B-45-search.md)): the suggestions show while it is focused and has them, grow out of the line over `field.merge` 6 dp under it, as wide as the bar, with the first highlighted; the arrows move the highlight and wrap, Enter picks it (or searches with none), Escape and a pick put them away until the query changes; the clear button only with a query; the placeholder hides while focused, as the page's focused bar shows the caret alone.
21. The side sheet ([B-29](B-29-side-sheet.md)): 256 wide by default, the row's least (the page draws 248 in its 480 window, which the fixture passes); the modal one slides in from the end over `field.morph`, as the modal drawer does, keeps the focus inside and gives it back, and goes by the scrim, Escape or its close button; the standard one's close button only with `onClose`; the rows 4 dp apart, as the page's.
22. The tooltip ([B-31](B-31-tooltip.md)): it shows 500 ms after a mouse comes over its carrier, at once on the keyboard's focus or a held finger, never on a tap; it stands 4 dp above the carrier, centred, or below with no room above; it goes 150 ms after the mouse leaves the carrier and the tooltip, on Escape, when the focus leaves, or on a tap elsewhere; a plain one is as wide as its text, 12 dp either side, at most 256; the rich one's action has a 48 dp target over its line of 40.
23. The bottom app bar and the toolbar ([B-34](B-34-bottom-app-bar-and-toolbar.md)): the bar's FAB given as an icon, a description and a click, 48 across; the actions are the app's `FieldIconButton`s, which on a bar's surface take the page's 8 % tint under a mouse and their ring on the shape's edge; the toolbar's buttons the same.
24. The date picker ([B-42](B-42-date-picker.md)): the kit's own `FieldDate`, no date library; names and formats in `FieldStrings.dates`, English and Monday-first by default; always six weeks; a day under a mouse tinted 8 %, the ring on the day's edge; the arrow keys move by a day or a week across months; a range is two clicks, the earlier its start, and a third starts another; today is not framed inside a range's band; the month buttons' 48 dp targets overlap by 4 dp, the page standing them 44 apart; the picker is the block only — a dialog's scrim around it is the app's.
25. The time picker ([B-43](B-43-time-picker.md)): 24 hours only; a drum turns a value every 60 dp of drag and settles over `field.merge`, the wheel and the arrow keys turn it by one — Up to the value above, as the drum shows it, not up in number — and the values wrap; the keyboard's ring 6 dp round the drum, a drag not focusing it.
26. The scrollbar ([B-46](B-46-scrollbar.md)): vertical only, for a `ScrollState` or a `LazyListState` (its length estimated from the items that show); 8 dp wide, the thumb at its start growing towards its end under a mouse, as the page's; at least 24 dp long; a drag anywhere on it moves the thumb, a press beside the thumb pages; no width motion; hidden while the content fits.
27. The screens against the component pages (research X8, [B-47](B-47-demo-screens-and-sample.md)): the section label's tracking (0.08 on the screens and in `type.section`, 0.06 on the divider's page), a tonal button's label weight (400 on the screens, 500 on the Actions page), the navigation bar's label line (20 on the screens, 16 on the Navigation page); the kit keeps the component pages'.
28. Contrast ([B-48](B-48-accessibility.md)): `color.muted` on a selected card's `accentFill` in the light theme is 4.35:1, under 4.5, as the round-2 screens set the detail labels on the open device (S2, D2); an exemption, or a change to the design (a darker muted on the fill, or the text colour there). Every other text on the lit screens is 4.63:1 or more, the light lowering none.
29. The carousel by mouse ([B-61](B-61-carousel-by-mouse.md)): a drag with the primary button moves the row past the touch slop and settles it on the nearest item on release, as a finger does; the wheel still scrolls it, and a drag is not a click.
30. A chip narrower than its words ([B-62](B-62-mac-pass-jvm-and-wasm.md) F02): the label ends in an ellipsis before the remove, the chip keeps the width it is given.
31. The sample at a phone's width ([B-62](B-62-mac-pass-jvm-and-wasm.md) F03): below 840 wide the header takes three lines (name; theme and accent; the two switches) and the section tabs, 128 wide each, scroll sideways.
32. The sample's overlays ([B-62](B-62-mac-pass-jvm-and-wasm.md) F04, lifted in [B-63](B-63-wasm-frame-and-sample-overlays.md)): a section's dialog and sheets now open over the whole window, their scrim over the header too.

## Queued for the owner — the B-89 pass (2026-11-22)

Decided by B-89's agents where the design is silent (D14); each is in the component's report under `logs/b-89/`, to confirm or change:

29. A selection turns over 160 ms smoothstep, starting from where a press stands — the toggle button, the card, the list row, the chip, the checkbox and radio, a date picker's day and range band; at once under reduced motion. A shapeless control's press block eases over the press's 70 ms.
30. Words on an accent fill stay the text colour while any of the fill is drawn, a press that ends without a click and an unselection included (the navigation bar and rail, the tabs, the chip).
31. The loading button's contour eases back over `field.morph` when loading ends; a loading text button shows its surface.
32. The FAB menu: the button turns from the accent to `accent.fill` with its actions; the + turns into the × by 45° as they cross-fade.
33. Pull to refresh: the ring closes to 0.8 as the content comes down to 48; the arc stops where the spin left it when a refresh ends.
34. The bottom sheet: a flick down faster than 500 dp/s lets it go; rows scroll inside, and a finger's scroll left over at their top drags the sheet.
35. The carousel: one wheel notch steps one item; a let-go glides 1.5× the distance at the let-go speed, over one to three settles.
36. The dialog: an `open` overload that fades out the way it fades in (150 ms); at most the window's height less 16 above and below, its body scrolling between title and actions; a long title ends in an ellipsis.
37. Arrow keys move the focus along a navigation bar, rail, drawer and the tabs (wrapping, selecting nothing; Enter and Space select).
38. A navigation mark is drawn only for a selection that is one of the items; a rail is at least as tall as its items.
39. The tabs: a label that does not fit gets 8 dp of room each side; with no width the control is as wide as its widest label plus 16, at least 48 a cell.
40. The chip: as wide as its word at the selected weight; the input chip's remove ring inside the chip.
41. The date picker: the arrows skip unavailable days; the headline and title end in an ellipsis.
42. The time picker: value size and colour blend between 15 and 45 dp from the centre; a wheel notch or a key rolls one step over `field.merge`; a press on a moving drum catches it.
43. The search's suggestions grow and close as the combo field's list (280 ms, `field.morph`), revising 20 above.
44. The large top bar grows with its title's font scale; the overlay sheets cross-fade over 150 ms under reduced motion.

Asked by B-89's agents, not decided:

45. Animations the design does not draw: the tooltip's show and hide (others fade over `overlay.fade`); the badge's arrival and count; a progress value's change; a second snackbar message; a removed list row or input chip; the date picker's month; the helper text's arrival under a field (22 dp in one frame); the opening of a device on the list screens; hover on shapeless controls (a cut).
46. Keyboard: does Tab wrap inside the dialog, the bottom sheet and the modal side sheet (Shift+Tab now lands on an invisible holder); one Tab stop for the date grid and the carousel (roving focus) instead of one per item; no overlay has a semantics Dismiss.
47. The slider: the knob stands through the 18 dp slop, then jumps to the finger (B-66) — trail by the slop, or catch up with a tween; a stepped slider marks no stops.
48. Does a press inside a modal send its waves through the page under the scrim (F-side-sheet-06, F-dialog-06)?
49. Layout: a menu near the window's start touches its edge; the FAB menu moves its FAB unless aligned bottom-end; app bars squeeze actions that do not fit (an overflow menu, a scroll, or a stated limit); a full bottom sheet's band of scrim above it; the dialog's empty band with no text.
50. API: a badge on a navigation item; a labelled switch/checkbox the label of which toggles it; a snackbar dismissed by swipe or Escape, and a timeout in the kit; cancelling a list row's pending removal; a time picker's 12-hour mode and typing; a tap on a time picker's neighbour value.
51. The text field's caret: Compose desktop's is 1 dp, the page's 2 — keep the platform's or draw the kit's own; the page lights a focused field's line, the kit's line never emits.
52. Momentum: a flick of the time picker's drum has none.
53. A departure from the engine ([B-92](B-92-invisible-shapes-draw-nothing.md)): the engine skips a shape under alpha 0.004 and draws its light and medium passes whole, once a layer; the kit draws them per shape and scales them by the shape's alpha, so a shape fading over a lit neighbour does not double its pass. At rest the two agree; over bare ground mid-fade the kit draws `al·L` where the engine draws `L`.
54. The FAB sheet's handle ([B-95](B-95-fab-sheet-handle-centred.md)): centred at any width moves the Actions page's `Morph100` cells from 0 to 64 px, because the page's 160-wide thumbnail drops the prototype's handle at 179. (1) take the departure and pin 64 px with its cause; (2) `max(179, width/2 − 16)`, off-centre between 211 and 390; (3) keep 179.

Decided since the designer's answers (D14):

55. The snackbar ([B-102](B-102-snackbar-queue-and-dismiss.md)): its timer is 4 s for a message alone and 10 s with an action (Material's `Short` and `Long`: a message only has to be read; an action also has to be reached, and a missed undo is work lost), counted from the moment it stands in its place, lengthened where the platform recommends it for a reader; it waits under the mouse, under a finger or button held on it and while the keyboard is on its action, then runs on for what it had left; an app passes another `duration` or `null`. A swipe past half its width, or a throw faster than 500 dp/s, sends it off sideways within `field.split`, fading; Escape dismisses it from anywhere in the host that nothing took; without `onDismiss` nothing but the app takes it away.
56. Removal and tall rows ([B-103](B-103-removal-and-tall-rows.md)): a row the app removes fades as one layer (block, edges, dividers, words), not by the shape's alpha, which shows its edge through its fill mid-fade; its place closes from its own height. Input chips an app removes go in the new `FieldChipRow` (keyed items, lines that wrap, 8 dp apart, lines one touch target tall with no gap); a removed chip fades, then its place and the gap before it close; an added one comes in at once. A grown list row keeps the room a one-line row leaves, `(rowHeight − 24) / 2` at most 16 (16 at 56, 12 at 48); the card panel's rows do not grow. A panel with no width is as wide as its widest row.
57. The time picker ([B-106](B-106-time-picker-momentum-and-input.md)): a let-go drum rolls on as far as Compose's exponential decay carries the finger's speed (speed / 4.2 s⁻¹: four values for 1000 dp/s), to the nearest value, at most half the drum round (12 hours, 30 minutes), along the carousel's glide; a mouse's let-go settles on the nearest. A tap above or below the lines turns the drum one value as a wheel's notch; a press on a moving drum only catches it, so a value two places away, shown only mid-roll, is never turned to. On the focused drum a digit sets the value at once, a second within 1 s makes a two-digit value when the drum has one, else stands alone; a typed value stands in one frame, without a roll or a wake.
58. Hover, the FAB menu and the bars' overflow ([B-107](B-107-hover-fab-and-bar-overflow.md)): a hover's tint gives way to a press that eases (`hover × (1 − press)`), and an options list's keyboard highlight eases as a hover does. The FAB menu is the FAB's 56 dp open or closed; its actions open on each axis towards the side with more room in the first layout up the tree that places it off its centre (centred: above, from the end), in their order down the page, and nothing holding it may clip them. The bars take their actions as `FieldBarAction(icon, label, onClick, enabled, alwaysShown)`; those that do not fit go, the last first and never one `alwaysShown`, into a `FieldMenu` behind a `MoreVert` button at the bar's end named «More options» (`FieldStrings.moreOptions`); a small top bar's title keeps 96 dp of its text (or all of it), the bottom bar's actions end 8 dp before the FAB. The slot overloads keep every action, as before.
59. A navigation badge and the settings rows ([B-108](B-108-nav-badge-and-settings-row.md)): `FieldNavItem(badge = …)` is a text — `null` none, blank the dot, else the number — drawn as the compact badge on the icon in the bar and the rail, and as the full badge at the row's end in the drawer, which no page draws; `FieldSwitchRow`, `FieldCheckboxRow`, `FieldRadioRow` are one press target whose press anywhere holds the control, waves from the finger (from the row's centre for a key) and turns it on the release, the keyboard's ring round the whole row; the sample's header switches take the row's `type.body` and its box of 52.

**The owner's word on 55–59 (2026-11-23): «сам решай» — the loop decides.** All five are kept as built, each for the reason its item gives:

- 55 — 4 s and 10 s are Compose Material's `SnackbarDuration.Short` and `Long`, the two lengths an app's user already knows; a message with an action is held longer because a missed undo loses work, and the timer pauses under every kind of attention (mouse, finger, keyboard). An app that wants another passes `duration`.
- 56 — fading the row as one layer is the only way its edge does not show through its fill mid-fade; closing the place from the row's own height keeps the list from jumping by a fixed amount.
- 57 — Compose's own exponential decay makes the drum glide as the carousel does, which the designer's 31 asks for (decay, no overshoot); half the drum round at most keeps one throw from wrapping past where it started; a second digit within 1 s is long enough to type two in a row and short enough that a pause starts a new value.
- 58 — `hover × (1 − press)` lets the press take over without a step; the FAB menu's opening towards the free side is the designer's 39; the overflow rule (the last action first, never an `alwaysShown`) follows Android's action bar, whose overflow button is also named «More options».
- 59 — the badge's text form covers none, a dot and a number in one parameter; the settings rows are the designer's 43 as one press target.

With that every queued decision has an answer. What stays open is B-57's device round: what it finds becomes an item here, fixed and shown in frames, and the loop decides on it the same way.

60. After the MVP ([B-109](B-109-after-mvp.md)): opening a device on the list screens runs in two halves of `field.morph` — the open card shrinks into its row while the tapped row parts, then the new card grows from it while the old row joins its panel; the card's and the row's words cross-fade over the first 30 % of the growth, the card's details show through its growing edge; a tap during a change waits for it; under reduced motion the new card stands at once and its words fade in over 150 ms. The time picker's 12-hour format is a third drum of AM over PM that does not wrap, the three drums at the pitch of 108 and 16 in from either side, the hours 12, 1 … 11 with no leading zero, turning the hours keeping the half of the day.

**B-57 closed (2026-11-23)**, iOS at the simulator by the owner's word. Its findings fixed: [B-110](B-110-scrolled-out-sources-still-light.md), [B-112](B-112-sample-section-tab-in-view.md), the light theme's status icons on Android. Queued for the owner's look: [B-113](B-113-carousel-end-of-row.md), the carousel's empty end. Deferred: [B-111](B-111-browser-frame-cost.md), the browser's frame cost. Next: the owner looks at the kit on Android and on the desktop JVM, then publishing ([B-54](B-54-public-repository-and-publishing.md)).

## The designer's answers to the B-89 questions (2026-11-22)

The 48 questions went to the designer as one numbered list (the owner's page «field-ui: вопросы дизайнеру»); the answers came back with a new `tokens.json` (sections `motion` and `layers`), a new `components.json` (bottom sheet, list item, slider) and two changed canvas pages (Actions: the FAB sheet's handle centred; Selection: the slider's step ticks), vendored by [B-97](B-97-re-vendor-2026-11-22.md). By the list's numbers:

- **1–18 confirmed**, with three precisions: 7 the carousel's glide lands without overshoot; 8 a dialog's title takes up to two lines, the ellipsis after the second; 17 an overlay's own light does fall on the ground below it (its halo) — only page light on overlay surfaces is forbidden.
- **19** the tooltip fades over `overlay.fade` both ways. **20** the badge stays instant. **21** a progress fill runs to its new value over `value.change` (200); value ↔ indeterminate cross-fades over `overlay.fade`. **22** a new snackbar message displaces the current one: the old leaves its own way, then the new enters with its swell; one arriving during an exit waits for it. **23** an item the app removes (a list row, an input chip) fades over `overlay.fade` and its place closes over `field.merge`. **24** the date picker's day grid cross-fades over `overlay.fade` on a month change; the header and weekdays stand. **25** the room for a field's helper is always reserved; the text fades in over `overlay.fade`; nothing moves. **26** opening a device: `field.split`, then `field.morph` — the target; an instant change is allowed for the MVP. **27** hover on a shapeless control over `press.fade` (70). **28** the opener stays open while its list shows and fades with it. **29** the suggestion panel's height changes over `field.merge`. **30** a bottom sheet released past its threshold leaves at once, from the finger's speed, within `field.split`, without overshoot. **31** the time picker's drum has momentum: it rolls with decay and settles without overshoot.
- **32** Tab wraps inside modal overlays. **33** one Tab stop for the date grid and the carousel, arrows inside. **34** every overlay gets a semantics «Dismiss».
- **35** (b): after the slop the knob catches the finger over `press.fade`, then stays under it. **36** step ticks 1.5 × 6 dp, as the field's, not drawn when steps are under 12 dp apart. **37** no: a wave stays in its layer, the page under a scrim does not read the medium; overlays without a scrim (snackbar, menu) do send waves to the page. **38** an 8 dp inset from the window's edge (`overlay.inset`). **39** the FAB does not move; its actions open towards the free space. **40** (a) an overflow menu. **41** keep the scrim strip above a full bottom sheet, at least 56 dp (`sheet.scrimStrip`); a dialog with no text has no empty band. **42** a list row grows with its content up to three lines of text, then an ellipsis.
- **43** wanted: a badge on a navigation item; a settings row pressable as a whole; a snackbar dismissed by swipe, Escape and a timer; a tap on the drum's neighbour value and typed digits; the field line's light. After the MVP: the 12-hour format. Not wanted: cancelling a row's pending removal (undo goes through a snackbar). The caret: 2 dp in the accent where the platform lets its width be set, else the system width in the accent. The snackbar's timer has no default from the designer: the kit names one.
- **44** the kit is right: light and wave strength are multiplied by the shape's opacity; the prototype's threshold was a simplification. **45** (a): centre the handle — the designer fixed the Actions page. **46** the plate shows only under a swipe with an action; under a drag to reorder, bare ground. **47** as the prototype: the bottom edge and corners go 4 dp past the screen's edge (`sheet.overhang`), and so do the side sheet's and the drawer's at their edge. **48** as the page: a focused field's line lights, a hovered one faintly; the caret as in 43.

Items: [B-97](B-97-re-vendor-2026-11-22.md)…[B-108](B-108-nav-badge-and-settings-row.md); 26's split-and-morph and the 12-hour format wait as [B-109](B-109-after-mvp.md).

## The owner's answers (2026-11-21)

The owner went through the queue beside the kit running on the desktop and in the browser, before the devices of B-57. With the answers came a new export of the design: `tokens.json` (`overlay.fade`, the rule for text on an accent fill), `components.json` (the answers written into the components' notes) and the six component pages (label weights and tracking, text on the fill, the widths of the extended FAB and the badge, the side sheet at 256, the selected row parting from its panel), vendored by [B-55](B-55-re-vendor-the-design.md). The six screens and the prototypes were not rebuilt: their button labels are still at 400.

**Not accepted — each an item:**

| # | The owner's answer | Item |
|---|---|---|
| 5 | After a navigation button the title starts at 56, as the text in the bar with the search | [B-65](B-65-top-bar-title-56.md) |
| 7 | The slider's value changes on release or past the horizontal slop, not on the press | [B-66](B-66-slider-value-on-release.md) |
| 8, 27 | The text field's label and the section label at `type.section`'s 0.08 em; 0.06 on the sheets was a mistake. The caret is accepted | [B-67](B-67-section-tracking.md) |
| 15 | The dialog fades in with its scrim over `overlay.fade` (150 ms), with no scale | [B-69](B-69-dialog-fade.md) |
| 16 | The modal drawer closes when an item is picked; the standing one stays open | [B-70](B-70-modal-drawer-closes.md) |
| 18 | The menu grows from its source over `field.morph`; under reduced motion it fades over `overlay.fade`. The rest accepted | [B-71](B-71-menu-from-source.md) |
| 19 | The split button's label at 500, as every button's; the toggle button at 500 in both states | [B-68](B-68-button-label-weight.md) |
| the list | Only the selected row stands apart with `card.gap`; the pressed one stays in place and shrinks by 2 dp | [B-72](B-72-list-press-in-place.md) |
| 28 | Option (c): all text on an accent fill in `color.text`. `color.muted` there is 4.33–4.41:1 on every light accent and 4.49:1 on dark amber, and under the wave's brightness shift 3.3–3.5:1, so a darker muted (b) would have to come almost to the text colour; `color.text` holds about 10:1 | [B-64](B-64-text-on-accent-fill.md) |

**Accepted with a precision:**

- 26: the thumb 4 dp at rest, 8 under a mouse and while dragged — [B-73](B-73-scrollbar-thumb-width.md).
- 27: the section's tracking 0.08 em ([B-67](B-67-section-tracking.md)), a button's label at 500, the navigation item's label 11 / 16; the kit already keeps the last two.
- 9, 10, 17: widths by content are right; the fixed boxes were on the sheets.
- 21: 256 dp.
- 24, 25: English with Monday first and 24 hours only are the kit's limits; the language and the first day of the week are the app's — the first day is [B-74](B-74-first-day-of-week.md).
- 4, the selected row and the detail panel on the desktop: two containers accepted as an MVP limit; the screen stays the goal.
- 3, deleting a row: the design expects a snackbar with an undo, which the app shows.

**Accepted:** 1, 2, 3, 6, 11, 12 (the threshold still to be tried on a phone in B-57), 13, 14, 20, 22, 23, 29, 30, 31, 32, and the caret of 8.

**Round 1 done (2026-11-21):** the export vendored ([B-55](B-55-re-vendor-the-design.md)) and every remark's item merged — [B-64](B-64-text-on-accent-fill.md), [B-65](B-65-top-bar-title-56.md), [B-66](B-66-slider-value-on-release.md), [B-67](B-67-section-tracking.md), [B-68](B-68-button-label-weight.md), [B-69](B-69-dialog-fade.md), [B-70](B-70-modal-drawer-closes.md), [B-71](B-71-menu-from-source.md), [B-72](B-72-list-press-in-place.md), [B-73](B-73-scrollbar-thumb-width.md) (already so, now under a test), [B-74](B-74-first-day-of-week.md) — each with a test and a killed mutant. What stays open here is the owner's look at the fixes in the running kit and the round on the devices of B-57.

- AC: the owner's remarks each have an item, fixed and merged; every queued decision above has the owner's answer.
- Anchors: `docs/research/research-architecture.md`

## Result (2026-11-23)

The owner looked at the kit on a Pixel 6a and on the desktop JVM after [B-57](B-57-device-pass.md), and found nothing to change: every decision queued above stands as built, items 45–49 included, which stay as they are until a consumer asks. No item was filed from the round.
