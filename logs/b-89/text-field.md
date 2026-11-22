# B-89 — text field: `text-field` and `search` (FieldTextField and FieldSearchBar)

The look-and-motion pass of [B-89](../../docs/backlog/B-89-look-and-motion-pass.md) over `FieldTextField`
(`FieldTextField.kt`) and `FieldSearchBar` (`FieldSearch.kt`), components.json `text-field` («высота 52: подпись 16,
значение 28, линия 2», «засечки 1.5 × 6 по краям линии, подсказка 12 / 16 ниже», «ошибка: medium.jolt, успех:
medium.swell») and `search` («высота 48», «значок 24, линия 2 с засечками», «подсказки растут панелью из линии»),
R4-TextInputs' «Текстовое поле» and «Поиск», and the medium prototype's field (R5-Medium: `tw('ferr' | 'fok', …, 160)`,
`validate`, the helper and the icons switched at once by `sty`). The combo field is FieldMenu's and was checked by the
menus agent. 2026-11-22, desktop JVM on the Mac.

## How it was looked at

Two throwaway tests (deleted before committing), `runSkikoComposeUiTest` with the clock held before `setContent`;
every root of the window drawn together (a popup is a second root), cropped round the component; frames 16 ms apart
(32–100 ms for typing, the caret and selection); a per-frame log of the pixels changed by more than 6 in a channel from
the frame before, with their box. Everything under `/private/tmp/b89-text-field/before/`.

- **A lab as an app composes it** (`lab-<pass>/`): a `FieldHost` in a `FieldTheme` (breathing off), 420 × 900 dp, a
  column of a name field (placeholder, helper and status driven by the test), a password field
  (`PasswordVisualTransformation`), a multiline field, a disabled field with a placeholder, and a search bar with the
  sample's four devices, a word under the name and under the search to show what moves. Steps: focus by a click on the
  label (`name-focus`), the caret's blink over two seconds (`name-caret-blink`), typing (`name-typed`), a long value
  with the caret at its end and its start (`name-long-end`, `name-long-home`), selection of all and of a word
  (`name-select-*`), an error over the long value (`name-long-error`), an error, a success and back
  (`name-error-in`, `-out`, `name-success-in`, `name-success-to-error`, `name-error-unfocused`), the blur
  (`name-blur`), a long label (`name-long-label`), the mouse over the field (`name-hover`); the password typed one
  character at a time and the caret moved inside the dots (`pw-*`); four lines and a wrapped one in the multiline
  field (`multi-*`); the disabled field (`disabled`); the search — focus, a letter, the arrows, Escape, letters with
  and without matches, Backspace, the clear button, the blur and the focus again, Enter on a highlight (`search-*`).
  Passes `dark-d1`, `light-d1`, `dark-d2` (density 2), `dark-font2` (font scale 2), `dark-rm` (reduced motion).
- **The sample as it is** (`sample-<pass>/`): `FieldUiSample(TextInputs)` in 1280 × 900 dp with breathing off — the
  password field focused and typed, the search focused, «K» typed, «Kettle» clicked, Backspace, the clear button.
  Passes `dark-d1`, `light-d1`, `dark-d2`, and `dark-short` (a 640 dp window, the search near its bottom).
- **The phone's form** (`form/`): `FormScreen()` in a 390 × 844 host as the Screens section composes it — the password
  typed from 6 to 8 characters (error → success) and back, the name emptied and typed again.

What holds, looked at in every sheet: the page's layout in both themes and at density 2 — the label in small
capitals, the value 4 dp in, the line with its ticks, the status icon 4 dp from the end, the helper under the line
(`lab-*/rest-all.png`); focus turns the line to the accent over 160 ms (`name-focus.png` +80…+192), the blur back
(`name-blur.png`); the caret is the accent and blinks (500 ms, `name-caret-blink.png`), stands between the dots of a
password where it was put (`pw-caret-left2.png`), and a long value scrolls inside the row with the caret kept in view,
never under the icon (`name-long-end.png`, `name-long-error.png`); an error turns the line over 160 ms and sends two
short waves from the line's middle, a success one swell, and the icon and the helper's colour switch at once as the
prototype's `sty` switches them (`name-error-in.png`, `name-success-in.png`, `form/pw-type-8.png`); success to error
passes the prototype's mix (`mix(mix(edge, err, fe), ok, fo)`, a grey halfway, `name-success-to-error.png` +128);
the mouse over a field changes nothing but the pointer (D18, `name-hover.png`, diff 0); under reduced motion the line
turns at once and no wave is sent (`lab-dark-rm/log.txt`); the search's placeholder hides while focused and its icon
and line turn with the focus (`search-focus.png`); the arrows move the highlight (`search-down.png`); density 2 is
density 1 at twice the pixels.

## Findings

### F-text-field-01 — on the desktop the caret is 1 dp, where the page draws 2 (reported: the caret accepted)

Typed «Home», the caret after the «e» is 1 px wide at density 1 and 2 px at density 2 (`lab-dark-d1/name-typed.png`,
`lab-dark-d2/name-typed.png`, enlarged `z/caret-d2.png`), the same at the start, at the end of a long scrolled value
(`name-long-end.png`, `name-long-home.png`), between a password's dots and in the search (`search-type-K.png`). The page
draws it 2 wide (`width: 2px` on «Фокус», R4-TextInputs).

- First read here as the caret clipped at the end of a text field laid out as wide as its text. The kept test written
  for that fix measured 1 dp with the field as wide as its row: the cause is Compose's desktop caret,
  `DefaultCursorThickness = 1.dp` in `TextFieldCursor.desktop.kt` (foundation-desktop 1.12.1; 2 dp on Android and
  iOS), which `BasicTextField` does not let a caller set. The change was not committed.
- The caret is accepted (B-58 item 8 → B-67) for its height and place, not its width. A drawn caret is
  `cmp-ui-component` §9's trap (outside the field's scroll, on the wrong letter under a transformation). The owner's
  call: keep the platform's caret on the desktop, or draw one.

### F-text-field-02 — selected text is the toolkit's blue, not the kit's (local; D14)

A selection's background is `#4286F4` at 40 % — (32, 63, 110) over the dark ground, (169, 198, 243) over the light —
in every accent (`lab-dark-d1/name-select-all.png`, `name-select-part.png`, `lab-light-d1/name-select-part.png`). No
`LocalTextSelectionColors` is provided by the theme or the fields.

- The page draws no selection; `cmp-ui-component` §9 (B-64 of the sibling kits): the selection colours come from the
  theme. Decided here (D14): the background `accentFill` (the page's `--acc-dim`, under `color.text` at 9.9:1 dark and
  10.1:1 light, cyan), the handles the accent.
- Local: `FieldTextField.kt`, `FieldSearch.kt`.

### F-text-field-03 — at font scale 2 the label, the value and the placeholder are cut by their boxes (local)

The label stands in a 16 dp box, the value in a 28 dp row and the line at a fixed 50: at font scale 2 the label's top
half and the value's are cut, and the line runs through the value (`lab-dark-font2/rest-all.png`,
`lab-dark-font2/name-error-in.png`); the search's placeholder and query are cut by its 48 (`lab-dark-font2/rest-all.png`).

- `cmp-ui-component` §9: a fixed height grows only when its text needs it, so at scale 1 nothing moves.
- Local: `FieldTextField.kt`, `FieldSearch.kt`.

### F-text-field-04 — a multiline field never grows: it shows one line and the cut descenders of the one above (local)

`singleLine = false`, four lines typed: the row stays 28 dp, the last line shows and the lines above scroll out of it,
the descenders of the one above standing cut at the row's top (`lab-dark-d1/multi-2.png`, `multi-4.png`,
`multi-wrap.png`).

- The page draws one line; a multiline field is public API. Decided here (D14): the value row grows with its lines,
  the line, the ticks and the helper under it.
- Local: `FieldTextField.kt`.

### F-text-field-05 — a long label is cut at a space, with no ellipsis (local)

«The name of the network as the router announces it» shows as «THE NAME OF THE NETWORK AS THE ROUTER» — a finished
phrase (`lab-dark-d1/name-long-label.png`). The placeholder and the search's placeholder are set the same way
(`maxLines = 1`, the default clip).

- `cmp-ui-component` §9, the kit's rule (F-date-picker-05): a word ends in an ellipsis.
- Local: `FieldTextField.kt`, `FieldSearch.kt`.

### F-text-field-06 — a disabled field's placeholder stays the enabled muted (local)

The disabled field with the placeholder «8080» draws it in `color.muted`, as an enabled one (`lab-dark-d1/disabled.png`,
`lab-dark-d1/rest-all.png`), while its line is `color.disabled`; the search's disabled placeholder is `color.disabled`.

- The page: a disabled field's value in `--dis` («Отключено»), the search's disabled placeholder in `--dis` («Отключён»).
- Local: `FieldTextField.kt`.

### F-text-field-07 — a pick does not put the suggestions away: they open again on the picked word (local)

A pick (a click on «Kettle», Enter on «Keyboard») sets `away`, and the app's new query — the pick itself — resets it, so
the suggestions stay open on the picked word's matches: «Kettle» under «Kettle» (`sample-dark-d1/search-pick-click.png`,
the whole sheet), «Keyboard» and «Keyboard Bluetooth» under «Keyboard» (`lab-dark-d1/search-enter.png`). The panel
also turns from three rows to two in the pick's frame (`lab-dark-d1/log.txt`, `search-enter` +66: 16 406 px).

- B-45: «Escape and a pick put them away until the query changes» — until the user changes it.
- Local: `FieldSearch.kt`.

### F-text-field-08 — after a pick the caret stays where it was in the new word (local)

Picked from «K», the caret stands after the «K» of «Kettle» and of «Keyboard» (`sample-dark-d1/search-pick-click.png`,
`lab-dark-d1/search-enter.png`): `BasicTextField(String)` keeps the old selection when the app replaces the value, so
the next letter typed lands inside the word.

- Decided here (D14): a query the app sets — a pick — puts the caret at its end; typing keeps Compose's caret.
- Local: `FieldSearch.kt`.

### F-text-field-09 — the suggestions vanish in one frame when they run out (local)

A letter with no match («Kez»), the clear button, Backspace to an empty query: the panel and its rows are gone in the
next frame — 46 153 px at +16 and nothing after (`lab-dark-d1/search-type-z.png`, `search-clear.png` +32: 31 612 px).
The panel shrinks back only when the suggestions stay (Escape, the blur: `search-escape.png`, `search-blur.png`).

- The class of B-82 (the menu closed at once): an overlay closes as it opened.
- Local: `FieldSearch.kt` (the panel is composed with the current list, empty as soon as there is none).

### F-text-field-10 — the suggestions are revealed by a clip, not grown as a panel; under reduced motion a cut (local)

The panel stands at its full size and a clip uncovers it from the top over 200 ms, linear: the panel has no bottom edge
until the last frame, the rows' words are cut mid-height, and its sides end in nothing
(`lab-dark-d1/search-type-K.png` +48…+224, `lab-dark-d2/search-type-K.png`). The menus and the combo field grow a
block out of the line over `field.morph` on the smoothstep with the content fading in over the last 15 %
(`GrowFromSource`, B-71/B-77/B-82, F-menus-01). Under reduced motion the search's panel is a one-frame cut both ways
(`lab-dark-rm/log.txt`: `search-type-K` +16 46 247 px, `search-escape` +66 46 040 px), where the menus fade over
`overlay.fade`.

- components.json `search`: «подсказки растут панелью из линии»; the combo field's «list grows out of the field's
  line» is the same panel. Decided here (D14): the search grows as the combo field — `field.morph` (280) replaces
  the clip's `field.merge` (200), B-58 item 20.
- Local: `FieldSearch.kt`.

### F-text-field-11 — at the window's bottom the suggestions cover the search bar (local)

In a 640 dp window with the search 60 dp from the bottom, the growing panel is pushed up by the window over the bar,
its query and the caret, from +112 on (`sample-dark-short/search-K.png`). The combo field opens above where there is no
room below (B-75).

- Local: `FieldSearch.kt` (`UnderTop` places it under the bar whatever the room).

### F-text-field-12 — an open panel's height jumps when its list changes (reported: a look the design does not draw)

Typing «y» after «Ke» (three matches → two), or a pick, moves the panel's bottom 48 dp in one frame
(`lab-dark-d1/search-type-y.png` +16: 16 099 px). The page draws one open list; whether an open panel tweens its height
as its rows change is a new motion for the kit's panels (the combo field's and the menus' options can change while open
too) — the owner's call.

### F-text-field-13 — the line starts to turn three frames after the icon, the helper and the wave (reported: kit-wide)

An error arriving: the icon and the helper's colour switch in the change's frame (+16), the jolt's first wave shows at
+48, and the line still the accent until +64, done at +192 (`lab-dark-d1/name-error-in.png`, log); focus: the caret at
+32, the line from +80 (`name-focus.png`). `animateFloatAsState` starts its tween two to three frames after its target
changes. Under reduced motion all of it switches in one frame. The same latency stands behind every
`animateFloatAsState` turn in the kit (the chip's, the checks', the date picker's `rememberTurn`), so it is one
decision for the kit — a frame-clock tween started in the frame of the change — not a text field's.

### F-text-field-14 — a helper arriving or leaving moves everything under the field by 22 dp in one frame (reported)

In a column (an app's form, the lab), «At least 2 characters» appearing pushes the word under the field down in the
status's frame and pulls it back when the helper goes (`lab-dark-d1/name-error-in.png` +16, `name-error-out.png` +16;
`log.txt`: the box to y 91). The sample's screens place their fields at fixed offsets and do not show it. The prototype
always shows a helper («Нажмите «Проверить»»); whether a field keeps its helper's line or grows into it over a tween is
a look the design does not draw — the owner's call.

### F-text-field-15 — the sample's «Password» shows its text in clear (reported: the sample)

Text inputs → «Password»: «hunter» typed shows as «hunter» (`sample-dark-short/end.png`,
`sample-dark-d1/password-typed.png`); `Sections.kt` passes no `PasswordVisualTransformation`, where the phone's form
masks its password (`form/pw-type-8.png`).

### F-text-field-16 — the page lights a focused field's line; the kit's never emits (reported: kit-wide light)

R4-TextInputs' light mask puts a full source (`#FFFFFF`, 332 × 34, radius 17) round the focused field's line, the focused
search's and the open search's, and a half one (`#8A8A8A`) round the hovered field and search. The kit's line is a
primitive with no emission: a focused field lights nothing. D18 settled hover (nothing but the pointer); focus light is
the same question for every focusable control the pages draw lit, and the sheets' light is read unlit by parity (B-11,
research H3) — the owner's call, not this group's.

## Not findings

- The caret is Compose's: the line's 24 dp tall at the glyph's end and blinking, where the page's is 22 dp, 2 dp past
  the glyph — accepted by the owner (B-58 item 8 → B-67).
- The status icon and the helper's colour switch at once: the prototype's `sty('fhelp', 'color', …)` and
  `sty('ierr', 'display', …)` do.
- The line's colour passes a grey between the accent and the error, and between success and error: the prototype's
  mix in its order.
