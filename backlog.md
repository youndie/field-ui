# Backlog: field-ui

> Role of this document: the product backlog. **One file per item in
> [`docs/backlog/`](docs/backlog/)**, named `B-NN-<slug>.md`. What lives here is the index (generated)
> and everything that is not an item: the goal, the stages, and the order of work.
>
> New item: copy [`docs/templates/backlog-item.md`](docs/templates/backlog-item.md), take the next
> free `B-NN`, and run `make fix` after editing.

## Goal

Ship the field-ui design — controls as shapes on one field, moved by a medium, lit by their
neighbours through a breathing cloud mask, containers that grow together and tear apart; two themes,
three accents, 37 components with their states and the events of the three prototypes — as a Compose
Multiplatform library that **provably** matches the design. The event engine is held to goldens its
own JS emits in Node, on every target; components are held to references the repository renders
from the static sheets in Chrome (research D2).

The design is frozen in [`reference/design-system/`](reference/design-system/) at the snapshot
[`reference/README.md`](reference/README.md) names. It is evidence, not a document this repository
maintains.

## Order of work, and why it is this order

1. **What can invalidate the architecture comes first** (stage 0): the skeleton, the fonts, the
   engine port with its oracle, the references with the parity floor, the frame's cost on the desktop
   JVM, and the static contours read as numbers. The light breathes for as long as anything is
   selected, so a screen is never idle; if that does not fit, the light is drawn differently, so it is
   measured before the components are built on it (research D10).
2. **The materials** (stage 1): tokens, the theme, the field host with its medium, the contour, the
   light, morph and the neck, icons, focus and disabled. Every component reads these.
3. **The components** (stage 2), in the six roles of the component pages and the scrollbar.
4. **The demo screens** (stage 3): the three phone and three desktop screens of round 2 rebuilt from
   the components, and the sample kit.
5. **Hardening** (stage 4): accessibility measured on the kit, the adversarial QA pass with its
   sweeps kept as tests, a real window, every gesture by mouse.
6. **The owner's stage** (stage 5), and only then the owner: the device pass, the review round with
   every decision queued for it, going public and publishing (research D16).
7. **Later** (stage 6): built only when the owner asks.

**The loop runs stages 0–4 to the end without asking** (research D16): where the design is silent it
decides here (D14), records the numbers in the item, and queues what changes the kit's look or
behaviour in [B-58](docs/backlog/B-58-owner-review-round.md). It stops when only stages 5 and 6 remain.

The owner answered the four opening questions on 2026-11-19 (research D12–D15): MIT; the sample in
English; what the design does not draw is designed here and not taken back to the designer; the date
picker's day cell is the one exception to the touch target.

## Stages

| Stage | What closes it |
|---|---|
| `stage-0-risks` | Goldens and references regenerate deterministically; the port matches the goldens on every target; the floor and the frame's cost on the JVM have measured numbers |
| `stage-1-materials` | Tokens generated and checked; a primitive of every kind matches its references still and the engine's numbers in motion; light, morph and neck match |
| `stage-2-components` | Each component matches its page's states in both themes and its motion at the engine's numbers |
| `stage-3-screens` | The six demo screens within the floor in both themes; the sample kit on desktop and wasm |
| `stage-4-hardening` | Contrast and semantics measured on the kit; the QA pass triaged and fixed, its sweeps in `check`; a real window driven |
| `stage-5-owner` | The device pass done; the owner's review round closed; the repository public and publishing |
| `stage-6-later` | Built only when the owner asks |

<!-- BEGIN INDEX -->

## Open (1)

| Task | | Priority | Size | Blocked by |
|---|---|---|---|---|
| [B-120](docs/backlog/B-120-mutation-survivors.md) `[ ]` | What the tests miss: survivors of the first kaputt run | P2 | M | - |

## Closed (119)

**Goldens and references regenerate deterministically; the port matches the goldens on every target; the floor and the frame's cost on the JVM have measured numbers**

- [B-01](docs/backlog/B-01-repository-skeleton.md) `[x]` - Skeleton: field-core on desktop, Android, iOS and wasm, the sample kit, both gates
- [B-02](docs/backlog/B-02-fonts.md) `[x]` - Fonts: Roboto as static OFL instances, coverage and metrics pinned
- [B-03](docs/backlog/B-03-engine-port.md) `[x]` - Engine: a 1:1 common-code port of the event engine, held to Node goldens on every target
- [B-04](docs/backlog/B-04-pixel-references-and-floor.md) `[x]` - Pixel references rendered here from the static sheets, and the parity floor
- [B-05](docs/backlog/B-05-frame-cost.md) `[x]` - The frame's cost on the desktop JVM: the breathing light and a wave, with a control
- [B-06](docs/backlog/B-06-static-contours-as-numbers.md) `[x]` - Static contours read as numbers: what traced them, and where the kit must match them

**Tokens generated and checked; a primitive of every kind matches its references still and the engine's numbers in motion; light, morph and neck match**

- [B-07](docs/backlog/B-07-token-generator.md) `[x]` - Tokens generated from tokens.json, read a second time in a test
- [B-08](docs/backlog/B-08-theme.md) `[x]` - FieldTheme: two themes, three accents, reduced motion, breathing, strings
- [B-09](docs/backlog/B-09-field-host-and-medium.md) `[x]` - The field host: one medium, one light and one clock per screen
- [B-10](docs/backlog/B-10-contour.md) `[x]` - The contour: a primitive drawn as edge and fill, squashed by press, moved by the medium
- [B-11](docs/backlog/B-11-light.md) `[x]` - Light: sources, the breathing cloud mask, shares on ground, fills and edges
- [B-12](docs/backlog/B-12-morph-split-merge.md) `[x]` - Morph, split and merge: size and radius tweens, and the neck between containers
- [B-13](docs/backlog/B-13-icons.md) `[x]` - Icons: the 21 SVGs as generated vectors, held to their files
- [B-14](docs/backlog/B-14-focus-disabled-reduced-motion.md) `[x]` - Focus ring, disabled, hover and reduced motion as one modifier contract

**Each component matches its page's states in both themes and its motion at the engine's numbers**

- [B-15](docs/backlog/B-15-button.md) `[x]` - Button: filled, tonal, outlined, text and icon, with loading
- [B-16](docs/backlog/B-16-toggle-button.md) `[x]` - Toggle button, with a label and icon-only
- [B-17](docs/backlog/B-17-segmented-and-tabs.md) `[x]` - Button group, segmented control and tabs: one component with a travelling bar
- [B-18](docs/backlog/B-18-split-button.md) `[x]` - Split button: action and arrow, menu under it
- [B-19](docs/backlog/B-19-fab-and-sheet.md) `[x]` - FAB and its expansion into a sheet
- [B-20](docs/backlog/B-20-extended-fab-and-fab-menu.md) `[x]` - Extended FAB and the FAB menu
- [B-21](docs/backlog/B-21-badge.md) `[x]` - Badge: number and dot
- [B-22](docs/backlog/B-22-progress-and-loading.md) `[x]` - Progress indicators and the loading indicator
- [B-23](docs/backlog/B-23-snackbar.md) `[x]` - Snackbar
- [B-24](docs/backlog/B-24-pull-to-refresh.md) `[x]` - Pull to refresh, by touch and by mouse
- [B-25](docs/backlog/B-25-card-and-panel.md) `[x]` - Card and list panel: one panel when adjacent, the neck when torn apart
- [B-26](docs/backlog/B-26-list-item-swipe.md) `[x]` - List item in a panel, with swipe to reveal and delete
- [B-27](docs/backlog/B-27-carousel.md) `[x]` - Carousel
- [B-28](docs/backlog/B-28-bottom-sheet.md) `[x]` - Bottom sheet
- [B-29](docs/backlog/B-29-side-sheet.md) `[x]` - Side sheet, desktop
- [B-30](docs/backlog/B-30-dialog.md) `[x]` - Dialog
- [B-31](docs/backlog/B-31-tooltip.md) `[x]` - Tooltip, plain and rich, desktop
- [B-32](docs/backlog/B-32-divider-and-section-header.md) `[x]` - Divider and section header
- [B-33](docs/backlog/B-33-top-app-bar.md) `[x]` - Top app bar, regular and large
- [B-34](docs/backlog/B-34-bottom-app-bar-and-toolbar.md) `[x]` - Bottom app bar and the floating toolbar
- [B-35](docs/backlog/B-35-navigation-bar-and-rail.md) `[x]` - Navigation bar and navigation rail
- [B-36](docs/backlog/B-36-navigation-drawer.md) `[x]` - Navigation drawer, standard and modal
- [B-37](docs/backlog/B-37-checkbox-and-radio.md) `[x]` - Checkbox (three states) and radio button
- [B-38](docs/backlog/B-38-chip.md) `[x]` - Chips: assist, filter, input, suggestion
- [B-39](docs/backlog/B-39-switch.md) `[x]` - Switch
- [B-40](docs/backlog/B-40-slider.md) `[x]` - Slider, by touch, mouse and keyboard
- [B-41](docs/backlog/B-41-menu-and-combo.md) `[x]` - Menu and the combo field
- [B-42](docs/backlog/B-42-date-picker.md) `[x]` - Date picker
- [B-43](docs/backlog/B-43-time-picker.md) `[x]` - Time picker
- [B-44](docs/backlog/B-44-text-field.md) `[x]` - Text field with error and success
- [B-45](docs/backlog/B-45-search.md) `[x]` - Search bar with suggestions
- [B-46](docs/backlog/B-46-scrollbar.md) `[x]` - Scrollbar, desktop

**The six demo screens within the floor in both themes; the sample kit on desktop and wasm**

- [B-47](docs/backlog/B-47-demo-screens-and-sample.md) `[x]` - The six demo screens rebuilt from the components, and the sample kit

**Contrast and semantics measured on the kit; the QA pass triaged and fixed, its sweeps in `check`; a real window driven**

- [B-48](docs/backlog/B-48-accessibility.md) `[x]` - Accessibility measured on the kit: contrast under light, touch targets, semantics
- [B-53](docs/backlog/B-53-qa-pass-and-real-window.md) `[x]` - A QA pass over the finished kit, then a real window and every gesture by mouse
- [B-59](docs/backlog/B-59-unbounded-width.md) `[x]` - Chips and the split button throw under an unbounded width
- [B-60](docs/backlog/B-60-nan-values.md) `[x]` - Progress and sliders throw on NaN
- [B-61](docs/backlog/B-61-carousel-by-mouse.md) `[x]` - The carousel does not move under a mouse drag
- [B-62](docs/backlog/B-62-mac-pass-jvm-and-wasm.md) `[x]` - The Mac pass: the desktop JVM and the wasm sample at a phone's width — frame cost, layout, touch
- [B-63](docs/backlog/B-63-wasm-frame-and-sample-overlays.md) `[x]` - The frame's cost after the Mac pass: the medium, the still contours, the light's levels; the sample's overlays

**The device pass done; the owner's review round closed; the repository public and publishing**

- [B-100](docs/backlog/B-100-popups-after-the-designer.md) `[x]` - Popups: the tooltip fades, menus stand 8 dp from the window's edge, the opener stays open while its list shows
- [B-101](docs/backlog/B-101-progress-value-change.md) `[x]` - A progress runs to its new value over `value.change`; value and indeterminate cross-fade
- [B-102](docs/backlog/B-102-snackbar-queue-and-dismiss.md) `[x]` - The snackbar: a new message displaces the old; swipe, Escape and a timer dismiss it
- [B-103](docs/backlog/B-103-removal-and-tall-rows.md) `[x]` - An item the app removes fades and its place closes; a row grows to three lines; the plate only under a swipe with an action
- [B-104](docs/backlog/B-104-grid-focus-and-month.md) `[x]` - One Tab stop for the date grid and the carousel; the day grid cross-fades on a month change; the carousel's glide without overshoot
- [B-105](docs/backlog/B-105-text-field-after-the-designer.md) `[x]` - The text field: the helper's room reserved, the line's light, the caret in the accent; the suggestions' height over `field.merge`
- [B-106](docs/backlog/B-106-time-picker-momentum-and-input.md) `[x]` - The time picker: momentum, a tap on a neighbour value, typed digits
- [B-107](docs/backlog/B-107-hover-fab-and-bar-overflow.md) `[x]` - Hover eases over `press.fade`; the FAB menu's button stands still; app bars put what does not fit in an overflow menu
- [B-108](docs/backlog/B-108-nav-badge-and-settings-row.md) `[x]` - A badge on a navigation item; a settings row pressable as a whole
- [B-110](docs/backlog/B-110-scrolled-out-sources-still-light.md) `[x]` - A light source scrolled out of its viewport still lights the page
- [B-112](docs/backlog/B-112-sample-section-tab-in-view.md) `[x]` - The sample opened at a section whose tab is past the screen's edge
- [B-113](docs/backlog/B-113-carousel-end-of-row.md) `[-]` - The carousel's end of the row: the last item alone at the start, the track empty after it
- [B-114](docs/backlog/B-114-side-sheet-status-bar.md) `[x]` - The modal side sheet keeps its header out of the status bar on Android
- [B-115](docs/backlog/B-115-light-theme-glow.md) `[x]` - A weaker glow in the light theme
- [B-116](docs/backlog/B-116-light-trails-its-source.md) `[x]` - The light keeps up with a moving source instead of trailing it
- [B-117](docs/backlog/B-117-swipe-to-reveal-row-actions.md) `[x]` - A list row that swipes open on its actions, Delete among them
- [B-119](docs/backlog/B-119-ci-host-allowance.md) `[x]` - The first public main red on GitHub's runners: the engine's hash on x64, text on macOS 26
- [B-54](docs/backlog/B-54-public-repository-and-publishing.md) `[x]` - A public repository, publishing on every main, the site on Pages
- [B-57](docs/backlog/B-57-device-pass.md) `[x]` - Device pass: Android, iOS and a phone's browser — frame cost, insets, real widths, gestures
- [B-58](docs/backlog/B-58-owner-review-round.md) `[x]` - The owner's review round over the running kit, with the decisions queued for it
- [B-64](docs/backlog/B-64-text-on-accent-fill.md) `[x]` - Text on an accent fill is set in color.text
- [B-65](docs/backlog/B-65-top-bar-title-56.md) `[x]` - The top app bar's title starts at 56 after a navigation button
- [B-66](docs/backlog/B-66-slider-value-on-release.md) `[x]` - The slider's value moves on release or past the horizontal slop, not on press
- [B-67](docs/backlog/B-67-section-tracking.md) `[x]` - Section labels and the text field's label at type.section's 0.08 em
- [B-68](docs/backlog/B-68-button-label-weight.md) `[x]` - Button labels at 500: the split button's action and the toggle button in both states
- [B-69](docs/backlog/B-69-dialog-fade.md) `[x]` - The dialog fades in with its scrim over overlay.fade
- [B-70](docs/backlog/B-70-modal-drawer-closes.md) `[x]` - The modal navigation drawer closes when an item is picked
- [B-71](docs/backlog/B-71-menu-from-source.md) `[x]` - The menu grows from its source over field.morph; under reduced motion it fades over overlay.fade
- [B-72](docs/backlog/B-72-list-press-in-place.md) `[x]` - Only a selected row stands apart; a pressed row shrinks 2 dp in place
- [B-73](docs/backlog/B-73-scrollbar-thumb-width.md) `[x]` - The scrollbar's thumb is 4 dp at rest, 8 under a mouse and while dragged
- [B-74](docs/backlog/B-74-first-day-of-week.md) `[x]` - The app sets the date picker's first day of the week
- [B-75](docs/backlog/B-75-menus-flip-above.md) `[x]` - The split button's and the combo field's menus open above where there is no room below
- [B-76](docs/backlog/B-76-list-delete-crash.md) `[x]` - A clickable list the app shortens in place fails on a row past the end
- [B-77](docs/backlog/B-77-menu-growth-from-edge.md) `[x]` - A menu grows from its source's edge, not over its source
- [B-78](docs/backlog/B-78-refresh-demo-ends.md) `[x]` - The sample's pull to refresh ends its refresh by itself
- [B-79](docs/backlog/B-79-light-on-surfaces.md) `[x]` - A pressed control's light reaches the side sheet's surface and the bottom app bar's plate
- [B-80](docs/backlog/B-80-chip-check-animated.md) `[x]` - A filter chip's check comes and goes with the selection's turn
- [B-81](docs/backlog/B-81-shape-drawn-at-its-layout.md) `[x]` - A shape is drawn at this frame's layout, so a slider's line keeps its ends under a drag
- [B-82](docs/backlog/B-82-menus-close-animated.md) `[x]` - Menus close the way they opened
- [B-83](docs/backlog/B-83-screens-lit-ground.md) `[x]` - The sample's screens let the host's lit ground show through
- [B-84](docs/backlog/B-84-shape-size-unit.md) `[x]` - Shapes drawn at half their size on a screen of density 2
- [B-85](docs/backlog/B-85-light-follows-scroll.md) `[x]` - The light follows its sources on a scroll
- [B-86](docs/backlog/B-86-breath-rerecords-the-page.md) `[x]` - A breath re-records the whole page: shapes and labels get layers of their own
- [B-87](docs/backlog/B-87-sample-insets.md) `[x]` - The sample under a phone's system bars
- [B-89](docs/backlog/B-89-look-and-motion-pass.md) `[x]` - A look-and-motion pass, one agent per component, on the desktop JVM
- [B-90](docs/backlog/B-90-light-redraw-on-switch.md) `[x]` - The light redraws when a source switches off or on at once
- [B-91](docs/backlog/B-91-overlay-surfaces-take-no-light-from-beneath.md) `[x]` - An overlay's surfaces take no light from the page beneath it
- [B-92](docs/backlog/B-92-invisible-shapes-draw-nothing.md) `[x]` - A shape at alpha 0 draws neither the medium's brightness nor the light
- [B-93](docs/backlog/B-93-scroll-does-not-press.md) `[x]` - A scroll that starts on a control does not press it
- [B-94](docs/backlog/B-94-label-ellipsis-inside-its-box.md) `[x]` - An ellipsized label stays inside its box
- [B-95](docs/backlog/B-95-fab-sheet-handle-centred.md) `[x]` - The FAB sheet's handle at the sheet's centre, whatever its width
- [B-96](docs/backlog/B-96-sample-after-b89.md) `[x]` - The sample after B-89: stoppable demos, focus returned, the new overloads
- [B-97](docs/backlog/B-97-re-vendor-2026-11-22.md) `[x]` - The designer's export of 2026-11-22: tokens `motion` and `layers`, the Actions and Selection pages
- [B-98](docs/backlog/B-98-medium-and-light-layers.md) `[x]` - A wave stays in its layer; the page under a scrim reads no medium
- [B-99](docs/backlog/B-99-overlays-after-the-designer.md) `[x]` - Overlays: Tab wraps, a Dismiss action, the sheets' overhang and scrim strip, the dialog's title and band, a sheet's fling

**Built only when the owner asks**

- [B-109](docs/backlog/B-109-after-mvp.md) `[x]` - After the MVP: a device opening by split and morph; the time picker's 12-hour format
- [B-111](docs/backlog/B-111-browser-frame-cost.md) `[x]` - The browser's frame cost: a breath at 5.7 ms, and the kit's page scrolling at half rate
- [B-118](docs/backlog/B-118-quiet-box-test-cost.md) `[x]` - The quiet-box test stays well inside the browser's time limit
- [B-55](docs/backlog/B-55-re-vendor-the-design.md) `[x]` - A later export of the design: a branch, a diff, every changed reference looked at
- [B-56](docs/backlog/B-56-custom-accent.md) `[x]` - A custom accent from hue and chroma, lightness fitted to the ground
- [B-88](docs/backlog/B-88-breath-tick-off-the-main-thread.md) `[x]` - Breathing over a quarter of the frame on a phone: the tick off the main thread, or the threshold

**stage-4-product**

- [B-49](docs/backlog/B-49-licence.md) `[x]` - Licence
- [B-50](docs/backlog/B-50-sample-language.md) `[x]` - The language of the sample and of the theme's default strings
- [B-51](docs/backlog/B-51-undesigned-behaviour.md) `[x]` - What the design does not draw
- [B-52](docs/backlog/B-52-design-gaps-to-the-owner.md) `[x]` - Gaps the design marks itself: the date cell, carousel widths, the pull threshold

<!-- END INDEX -->
