---
id: B-58
title: "The owner's review round over the running kit, with the decisions queued for it"
status: open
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

- The static sheets' glow (research §1.4 X2): the kit draws the engine's look; the sheets add a 5 dp drop-shadow around a source ([B-11](B-11-light.md)).
- The card panel ([B-25](B-25-card-and-panel.md)): a row the app sets apart parts over `field.split` with its neck where the panel was last touched; a selected row lights with a resting reach, a dragged one with 1.4; a card on its own does not drag.
- The list ([B-26](B-26-list-item-swipe.md)): `onDelete` is called once the row has flown off and its place closed, and a kept item grows back; Delete, Backspace and a screen reader's action delete a focused row; a selected or pressed row stands over its slot as a block of its own, in the card panel too.
- A departure ([B-26](B-26-list-item-swipe.md)): on the desktop list the page fuses the selected row with the detail panel beside it; the kit draws them as two containers.
- The top app bar ([B-33](B-33-top-app-bar.md)): the accent line fades in over `field.morph` when content scrolls under the bar; after a navigation button the title stands 64 dp in.
- The bars' plate (research X7, [B-35](B-35-navigation-bar-and-rail.md)): the engine lays the top bar and the navigation bar on a plate of the surface that no sheet draws; the kit follows the engine, the rail included. The navigation bar's items are tinted under a mouse as the rail's are.
- The slider ([B-40](B-40-slider.md)): the press moves the knob at once but the drag waits for the horizontal slop (a slider in a scrolling column keeps the scroll); keys move 1 % or a step, Page keys 10 %; the range's knobs stop at each other.
- The text field ([B-44](B-44-text-field.md)): focus turns the line to the accent over 160 ms; the label keeps the page's tracking of 0.06 em rather than `type.section`'s 0.08; Compose's caret is the line's height at the glyph's end, not the page's 22 dp two past it.
- The extended FAB and the FAB menu ([B-20](B-20-extended-fab-and-fab-menu.md)): the capsule as wide as its label (the page's 92 dp label box gives 156 for «Создать», the kit 118); collapsing over `field.morph` with the label fading over the first half; the actions fading in, as wide as the widest, closing on an action or Escape, with no scrim.
- The badge ([B-21](B-21-badge.md)): as wide as its measured number («12» 26 here, 28 on the page, which gives about 8 dp a figure).
- The snackbar ([B-23](B-23-snackbar.md)): it leaves the way it came; how long it stays is the app's; under reduced motion no swell.
- Pull to refresh ([B-24](B-24-pull-to-refresh.md)): a threshold of 56 dp of pull at half the travel (to try on a phone in B-57); refreshing, the arc at 0.8 turning once a pulse period.
- The carousel ([B-27](B-27-carousel.md)): items move through the keylines as the row scrolls, shrinking to 56 as they leave; the row settles on the nearest item; the label fades between 120 and 80 wide; keyboard focus brings an item to the start.
- The bottom sheet ([B-28](B-28-bottom-sheet.md)): grown from a source rectangle with the FAB's morph or up from the edge; let go by the scrim, Escape or a drag past a third; rows shapeless at rest.
- The dialog ([B-30](B-30-dialog.md)): the focus moves in with no ring until a key moves it, stays in, and returns to the opener; no entrance motion.
- The navigation drawer ([B-36](B-36-navigation-drawer.md)): its bar travels over `field.morph`; the modal one slides in from the edge, the screen less 60 within 260–300, and stays open when an item is selected.
- The chips ([B-38](B-38-chip.md)): as wide as their label (the page's 104 / 140 are fixed boxes); the input chip's remove with a 48 dp target past the chip's end.
- The menu and the combo field ([B-41](B-41-menu-and-combo.md)): the menu at least 200 wide, as wide as its widest item, opening above its anchor where there is no room below; the keyboard's focus moves in with no ring until an arrow moves it, Escape and a press outside let it go; no entrance motion for either; the combo field's list as wide as the field, closing on a pick, and a field disabled while open lets its list go.
- The split button ([B-18](B-18-split-button.md)): the action is the tonal button with its label at 400, at least 116 wide and as wide as its label; its menu a list panel of the options at the button's start, 6 dp under it, as wide as the button and at least 200; the arrow is the selected block while it is open; a pick closes it, and the focused block stands over its neighbour so its ring lies over the gap.
- The search bar ([B-45](B-45-search.md)): the suggestions show while it is focused and has them, grow out of the line over `field.merge` 6 dp under it, as wide as the bar, with the first highlighted; the arrows move the highlight and wrap, Enter picks it (or searches with none), Escape and a pick put them away until the query changes; the clear button only with a query; the placeholder hides while focused, as the page's focused bar shows the caret alone.
- The side sheet ([B-29](B-29-side-sheet.md)): 256 wide by default, the row's least (the page draws 248 in its 480 window, which the fixture passes); the modal one slides in from the end over `field.morph`, as the modal drawer does, keeps the focus inside and gives it back, and goes by the scrim, Escape or its close button; the standard one's close button only with `onClose`; the rows 4 dp apart, as the page's.
- The tooltip ([B-31](B-31-tooltip.md)): it shows 500 ms after a mouse comes over its carrier, at once on the keyboard's focus or a held finger, never on a tap; it stands 4 dp above the carrier, centred, or below with no room above; it goes 150 ms after the mouse leaves the carrier and the tooltip, on Escape, when the focus leaves, or on a tap elsewhere; a plain one is as wide as its text, 12 dp either side, at most 256; the rich one's action has a 48 dp target over its line of 40.
- The bottom app bar and the toolbar ([B-34](B-34-bottom-app-bar-and-toolbar.md)): the bar's FAB given as an icon, a description and a click, 48 across; the actions are the app's `FieldIconButton`s, which on a bar's surface take the page's 8 % tint under a mouse and their ring on the shape's edge; the toolbar's buttons the same.
- The date picker ([B-42](B-42-date-picker.md)): the kit's own `FieldDate`, no date library; names and formats in `FieldStrings.dates`, English and Monday-first by default; always six weeks; a day under a mouse tinted 8 %, the ring on the day's edge; the arrow keys move by a day or a week across months; a range is two clicks, the earlier its start, and a third starts another; today is not framed inside a range's band; the month buttons' 48 dp targets overlap by 4 dp, the page standing them 44 apart; the picker is the block only — a dialog's scrim around it is the app's.
- The time picker ([B-43](B-43-time-picker.md)): 24 hours only; a drum turns a value every 60 dp of drag and settles over `field.merge`, the wheel and the arrow keys turn it by one — Up to the value above, as the drum shows it, not up in number — and the values wrap; the keyboard's ring 6 dp round the drum, a drag not focusing it.
- The scrollbar ([B-46](B-46-scrollbar.md)): vertical only, for a `ScrollState` or a `LazyListState` (its length estimated from the items that show); 8 dp wide, the thumb at its start growing towards its end under a mouse, as the page's; at least 24 dp long; a drag anywhere on it moves the thumb, a press beside the thumb pages; no width motion; hidden while the content fits.
- The screens against the component pages (research X8, [B-47](B-47-demo-screens-and-sample.md)): the section label's tracking (0.08 on the screens and in `type.section`, 0.06 on the divider's page), a tonal button's label weight (400 on the screens, 500 on the Actions page), the navigation bar's label line (20 on the screens, 16 on the Navigation page); the kit keeps the component pages'.
- Contrast ([B-48](B-48-accessibility.md)): `color.muted` on a selected card's `accentFill` in the light theme is 4.35:1, under 4.5, as the round-2 screens set the detail labels on the open device (S2, D2); an exemption, or a change to the design (a darker muted on the fill, or the text colour there). Every other text on the lit screens is 4.63:1 or more, the light lowering none.
- The carousel by mouse ([B-61](B-61-carousel-by-mouse.md)): a drag with the primary button moves the row past the touch slop and settles it on the nearest item on release, as a finger does; the wheel still scrolls it, and a drag is not a click.
- A chip narrower than its words ([B-62](B-62-mac-pass-jvm-and-wasm.md) F02): the label ends in an ellipsis before the remove, the chip keeps the width it is given.
- The sample at a phone's width ([B-62](B-62-mac-pass-jvm-and-wasm.md) F03): below 840 wide the header takes three lines (name; theme and accent; the two switches) and the section tabs, 128 wide each, scroll sideways.
- The sample's overlays ([B-62](B-62-mac-pass-jvm-and-wasm.md) F04): a bottom sheet's or a dialog's scrim covers the section, not the header, because the sample places them in the section's page; lifting them to the window's root is a change to the sample, not the kit.

- AC: the owner's remarks each have an item, fixed and merged; every queued decision above has the owner's answer.
- Anchors: `docs/research/research-architecture.md`
